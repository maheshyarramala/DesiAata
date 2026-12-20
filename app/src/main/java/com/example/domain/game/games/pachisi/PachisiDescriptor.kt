package com.example.domain.game.games.pachisi

import com.example.core.model.AiSupportStatus
import com.example.core.model.GameAvailabilityStatus
import com.example.core.model.GameCategory
import com.example.core.model.GameDefinition
import com.example.core.model.GameId

object PachisiDescriptor {
    val definition = GameDefinition(
        id = GameId.PACHISI,
        displayName = "Pachisi",
        traditionalOrigin = "Royal Courts of India (The Cross-and-Circle Classic)",
        shortDescription = "Royal four-arm cross race powered by six cowrie shells and teamwork.",
        detailedDescription = "Celebrated as the national board game of ancient India, Pachisi unfolds on a symmetrical four-arm cross cloth. Solo or paired teams cast cowrie shells to guide pawns safely home to the central Charkoni.",
        minPlayers = 2,
        maxPlayers = 4,
        playerCountLabel = "1, 2, or 4 Players",
        category = GameCategory.CLASSIC_BOARD,
        artworkId = "art_pachisi",
        rulesetId = "pachisi_royal_cross",
        availabilityStatus = GameAvailabilityStatus.PLAYABLE,
        offlineSupported = true,
        aiSupportStatus = AiSupportStatus.AVAILABLE_OFFLINE,
        version = "1.0.0",
        isFeatured = false,
        implementationOrder = 5
    )
}
