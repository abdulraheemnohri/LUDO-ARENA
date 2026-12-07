package com.abdulraheem.ludoarena.engine

import org.junit.Assert.*
import org.junit.Test

class LudoEngineTest {
    private val engine = LudoEngine()
    @Test fun startsWithFourTokensPerPlayer() {
        val s = engine.newGame()
        assertEquals(4, s.players.size)
        assertTrue(s.players.all { it.tokens.size == 4 && it.tokens.all(LudoToken::isInYard) })
    }
    @Test fun requiresSixToLeaveYard() {
        val rolled = engine.roll(engine.newGame(), 5)
        assertTrue(engine.legalTokenIds(rolled).isEmpty())
    }
    @Test fun sixAllowsEntryAndExtraRoll() {
        val rolled = engine.roll(engine.newGame(), 6)
        assertEquals(4, engine.legalTokenIds(rolled).size)
        val moved = engine.move(rolled, "p0_t0")
        assertEquals(0, moved.players[0].tokens[0].progress)
        assertEquals(0, moved.currentPlayerIndex)
    }
    @Test fun exactRollCannotOvershootFinish() {
        var s = engine.newGame()
        s = s.copy(players = s.players.mapIndexed { i, p -> if (i == 0) p.copy(tokens = p.tokens.mapIndexed { j, t -> if (j == 0) t.copy(progress = 56) else t }) else p })
        s = engine.roll(s, 2)
        assertFalse("overshoot is illegal", "p0_t0" in engine.legalTokenIds(s))
    }
    @Test fun rejectsInvalidPlayerCount() {
        try { engine.newGame(listOf("Solo")); fail("expected exception") } catch (_: IllegalArgumentException) { }
    }
    @Test fun threeConsecutiveSixesForfeitTurn() {
        var s = engine.newGame()
        repeat(2) { s = engine.roll(s, 6); s = engine.move(s, engine.legalTokenIds(s).first()) }
        s = engine.roll(s, 6)
        assertEquals(1, s.currentPlayerIndex)
        assertNull(s.diceValue)
    }
    @Test fun nonSixPassesTurn() {
        val after = engine.roll(engine.newGame(), 2)
        assertEquals(1, after.currentPlayerIndex)
        assertNull(after.diceValue)
    }
}
