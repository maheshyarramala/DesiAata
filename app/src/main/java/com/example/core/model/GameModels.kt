package com.example.core.model

import kotlinx.serialization.Serializable

@Serializable
enum class GameId(val stableKey: String) {
    PULI_MEKA("PULI_MEKA"),
    CHOWKA_BARA("CHOWKA_BARA"),
    ASHTA_CHAMMA("ASHTA_CHAMMA"),
    NAVAKANKARI("NAVAKANKARI"),
    PACHISI("PACHISI"),
    SNAKES_AND_LADDERS("SNAKES_AND_LADDERS"),
    PAGADE("PAGADE"),
    ALQUERQUE("ALQUERQUE");

    companion object {
        fun fromKey(key: String): GameId? = entries.firstOrNull { it.stableKey == key }
    }
}

enum class GameCategory(val displayName: String) {
    STRATEGY_HUNT("Strategy & Hunt"),
    RACE_AND_DICE("Race & Dice"),
    ALIGNMENT("Alignment"),
    CLASSIC_BOARD("Classic Board")
}

enum class GameAvailabilityStatus(val badgeLabel: String) {
    NEXT_IN_DEVELOPMENT("First Up • Bundle 2"),
    PLANNED("Planned"),
    PLAYABLE("Playable")
}

enum class AiSupportStatus(val displayLabel: String) {
    AVAILABLE_OFFLINE("Offline AI (4 Levels)"),
    AUTOMATED_OPPONENT("Auto Opponent (Fair Dice)"),
    PLANNED_BASIC_AND_ADVANCED("Basic & Advanced AI Planned"),
    PLANNED_BASIC("Basic AI Planned"),
    NOT_APPLICABLE("Local Pass & Play")
}

data class GameDefinition(
    val id: GameId,
    val displayName: String,
    val traditionalOrigin: String,
    val shortDescription: String,
    val detailedDescription: String,
    val minPlayers: Int,
    val maxPlayers: Int,
    val playerCountLabel: String,
    val category: GameCategory,
    val artworkId: String,
    val rulesetId: String,
    val availabilityStatus: GameAvailabilityStatus,
    val offlineSupported: Boolean,
    val aiSupportStatus: AiSupportStatus,
    val version: String,
    val isFeatured: Boolean = false,
    val implementationOrder: Int
)
