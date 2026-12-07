package com.abdulraheem.ludoarena.data

import com.abdulraheem.ludoarena.engine.LudoState
import kotlinx.coroutines.flow.Flow
import java.util.UUID

class MatchRepository(private val dao: MatchDao) {
    val recentMatches: Flow<List<MatchEntity>> = dao.observeRecentMatches()

    suspend fun save(matchId: String, state: LudoState) {
        dao.upsert(
            MatchEntity(
                matchId = matchId,
                snapshotJson = MatchSnapshotCodec.encode(state),
                updatedAt = System.currentTimeMillis(),
                isFinished = state.winnerId != null
            )
        )
        dao.pruneOldMatches()
    }

    suspend fun loadLatest(): Pair<String, LudoState>? {
        val match = dao.getLatestMatch() ?: return null
        val state = runCatching { MatchSnapshotCodec.decode(match.snapshotJson) }.getOrNull()
            ?: return null
        return match.matchId to state
    }

    suspend fun load(matchId: String): LudoState? {
        val match = dao.getMatch(matchId) ?: return null
        return runCatching { MatchSnapshotCodec.decode(match.snapshotJson) }.getOrNull()
    }

    suspend fun startNewMatch(state: LudoState): String {
        val id = UUID.randomUUID().toString()
        save(id, state)
        return id
    }

    suspend fun delete(matchId: String) = dao.delete(matchId)
}
