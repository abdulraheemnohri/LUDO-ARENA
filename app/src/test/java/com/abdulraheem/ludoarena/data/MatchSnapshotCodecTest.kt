package com.abdulraheem.ludoarena.data

import com.abdulraheem.ludoarena.engine.LudoEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class MatchSnapshotCodecTest {
    @Test
    fun roundTripsNewMatch() {
        val state = LudoEngine().newGame(listOf("Abdul", "Guest"))
        assertEquals(state, MatchSnapshotCodec.decode(MatchSnapshotCodec.encode(state)))
    }

    @Test
    fun roundTripsPendingDiceMove() {
        val engine = LudoEngine()
        val rolled = engine.roll(engine.newGame(listOf("A", "B")), 6)
        assertEquals(rolled, MatchSnapshotCodec.decode(MatchSnapshotCodec.encode(rolled)))
    }

    @Test
    fun roundTripsAdvancedMatchState() {
        val engine = LudoEngine()
        val initial = engine.newGame(listOf("A", "B"))
        val afterMove = engine.move(engine.roll(initial, 6), "p0_t0")
        assertEquals(afterMove, MatchSnapshotCodec.decode(MatchSnapshotCodec.encode(afterMove)))
    }

    @Test
    fun rejectsUnknownSnapshotVersion() {
        assertThrows(IllegalArgumentException::class.java) {
            MatchSnapshotCodec.decode("""{"formatVersion":99,"players":[]}""")
        }
    }

    @Test
    fun rejectsInvalidTokenProgress() {
        val json = MatchSnapshotCodec.encode(LudoEngine().newGame(listOf("A", "B")))
            .replace("\"progress\":-1", "\"progress\":99")
        assertThrows(IllegalArgumentException::class.java) {
            MatchSnapshotCodec.decode(json)
        }
    }
}
