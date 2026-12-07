package com.abdulraheem.ludoarena.engine

import org.junit.Assert.*
import org.junit.Test

class TicTacToeEngineTest {
    @Test fun alternatesPlayersAndMarksCells() {
        val s = TicTacToeEngine.play(TicTacToeState(), 0)
        assertEquals(TicTacToeMark.X, s.cells[0])
        assertEquals(TicTacToeMark.O, s.currentPlayer)
    }

    @Test fun detectsRowWin() {
        var s = TicTacToeState()
        listOf(0, 3, 1, 4, 2).forEach { s = TicTacToeEngine.play(s, it) }
        assertEquals(TicTacToeMark.X, s.winner)
        assertTrue(s.isFinished)
    }

    @Test fun detectsDiagonalWin() {
        var s = TicTacToeState()
        listOf(0, 1, 4, 2, 8).forEach { s = TicTacToeEngine.play(s, it) }
        assertEquals(TicTacToeMark.X, s.winner)
    }

    @Test fun detectsDraw() {
        var s = TicTacToeState()
        listOf(0, 1, 2, 4, 3, 5, 7, 6, 8).forEach { s = TicTacToeEngine.play(s, it) }
        assertTrue(s.isDraw)
        assertNull(s.winner)
    }

    @Test fun rejectsOccupiedCellAndPostGameMoves() {
        var s = TicTacToeEngine.play(TicTacToeState(), 0)
        try {
            TicTacToeEngine.play(s, 0)
            fail("Expected occupied cell rejection")
        } catch (_: IllegalArgumentException) { }
        listOf(1, 3, 4, 2, 5, 6).forEach { s = TicTacToeEngine.play(s, it) }
        try {
            TicTacToeEngine.play(s, 5)
            fail("Expected finished game rejection")
        } catch (_: IllegalArgumentException) { }
    }
}
