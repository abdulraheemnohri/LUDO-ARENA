package com.abdulraheem.ludoarena.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

private data class GameCard(val title: String, val subtitle: String, val status: String)

@Composable
fun GamesScreen(
    onPlayLudo: () -> Unit,
    onOnlineMultiplayer: () -> Unit,
    onPlayTicTacToe: () -> Unit,
    onPlaySnakesLadders: () -> Unit
) {
    val games = listOf(
        GameCard("Classic Ludo", "Four tokens · Dice · Captures", "PLAYABLE"),
        GameCard("Snakes & Ladders", "Race to the final square", "PLAYABLE"),
        GameCard("Tic Tac Toe", "Quick two-player strategy", "PLAYABLE"),
        GameCard("Chess", "Classic strategy", "COMING SOON"),
        GameCard("Checkers", "Capture and outplay", "COMING SOON"),
        GameCard("Dominoes", "Match the ends", "COMING SOON"),
        GameCard("Carrom", "Precision tabletop action", "COMING SOON")
    )
    LazyColumn(
        Modifier.fillMaxSize().padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Game library", style = MaterialTheme.typography.headlineMedium)
            Text("Play locally or invite friends to an online Classic Ludo room.",
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Online Classic Ludo", style = MaterialTheme.typography.titleLarge)
                    Text("Create a private room or join with a room code. Requires a deployed multiplayer server.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Button(onClick = onOnlineMultiplayer, modifier = Modifier.fillMaxWidth()) {
                        Text("Open online multiplayer")
                    }
                }
            }
        }
        items(games) { game ->
            Card(Modifier.fillMaxWidth()) {
                Row(
                    Modifier.padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(game.title, style = MaterialTheme.typography.titleMedium)
                        Text(game.subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(game.status, style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary)
                    }
                    if (game.status == "PLAYABLE") {
                        Button(onClick = when (game.title) { "Tic Tac Toe" -> onPlayTicTacToe; "Snakes & Ladders" -> onPlaySnakesLadders; else -> onPlayLudo }) { Text("Play") }
                    }
                }
            }
        }
    }
}
