package com.example.core.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "match_history",
    foreignKeys = [
        ForeignKey(
            entity = GameEntity::class,
            parentColumns = ["game_id"],
            childColumns = ["game_id"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = PlayerEntity::class,
            parentColumns = ["player_id"],
            childColumns = ["player_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["game_id"]),
        Index(value = ["player_id"]),
        Index(value = ["start_time_epoch_ms"])
    ]
)
data class MatchHistoryEntity(
    @PrimaryKey
    @ColumnInfo(name = "match_id")
    val matchId: String,
    @ColumnInfo(name = "game_id")
    val gameId: String,
    @ColumnInfo(name = "player_id")
    val playerId: String,
    @ColumnInfo(name = "start_time_epoch_ms")
    val startTimeEpochMs: Long,
    @ColumnInfo(name = "end_time_epoch_ms")
    val endTimeEpochMs: Long,
    @ColumnInfo(name = "duration_ms")
    val durationMs: Long,
    @ColumnInfo(name = "player_count")
    val playerCount: Int,
    @ColumnInfo(name = "outcome")
    val outcome: String,
    @ColumnInfo(name = "winner_id")
    val winnerId: String?,
    @ColumnInfo(name = "move_count")
    val moveCount: Int,
    @ColumnInfo(name = "game_engine_version")
    val gameEngineVersion: String,
    @ColumnInfo(name = "match_mode", defaultValue = "'HUMAN_VS_HUMAN'")
    val matchMode: String = "HUMAN_VS_HUMAN",
    @ColumnInfo(name = "ai_difficulty")
    val aiDifficulty: String? = null
)
