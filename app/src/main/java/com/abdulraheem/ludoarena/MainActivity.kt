package com.abdulraheem.ludoarena

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.lifecycle.lifecycleScope
import com.abdulraheem.ludoarena.data.AppDatabase
import com.abdulraheem.ludoarena.data.MatchRepository
import com.abdulraheem.ludoarena.data.PlayerRepository
import com.abdulraheem.ludoarena.ui.LudoArenaApp
import com.abdulraheem.ludoarena.ui.theme.LudoArenaTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val database = AppDatabase.get(this)
        val playerRepository = PlayerRepository(database.playerDao())
        val matchRepository = MatchRepository(database.matchDao())
        lifecycleScope.launch { playerRepository.ensureStarterProfile() }
        setContent {
            LudoArenaTheme {
                LudoArenaApp(playerRepository, matchRepository)
            }
        }
    }
}
