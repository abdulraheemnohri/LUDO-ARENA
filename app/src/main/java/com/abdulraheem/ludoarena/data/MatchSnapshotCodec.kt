package com.abdulraheem.ludoarena.data

import com.abdulraheem.ludoarena.engine.LudoPlayer
import com.abdulraheem.ludoarena.engine.LudoPlayerState
import com.abdulraheem.ludoarena.engine.LudoState
import com.abdulraheem.ludoarena.engine.LudoToken
import com.abdulraheem.ludoarena.engine.PlayerColor
import org.json.JSONArray
import org.json.JSONObject

/** Versioned on-device snapshot format. Keep this decoder backward-compatible as fields evolve. */
object MatchSnapshotCodec {
    private const val FORMAT_VERSION = 1

    fun encode(state: LudoState): String {
        val players = JSONArray()
        state.players.forEach { playerState ->
            val tokens = JSONArray()
            playerState.tokens.forEach { token ->
                tokens.put(JSONObject().put("id", token.id).put("progress", token.progress))
            }
            players.put(
                JSONObject()
                    .put("id", playerState.player.id)
                    .put("name", playerState.player.name)
                    .put("color", playerState.player.color.name)
                    .put("tokens", tokens)
            )
        }
        return JSONObject()
            .put("formatVersion", FORMAT_VERSION)
            .put("players", players)
            .put("currentPlayerIndex", state.currentPlayerIndex)
            .put("diceValue", state.diceValue ?: JSONObject.NULL)
            .put("consecutiveSixes", state.consecutiveSixes)
            .put("winnerId", state.winnerId ?: JSONObject.NULL)
            .put("message", state.message)
            .put("turnNumber", state.turnNumber)
            .toString()
    }

    fun decode(json: String): LudoState {
        val root = JSONObject(json)
        require(root.optInt("formatVersion", -1) == FORMAT_VERSION) { "Unsupported saved match format" }
        val array = root.getJSONArray("players")
        require(array.length() in 2..4) { "Invalid saved player count" }
        val players = (0 until array.length()).map { index ->
            val item = array.getJSONObject(index)
            val color = PlayerColor.valueOf(item.getString("color"))
            val tokenArray = item.getJSONArray("tokens")
            require(tokenArray.length() == 4) { "Invalid saved token count" }
            val tokens = (0 until tokenArray.length()).map { tokenIndex ->
                val token = tokenArray.getJSONObject(tokenIndex)
                val progress = token.getInt("progress")
                require(progress in -1..57) { "Invalid saved token position" }
                LudoToken(token.getString("id"), progress)
            }
            LudoPlayerState(
                LudoPlayer(item.getString("id"), item.getString("name"), color),
                tokens
            )
        }
        val current = root.getInt("currentPlayerIndex")
        require(current in players.indices) { "Invalid saved turn index" }
        val dice = if (root.isNull("diceValue")) null else root.getInt("diceValue")
        require(dice == null || dice in 1..6) { "Invalid saved dice value" }
        val sixes = root.optInt("consecutiveSixes", 0)
        require(sixes in 0..2) { "Invalid saved consecutive-six count" }
        val winner = if (root.isNull("winnerId")) null else root.getString("winnerId")
        require(winner == null || players.any { it.player.id == winner }) { "Invalid saved winner" }
        return LudoState(
            players = players,
            currentPlayerIndex = current,
            diceValue = dice,
            consecutiveSixes = sixes,
            winnerId = winner,
            message = root.optString("message", "Saved match restored"),
            turnNumber = root.optInt("turnNumber", 1).coerceAtLeast(1)
        )
    }
}
