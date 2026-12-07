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
 * WebSocket-first transport for LUDO ARENA.
 *
 * The server is expected to own room membership, turn order, dice generation,
 * move validation and the canonical game state. This class only transports
 * events; it deliberately contains no client-authoritative game rules.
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
    private var reconnectJob: Job? = null
    private var reconnectAttempt = 0

    @Synchronized
    fun connect() {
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

    fun joinRoom(roomCode: String, playerId: String, displayName: String): Boolean {
        if (roomCode.isBlank() || playerId.isBlank() || displayName.isBlank()) return false
        val payload = JSONObject()
            .put("roomCode", roomCode.trim().uppercase())
            .put("playerId", playerId.trim())
            .put("displayName", displayName.trim())
        return send("room.join", payload)
    }

    @Synchronized
    fun disconnect() {
        manuallyClosed = true
        reconnectJob?.cancel()
        reconnectJob = null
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
        mutableState.value = ConnectionState.Connecting
        val request = Request.Builder().url(config.webSocketUrl).build()
        socket = httpClient.newWebSocket(request, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                reconnectAttempt = 0
                socket = webSocket
                mutableState.value = ConnectionState.Connected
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
                if (!manuallyClosed) scheduleReconnect(t.message ?: "WebSocket connection failed")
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
