package com.example.domain.game.games.pagade

import com.example.core.model.AiSupportStatus
import com.example.core.model.GameAvailabilityStatus
import com.example.core.model.GameCategory
import com.example.core.model.GameDefinition
import com.example.core.model.GameId

object PagadeDescriptor {
    val definition = GameDefinition(
        id = GameId.PAGADE,
        displayName = "Pagade",
        traditionalOrigin = "Karnataka & South India (Stick-Dice Cross Game)",
        shortDescription = "Strategic stick-dice cross game where paired rolls unlock tactical splits.",
        detailedDescription = "Pagade is Karnataka's revered relative of Chaupar, played with two four-sided long stick dice (paga). Skilled players split combined rolls across pawns to block rivals and guard safe castles.",
        minPlayers = 2,
        maxPlayers = 4,
        playerCountLabel = "1, 2, or 4 Players",
        category = GameCategory.RACE_AND_DICE,
        artworkId = "art_pagade",
        rulesetId = "pagade_stick_dice_classic",
        availabilityStatus = GameAvailabilityStatus.PLAYABLE,
        offlineSupported = true,
        aiSupportStatus = AiSupportStatus.AVAILABLE_OFFLINE,
        version = "1.0.0",
        isFeatured = false,
        implementationOrder = 7
    )
}
