package com.abdulraheem.ludoarena.ui.screens

import android.content.Context

import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.abdulraheem.ludoarena.network.ConnectionState
import com.abdulraheem.ludoarena.network.CreatedRoom
import com.abdulraheem.ludoarena.network.GuestSession
import com.abdulraheem.ludoarena.network.LudoWebSocketClient
import com.abdulraheem.ludoarena.network.MultiplayerApi
import com.abdulraheem.ludoarena.network.MultiplayerConfig
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.collect
import org.json.JSONObject
import java.util.UUID

private data class OnlineRoomPlayer(
    val id: String,
    val name: String,
    val connected: Boolean
)

@Composable
fun MultiplayerScreen() {
    val context = LocalContext.current
    val preferences = remember(context) {
        context.getSharedPreferences("ludo_arena_settings", Context.MODE_PRIVATE)
    }
    var serverUrl by remember {
        mutableStateOf(preferences.getString("multiplayer_server_url", "") ?: "")
    }
    var displayName by remember {
        mutableStateOf(preferences.getString("multiplayer_display_name", "Player") ?: "Player")
    }
    var roomCode by remember { mutableStateOf("") }
    var maxPlayers by remember {
        mutableIntStateOf(preferences.getInt("multiplayer_max_players", 4).coerceIn(2, 4))
    }
    var session by remember { mutableStateOf<GuestSession?>(null) }
    var room by remember { mutableStateOf<CreatedRoom?>(null) }
    var activeClient by remember { mutableStateOf<LudoWebSocketClient?>(null) }
    var connectionLabel by remember { mutableStateOf("Disconnected") }
    var statusMessage by remember { mutableStateOf("Enter your deployed Worker HTTPS URL to begin.") }
    var busy by remember { mutableStateOf(false) }
    var hostId by remember { mutableStateOf("") }
    var players by remember { mutableStateOf<List<OnlineRoomPlayer>>(emptyList()) }
    var gameState by remember { mutableStateOf<JSONObject?>(null) }
    var gameVersion by remember { mutableIntStateOf(0) }
    val scope = rememberCoroutineScope()

    DisposableEffect(activeClient) {
        onDispose { activeClient?.release() }
    }

    LaunchedEffect(activeClient) {
        val client = activeClient ?: return@LaunchedEffect
        launch {
            client.state.collect { state ->
                connectionLabel = when (state) {
                    ConnectionState.Disconnected -> "Disconnected"
                    ConnectionState.Connecting -> "Connecting"
                    ConnectionState.Connected -> "Connected"
                    is ConnectionState.Reconnecting -> "Reconnecting " + state.attempt + "/" + state.maxAttempts
                    is ConnectionState.Failed -> "Failed: " + state.reason
                }
            }
        }
        client.messages.collect { raw ->
            runCatching {
                val envelope = JSONObject(raw)
                val type = envelope.optString("type")
                val payload = envelope.optJSONObject("payload") ?: JSONObject()
                when (type) {
                    "room.joined" -> {
                        roomCode = payload.optString("code", roomCode)
                        hostId = payload.optString("hostId", hostId)
                        val array = payload.optJSONArray("players")
                        val nextPlayers = mutableListOf<OnlineRoomPlayer>()
                        if (array != null) {
                            for (index in 0 until array.length()) {
                                val item = array.optJSONObject(index) ?: continue
                                nextPlayers += OnlineRoomPlayer(
                                    item.optString("id"),
                                    item.optString("name"),
                                    item.optBoolean("connected")
                                )
                            }
                        }
                        players = nextPlayers
                        gameVersion = payload.optInt("version", 0)
                        gameState = payload.optJSONObject("state")
                        statusMessage = "Joined room " + roomCode
                    }
                    "room.player_joined" -> {
                        val player = payload.optJSONObject("player")
                        if (player != null) {
                            val id = player.optString("id")
                            if (players.none { it.id == id }) {
                                players = players + OnlineRoomPlayer(id, player.optString("name"), true)
                            }
                            statusMessage = player.optString("name") + " joined the room."
                        }
                    }
                    "room.player_left" -> {
                        val id = payload.optString("playerId")
                        players = players.map { if (it.id == id) it.copy(connected = false) else it }
                        statusMessage = "A player disconnected."
                    }
                    "game.state" -> {
                        val incomingVersion = payload.optInt("version", gameVersion)
                        if (incomingVersion >= gameVersion) {
                            gameState = payload.optJSONObject("state")
                            gameVersion = incomingVersion
                            statusMessage = gameState?.optString("message", "Game updated") ?: "Game updated"
                        } else {
                            statusMessage = "Ignored an outdated game snapshot."
                        }
                    }
                    "game.rejected", "server.error" -> {
                        statusMessage = payload.optString("message", "The server rejected that action.")
                    }
                    "room.closed" -> statusMessage = "Room closed: " + payload.optString("reason")
                    "transport.ready" -> statusMessage = "Transport connected. Joining room..."
                }
            }.onFailure {
                statusMessage = "Received an unreadable server message."
            }
        }
    }

    fun connectToRoom(code: String, guest: GuestSession) {
        val base = serverUrl.trim().trimEnd('/')
        val socketBase = base.replaceFirst("https://", "wss://")
        val config = MultiplayerConfig(
            webSocketUrl = socketBase + "/v1/rooms/{roomCode}/ws",
            sessionToken = guest.sessionToken,
            roomCode = code
        )
        val client = LudoWebSocketClient(config) { reason ->
            statusMessage = reason
        }
        client.joinRoom(code, guest.playerId, guest.displayName)
        activeClient = client
        client.connect(code)
        statusMessage = "Connecting to room " + code + "..."
    }

    val currentState = gameState
    val currentPlayers = currentState?.optJSONArray("players")
    val currentIndex = currentState?.optInt("currentPlayerIndex", -1) ?: -1
    val currentPlayer = if (currentIndex >= 0) currentPlayers?.optJSONObject(currentIndex) else null
    val currentPlayerId = currentPlayer?.optString("id")
    val isMyTurn = session != null && currentPlayerId == session?.playerId
    val diceValue = if (currentState == null || currentState.isNull("diceValue")) null
        else currentState.optInt("diceValue")
    val winnerId = currentState?.optString("winnerId")?.takeIf { it.isNotBlank() && it != "null" }
    val legalTokens = buildList {
        if (isMyTurn && diceValue != null && currentPlayer != null) {
            val tokens = currentPlayer.optJSONArray("tokens")
            if (tokens != null) {
                for (index in 0 until tokens.length()) {
                    val token = tokens.optJSONObject(index) ?: continue
                    val progress = token.optInt("progress", -1)
                    val legal = when {
                        progress == 57 -> false
                        progress == -1 -> diceValue == 6
                        else -> progress + diceValue <= 57
                    }
                    if (legal) add(token.optString("id"))
                }
            }
        }
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Online Multiplayer", style = MaterialTheme.typography.headlineMedium)
        Text(
            "Create a private room or join a friend's six-character room code. Classic Ludo supports 2–4 players.",
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Server connection", style = MaterialTheme.typography.titleMedium)
                OutlinedTextField(
                    value = serverUrl,
                    onValueChange = {
                        serverUrl = it.trim()
                        preferences.edit().putString("multiplayer_server_url", it.trim()).apply()
                    },
                    label = { Text("Worker HTTPS base URL") },
                    placeholder = { Text("https://your-worker.workers.dev") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = displayName,
                    onValueChange = {
                        displayName = it.take(20)
                        preferences.edit().putString("multiplayer_display_name", it.take(20)).apply()
                    },
                    label = { Text("Player name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Room capacity")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    (2..4).forEach { count ->
                        FilterChip(
                            selected = maxPlayers == count,
                            onClick = {
                                maxPlayers = count
                                preferences.edit().putInt("multiplayer_max_players", count).apply()
                            },
                            label = { Text(count.toString()) }
                        )
                    }
                }
                Button(
                    enabled = !busy && serverUrl.startsWith("https://") && displayName.isNotBlank(),
                    onClick = {
                        scope.launch {
                            busy = true
                            try {
                                val api = MultiplayerApi(serverUrl)
                                val guest = api.createGuestSession(displayName)
                                val created = api.createRoom(guest, maxPlayers)
                                session = guest
                                room = created
                                roomCode = created.roomCode
                                hostId = created.hostId
                                players = emptyList()
                                gameState = null
                                gameVersion = 0
                                connectToRoom(created.roomCode, guest)
                            } catch (error: Exception) {
                                statusMessage = error.message ?: "Could not create room."
                            } finally {
                                busy = false
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (busy) CircularProgressIndicator() else Text("Create room")
                }
            }
        }

        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Join existing room", style = MaterialTheme.typography.titleMedium)
                OutlinedTextField(
                    value = roomCode,
                    onValueChange = { roomCode = it.uppercase().filter { ch -> ch.isLetterOrDigit() }.take(6) },
                    label = { Text("Six-character room code") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedButton(
                    enabled = !busy && serverUrl.startsWith("https://") &&
                        roomCode.matches(Regex("[A-Z2-9]{6}")) && displayName.isNotBlank(),
                    onClick = {
                        scope.launch {
                            busy = true
                            try {
                                val guest = session ?: MultiplayerApi(serverUrl).createGuestSession(displayName)
                                session = guest
                                room = null
                                gameState = null
                                gameVersion = 0
                                connectToRoom(roomCode, guest)
                            } catch (error: Exception) {
                                statusMessage = error.message ?: "Could not join room."
                            } finally {
                                busy = false
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Join room") }
            }
        }

        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Connection: " + connectionLabel, style = MaterialTheme.typography.titleMedium)
                Text(statusMessage, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (
                    roomCode.isNotBlank() &&
                    activeClient != null &&
                    session != null &&
                    (connectionLabel == "Disconnected" || connectionLabel.startsWith("Failed:"))
                ) {
                    OutlinedButton(
                        onClick = { connectToRoom(roomCode, session!!) },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Reconnect to room") }
                }
                if (roomCode.isNotBlank() && activeClient != null) {
                    Text("Room code: " + roomCode, style = MaterialTheme.typography.headlineSmall)
                    Text("Share this code with the other players.")
                    Text("Players (" + players.size + "):")
                    players.forEach { player ->
                        Text((if (player.connected) "● " else "○ ") + player.name + if (player.id == hostId) " · Host" else "")
                    }
                    if (gameState == null && session?.playerId == hostId) {
                        Button(
                            enabled = players.count { it.connected } >= 2 && connectionLabel == "Connected",
                            onClick = { activeClient?.startGame() },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Start game") }
                    }
                    if (gameState != null) {
                        Spacer(Modifier.height(4.dp))
                        Text("Classic Ludo · State version " + gameVersion, style = MaterialTheme.typography.titleMedium)
                        OnlineLudoBoard(gameState!!, Modifier.fillMaxWidth().aspectRatio(1f))
                        Text(gameState?.optString("message", "Game in progress") ?: "Game in progress")
                        Text(if (winnerId != null) "Winner: " + winnerId else "Current turn: " + (currentPlayer?.optString("name") ?: "Waiting"))
                        if (winnerId == null && isMyTurn && diceValue == null) {
                            Button(
                                onClick = { activeClient?.submitDiceRoll(UUID.randomUUID().toString(), gameVersion) },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("Roll server dice") }
                        }
                        if (winnerId == null && isMyTurn && diceValue != null) {
                            Text("Dice: " + diceValue + " · Choose a legal token")
                            legalTokens.forEach { tokenId ->
                                OutlinedButton(
                                    onClick = {
                                        activeClient?.submitTokenMove(
                                            UUID.randomUUID().toString(),
                                            gameVersion,
                                            tokenId
                                        )
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) { Text("Move " + tokenId.substringAfterLast("_")) }
                            }
                            if (legalTokens.isEmpty()) Text("No legal token moves. The server will advance the turn.")
                        }
                        if (!isMyTurn && winnerId == null) {
                            Text("Waiting for " + (currentPlayer?.optString("name") ?: "the next player") + ".")
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            activeClient?.send("room.leave")
                            activeClient?.disconnect()
                            activeClient = null
                            room = null
                            gameState = null
                            players = emptyList()
                            connectionLabel = "Disconnected"
                            statusMessage = "You left the room."
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Leave room") }
                }
            }
        }

        Text(
            "Online mode requires a deployed Worker and internet access. Offline Pass & Play remains available without a server.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
