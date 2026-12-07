package com.abdulraheem.ludoarena.engine

enum class TicTacToeMark { X, O }

data class TicTacToeState(
    val cells: List<TicTacToeMark?> = List(9) { null },
    val currentPlayer: TicTacToeMark = TicTacToeMark.X,
    val winner: TicTacToeMark? = null,
    val isDraw: Boolean = false
) {
    init { require(cells.size == 9) { "Tic Tac Toe board must contain 9 cells" } }
    val isFinished: Boolean get() = winner != null || isDraw
}

object TicTacToeEngine {
    private val winningLines = listOf(
        listOf(0, 1, 2), listOf(3, 4, 5), listOf(6, 7, 8),
        listOf(0, 3, 6), listOf(1, 4, 7), listOf(2, 5, 8),
        listOf(0, 4, 8), listOf(2, 4, 6)
    )

    fun play(state: TicTacToeState, index: Int): TicTacToeState {
        require(index in 0..8) { "Cell index must be 0..8" }
        require(!state.isFinished) { "Game is already finished" }
        require(state.cells[index] == null) { "Cell is already occupied" }
        val nextCells = state.cells.toMutableList().also { it[index] = state.currentPlayer }
        val winner = winningLines.firstOrNull { line -> line.all { nextCells[it] == state.currentPlayer } }
            ?.let { state.currentPlayer }
        val draw = winner == null && nextCells.none { it == null }
        return TicTacToeState(
            cells = nextCells,
            currentPlayer = if (winner == null && !draw) {
                if (state.currentPlayer == TicTacToeMark.X) TicTacToeMark.O else TicTacToeMark.X
            } else state.currentPlayer,
            winner = winner,
            isDraw = draw
        )
    }
}
