package com.example.domain.achievements

import com.example.core.model.GameId

object AchievementCatalog {

    val ALL: List<AchievementDefinition> = listOf(
        AchievementDefinition(
            code = "FIRST_MATCH_COMPLETE",
            title = "First Step on the Board",
            description = "Complete your first full offline match in any game.",
            category = AchievementCategory.GENERAL,
            iconKey = "board_start",
            targetProgress = 1
        ),
        AchievementDefinition(
            code = "FIRST_VICTORY",
            title = "Triumphant Strategist",
            description = "Claim your first competitive offline victory.",
            category = AchievementCategory.GENERAL,
            iconKey = "trophy",
            targetProgress = 1
        ),
        AchievementDefinition(
            code = "VETERAN_5_MATCHES",
            title = "Board Regular",
            description = "Complete 5 full competitive matches across DesiAata.",
            category = AchievementCategory.GENERAL,
            iconKey = "veteran",
            targetProgress = 5
        ),
        AchievementDefinition(
            code = "GRAND_15_MATCHES",
            title = "Heritage Patron",
            description = "Complete 15 full competitive matches across DesiAata.",
            category = AchievementCategory.GENERAL,
            iconKey = "crown",
            targetProgress = 15
        ),
        AchievementDefinition(
            code = "WIN_STREAK_3",
            title = "Hot Streak",
            description = "Win 3 consecutive competitive matches.",
            category = AchievementCategory.GENERAL,
            iconKey = "streak",
            targetProgress = 3
        ),
        AchievementDefinition(
            code = "WIN_STREAK_5",
            title = "Unstoppable Tactician",
            description = "Achieve a 5-match winning streak.",
            category = AchievementCategory.GENERAL,
            iconKey = "flame",
            targetProgress = 5
        ),
        AchievementDefinition(
            code = "AI_CHALLENGER_FIRST",
            title = "Outsmarting the Engine",
            description = "Defeat an offline AI opponent in any game.",
            category = AchievementCategory.AI_MASTERY,
            iconKey = "ai_win",
            targetProgress = 1
        ),
        AchievementDefinition(
            code = "AI_HARD_VICTORY",
            title = "Master Tactician",
            description = "Defeat a Hard or Expert offline AI opponent.",
            category = AchievementCategory.AI_MASTERY,
            iconKey = "ai_hard",
            targetProgress = 1
        ),
        AchievementDefinition(
            code = "AI_EXPERT_VICTORY",
            title = "Grandmaster Conqueror",
            description = "Defeat an Expert offline AI opponent.",
            category = AchievementCategory.AI_MASTERY,
            iconKey = "ai_expert",
            targetProgress = 1
        ),
        AchievementDefinition(
            code = "AI_FIVE_WINS",
            title = "AI Rival",
            description = "Record 5 victories against offline AI opponents.",
            category = AchievementCategory.AI_MASTERY,
            iconKey = "ai_rival",
            targetProgress = 5
        ),
        AchievementDefinition(
            code = "PULI_MEKA_FIRST_WIN",
            title = "Forest Duelist",
            description = "Win a competitive match of Puli Meka.",
            category = AchievementCategory.PULI_MEKA,
            iconKey = "tiger",
            targetProgress = 1,
            gameId = GameId.PULI_MEKA
        ),
        AchievementDefinition(
            code = "PULI_MEKA_TIGER_HUNTER",
            title = "Tiger Prowl",
            description = "Win a Puli Meka match commanding the 3 Tigers.",
            category = AchievementCategory.PULI_MEKA,
            iconKey = "tiger_paw",
            targetProgress = 1,
            gameId = GameId.PULI_MEKA
        ),
        AchievementDefinition(
            code = "PULI_MEKA_GOAT_HERD",
            title = "Impenetrable Herd",
            description = "Win a Puli Meka match trapping Tigers with the Goats.",
            category = AchievementCategory.PULI_MEKA,
            iconKey = "shield",
            targetProgress = 1,
            gameId = GameId.PULI_MEKA
        ),
        AchievementDefinition(
            code = "NAVAKANKARI_MILL_MASTER",
            title = "Nine Stones Tactician",
            description = "Win a match of Navakankari (Nine Men's Morris).",
            category = AchievementCategory.TRADITIONAL,
            iconKey = "mill",
            targetProgress = 1,
            gameId = GameId.NAVAKANKARI
        ),
        AchievementDefinition(
            code = "ALQUERQUE_LEAPER",
            title = "Battlefield Leaper",
            description = "Win a match of Alquerque.",
            category = AchievementCategory.TRADITIONAL,
            iconKey = "leap",
            targetProgress = 1,
            gameId = GameId.ALQUERQUE
        ),
        AchievementDefinition(
            code = "CHOWKA_BARA_VICTORY",
            title = "Cowrie Runner",
            description = "Win a match of Chowka Bara.",
            category = AchievementCategory.TRADITIONAL,
            iconKey = "cowrie",
            targetProgress = 1,
            gameId = GameId.CHOWKA_BARA
        ),
        AchievementDefinition(
            code = "ASHTA_CHAMMA_VICTORY",
            title = "Ashta Champion",
            description = "Win a match of Ashta Chamma.",
            category = AchievementCategory.TRADITIONAL,
            iconKey = "spiral",
            targetProgress = 1,
            gameId = GameId.ASHTA_CHAMMA
        ),
        AchievementDefinition(
            code = "PACHISI_CHARKONI_VICTORY",
            title = "Royal Charkoni",
            description = "Win a match of Royal Pachisi.",
            category = AchievementCategory.TRADITIONAL,
            iconKey = "royal",
            targetProgress = 1,
            gameId = GameId.PACHISI
        ),
        AchievementDefinition(
            code = "PAGADE_SOVEREIGN",
            title = "Sovereign of Stick Dice",
            description = "Win a match of Pagade.",
            category = AchievementCategory.TRADITIONAL,
            iconKey = "dice",
            targetProgress = 1,
            gameId = GameId.PAGADE
        ),
        AchievementDefinition(
            code = "PARAMAPADA_ASCENT",
            title = "Ascended Paramapada",
            description = "Reach finish square 100 first in Snakes & Ladders.",
            category = AchievementCategory.TRADITIONAL,
            iconKey = "ladder",
            targetProgress = 1,
            gameId = GameId.SNAKES_AND_LADDERS
        ),
        AchievementDefinition(
            code = "EXPLORER_FOUR_GAMES",
            title = "Village Traveler",
            description = "Complete at least 1 match in 4 different traditional games.",
            category = AchievementCategory.EXPLORATION,
            iconKey = "compass",
            targetProgress = 4
        ),
        AchievementDefinition(
            code = "EXPLORER_ALL_EIGHT",
            title = "All Eight Realms",
            description = "Complete at least 1 match in every one of DesiAata's 8 games.",
            category = AchievementCategory.EXPLORATION,
            iconKey = "lotus",
            targetProgress = 8
        ),
        AchievementDefinition(
            code = "TOURNAMENT_DEBUT",
            title = "Bracket Contender",
            description = "Complete your first official offline tournament match.",
            category = AchievementCategory.COMPETITIVE,
            iconKey = "trophy",
            targetProgress = 1
        ),
        AchievementDefinition(
            code = "TOURNAMENT_CHAMPION",
            title = "Local Cup Champion",
            description = "Win an offline DesiAata tournament.",
            category = AchievementCategory.COMPETITIVE,
            iconKey = "crown",
            targetProgress = 1
        ),
        AchievementDefinition(
            code = "TOURNAMENT_ROUND_ROBIN_KING",
            title = "League Sovereign",
            description = "Finish first in a Round Robin or League tournament.",
            category = AchievementCategory.COMPETITIVE,
            iconKey = "royal",
            targetProgress = 1
        ),
        AchievementDefinition(
            code = "CHALLENGE_FIRST_COMPLETE",
            title = "Daily Challenger",
            description = "Complete and claim a daily, weekly, or special offline challenge.",
            category = AchievementCategory.COMPETITIVE,
            iconKey = "streak",
            targetProgress = 1
        ),
        AchievementDefinition(
            code = "SERIES_CHAMPION",
            title = "Series Winner",
            description = "Clinch a Best-of-3, 5, or 7 competitive series.",
            category = AchievementCategory.COMPETITIVE,
            iconKey = "flame",
            targetProgress = 1
        )
    )

    fun byCode(code: String): AchievementDefinition? =
        ALL.firstOrNull { it.code == code }
}
