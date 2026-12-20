package com.example.core.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "games",
    indices = [
        Index(value = ["ruleset_id"], unique = true),
        Index(value = ["category"]),
        Index(value = ["is_featured"])
    ]
)
data class GameEntity(
    @PrimaryKey
    @ColumnInfo(name = "game_id")
    val gameId: String,
    @ColumnInfo(name = "display_name")
    val displayName: String,
    @ColumnInfo(name = "traditional_origin")
    val traditionalOrigin: String,
    @ColumnInfo(name = "short_description")
    val shortDescription: String,
    @ColumnInfo(name = "detailed_description")
    val detailedDescription: String,
    @ColumnInfo(name = "min_players")
    val minPlayers: Int,
    @ColumnInfo(name = "max_players")
    val maxPlayers: Int,
    @ColumnInfo(name = "player_count_label")
    val playerCountLabel: String,
    @ColumnInfo(name = "category")
    val category: String,
    @ColumnInfo(name = "artwork_id")
    val artworkId: String,
    @ColumnInfo(name = "ruleset_id")
    val rulesetId: String,
    @ColumnInfo(name = "availability_status")
    val availabilityStatus: String,
    @ColumnInfo(name = "offline_supported")
    val offlineSupported: Boolean,
    @ColumnInfo(name = "ai_support_status")
    val aiSupportStatus: String,
    @ColumnInfo(name = "version")
    val version: String,
    @ColumnInfo(name = "implementation_order")
    val implementationOrder: Int,
    @ColumnInfo(name = "is_featured", defaultValue = "0")
    val isFeatured: Boolean
)
