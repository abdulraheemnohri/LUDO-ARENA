package com.abdulraheem.ludoarena.engine

data class SnakesLaddersState(
    val positions: List<Int> = listOf(0, 0),
    val currentPlayer: Int = 0,
    val winner: Int? = null,
    val lastRoll: Int? = null,
    val message: String = "Roll the dice to begin"
) {
    init {
        require(positions.size in 2..4) { "Snakes & Ladders supports 2–4 players" }
        require(positions.all { it in 0..100 }) { "Positions must be between 0 and 100" }
        require(currentPlayer in positions.indices)
        require(winner == null || winner in positions.indices)
    }
    val isFinished: Boolean get() = winner != null
}

object SnakesLaddersEngine {
    // Classic, fixed and deterministic board transitions: ladder bottom -> top; snake head -> tail.
    val transitions: Map<Int, Int> = mapOf(
        4 to 14, 9 to 31, 20 to 38, 28 to 84, 40 to 59, 51 to 67,
        63 to 81, 71 to 91,
        17 to 7, 54 to 34, 62 to 19, 64 to 60, 87 to 24, 93 to 73,
        95 to 75, 99 to 78
    )

    fun newGame(playerCount: Int): SnakesLaddersState {
        require(playerCount in 2..4) { "Choose 2–4 players" }
        return SnakesLaddersState(positions = List(playerCount) { 0 })
    }

    fun roll(state: SnakesLaddersState, value: Int): SnakesLaddersState {
        require(value in 1..6) { "Dice value must be 1..6" }
        require(!state.isFinished) { "Game is already finished" }
        val oldPosition = state.positions[state.currentPlayer]
        val candidate = oldPosition + value
        // Exact 100 required; an overshoot leaves the token where it is.
        val landed = if (candidate <= 100) candidate else oldPosition
        val finalPosition = transitions[landed] ?: landed
        val nextPositions = state.positions.toMutableList().also { it[state.currentPlayer] = finalPosition }
        val won = finalPosition == 100
        val nextPlayer = if (won) state.currentPlayer else (state.currentPlayer + 1) % state.positions.size
        val event = when {
            won -> "Player ${state.currentPlayer + 1} wins!"
            finalPosition > landed -> "Ladder! Climbed to $finalPosition"
            finalPosition < landed -> "Snake! Slid to $finalPosition"
            candidate > 100 -> "Need an exact roll to reach 100"
            else -> "Moved to $finalPosition"
        }
        return state.copy(
            positions = nextPositions,
            currentPlayer = nextPlayer,
            winner = if (won) state.currentPlayer else null,
            lastRoll = value,
            message = event
        )
    }
}
