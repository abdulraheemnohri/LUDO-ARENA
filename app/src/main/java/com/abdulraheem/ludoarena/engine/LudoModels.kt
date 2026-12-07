package com.abdulraheem.ludoarena.engine

enum class PlayerColor(val displayName: String, val hex: Long, val startIndex: Int) {
    RED("Red", 0xFFE85B65, 0), GREEN("Green", 0xFF35B879, 13),
    YELLOW("Yellow", 0xFFF2C94C, 26), BLUE("Blue", 0xFF5687F5, 39)
}
data class LudoPlayer(val id: String, val name: String, val color: PlayerColor)
data class LudoToken(val id: String, val progress: Int = -1) {
    val isInYard get() = progress == -1
    val isFinished get() = progress == 57
}
data class LudoPlayerState(val player: LudoPlayer, val tokens: List<LudoToken>)
data class LudoState(
    val players: List<LudoPlayerState>,
    val currentPlayerIndex: Int = 0,
    val diceValue: Int? = null,
    val consecutiveSixes: Int = 0,
    val winnerId: String? = null,
    val message: String = "Roll the dice to begin",
    val turnNumber: Int = 1
) {
    val currentPlayer: LudoPlayerState get() = players[currentPlayerIndex]
    val isAwaitingMove: Boolean get() = diceValue != null && winnerId == null
}
