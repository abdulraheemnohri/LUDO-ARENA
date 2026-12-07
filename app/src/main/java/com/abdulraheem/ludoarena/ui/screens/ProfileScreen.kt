package com.abdulraheem.ludoarena.ui.screens
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.abdulraheem.ludoarena.data.PlayerRepository
import kotlinx.coroutines.launch
@Composable fun ProfileScreen(repository:PlayerRepository) {
    val players by repository.players.collectAsStateWithLifecycle(initialValue=emptyList())
    val scope= rememberCoroutineScope()
    var name by remember(players){mutableStateOf(players.firstOrNull()?.displayName?:"Player")}
    Column(Modifier.fillMaxSize().padding(20.dp),verticalArrangement=Arrangement.spacedBy(14.dp)){
        Text("Player profile",style=MaterialTheme.typography.headlineMedium)
        OutlinedTextField(value=name,onValueChange={name=it.take(20)},label={Text("Display name")},modifier=Modifier.fillMaxWidth(),singleLine=true)
        Button(onClick={scope.launch { repository.saveName(name) }}){Text("Save profile")}
        Text("Your profile stays on this device.",color=MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
