package com.abdulraheem.ludoarena.ui.screens
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
private data class GameCard(val title:String,val subtitle:String,val status:String)
@Composable fun GamesScreen(onPlayLudo:()->Unit) {
    val games=listOf(GameCard("Classic Ludo","Four tokens · Dice · Captures","PLAYABLE"),GameCard("Snakes & Ladders","Race to the final square","COMING SOON"),GameCard("Tic Tac Toe","Quick two-player strategy","COMING SOON"),GameCard("Chess","Classic strategy","COMING SOON"),GameCard("Checkers","Capture and outplay","COMING SOON"),GameCard("Dominoes","Match the ends","COMING SOON"),GameCard("Carrom","Precision tabletop action","COMING SOON"))
    LazyColumn(Modifier.fillMaxSize().padding(18.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
        item {Text("Game library",style=MaterialTheme.typography.headlineMedium);Text("All games are designed for offline play.",color=MaterialTheme.colorScheme.onSurfaceVariant)}
        items(games){game->Card(Modifier.fillMaxWidth()){Row(Modifier.padding(16.dp),horizontalArrangement=Arrangement.SpaceBetween){Column(Modifier.weight(1f)){Text(game.title,style=MaterialTheme.typography.titleMedium);Text(game.subtitle,color=MaterialTheme.colorScheme.onSurfaceVariant);Text(game.status,style=MaterialTheme.typography.labelSmall,color=MaterialTheme.colorScheme.primary)};if(game.status=="PLAYABLE")Button(onClick=onPlayLudo){Text("Play")}}}}
    }
}
