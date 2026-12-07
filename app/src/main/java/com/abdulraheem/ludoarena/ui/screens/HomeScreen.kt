package com.abdulraheem.ludoarena.ui.screens
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
@Composable fun HomeScreen(onPlay:()->Unit,onGames:()->Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),verticalArrangement=Arrangement.spacedBy(18.dp)) {
        Text("LUDO ARENA",style=MaterialTheme.typography.headlineMedium)
        Text("Good games. Great company.",color=MaterialTheme.colorScheme.onSurfaceVariant)
        Card(colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.primaryContainer),shape=RoundedCornerShape(28.dp),modifier=Modifier.fillMaxWidth()) {
            Column(Modifier.padding(22.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
                Text("CLASSIC LUDO",style=MaterialTheme.typography.labelLarge)
                Text("Roll. Move. Win.",style=MaterialTheme.typography.headlineLarge)
                Text("Pass the phone and play together — no internet needed.")
                Button(onClick=onPlay){Text("Play now")}
            }
        }
        Text("Your arena",style=MaterialTheme.typography.titleLarge)
        Row(horizontalArrangement=Arrangement.spacedBy(12.dp)){StatCard("Offline","Always ready",Modifier.weight(1f));StatCard("2–4","Local players",Modifier.weight(1f))}
        OutlinedButton(onClick=onGames,modifier=Modifier.fillMaxWidth()){Text("Explore game library")}
    }
}
@Composable private fun StatCard(value:String,caption:String,modifier:Modifier){Card(modifier){Column(Modifier.padding(16.dp)){Text(value,style=MaterialTheme.typography.titleLarge);Text(caption,color=MaterialTheme.colorScheme.onSurfaceVariant)}}}
