package com.abdulraheem.ludoarena.data
import kotlinx.coroutines.flow.Flow
class PlayerRepository(private val dao: PlayerDao) {
    val players: Flow<List<PlayerEntity>> = dao.observePlayers()
    suspend fun ensureStarterProfile() { if (dao.count() == 0) dao.upsert(PlayerEntity("local-player", "Player")) }
    suspend fun saveName(name: String) { dao.upsert(PlayerEntity("local-player", name.trim().ifBlank { "Player" })) }
}
