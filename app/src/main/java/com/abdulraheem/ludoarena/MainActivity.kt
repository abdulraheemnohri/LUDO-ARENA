package com.abdulraheem.ludoarena

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.lifecycle.lifecycleScope
import com.abdulraheem.ludoarena.data.AppDatabase
import com.abdulraheem.ludoarena.data.PlayerRepository
import com.abdulraheem.ludoarena.ui.LudoArenaApp
import com.abdulraheem.ludoarena.ui.theme.LudoArenaTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val repository = PlayerRepository(AppDatabase.get(this).playerDao())
        lifecycleScope.launch { repository.ensureStarterProfile() }
        setContent { LudoArenaTheme { LudoArenaApp(repository) } }
    }
}
