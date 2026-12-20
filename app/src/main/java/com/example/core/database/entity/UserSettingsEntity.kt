package com.example.core.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey

@Entity(
    tableName = "user_settings",
    foreignKeys = [
        ForeignKey(
            entity = PlayerEntity::class,
            parentColumns = ["player_id"],
            childColumns = ["player_id"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class UserSettingsEntity(
    @PrimaryKey
    @ColumnInfo(name = "player_id")
    val playerId: String,
    @ColumnInfo(name = "theme_preference")
    val themePreference: String,
    @ColumnInfo(name = "sound_enabled")
    val soundEnabled: Boolean,
    @ColumnInfo(name = "haptics_enabled")
    val hapticsEnabled: Boolean,
    @ColumnInfo(name = "language_code")
    val languageCode: String,
    @ColumnInfo(name = "animations_enabled", defaultValue = "1")
    val animationsEnabled: Boolean = true,
    @ColumnInfo(name = "confirm_exit_enabled", defaultValue = "1")
    val confirmExitEnabled: Boolean = true,
    @ColumnInfo(name = "confirm_restart_enabled", defaultValue = "1")
    val confirmRestartEnabled: Boolean = true,
    @ColumnInfo(name = "updated_at_epoch_ms")
    val updatedAtEpochMs: Long
)
