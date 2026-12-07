package com.abdulraheem.ludoarena.ui.screens

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

private const val SETTINGS_FILE = "ludo_arena_settings"

@Composable
fun SettingsScreen() {
    val context = LocalContext.current
    val preferences = remember(context) {
        context.getSharedPreferences(SETTINGS_FILE, Context.MODE_PRIVATE)
    }

    var sound by remember {
        mutableStateOf(preferences.getBoolean("sound_effects", true))
    }
    var haptics by remember {
        mutableStateOf(preferences.getBoolean("haptic_feedback", true))
    }
    var reducedMotion by remember {
        mutableStateOf(preferences.getBoolean("reduced_motion", false))
    }

    Column(
        Modifier.fillMaxSize().padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Text("Settings", style = MaterialTheme.typography.headlineMedium)
        SettingRow("Sound effects", sound) {
            sound = it
            preferences.edit().putBoolean("sound_effects", it).apply()
        }
        SettingRow("Haptic feedback", haptics) {
            haptics = it
            preferences.edit().putBoolean("haptic_feedback", it).apply()
        }
        SettingRow("Reduce motion", reducedMotion) {
            reducedMotion = it
            preferences.edit().putBoolean("reduced_motion", it).apply()
        }
        Text("LUDO ARENA · v0.1.0", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text("Offline-first. No account required. No ads or tracking.")
        Text(
            "Sound and haptic feedback are used for dice rolls and token moves. Reduced motion is reserved for future animated interactions.",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall
        )
    }
}

@Composable
private fun SettingRow(
    title: String,
    value: Boolean,
    onChange: (Boolean) -> Unit
) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(title)
        Switch(checked = value, onCheckedChange = onChange)
    }
}
