package com.abdulraheem.ludoarena.network

/**
 * Runtime configuration for the online transport.
 *
 * Use a WSS URL containing {roomCode}, for example:
 * wss://your-worker.example.workers.dev/v1/rooms/{roomCode}/ws
 * Session tokens are short-lived and must be obtained from the backend.
 */
data class MultiplayerConfig(
    val webSocketUrl: String,
    val sessionToken: String? = null,
    val roomCode: String? = null,
    val reconnectBaseDelayMs: Long = 1_000,
    val reconnectMaxDelayMs: Long = 30_000,
    val maxReconnectAttempts: Int = 8,
    val heartbeatIntervalSeconds: Long = 25
) {
    init {
        require(webSocketUrl.startsWith("wss://", ignoreCase = true)) {
            "Multiplayer endpoint must use secure WSS"
        }
        require(roomCode == null || webSocketUrl.contains("{roomCode}")) {
            "WebSocket URL must contain {roomCode} when a room code is configured"
        }
        require(roomCode == null || roomCode.matches(Regex("[A-Z2-9]{6}"))) {
            "Room code must contain six valid characters"
        }
        require(sessionToken == null || sessionToken.isNotBlank()) {
            "Session token cannot be blank"
        }
        require(reconnectBaseDelayMs > 0) { "Reconnect delay must be positive" }
        require(reconnectMaxDelayMs >= reconnectBaseDelayMs) {
            "Maximum reconnect delay must be at least the base delay"
        }
        require(maxReconnectAttempts >= 0) { "Reconnect attempts cannot be negative" }
        require(heartbeatIntervalSeconds > 0) { "Heartbeat interval must be positive" }
    }
}
