package com.abdulraheem.ludoarena.data
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow
@Dao interface PlayerDao {
    @Query("SELECT * FROM players ORDER BY displayName") fun observePlayers(): Flow<List<PlayerEntity>>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsert(player: PlayerEntity)
    @Query("SELECT * FROM players WHERE id = :id LIMIT 1") suspend fun getById(id: String): PlayerEntity?
    @Query("SELECT COUNT(*) FROM players") suspend fun count(): Int
}
