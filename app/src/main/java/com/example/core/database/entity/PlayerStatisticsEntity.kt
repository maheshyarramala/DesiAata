package com.example.core.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "player_statistics",
    foreignKeys = [
        ForeignKey(
            entity = PlayerEntity::class,
            parentColumns = ["player_id"],
            childColumns = ["player_id"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = GameEntity::class,
            parentColumns = ["game_id"],
            childColumns = ["most_played_game_id"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(value = ["most_played_game_id"])
    ]
)
data class PlayerStatisticsEntity(
    @PrimaryKey
    @ColumnInfo(name = "player_id")
    val playerId: String,
    @ColumnInfo(name = "total_matches")
    val totalMatches: Int,
    @ColumnInfo(name = "wins")
    val wins: Int,
    @ColumnInfo(name = "losses")
    val losses: Int,
    @ColumnInfo(name = "draws")
    val draws: Int,
    @ColumnInfo(name = "win_percentage")
    val winPercentage: Float,
    @ColumnInfo(name = "most_played_game_id")
    val mostPlayedGameId: String?,
    @ColumnInfo(name = "best_win_streak")
    val bestWinStreak: Int,
    @ColumnInfo(name = "current_win_streak")
    val currentWinStreak: Int,
    @ColumnInfo(name = "updated_at_epoch_ms")
    val updatedAtEpochMs: Long
)
