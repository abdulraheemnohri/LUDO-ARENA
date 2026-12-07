package com.abdulraheem.ludoarena.network

/**
 * Transport-neutral multiplayer contract shared by internet and future LAN/nearby adapters.
 * Transports deliver intents; only the elected host/server may publish authoritative snapshots.
 */
enum class TransportRole { HOST, CLIENT }

enum class GameMessageType { JOIN, LEAVE, ACTION, SNAPSHOT, ACK, ERROR, PING, PONG }

data class GameEnvelope(
    val protocolVersion: Int = CURRENT_PROTOCOL_VERSION,
    val roomId: String,
    val senderId: String,
    val messageId: String,
    val type: GameMessageType,
    val stateVersion: Long? = null,
    val payload: String = ""
) {
    init {
        require(protocolVersion == CURRENT_PROTOCOL_VERSION) { "Unsupported protocol version" }
        require(roomId.isNotBlank() && roomId.length <= 64) { "Invalid room id" }
        require(senderId.isNotBlank() && senderId.length <= 64) { "Invalid sender id" }
        require(messageId.isNotBlank() && messageId.length <= 96) { "Invalid message id" }
        require(payload.length <= MAX_PAYLOAD_CHARS) { "Message payload is too large" }
        require(stateVersion == null || stateVersion >= 0) { "State version cannot be negative" }
        require(type != GameMessageType.SNAPSHOT || stateVersion != null) {
            "Snapshots must include an authoritative state version"
        }
    }

    companion object {
        const val CURRENT_PROTOCOL_VERSION = 1
        const val MAX_PAYLOAD_CHARS = 32_768
    }
}

data class TransportPeer(val id: String, val displayName: String)

sealed interface TransportStatus {
    data object Idle : TransportStatus
    data object Starting : TransportStatus
    data object Ready : TransportStatus
    data class Disconnected(val reason: String) : TransportStatus
    data class Failed(val reason: String) : TransportStatus
}

/**
 * Implementations must preserve message boundaries, reject oversized frames and expose
 * peer/status changes. Implementations must not decide game rules or generate dice.
 */
interface GameTransport {
    val role: TransportRole
    val status: kotlinx.coroutines.flow.StateFlow<TransportStatus>
    val incoming: kotlinx.coroutines.flow.SharedFlow<GameEnvelope>
    val peers: kotlinx.coroutines.flow.StateFlow<List<TransportPeer>>

    suspend fun start()
    suspend fun send(message: GameEnvelope): Result<Unit>
    suspend fun stop()
}

/** Enforces host authority and monotonically increasing canonical snapshots. */
class HostAuthorityGuard(private val localRole: TransportRole) {
    private var lastVersion = -1L

    fun mayAccept(message: GameEnvelope): Boolean = when (message.type) {
        GameMessageType.ACTION, GameMessageType.JOIN, GameMessageType.LEAVE,
        GameMessageType.PING, GameMessageType.PONG -> true
        GameMessageType.SNAPSHOT -> {
            if (localRole == TransportRole.HOST) false
            else {
                val version = message.stateVersion
                if (version == null || version <= lastVersion) false
                else {
                    lastVersion = version
                    true
                }
            }
        }
        GameMessageType.ACK, GameMessageType.ERROR -> true
    }

    fun currentVersion(): Long? = lastVersion.takeIf { it >= 0 }
}
