package com.example.domain.game.games.snakesandladders

import com.example.core.model.AiSupportStatus
import com.example.core.model.GameAvailabilityStatus
import com.example.core.model.GameCategory
import com.example.core.model.GameDefinition
import com.example.core.model.GameId

object SnakesAndLaddersDescriptor {
    val definition = GameDefinition(
        id = GameId.SNAKES_AND_LADDERS,
        displayName = "Snakes & Ladders",
        traditionalOrigin = "Ancient India (Paramapada Sopanam / Moksha Patam)",
        shortDescription = "Timeless climb of virtues and sudden falls across 100 numbered squares.",
        detailedDescription = "Born in India as Paramapada Sopanam, this beloved family classic pairs ladders of virtue with serpents of setback on a vibrant 100-square board for joyful multi-player sessions.",
        minPlayers = 2,
        maxPlayers = 4,
        playerCountLabel = "1–4 Players",
        category = GameCategory.CLASSIC_BOARD,
        artworkId = "art_snakes_and_ladders",
        rulesetId = "paramapada_sopanam_100",
        availabilityStatus = GameAvailabilityStatus.PLAYABLE,
        offlineSupported = true,
        aiSupportStatus = AiSupportStatus.AUTOMATED_OPPONENT,
        version = "1.0.0",
        isFeatured = false,
        implementationOrder = 6
    )
}
