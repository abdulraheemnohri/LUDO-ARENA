package com.abdulraheem.ludoarena.network

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class MultiplayerConfigTest {
    @Test
    fun acceptsSecureWebSocketEndpoint() {
        val config = MultiplayerConfig("wss://multiplayer.example.com/ws")
        assertEquals("wss://multiplayer.example.com/ws", config.webSocketUrl)
    }

    @Test
    fun rejectsInsecureWebSocketEndpoint() {
        assertThrows(IllegalArgumentException::class.java) {
            MultiplayerConfig("ws://multiplayer.example.com/ws")
        }
    }

    @Test
    fun rejectsInvalidReconnectWindow() {
        assertThrows(IllegalArgumentException::class.java) {
            MultiplayerConfig(
                webSocketUrl = "wss://multiplayer.example.com/ws",
                reconnectBaseDelayMs = 5_000,
                reconnectMaxDelayMs = 1_000
            )
        }
    }

    @Test
    fun allowsDisablingAutomaticReconnect() {
        val config = MultiplayerConfig(
            webSocketUrl = "wss://multiplayer.example.com/ws",
            maxReconnectAttempts = 0
        )
        assertEquals(0, config.maxReconnectAttempts)
    }
}
