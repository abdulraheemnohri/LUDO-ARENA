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

    @Test fun supportsTwoPlayerMatches() {
        val state = engine.newGame(listOf("A", "B"))
        assertEquals(2, state.players.size)
        assertEquals("A", state.currentPlayer.player.name)
    }

    @Test fun capturesOpponentOnNonSafeSquare() {
        var state = engine.newGame()
        state = state.copy(players = state.players.mapIndexed { index, player ->
            when (index) {
                0 -> player.copy(tokens = player.tokens.map { if (it.id == "p0_t0") it.copy(progress = 13) else it })
                1 -> player.copy(tokens = player.tokens.map { if (it.id == "p1_t0") it.copy(progress = 1) else it })
                else -> player
            }
        })
        state = engine.roll(state, 1)
        state = engine.move(state, "p0_t0")
        assertEquals(-1, state.players[1].tokens.first { it.id == "p1_t0" }.progress)
        assertEquals(0, state.currentPlayerIndex)
    }

    @Test fun safeSquarePreventsCapture() {
        var state = engine.newGame()
        state = state.copy(players = state.players.mapIndexed { index, player ->
            when (index) {
                0 -> player.copy(tokens = player.tokens.map { if (it.id == "p0_t0") it.copy(progress = 12) else it })
                1 -> player.copy(tokens = player.tokens.map { if (it.id == "p1_t0") it.copy(progress = 0) else it })
                else -> player
            }
        })
        state = engine.roll(state, 1)
        state = engine.move(state, "p0_t0")
        assertEquals(0, state.players[1].tokens.first { it.id == "p1_t0" }.progress)
    }

    @Test fun captureGrantsAnotherRoll() {
        var state = engine.newGame()
        state = state.copy(players = state.players.mapIndexed { index, player ->
            when (index) {
                0 -> player.copy(tokens = player.tokens.map { if (it.id == "p0_t0") it.copy(progress = 13) else it })
                1 -> player.copy(tokens = player.tokens.map { if (it.id == "p1_t0") it.copy(progress = 1) else it })
                else -> player
            }
        })
        state = engine.roll(state, 1)
        state = engine.move(state, "p0_t0")
        assertEquals(0, state.currentPlayerIndex)
        assertNull(state.diceValue)
        assertTrue(state.message.contains("captured"))
    }

    @Test fun exactFinalStepDeclaresWinner() {
        var state = engine.newGame()
        state = state.copy(players = state.players.mapIndexed { index, player ->
            if (index == 0) player.copy(tokens = player.tokens.mapIndexed { tokenIndex, token ->
                token.copy(progress = if (tokenIndex == 0) 56 else 57)
            }) else player
        })
        state = engine.roll(state, 1)
        state = engine.move(state, "p0_t0")
        assertEquals("p0", state.winnerId)
        assertTrue(state.players[0].tokens.all(LudoToken::isFinished))
    }

    @Test fun noLegalMoveAutomaticallyPassesTurn() {
        var state = engine.newGame()
        state = state.copy(players = state.players.mapIndexed { index, player ->
            if (index == 0) player.copy(tokens = player.tokens.map { it.copy(progress = 56) }) else player
        })
        state = engine.roll(state, 2)
        assertEquals(1, state.currentPlayerIndex)
        assertNull(state.diceValue)
        assertTrue(state.message.contains("No legal move"))
    }

    @Test fun rejectsRollingBeforePendingTokenIsMoved() {
        val rolled = engine.roll(engine.newGame(), 6)
        try {
            engine.roll(rolled, 2)
            fail("expected exception")
        } catch (_: IllegalArgumentException) { }
    }

    @Test fun rejectsInvalidDiceValue() {
        try {
            engine.roll(engine.newGame(), 7)
            fail("expected exception")
        } catch (_: IllegalArgumentException) { }
    }

}
