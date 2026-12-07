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

private val onlineBoardColors = listOf(
    Color(0xFFE85B65), Color(0xFF35B879), Color(0xFFF2C94C), Color(0xFF5687F5)
)

private val onlineTrackCells = listOf(
    6 to 1, 6 to 2, 6 to 3, 6 to 4, 6 to 5,
    5 to 6, 4 to 6, 3 to 6, 2 to 6, 1 to 6, 0 to 6, 0 to 7, 0 to 8,
    1 to 8, 2 to 8, 3 to 8, 4 to 8, 5 to 8, 6 to 9, 6 to 10, 6 to 11, 6 to 12, 6 to 13, 6 to 14,
    7 to 14, 8 to 14, 8 to 13, 8 to 12, 8 to 11, 8 to 10, 8 to 9, 9 to 8, 10 to 8, 11 to 8, 12 to 8, 13 to 8, 14 to 8,
    14 to 7, 14 to 6, 13 to 6, 12 to 6, 11 to 6, 10 to 6, 9 to 6, 8 to 5, 8 to 4, 8 to 3, 8 to 2, 8 to 1, 8 to 0,
    7 to 0, 6 to 0
)

/** Draws only the authoritative server snapshot. No local game rules are run here. */
@Composable
fun OnlineLudoBoard(state: JSONObject, modifier: Modifier = Modifier) {
    Canvas(modifier.aspectRatio(1f)) {
        val side = size.minDimension
        val cell = side / 15f
        val left = (size.width - side) / 2f
        val top = (size.height - side) / 2f
        fun center(row: Int, col: Int) = Offset(left + (col + .5f) * cell, top + (row + .5f) * cell)
        fun origin(row: Int, col: Int) = Offset(left + col * cell, top + row * cell)

        drawRect(Color(0xFFF6F3EC), origin(0, 0), Size(side, side))
        val homes = listOf(
            Triple(0, 0, onlineBoardColors[0]), Triple(0, 9, onlineBoardColors[1]),
            Triple(9, 9, onlineBoardColors[2]), Triple(9, 0, onlineBoardColors[3])
        )
        homes.forEach { (row, col, color) ->
            drawRect(color.copy(alpha = .9f), origin(row, col), Size(cell * 6, cell * 6))
            drawRect(Color.White, origin(row + 1, col + 1), Size(cell * 4, cell * 4))
            for (r in 0..1) for (c in 0..1) {
                drawCircle(color, cell * .31f, center(row + 2 + r * 2, col + 2 + c * 2))
            }
        }
        onlineTrackCells.forEachIndexed { index, (row, col) ->
            val fill = when (index) {
                0 -> onlineBoardColors[0]
                13 -> onlineBoardColors[1]
                26 -> onlineBoardColors[2]
                39 -> onlineBoardColors[3]
                else -> Color.White
            }
            drawRect(fill, origin(row, col), Size(cell, cell))
            drawRect(Color(0xFFB7B2A8), origin(row, col), Size(cell, cell), style = Stroke(1f))
        }
        val lanes = listOf(
            Triple(7, 1, 0), Triple(1, 7, 1), Triple(7, 13, 2), Triple(13, 7, 3)
        )
        lanes.forEachIndexed { index, (startRow, startCol, _) ->
            val dr = if (index == 1) 1 else if (index == 3) -1 else 0
            val dc = if (index == 0) 1 else if (index == 2) -1 else 0
            repeat(5) { step ->
                val row = startRow + dr * step
                val col = startCol + dc * step
                drawRect(onlineBoardColors[index], origin(row, col), Size(cell, cell))
                drawRect(Color.White.copy(alpha = .65f), origin(row, col), Size(cell, cell), style = Stroke(1f))
            }
        }
        drawRect(Color(0xFF292638), origin(6, 6), Size(cell * 3, cell * 3))
        drawCircle(Color.White, cell * .62f, center(7, 7))

        val players = state.optJSONArray("players") ?: return@Canvas
        for (playerIndex in 0 until players.length().coerceAtMost(4)) {
            val player = players.optJSONObject(playerIndex) ?: continue
            val startIndex = player.optInt("startIndex", playerIndex * 13)
            val tokens = player.optJSONArray("tokens") ?: continue
            for (tokenIndex in 0 until tokens.length().coerceAtMost(4)) {
                val token = tokens.optJSONObject(tokenIndex) ?: continue
                val progress = token.optInt("progress", -1)
                val point = when {
                    progress < 0 -> {
                        val base = listOf(2 to 2, 2 to 11, 11 to 11, 11 to 2)[playerIndex]
                        center(base.first + (tokenIndex / 2) * 2, base.second + (tokenIndex % 2) * 2)
                    }
                    progress >= 52 -> {
                        val lane = listOf(7 to 1, 1 to 7, 7 to 13, 13 to 7)[playerIndex]
                        val dr = if (playerIndex == 1) 1 else if (playerIndex == 3) -1 else 0
                        val dc = if (playerIndex == 0) 1 else if (playerIndex == 2) -1 else 0
                        if (progress >= 57) center(7, 7)
                        else center(lane.first + dr * (progress - 52), lane.second + dc * (progress - 52))
                    }
                    else -> {
                        val index = (startIndex + progress) % 52
                        center(onlineTrackCells[index].first, onlineTrackCells[index].second)
                    }
                }
                drawCircle(Color.Black.copy(alpha = .25f), cell * .37f, Offset(point.x, point.y + cell * .08f))
                drawCircle(onlineBoardColors[playerIndex], cell * .34f, point)
                drawCircle(Color.White, cell * .12f, Offset(point.x - cell * .08f, point.y - cell * .08f))
            }
        }
    }
}
