package com.abdulraheem.ludoarena.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface MatchDao {
    @Query("SELECT * FROM matches ORDER BY updatedAt DESC LIMIT 20")
    fun observeRecentMatches(): Flow<List<MatchEntity>>

    @Query("SELECT * FROM matches ORDER BY updatedAt DESC LIMIT 1")
    suspend fun getLatestMatch(): MatchEntity?

    @Query("SELECT * FROM matches WHERE matchId = :matchId LIMIT 1")
    suspend fun getMatch(matchId: String): MatchEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(match: MatchEntity)

    @Query("DELETE FROM matches WHERE matchId NOT IN (SELECT matchId FROM matches ORDER BY updatedAt DESC LIMIT 20)")
    suspend fun pruneOldMatches()

    @Query("DELETE FROM matches WHERE matchId = :matchId")
    suspend fun delete(matchId: String)
}
