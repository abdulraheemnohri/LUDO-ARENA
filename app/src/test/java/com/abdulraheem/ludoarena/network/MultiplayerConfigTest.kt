package com.abdulraheem.ludoarena.network

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class MultiplayerConfigTest {
    @Test
    fun acceptsSecureWebSocketEndpoint() {
        val config = MultiplayerConfig("wss://example.com/socket")
        assertEquals("wss://example.com/socket", config.webSocketUrl)
    }

    @Test
    fun rejectsInsecureWebSocketEndpoint() {
        assertThrows(IllegalArgumentException::class.java) {
            MultiplayerConfig("ws://example.com/socket")
        }
    }

    @Test
    fun rejectsInvalidReconnectWindow() {
        assertThrows(IllegalArgumentException::class.java) {
            MultiplayerConfig("wss://example.com", reconnectBaseDelayMs = 5_000, reconnectMaxDelayMs = 1_000)
        }
    }

    @Test
    fun rejectsNegativeReconnectAttempts() {
        assertThrows(IllegalArgumentException::class.java) {
            MultiplayerConfig("wss://example.com", maxReconnectAttempts = -1)
        }
    }

    @Test
    fun requiresRoomCodePlaceholderWhenRoomIsConfigured() {
        assertThrows(IllegalArgumentException::class.java) {
            MultiplayerConfig("wss://example.com/v1/ws", roomCode = "ABC234")
        }
    }

    @Test
    fun validatesRoomCode() {
        assertThrows(IllegalArgumentException::class.java) {
            MultiplayerConfig("wss://example.com/v1/rooms/{roomCode}/ws", roomCode = "BAD!")
        }
    }
}
