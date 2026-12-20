package com.example.core.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "achievements",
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
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(value = ["player_id", "code"], unique = true),
        Index(value = ["game_id"])
    ]
)
data class AchievementEntity(
    @PrimaryKey
    @ColumnInfo(name = "achievement_id")
    val achievementId: String,
    @ColumnInfo(name = "player_id")
    val playerId: String,
    @ColumnInfo(name = "game_id")
    val gameId: String?,
    @ColumnInfo(name = "code")
    val code: String,
    @ColumnInfo(name = "title")
    val title: String,
    @ColumnInfo(name = "description")
    val description: String,
    @ColumnInfo(name = "category", defaultValue = "'GENERAL'")
    val category: String = "GENERAL",
    @ColumnInfo(name = "icon_key", defaultValue = "'trophy'")
    val iconKey: String = "trophy",
    @ColumnInfo(name = "target_progress", defaultValue = "1")
    val targetProgress: Int = 1,
    @ColumnInfo(name = "current_progress", defaultValue = "0")
    val currentProgress: Int = 0,
    @ColumnInfo(name = "is_unlocked")
    val isUnlocked: Boolean,
    @ColumnInfo(name = "unlocked_at_epoch_ms")
    val unlockedAtEpochMs: Long?
)
