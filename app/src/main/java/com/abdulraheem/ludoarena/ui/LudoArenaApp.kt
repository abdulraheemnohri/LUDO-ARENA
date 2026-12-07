package com.abdulraheem.ludoarena.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.*
import com.abdulraheem.ludoarena.data.PlayerRepository
import com.abdulraheem.ludoarena.data.MatchRepository
import com.abdulraheem.ludoarena.ui.screens.*

private data class Destination(
    val route: String,
    val label: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector
)

private val destinations = listOf(
    Destination("home", "Home", Icons.Default.Home),
    Destination("games", "Games", Icons.Default.GridView),
    Destination("play", "Play", Icons.Default.Casino),
    Destination("profile", "Profile", Icons.Default.Person),
    Destination("settings", "Settings", Icons.Default.Settings)
)

@Composable
fun LudoArenaApp(repository: PlayerRepository, matchRepository: MatchRepository) {
    val nav = rememberNavController()
    Scaffold(
        bottomBar = {
            NavigationBar {
                val entry by nav.currentBackStackEntryAsState()
                destinations.forEach { item ->
                    NavigationBarItem(
                        selected = entry?.destination?.route == item.route,
                        onClick = {
                            nav.navigate(item.route) {
                                popUpTo(nav.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(item.icon, null) },
                        label = { Text(item.label) }
                    )
                }
            }
        }
    ) { padding ->
        NavHost(
            navController = nav,
            startDestination = "home",
            modifier = Modifier.padding(padding)
        ) {
            composable("home") {
                HomeScreen(onPlay = { nav.navigate("play") }, onGames = { nav.navigate("games") })
            }
            composable("games") {
                GamesScreen(
                    onPlayLudo = { nav.navigate("play") },
                    onOnlineMultiplayer = { nav.navigate("multiplayer") },
                    onPlayTicTacToe = { nav.navigate("tic-tac-toe") },
                    onPlaySnakesLadders = { nav.navigate("snakes-ladders") }
                )
            }
            composable("play") { PlayScreen(matchRepository) }
            composable("multiplayer") { MultiplayerScreen() }
            composable("tic-tac-toe") {
                TicTacToeScreen(onBack = { nav.popBackStack() })
            }
            composable("snakes-ladders") {
                SnakesLaddersScreen(onBack = { nav.popBackStack() })
            }
            composable("profile") { ProfileScreen(repository) }
            composable("settings") { SettingsScreen() }
        }
    }
}
