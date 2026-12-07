package com.abdulraheem.ludoarena.network

import org.junit.Assert.*
import org.junit.Test

class GameTransportContractTest {
    private fun snapshot(version: Long) = GameEnvelope(
        roomId = "ROOM42", senderId = "host", messageId = "msg-$version",
        type = GameMessageType.SNAPSHOT, stateVersion = version, payload = "{}"
    )

    @Test fun clientAcceptsOnlyNewerAuthoritativeSnapshots() {
        val guard = HostAuthorityGuard(TransportRole.CLIENT)
        assertTrue(guard.mayAccept(snapshot(1)))
        assertFalse(guard.mayAccept(snapshot(1)))
        assertFalse(guard.mayAccept(snapshot(0)))
        assertTrue(guard.mayAccept(snapshot(2)))
        assertEquals(2L, guard.currentVersion())
    }

    @Test fun hostNeverAcceptsRemoteSnapshotAsAuthority() {
        val guard = HostAuthorityGuard(TransportRole.HOST)
        assertFalse(guard.mayAccept(snapshot(1)))
        assertNull(guard.currentVersion())
    }

    @Test fun validatesEnvelopeFieldsAndSnapshotVersion() {
        try {
            GameEnvelope(roomId = "", senderId = "p", messageId = "m", type = GameMessageType.ACTION)
            fail("Expected invalid room rejection")
        } catch (_: IllegalArgumentException) { }
        try {
            GameEnvelope(roomId = "r", senderId = "p", messageId = "m", type = GameMessageType.SNAPSHOT)
            fail("Expected snapshot version requirement")
        } catch (_: IllegalArgumentException) { }
    }

    @Test fun rejectsUnsupportedProtocolAndOversizedPayload() {
        try {
            GameEnvelope(protocolVersion = 2, roomId = "r", senderId = "p", messageId = "m", type = GameMessageType.PING)
            fail("Expected protocol version rejection")
        } catch (_: IllegalArgumentException) { }
        try {
            GameEnvelope(roomId = "r", senderId = "p", messageId = "m", type = GameMessageType.ACTION,
                payload = "x".repeat(GameEnvelope.MAX_PAYLOAD_CHARS + 1))
            fail("Expected payload size rejection")
        } catch (_: IllegalArgumentException) { }
    }
}
