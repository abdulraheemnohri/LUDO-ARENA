package com.abdulraheem.ludoarena.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.abdulraheem.ludoarena.engine.SnakesLaddersEngine
import com.abdulraheem.ludoarena.engine.SnakesLaddersState
import kotlin.random.Random

@Composable
fun SnakesLaddersScreen(onBack: () -> Unit) {
    var playerCount by remember { mutableStateOf(2) }
    var state by remember { mutableStateOf(SnakesLaddersEngine.newGame(2)) }
    val playerColors = listOf(
        MaterialTheme.colorScheme.primary,
        MaterialTheme.colorScheme.tertiary,
        MaterialTheme.colorScheme.error,
        MaterialTheme.colorScheme.secondary
    )
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("Snakes & Ladders", style = MaterialTheme.typography.headlineSmall)
        Text(
            if (state.winner != null) "Player ${state.winner!! + 1} wins!"
            else "Player ${state.currentPlayer + 1}'s turn",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Text(state.message, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            (2..4).forEach { count ->
                OutlinedButton(
                    onClick = {
                        playerCount = count
                        state = SnakesLaddersEngine.newGame(count)
                    },
                    enabled = playerCount != count || state.isFinished
                ) { Text("$count players") }
            }
        }
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(4.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                for (displayRow in 9 downTo 0) {
                    val rowValues = (0..9).map { col ->
                        val base = displayRow * 10
                        if (displayRow % 2 == 0) base + col + 1 else base + (9 - col) + 1
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        rowValues.forEach { square ->
                            val playersHere = state.positions.indices.filter { state.positions[it] == square }
                            Column(
                                Modifier.weight(1f).aspectRatio(1f)
                                    .background(
                                        when {
                                            SnakesLaddersEngine.transitions.containsKey(square) &&
                                                SnakesLaddersEngine.transitions.getValue(square) > square ->
                                                MaterialTheme.colorScheme.secondaryContainer
                                            SnakesLaddersEngine.transitions.containsKey(square) ->
                                                MaterialTheme.colorScheme.errorContainer
                                            square == 100 -> MaterialTheme.colorScheme.primaryContainer
                                            else -> MaterialTheme.colorScheme.surfaceVariant
                                        },
                                        RoundedCornerShape(3.dp)
                                    ).padding(1.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(square.toString(), style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center)
                                if (playersHere.isNotEmpty()) {
                                    Text(
                                        playersHere.joinToString("") { "P${it + 1}" },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = playerColors[playersHere.first()]
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            state.positions.forEachIndexed { index, position ->
                Text(
                    "P${index + 1}: ${if (position == 0) "Start" else position}",
                    color = playerColors[index],
                    style = MaterialTheme.typography.labelMedium
                )
            }
        }
        Button(
            onClick = {
                state = SnakesLaddersEngine.roll(state, Random.nextInt(1, 7))
            },
            enabled = !state.isFinished,
            modifier = Modifier.fillMaxWidth()
        ) { Text(if (state.lastRoll == null) "Roll dice" else "Roll dice · last ${state.lastRoll}") }
        OutlinedButton(
            onClick = { state = SnakesLaddersEngine.newGame(playerCount) },
            modifier = Modifier.fillMaxWidth()
        ) { Text("New game") }
        OutlinedButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) { Text("Back to games") }
        Text(
            "Offline local multiplayer · exact roll required to reach 100. Ladders climb; snakes slide.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
