package com.abdulraheem.ludoarena.engine

import org.junit.Assert.*
import org.junit.Test

class SnakesLaddersEngineTest {
    @Test fun createsTwoToFourPlayersOnly() {
        assertEquals(4, SnakesLaddersEngine.newGame(4).positions.size)
        try { SnakesLaddersEngine.newGame(1); fail("Expected player count validation") }
        catch (_: IllegalArgumentException) { }
    }

    @Test fun climbsLadderAndSlidesDownSnake() {
        val ladder = SnakesLaddersEngine.roll(SnakesLaddersEngine.newGame(2), 4)
        assertEquals(14, ladder.positions[0])
        val fromSnake = SnakesLaddersEngine.roll(ladder, 6) // player 2 to 6
        val snake = SnakesLaddersEngine.roll(fromSnake, 3) // player 1 from 14 to 17 -> 7
        assertEquals(7, snake.positions[0])
    }

    @Test fun overshootDoesNotMoveAndTurnAdvances() {
        val state = SnakesLaddersState(positions = listOf(98, 30), currentPlayer = 0)
        val next = SnakesLaddersEngine.roll(state, 3)
        assertEquals(98, next.positions[0])
        assertEquals(1, next.currentPlayer)
    }

    @Test fun exactHundredWinsAndFurtherRollRejected() {
        val state = SnakesLaddersState(positions = listOf(94, 0), currentPlayer = 0)
        val won = SnakesLaddersEngine.roll(state, 6)
        assertEquals(0, won.winner)
        assertTrue(won.isFinished)
        try { SnakesLaddersEngine.roll(won, 1); fail("Expected terminal state rejection") }
        catch (_: IllegalArgumentException) { }
    }
}
