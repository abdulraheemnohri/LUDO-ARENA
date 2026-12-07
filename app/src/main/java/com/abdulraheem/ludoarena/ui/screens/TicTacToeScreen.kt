package com.abdulraheem.ludoarena.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.abdulraheem.ludoarena.engine.TicTacToeEngine
import com.abdulraheem.ludoarena.engine.TicTacToeMark
import com.abdulraheem.ludoarena.engine.TicTacToeState

@Composable
fun TicTacToeScreen(onBack: () -> Unit) {
    var state by remember { mutableStateOf(TicTacToeState()) }
    val status = when {
        state.winner != null -> "${state.winner} wins!"
        state.isDraw -> "It's a draw."
        else -> "Player ${state.currentPlayer}'s turn"
    }
    Column(
        Modifier.fillMaxSize().padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("Tic Tac Toe", style = MaterialTheme.typography.headlineMedium)
        Text(status, style = MaterialTheme.typography.titleLarge)
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                for (row in 0..2) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (col in 0..2) {
                            val index = row * 3 + col
                            val mark = state.cells[index]
                            Button(
                                onClick = { state = TicTacToeEngine.play(state, index) },
                                enabled = mark == null && !state.isFinished,
                                modifier = Modifier.weight(1f).aspectRatio(1f)
                            ) {
                                Text(
                                    when (mark) {
                                        TicTacToeMark.X -> "X"
                                        TicTacToeMark.O -> "O"
                                        null -> " "
                                    },
                                    style = MaterialTheme.typography.headlineLarge,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }
        }
        Button(onClick = { state = TicTacToeState() }, modifier = Modifier.fillMaxWidth()) {
            Text("New game")
        }
        OutlinedButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) {
            Text("Back to games")
        }
        Text(
            "Local two-player mode. No account or internet connection required.",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall
        )
    }
}
