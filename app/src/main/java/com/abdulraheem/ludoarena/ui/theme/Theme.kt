package com.abdulraheem.ludoarena.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Night = darkColorScheme(
    primary = Color(0xFFB7A5FF),
    secondary = Color(0xFF63D6B0),
    background = Color(0xFF10111A),
    surface = Color(0xFF1B1D2A),
    surfaceVariant = Color(0xFF292B3A)
)

private val Day = lightColorScheme(
    primary = Color(0xFF6446D7),
    secondary = Color(0xFF168B68),
    background = Color(0xFFF5F3FC),
    surface = Color.White,
    surfaceVariant = Color(0xFFECE9F6)
)

@Composable
fun LudoArenaTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) Night else Day,
        content = content
    )
}
