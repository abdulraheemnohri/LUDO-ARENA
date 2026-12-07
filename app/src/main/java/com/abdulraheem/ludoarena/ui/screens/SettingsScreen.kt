package com.abdulraheem.ludoarena.ui.screens
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
@Composable fun SettingsScreen() {
    var sound by remember{mutableStateOf(true)}
    var haptics by remember{mutableStateOf(true)}
    var reducedMotion by remember{mutableStateOf(false)}
    Column(Modifier.fillMaxSize().padding(20.dp),verticalArrangement=Arrangement.spacedBy(18.dp)){
        Text("Settings",style=MaterialTheme.typography.headlineMedium)
        SettingRow("Sound effects",sound){sound=it}
        SettingRow("Haptic feedback",haptics){haptics=it}
        SettingRow("Reduce motion",reducedMotion){reducedMotion=it}
        Text("LUDO ARENA · v0.1.0",color=MaterialTheme.colorScheme.onSurfaceVariant)
        Text("Offline-first. No account required. No ads or tracking.")
    }
}
@Composable private fun SettingRow(title:String,value:Boolean,onChange:(Boolean)->Unit){Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){Text(title);Switch(checked=value,onCheckedChange=onChange)}}
