package com.abdulraheem.ludoarena.network

/**
 * Runtime configuration for the online transport.
 *
 * Production endpoints must use WSS. Do not ship TURN credentials, API secrets,
 * or privileged server tokens in the Android application.
 */
data class MultiplayerConfig(
    val webSocketUrl: String,
    val reconnectBaseDelayMs: Long = 1_000,
    val reconnectMaxDelayMs: Long = 30_000,
    val maxReconnectAttempts: Int = 8,
    val heartbeatIntervalSeconds: Long = 25
) {
    init {
        require(webSocketUrl.startsWith("wss://", ignoreCase = true)) {
            "Multiplayer endpoint must use secure WSS"
        }
        require(reconnectBaseDelayMs > 0) { "Reconnect delay must be positive" }
        require(reconnectMaxDelayMs >= reconnectBaseDelayMs) {
            "Maximum reconnect delay must be at least the base delay"
        }
        require(maxReconnectAttempts >= 0) { "Reconnect attempts cannot be negative" }
        require(heartbeatIntervalSeconds > 0) { "Heartbeat interval must be positive" }
    }
}
