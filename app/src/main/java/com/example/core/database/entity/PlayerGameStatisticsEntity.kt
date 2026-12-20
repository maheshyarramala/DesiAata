package com.example.core.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

@Entity(
    tableName = "player_game_statistics",
    primaryKeys = ["player_id", "game_id"],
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
            childColumns = ["game_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["player_id"]),
        Index(value = ["game_id"])
    ]
)
data class PlayerGameStatisticsEntity(
    @ColumnInfo(name = "player_id")
    val playerId: String,
    @ColumnInfo(name = "game_id")
    val gameId: String,
    @ColumnInfo(name = "total_matches")
    val totalMatches: Int = 0,
    @ColumnInfo(name = "wins")
    val wins: Int = 0,
    @ColumnInfo(name = "losses")
    val losses: Int = 0,
    @ColumnInfo(name = "draws")
    val draws: Int = 0,
    @ColumnInfo(name = "hvh_matches")
    val hvhMatches: Int = 0,
    @ColumnInfo(name = "hvh_wins")
    val hvhWins: Int = 0,
    @ColumnInfo(name = "hvai_matches")
    val hvaiMatches: Int = 0,
    @ColumnInfo(name = "hvai_wins")
    val hvaiWins: Int = 0,
    @ColumnInfo(name = "easy_matches")
    val easyMatches: Int = 0,
    @ColumnInfo(name = "easy_wins")
    val easyWins: Int = 0,
    @ColumnInfo(name = "medium_matches")
    val mediumMatches: Int = 0,
    @ColumnInfo(name = "medium_wins")
    val mediumWins: Int = 0,
    @ColumnInfo(name = "hard_matches")
    val hardMatches: Int = 0,
    @ColumnInfo(name = "hard_wins")
    val hardWins: Int = 0,
    @ColumnInfo(name = "expert_matches")
    val expertMatches: Int = 0,
    @ColumnInfo(name = "expert_wins")
    val expertWins: Int = 0,
    @ColumnInfo(name = "total_captures")
    val totalCaptures: Int = 0,
    @ColumnInfo(name = "total_moves")
    val totalMoves: Int = 0,
    @ColumnInfo(name = "total_duration_ms")
    val totalDurationMs: Long = 0L,
    @ColumnInfo(name = "best_win_streak")
    val bestWinStreak: Int = 0,
    @ColumnInfo(name = "current_win_streak")
    val currentWinStreak: Int = 0,
    @ColumnInfo(name = "updated_at_epoch_ms")
    val updatedAtEpochMs: Long = 0L
)
