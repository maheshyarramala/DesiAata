package com.example.core.database.entity

import androidx.room.Embedded
import androidx.room.Relation

data class PlayerWithRelations(
    @Embedded val player: PlayerEntity,
    @Relation(
        parentColumn = "player_id",
        entityColumn = "player_id"
    )
    val statistics: PlayerStatisticsEntity?,
    @Relation(
        parentColumn = "player_id",
        entityColumn = "player_id"
    )
    val settings: UserSettingsEntity?,
    @Relation(
        parentColumn = "player_id",
        entityColumn = "player_id"
    )
    val matches: List<MatchHistoryEntity>
)

data class MatchWithGame(
    @Embedded val match: MatchHistoryEntity,
    @Relation(
        parentColumn = "game_id",
        entityColumn = "game_id"
    )
    val game: GameEntity
)
