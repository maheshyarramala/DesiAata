package com.example.domain.game.games.navakankari

import com.example.core.model.AiSupportStatus
import com.example.core.model.GameAvailabilityStatus
import com.example.core.model.GameCategory
import com.example.core.model.GameDefinition
import com.example.core.model.GameId

object NavakankariDescriptor {
    val definition = GameDefinition(
        id = GameId.NAVAKANKARI,
        displayName = "Navakankari",
        traditionalOrigin = "Pan-Indian Heritage (Nine Men's Morris)",
        shortDescription = "Pure tactical alignment on three concentric squares to form mills.",
        detailedDescription = "Carved into ancient temple steps across India, Navakankari pits two players with nine stones each. Form lines of three (mills) to remove rival stones until the opponent is reduced or immobilized.",
        minPlayers = 2,
        maxPlayers = 2,
        playerCountLabel = "1-2 Players",
        category = GameCategory.ALIGNMENT,
        artworkId = "art_navakankari",
        rulesetId = "navakankari_9_stones",
        availabilityStatus = GameAvailabilityStatus.PLAYABLE,
        offlineSupported = true,
        aiSupportStatus = AiSupportStatus.AVAILABLE_OFFLINE,
        version = "1.0.0",
        isFeatured = false,
        implementationOrder = 4
    )
}
