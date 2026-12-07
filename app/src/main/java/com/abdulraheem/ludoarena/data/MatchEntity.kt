package com.abdulraheem.ludoarena.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "matches")
data class MatchEntity(
    @PrimaryKey val matchId: String,
    val snapshotJson: String,
    val updatedAt: Long,
    val isFinished: Boolean
)
