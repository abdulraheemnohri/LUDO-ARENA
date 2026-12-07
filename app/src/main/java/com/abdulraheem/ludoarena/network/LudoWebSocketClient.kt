package com.abdulraheem.ludoarena.network

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import okio.ByteString
import org.json.JSONObject
import java.util.concurrent.TimeUnit
import kotlin.math.min

/**
 * Authenticated WebSocket transport. The server owns all trusted online game
 * state; this class only sends actions and receives authoritative snapshots.
 */
class LudoWebSocketClient(
    private val config: MultiplayerConfig,
    private val onTransportError: (String) -> Unit = {}
) {
    private val httpClient = OkHttpClient.Builder()
        .pingInterval(config.heartbeatIntervalSeconds, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .build()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val mutableState = MutableStateFlow<ConnectionState>(ConnectionState.Disconnected)
    val state: StateFlow<ConnectionState> = mutableState.asStateFlow()

    private val mutableMessages = MutableSharedFlow<String>(extraBufferCapacity = 64)
    val messages: SharedFlow<String> = mutableMessages.asSharedFlow()

    @Volatile private var socket: WebSocket? = null
    @Volatile private var manuallyClosed = true
    @Volatile private var activeRoomCode: String? = config.roomCode
    @Volatile private var pendingJoinPayload: JSONObject? = null
    private var reconnectJob: Job? = null
    private var reconnectAttempt = 0

    @Synchronized
    fun connect(roomCode: String? = config.roomCode) {
        require(!config.sessionToken.isNullOrBlank()) {
            "A backend-issued session token is required for online multiplayer"
        }
        if (roomCode != null) {
            require(roomCode.matches(Regex("[A-Z2-9]{6}"))) { "Invalid room code" }
            require(config.webSocketUrl.contains("{roomCode}")) {
                "WebSocket URL must contain {roomCode}"
            }
        }
        activeRoomCode = roomCode
        manuallyClosed = false
        reconnectAttempt = 0
        reconnectJob?.cancel()
        openSocket()
    }

    @Synchronized
    fun send(type: String, payload: JSONObject = JSONObject()): Boolean {
        if (type.isBlank()) return false
        val activeSocket = socket ?: return false
        val message = JSONObject()
            .put("type", type)
            .put("payload", payload)
            .toString()
        return activeSocket.send(message)
    }

    @Synchronized
    fun joinRoom(roomCode: String, playerId: String, displayName: String): Boolean {
        if (roomCode.isBlank() || playerId.isBlank() || displayName.isBlank()) return false
        if (activeRoomCode != null && activeRoomCode != roomCode.trim().uppercase()) return false
        val payload = JSONObject()
            .put("roomCode", roomCode.trim().uppercase())
            .put("playerId", playerId.trim())
            .put("displayName", displayName.trim())
        pendingJoinPayload = payload
        return send("room.join", payload)
    }

    fun startGame(): Boolean = send("room.start")

    fun submitDiceRoll(actionId: String, expectedVersion: Int): Boolean =
        sendGameAction(actionId, expectedVersion, JSONObject().put("type", "dice.roll"))

    fun submitTokenMove(actionId: String, expectedVersion: Int, tokenId: String): Boolean =
        sendGameAction(
            actionId,
            expectedVersion,
            JSONObject().put("type", "token.move").put("tokenId", tokenId)
        )

    private fun sendGameAction(actionId: String, expectedVersion: Int, action: JSONObject): Boolean {
        if (actionId.isBlank() || expectedVersion < 1) return false
        return send(
            "game.action",
            JSONObject()
                .put("actionId", actionId)
                .put("expectedVersion", expectedVersion)
                .put("action", action)
        )
    }

    @Synchronized
    fun disconnect() {
        manuallyClosed = true
        reconnectJob?.cancel()
        reconnectJob = null
        pendingJoinPayload = null
        socket?.close(1000, "Client disconnected")
        socket = null
        mutableState.value = ConnectionState.Disconnected
    }

    @Synchronized
    fun release() {
        disconnect()
        scope.cancel()
        httpClient.dispatcher.executorService.shutdown()
        httpClient.connectionPool.evictAll()
    }

    @Synchronized
    private fun openSocket() {
        if (manuallyClosed) return
        val token = config.sessionToken ?: run {
            mutableState.value = ConnectionState.Failed("Missing session token")
            return
        }
        val template = config.webSocketUrl
        val resolvedUrl = if (template.contains("{roomCode}")) {
            val code = activeRoomCode
            if (code == null) {
                mutableState.value = ConnectionState.Failed("A room code is required")
                return
            }
            template.replace("{roomCode}", code)
        } else template
        mutableState.value = ConnectionState.Connecting
        val request = Request.Builder()
            .url(resolvedUrl)
            .header("Authorization", "Bearer $token")
            .build()
        socket = httpClient.newWebSocket(request, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                reconnectAttempt = 0
                socket = webSocket
                mutableState.value = ConnectionState.Connected
                pendingJoinPayload?.let { payload ->
                    webSocket.send(
                        JSONObject().put("type", "room.join").put("payload", payload).toString()
                    )
                }
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                mutableMessages.tryEmit(text)
            }

            override fun onMessage(webSocket: WebSocket, bytes: ByteString) {
                onTransportError("Binary WebSocket messages are not supported by this client")
            }

            override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                webSocket.close(code, reason)
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                if (socket === webSocket) socket = null
                if (!manuallyClosed && code != 1000) scheduleReconnect("Connection closed: $reason")
                else if (!manuallyClosed) mutableState.value = ConnectionState.Disconnected
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                if (socket === webSocket) socket = null
                if (!manuallyClosed) {
                    val status = response?.code
                    scheduleReconnect(
                        if (status != null) "WebSocket failed (HTTP $status)"
                        else t.message ?: "WebSocket connection failed"
                    )
                }
            }
        })
    }

    @Synchronized
    private fun scheduleReconnect(reason: String) {
        if (manuallyClosed) return
        if (reconnectAttempt >= config.maxReconnectAttempts) {
            mutableState.value = ConnectionState.Failed(reason)
            onTransportError(reason)
            return
        }
        reconnectAttempt += 1
        val attempt = reconnectAttempt
        mutableState.value = ConnectionState.Reconnecting(attempt, config.maxReconnectAttempts)
        reconnectJob?.cancel()
        val exponentialDelay = config.reconnectBaseDelayMs * (1L shl min(attempt - 1, 20))
        val waitMs = min(exponentialDelay, config.reconnectMaxDelayMs)
        reconnectJob = scope.launch {
            delay(waitMs)
            synchronized(this@LudoWebSocketClient) {
                if (!manuallyClosed) openSocket()
            }
        }
    }
}
