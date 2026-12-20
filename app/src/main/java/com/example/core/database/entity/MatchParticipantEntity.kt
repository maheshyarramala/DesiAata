package com.example.core.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

@Entity(
    tableName = "match_participants",
    primaryKeys = ["match_id", "seat_index"],
    foreignKeys = [
        ForeignKey(
            entity = PlayerEntity::class,
            parentColumns = ["player_id"],
            childColumns = ["player_id"],
            onDelete = ForeignKey.SET_NULL
        ),
        ForeignKey(
            entity = GameEntity::class,
            parentColumns = ["game_id"],
            childColumns = ["game_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["player_id"]),
        Index(value = ["game_id"]),
        Index(value = ["match_id"]),
        Index(value = ["completed_at_epoch_ms"])
    ]
)
data class MatchParticipantEntity(
    @ColumnInfo(name = "match_id")
    val matchId: String,
    @ColumnInfo(name = "seat_index")
    val seatIndex: Int,
    @ColumnInfo(name = "player_id")
    val playerId: String?,
    @ColumnInfo(name = "display_name")
    val displayName: String,
    @ColumnInfo(name = "game_id")
    val gameId: String,
    @ColumnInfo(name = "is_ai")
    val isAi: Boolean,
    @ColumnInfo(name = "outcome")
    val outcome: String,
    @ColumnInfo(name = "match_mode")
    val matchMode: String,
    @ColumnInfo(name = "ai_difficulty")
    val aiDifficulty: String? = null,
    @ColumnInfo(name = "source_type")
    val sourceType: String,
    @ColumnInfo(name = "move_count")
    val moveCount: Int,
    @ColumnInfo(name = "capture_count")
    val captureCount: Int,
    @ColumnInfo(name = "duration_ms")
    val durationMs: Long,
    @ColumnInfo(name = "ruleset_id")
    val rulesetId: String,
    @ColumnInfo(name = "ruleset_version")
    val rulesetVersion: String,
    @ColumnInfo(name = "started_at_epoch_ms")
    val startedAtEpochMs: Long,
    @ColumnInfo(name = "completed_at_epoch_ms")
    val completedAtEpochMs: Long
)
