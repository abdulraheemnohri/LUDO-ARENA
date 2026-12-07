package com.abdulraheem.ludoarena.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.hapticfeedback.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import android.media.AudioManager
import android.media.ToneGenerator
import androidx.compose.ui.unit.dp
import com.abdulraheem.ludoarena.data.MatchRepository
import com.abdulraheem.ludoarena.engine.*
import kotlinx.coroutines.launch
import java.util.UUID
import java.text.DateFormat
import java.util.Date

private val boardColors = listOf(Color(0xFFE85B65), Color(0xFF35B879), Color(0xFFF2C94C), Color(0xFF5687F5))
private val trackCells = listOf(
    6 to 1, 6 to 2, 6 to 3, 6 to 4, 6 to 5,
    5 to 6, 4 to 6, 3 to 6, 2 to 6, 1 to 6, 0 to 6, 0 to 7, 0 to 8,
    1 to 8, 2 to 8, 3 to 8, 4 to 8, 5 to 8, 6 to 9, 6 to 10, 6 to 11, 6 to 12, 6 to 13, 6 to 14,
    7 to 14, 8 to 14, 8 to 13, 8 to 12, 8 to 11, 8 to 10, 8 to 9, 9 to 8, 10 to 8, 11 to 8, 12 to 8, 13 to 8, 14 to 8,
    14 to 7, 14 to 6, 13 to 6, 12 to 6, 11 to 6, 10 to 6, 9 to 6, 8 to 5, 8 to 4, 8 to 3, 8 to 2, 8 to 1, 8 to 0,
    7 to 0, 6 to 0
)

