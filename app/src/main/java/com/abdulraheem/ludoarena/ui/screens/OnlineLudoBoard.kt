package com.abdulraheem.ludoarena.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import org.json.JSONObject

private val onlineBoardColors = mapOf(
    "RED" to Color(0xFFE85B65),
    "GREEN" to Color(0xFF35B879),
    "YELLOW" to Color(0xFFF2C94C),
    "BLUE" to Color(0xFF5687F5)
)

private val onlineTrack = listOf(
    6 to 1, 6 to 2, 6 to 3, 6 to 4, 6 to 5,
    5 to 6, 4 to 6, 3 to 6, 2 to 6, 1 to 6, 0 to 6, 0 to 7, 0 to 8,
    1 to 8, 2 to 8, 3 to 8, 4 to 8, 5 to 8, 6 to 9, 6 to 10, 6 to 11, 6 to 12, 6 to 13, 6 to 14,
    7 to 14, 8 to 14, 8 to 13, 8 to 12, 8 to 11, 8 to 10, 8 to 9, 9 to 8, 10 to 8, 11 to 8, 12 to 8, 13 to 8, 14 to 8,
    14 to 7, 14 to 6, 13 to 6, 12 to 6, 11 to 6, 10 to 6, 9 to 6, 8 to 5, 8 to 4, 8 to 3, 8 to 2, 8 to 1, 8 to 0,
    7 to 0, 6 to 0
)

/** Draws the online board exclusively from the server's canonical game.state JSON. */
@Composable
fun OnlineLudoBoard(state: JSONObject, modifier: Modifier = Modifier) {
    Canvas(modifier.aspectRatio(1f)) {
        val side = size.minDimension
        val cell = side / 15f
        val left = (size.width - side) / 2f
        val top = (size.height - side) / 2f
        fun center(row: Int, col: Int) = Offset(left + (col + .5f) * cell, top + (row + .5f) * cell)
        fun origin(row: Int, col: Int) = Offset(left + col * cell, top + row * cell)
        fun colorFor(value: String) = onlineBoardColors[value] ?: Color.Gray

        drawRect(Color(0xFFF6F3EC), Offset(left, top), Size(side, side))
        val homes = listOf(
            Triple(0, 0, colorFor("RED")),
            Triple(0, 9, colorFor("GREEN")),
            Triple(9, 9, colorFor("YELLOW")),
            Triple(9, 0, colorFor("BLUE"))
        )
        homes.forEach { (row, col, color) ->
            drawRect(color.copy(alpha = .9f), origin(row, col), Size(cell * 6, cell * 6))
            drawRect(Color.White, origin(row + 1, col + 1), Size(cell * 4, cell * 4))
            for (i in 0..1) for (j in 0..1) drawCircle(color, cell * .31f, center(row + 2 + i * 2, col + 2 + j * 2))
        }
        onlineTrack.forEachIndexed { index, (row, col) ->
            val trackColor = when (index) {
                0 -> colorFor("RED")
                13 -> colorFor("GREEN")
                26 -> colorFor("YELLOW")
                39 -> colorFor("BLUE")
                else -> Color.White
            }
            drawRect(trackColor, origin(row, col), Size(cell, cell))
            drawRect(Color(0xFFB7B2A8), origin(row, col), Size(cell, cell), style = Stroke(1f))
        }
        val laneStarts = listOf(7 to 1, 1 to 7, 7 to 13, 13 to 7)
        val laneEnds = listOf(7 to 5, 5 to 7, 7 to 9, 9 to 7)
        laneStarts.forEachIndexed { index, start ->
            val end = laneEnds[index]
            val dr = end.first.compareTo(start.first)
            val dc = end.second.compareTo(start.second)
            var row = start.first
            var col = start.second
            repeat(5) {
                drawRect(colorFor(listOf("RED", "GREEN", "YELLOW", "BLUE")[index]), origin(row, col), Size(cell, cell))
                drawRect(Color.White.copy(alpha = .65f), origin(row, col), Size(cell, cell), style = Stroke(1f))
                row += dr
                col += dc
            }
        }
        drawRect(Color(0xFF292638), origin(6, 6), Size(cell * 3, cell * 3))
        drawCircle(Color.White, cell * .65f, center(7, 7))

        val players = state.optJSONArray("players") ?: return@Canvas
        for (playerIndex in 0 until players.length()) {
            val player = players.optJSONObject(playerIndex) ?: continue
            val colorName = player.optString("color", listOf("RED", "GREEN", "YELLOW", "BLUE").getOrElse(playerIndex) { "RED" })
            val tokenColor = colorFor(colorName)
            val colorIndex = listOf("RED", "GREEN", "YELLOW", "BLUE").indexOf(colorName).takeIf { it >= 0 } ?: playerIndex
            val startIndex = player.optInt("startIndex", colorIndex * 13)
            val tokens = player.optJSONArray("tokens") ?: continue
            for (tokenIndex in 0 until tokens.length()) {
                val token = tokens.optJSONObject(tokenIndex) ?: continue
                val progress = token.optInt("progress", -1).coerceIn(-1, 57)
                val point = when {
                    progress < 0 -> {
                        val base = listOf(2 to 2, 2 to 11, 11 to 11, 11 to 2).getOrElse(colorIndex) { 2 to 2 }
                        center(base.first + (tokenIndex / 2) * 2, base.second + (tokenIndex % 2) * 2)
                    }
                    progress >= 52 -> {
                        val lane = laneStarts.getOrElse(colorIndex) { 7 to 1 }
                        val direction = laneEnds.getOrElse(colorIndex) { 7 to 5 }
                        val dr = direction.first.compareTo(lane.first)
                        val dc = direction.second.compareTo(lane.second)
                        center(lane.first + dr * (progress - 52), lane.second + dc * (progress - 52))
                    }
                    else -> {
                        val index = (startIndex + progress) % onlineTrack.size
                        center(onlineTrack[index].first, onlineTrack[index].second)
                    }
                }
                drawCircle(Color.Black.copy(alpha = .25f), cell * .37f, Offset(point.x, point.y + cell * .08f))
                drawCircle(tokenColor, cell * .34f, point)
                drawCircle(Color.White, cell * .13f, Offset(point.x - cell * .09f, point.y - cell * .09f))
            }
        }
    }
}
