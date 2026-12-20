package com.example.domain.game.games.chowkabara

import com.example.core.model.AiSupportStatus
import com.example.core.model.GameAvailabilityStatus
import com.example.core.model.GameCategory
import com.example.core.model.GameDefinition
import com.example.core.model.GameId

object ChowkaBaraDescriptor {
    val definition = GameDefinition(
        id = GameId.CHOWKA_BARA,
        displayName = "Chowka Bara",
        traditionalOrigin = "Karnataka & Western India (Four-Shell Race)",
        shortDescription = "Classic 5x5 spiral cowrie-shell race with safe crossed squares.",
        detailedDescription = "Known across Mysore and Deccan households as Chowka Bara, players cast four cowrie shells to race their pawns inward through concentric outer and inner tracks, capturing rivals outside safe sanctuaries.",
        minPlayers = 2,
        maxPlayers = 4,
        playerCountLabel = "1–4 Players",
        category = GameCategory.RACE_AND_DICE,
        artworkId = "art_chowka_bara",
        rulesetId = "chowka_bara_5x5_classic",
        availabilityStatus = GameAvailabilityStatus.PLAYABLE,
        offlineSupported = true,
        aiSupportStatus = AiSupportStatus.AVAILABLE_OFFLINE,
        version = "1.0.0",
        isFeatured = false,
        implementationOrder = 2
    )
}
