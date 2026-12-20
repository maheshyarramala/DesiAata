package com.example.domain.game.games.alquerque

import com.example.core.model.AiSupportStatus
import com.example.core.model.GameAvailabilityStatus
import com.example.core.model.GameCategory
import com.example.core.model.GameDefinition
import com.example.core.model.GameId

object AlquerqueDescriptor {
    val definition = GameDefinition(
        id = GameId.ALQUERQUE,
        displayName = "Alquerque",
        traditionalOrigin = "Medieval Heritage (Qirkat / 12-Piece Diagonal Capture)",
        shortDescription = "Deep diagonal-grid capture duel, ancestor of modern draughts.",
        detailedDescription = "Alquerque challenges two tacticians on a 5x5 intersecting grid with full diagonal lines. Twelve stones face twelve across the central point in a relentless battle of forced leaps and multi-captures.",
        minPlayers = 2,
        maxPlayers = 2,
        playerCountLabel = "1-2 Players",
        category = GameCategory.STRATEGY_HUNT,
        artworkId = "art_alquerque",
        rulesetId = "alquerque_5x5_12v12",
        availabilityStatus = GameAvailabilityStatus.PLAYABLE,
        offlineSupported = true,
        aiSupportStatus = AiSupportStatus.AVAILABLE_OFFLINE,
        version = "1.0.0",
        isFeatured = false,
        implementationOrder = 8
    )
}
