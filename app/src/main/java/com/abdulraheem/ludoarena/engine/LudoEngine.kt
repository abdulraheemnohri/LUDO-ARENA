package com.abdulraheem.ludoarena.engine

import kotlin.random.Random

/** Pure Kotlin rules engine: -1 yard, 0..51 track, 52..57 home lane/finish. */
class LudoEngine(private val random: Random = Random.Default) {
    companion object {
        const val TOKENS_PER_PLAYER = 4
        const val FINISH_PROGRESS = 57
        val SAFE_SQUARES = setOf(0, 8, 13, 21, 26, 34, 39, 47)
    }
    fun newGame(names: List<String> = listOf("Player 1", "Player 2", "Player 3", "Player 4")): LudoState {
        require(names.size in 2..4) { "Classic Ludo supports 2 to 4 players" }
        val players = names.mapIndexed { index, name ->
            val color = PlayerColor.entries[index]
            LudoPlayerState(LudoPlayer("p$index", name.ifBlank { color.displayName }, color),
                (0 until TOKENS_PER_PLAYER).map { LudoToken("p${index}_t$it") })
        }
        return LudoState(players)
    }
    fun roll(state: LudoState, forcedValue: Int? = null): LudoState {
        require(state.winnerId == null) { "Game is already over" }
        require(state.diceValue == null) { "Choose a token before rolling again" }
        val value = forcedValue ?: random.nextInt(1, 7)
        require(value in 1..6)
        val sixes = if (value == 6) state.consecutiveSixes + 1 else 0
        if (sixes == 3) return advance(state.copy(diceValue = null, consecutiveSixes = 0, message = "Three sixes — turn forfeited"))
        val rolled = state.copy(diceValue = value, consecutiveSixes = sixes, message = "${state.currentPlayer.player.name} rolled $value")
        return if (legalTokenIds(rolled).isEmpty()) finishTurn(rolled.copy(message = "No legal move")) else rolled
    }
    fun legalTokenIds(state: LudoState): List<String> {
        val dice = state.diceValue ?: return emptyList()
        return state.currentPlayer.tokens.filter { token ->
            when { token.isFinished -> false; token.isInYard -> dice == 6; else -> token.progress + dice <= FINISH_PROGRESS }
        }.map { it.id }
    }
    fun move(state: LudoState, tokenId: String): LudoState {
        require(state.winnerId == null && state.diceValue != null) { "No move is pending" }
        require(tokenId in legalTokenIds(state)) { "Illegal token move" }
        val dice = state.diceValue!!
        val playerState = state.currentPlayer
        val token = playerState.tokens.first { it.id == tokenId }
        val newProgress = if (token.isInYard) 0 else token.progress + dice
        val movedToken = token.copy(progress = newProgress)
        var players = state.players.toMutableList()
        players[state.currentPlayerIndex] = playerState.copy(tokens = playerState.tokens.map { if (it.id == tokenId) movedToken else it })
        var captured = false
        if (newProgress < 52) {
            val landed = globalSquare(playerState.player.color, newProgress)
            if (landed !in SAFE_SQUARES) {
                players = players.mapIndexed { index, opponent ->
                    if (index == state.currentPlayerIndex) opponent else opponent.copy(tokens = opponent.tokens.map { other ->
                        if (!other.isInYard && !other.isFinished && other.progress < 52 &&
                            globalSquare(opponent.player.color, other.progress) == landed) {
                            captured = true; other.copy(progress = -1)
                        } else other
                    })
                }.toMutableList()
            }
        }
        val updated = state.copy(players = players, diceValue = null,
            consecutiveSixes = if (dice == 6) state.consecutiveSixes else 0,
            message = buildString { append(playerState.player.name); append(" moved a token"); if (captured) append(" and captured an opponent") })
        val winner = players[state.currentPlayerIndex].takeIf { it.tokens.all(LudoToken::isFinished) }?.player?.id
        if (winner != null) return updated.copy(winnerId = winner, message = "${playerState.player.name} wins!")
        return if (dice == 6 || captured || movedToken.isFinished) updated.copy(message = updated.message + " — roll again")
        else advance(updated)
    }
    private fun globalSquare(color: PlayerColor, progress: Int) = (color.startIndex + progress) % 52
    private fun finishTurn(state: LudoState) = advance(state.copy(diceValue = null, consecutiveSixes = 0))
    private fun advance(state: LudoState): LudoState {
        val next = (state.currentPlayerIndex + 1) % state.players.size
        return state.copy(currentPlayerIndex = next, diceValue = null, consecutiveSixes = 0, turnNumber = state.turnNumber + 1)
    }
}
