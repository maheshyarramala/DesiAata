package com.example.domain.game.games.pulimeka

import com.example.core.model.AiSupportStatus
import com.example.core.model.GameAvailabilityStatus
import com.example.core.model.GameCategory
import com.example.core.model.GameDefinition
import com.example.core.model.GameId

object PuliMekaDescriptor {
    val definition = GameDefinition(
        id = GameId.PULI_MEKA,
        displayName = "Puli Meka",
        traditionalOrigin = "Andhra Pradesh, Telangana & Tamil Nadu (Tigers & Goats)",
        shortDescription = "Asymmetric hunt strategy where 3 tigers stalk 15 nimble goats.",
        detailedDescription = "Puli Meka (literally Tiger and Goat) is one of South India's most celebrated asymmetric board games. Three tigers prowl from the mountain apex seeking leaps to capture goats, while fifteen goats coordinate patiently to seal every tiger's path.",
        minPlayers = 2,
        maxPlayers = 2,
        playerCountLabel = "1-2 Players",
        category = GameCategory.STRATEGY_HUNT,
        artworkId = "art_puli_meka",
        rulesetId = PuliMekaRulesetCatalog.CLASSIC_3_VS_15.rulesetId,
        availabilityStatus = GameAvailabilityStatus.PLAYABLE,
        offlineSupported = true,
        aiSupportStatus = AiSupportStatus.AVAILABLE_OFFLINE,
        version = "1.0.0",
        isFeatured = true,
        implementationOrder = 1
    )
}
