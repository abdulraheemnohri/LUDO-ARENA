package com.abdulraheem.ludoarena.data
import androidx.room.Entity
import androidx.room.PrimaryKey
@Entity(tableName = "players")
data class PlayerEntity(@PrimaryKey val id: String, val displayName: String, val avatarIndex: Int = 0, val gamesPlayed: Int = 0, val gamesWon: Int = 0)
