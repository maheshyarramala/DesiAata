package com.example.domain.game.games.ashtachamma

import com.example.core.model.AiSupportStatus
import com.example.core.model.GameAvailabilityStatus
import com.example.core.model.GameCategory
import com.example.core.model.GameDefinition
import com.example.core.model.GameId

object AshtaChammaDescriptor {
    val definition = GameDefinition(
        id = GameId.ASHTA_CHAMMA,
        displayName = "Ashta Chamma",
        traditionalOrigin = "Andhra & Telangana (Ancient Cowrie Strategy)",
        shortDescription = "Lively cowrie race requiring a capture before entering the inner ring.",
        detailedDescription = "Ashta Chamma blends fortune with sharp timing. Players toss four cowries to move pawns around a 5x5 grid, hunting opponents to unlock entry into the sacred inner spiral leading to the center.",
        minPlayers = 2,
        maxPlayers = 4,
        playerCountLabel = "1–4 Players",
        category = GameCategory.RACE_AND_DICE,
        artworkId = "art_ashta_chamma",
        rulesetId = "ashta_chamma_5x5_standard",
        availabilityStatus = GameAvailabilityStatus.PLAYABLE,
        offlineSupported = true,
        aiSupportStatus = AiSupportStatus.AVAILABLE_OFFLINE,
        version = "1.0.0",
        isFeatured = false,
        implementationOrder = 3
    )
}