@Composable
fun PlayScreen(matchRepository: MatchRepository) {
    val engine = remember { LudoEngine() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val hapticFeedback = LocalHapticFeedback.current
    val preferences = remember(context) {
        context.getSharedPreferences("ludo_arena_settings", android.content.Context.MODE_PRIVATE)
    }
    val toneGenerator = remember { ToneGenerator(AudioManager.STREAM_MUSIC, 50) }
    DisposableEffect(toneGenerator) {
        onDispose { toneGenerator.release() }
    }
    fun provideGameFeedback() {
        if (preferences.getBoolean("haptic_feedback", true)) {
            hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
        }
        if (preferences.getBoolean("sound_effects", true)) {
            toneGenerator.startTone(ToneGenerator.TONE_PROP_BEEP, 80)
        }
    }
    var playerCount by remember { mutableIntStateOf(4) }
    var names by remember { mutableStateOf(listOf("Player 1", "Player 2", "Player 3", "Player 4")) }
    var state by remember { mutableStateOf<LudoState?>(null) }
    var matchId by remember { mutableStateOf<String?>(null) }
    var isRestoring by remember { mutableStateOf(true) }
    val game = state
    val recentMatches by matchRepository.recentMatches.collectAsStateWithLifecycle(initialValue = emptyList())

    LaunchedEffect(matchRepository) {
        val saved = runCatching { matchRepository.loadLatest() }.getOrNull()
        if (saved != null) {
            matchId = saved.first
            state = saved.second
        }
        isRestoring = false
    }

    fun persist(next: LudoState, createNewMatch: Boolean = false) {
        state = next
        scope.launch {
            val id = if (createNewMatch || matchId == null) UUID.randomUUID().toString() else matchId!!
            matchId = id
            runCatching { matchRepository.save(id, next) }
        }
    }

    if (isRestoring) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                CircularProgressIndicator()
                Text("Restoring your saved match…")
            }
        }
    } else if (game == null) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text("Set up your game", style = MaterialTheme.typography.headlineMedium)
            Text(
                "Pass the device after each turn. Your match is saved automatically on this device.",
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text("Players", style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                (2..4).forEach { count ->
                    FilterChip(
                        selected = playerCount == count,
                        onClick = { playerCount = count },
                        label = { Text("$count") }
                    )
                }
            }
            repeat(playerCount) { index ->
                OutlinedTextField(
                    value = names[index],
                    onValueChange = { value -> names = names.toMutableList().also { it[index] = value.take(20) } },
                    label = { Text("Player ${index + 1}") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Button(
                onClick = { persist(engine.newGame(names.take(playerCount)), createNewMatch = true) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Start Pass & Play")
            }
            Text(
                "Previous matches remain in local match history. No internet or account is required.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (recentMatches.isNotEmpty()) {
                Text("Recent matches", style = MaterialTheme.typography.titleMedium)
                recentMatches.forEach { saved ->
                    Card(Modifier.fillMaxWidth()) {
                        Row(
                            Modifier.fillMaxWidth().padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(if (saved.isFinished) "Completed match" else "Saved match")
                                Text(
                                    DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
                                        .format(Date(saved.updatedAt)),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            TextButton(onClick = {
                                scope.launch {
                                    val restored = matchRepository.load(saved.matchId)
                                    if (restored != null) {
                                        matchId = saved.matchId
                                        state = restored
                                    }
                                }
                            }) { Text("Resume") }
                            TextButton(onClick = {
                                scope.launch { matchRepository.delete(saved.matchId) }
                            }) { Text("Delete") }
                        }
                    }
                }
            }
        }
    } else {
        Column(
            Modifier.fillMaxSize().padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("CLASSIC LUDO", style = MaterialTheme.typography.headlineSmall)
            Text(
                game.winnerId?.let { id -> "${game.players.first { it.player.id == id }.player.name} wins!" }
                    ?: "${game.currentPlayer.player.name}'s turn",
                style = MaterialTheme.typography.titleLarge
            )
            TraditionalLudoBoard(game, Modifier.fillMaxWidth().weight(1f))
            Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp)) {
                Column(
                    Modifier.padding(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(game.message)
                    if (game.winnerId == null && game.diceValue == null) {
                        Button(onClick = { provideGameFeedback(); persist(engine.roll(game)) }) { Text("Roll dice  🎲") }
                    }
                    game.diceValue?.let { Text("Dice: $it", style = MaterialTheme.typography.headlineMedium) }
                    val legal = engine.legalTokenIds(game)
                    if (legal.isNotEmpty()) {
                        Text("Choose a token")
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            legal.forEach { id ->
                                OutlinedButton(onClick = { provideGameFeedback(); persist(engine.move(game, id)) }) {
                                    Text("Token ${id.substringAfterLast('_').toInt() + 1}")
                                }
                            }
                        }
                    }
                    if (game.winnerId != null) {
                        Button(onClick = {
                            state = null
                            matchId = null
                        }) { Text("New game") }
                    }
                    Text(
                        "Turn ${game.turnNumber} · ${game.players.size} players · Auto-saved",
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
        }
    }
}

@Composable
private fun TraditionalLudoBoard(state: LudoState, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val side = size.minDimension
        val cell = side / 15f
        val left = (size.width - side) / 2f
        val top = (size.height - side) / 2f
        fun center(row: Int, col: Int) = Offset(left + (col + .5f) * cell, top + (row + .5f) * cell)
        fun rect(row: Int, col: Int) = Offset(left + col * cell, top + row * cell)

        drawRect(Color(0xFFF6F3EC), Offset(left, top), Size(side, side))
        val homes = listOf(Triple(0, 0, boardColors[0]), Triple(0, 9, boardColors[1]), Triple(9, 9, boardColors[2]), Triple(9, 0, boardColors[3]))
        homes.forEach { (r, c, color) ->
            drawRect(color.copy(alpha = .88f), rect(r, c), Size(cell * 6, cell * 6))
            drawRect(Color.White.copy(alpha = .9f), rect(r + 1, c + 1), Size(cell * 4, cell * 4))
            for (i in 0..1) for (j in 0..1) drawCircle(color, cell * .31f, center(r + 2 + i * 2, c + 2 + j * 2))
        }
        trackCells.forEachIndexed { index, (r, c) ->
            val color = when (index) { 0 -> boardColors[0]; 13 -> boardColors[1]; 26 -> boardColors[2]; 39 -> boardColors[3]; else -> Color.White }
            drawRect(color, rect(r, c), Size(cell, cell))
            drawRect(Color(0xFFB7B2A8), rect(r, c), Size(cell, cell), style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1f))
        }
        // Coloured home lanes, leading into the central finish.
        val lanes = listOf(
            (7 to 1) to (7 to 5), (1 to 7) to (5 to 7),
            (7 to 13) to (7 to 9), (13 to 7) to (9 to 7)
        )
        lanes.forEachIndexed { index, (start, end) ->
            val (r1, c1) = start; val (r2, c2) = end
            val dr = if (r2 == r1) 0 else if (r2 > r1) 1 else -1
            val dc = if (c2 == c1) 0 else if (c2 > c1) 1 else -1
            var r = r1; var c = c1
            repeat(5) {
                drawRect(boardColors[index], rect(r, c), Size(cell, cell))
                drawRect(Color.White.copy(alpha = .6f), rect(r, c), Size(cell, cell), style = androidx.compose.ui.graphics.drawscope.Stroke(1f))
                r += dr; c += dc
            }
        }
        // Centre finish hub.
        drawRect(Color(0xFF292638), rect(6, 6), Size(cell * 3, cell * 3))
        drawCircle(Color.White, cell * .65f, center(7, 7))
        // Tokens: yard tokens are placed in their coloured home quadrants.
        state.players.forEachIndexed { playerIndex, player ->
            player.tokens.forEachIndexed { tokenIndex, token ->
                val point = when {
                    token.isInYard -> {
                        val base = listOf(Triple(2, 2, 0), Triple(2, 11, 0), Triple(11, 11, 0), Triple(11, 2, 0))[playerIndex]
                        val rr = base.first + (tokenIndex / 2) * 2
                        val cc = base.second + (tokenIndex % 2) * 2
                        center(rr, cc)
                    }
                    token.progress >= 52 -> {
                        val lane = listOf(
                            (7 to 1), (1 to 7), (7 to 13), (13 to 7)
                        )[playerIndex]
                        val dr = if (playerIndex == 1) 1 else if (playerIndex == 3) -1 else 0
                        val dc = if (playerIndex == 0) 1 else if (playerIndex == 2) -1 else 0
                        center(lane.first + dr * (token.progress - 52), lane.second + dc * (token.progress - 52))
                    }
                    else -> {
                        val trackIndex = (player.player.color.startIndex + token.progress) % 52
                        center(trackCells[trackIndex].first, trackCells[trackIndex].second)
                    }
                }
                drawCircle(Color.Black.copy(alpha = .25f), cell * .37f, Offset(point.x, point.y + cell * .08f))
                drawCircle(boardColors[playerIndex], cell * .34f, point)
                drawCircle(Color.White, cell * .13f, Offset(point.x - cell * .09f, point.y - cell * .09f))
            }
        }
    }
}
