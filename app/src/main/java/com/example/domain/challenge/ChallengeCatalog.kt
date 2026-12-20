package com.example.domain.challenge

import com.example.core.model.GameId
import com.example.domain.ai.AIDifficulty

/**
 * Data-driven catalog of verifiable offline challenges tied strictly to real game events.
 */
object ChallengeCatalog {

    val DAILY_POOL: List<ChallengeDefinition> = listOf(
        ChallengeDefinition(
            definitionId = "daily_win_puli_meka",
            period = ChallengePeriod.DAILY,
            title = "Hunt on the Triangle",
            description = "Win 1 competitive match of Puli Meka.",
            objectiveType = ChallengeObjectiveType.WIN_GAME_MATCH,
            difficulty = ChallengeDifficulty.EASY,
            gameId = GameId.PULI_MEKA,
            targetCount = 1,
            pointsValue = 25,
            rewardType = ChallengeRewardType.PROFILE_BADGE,
            rewardKey = "badge_puli_daily",
            rewardLabel = "Jungle Tactician Badge"
        ),
        ChallengeDefinition(
            definitionId = "daily_complete_navakankari",
            period = ChallengePeriod.DAILY,
            title = "Nine Stones Session",
            description = "Complete 1 competitive match of Navakankari.",
            objectiveType = ChallengeObjectiveType.COMPLETE_GAME_MATCH,
            difficulty = ChallengeDifficulty.EASY,
            gameId = GameId.NAVAKANKARI,
            targetCount = 1,
            pointsValue = 20,
            rewardType = ChallengeRewardType.BOARD_THEME,
            rewardKey = "theme_sandstone_mill",
            rewardLabel = "Sandstone Mill Accent"
        ),
        ChallengeDefinition(
            definitionId = "daily_win_easy_ai",
            period = ChallengePeriod.DAILY,
            title = "Outwit the Engine",
            description = "Defeat an Easy (or higher) offline AI opponent once.",
            objectiveType = ChallengeObjectiveType.WIN_VS_AI,
            difficulty = ChallengeDifficulty.EASY,
            gameId = GameId.PULI_MEKA,
            aiDifficulty = AIDifficulty.EASY,
            targetCount = 1,
            pointsValue = 25,
            rewardType = ChallengeRewardType.PROFILE_BADGE,
            rewardKey = "badge_ai_breaker",
            rewardLabel = "Engine Breaker Badge"
        ),
        ChallengeDefinition(
            definitionId = "daily_play_two_games",
            period = ChallengePeriod.DAILY,
            title = "Two Boards Today",
            description = "Complete competitive matches in 2 different DesiAata games.",
            objectiveType = ChallengeObjectiveType.PLAY_DISTINCT_GAMES,
            difficulty = ChallengeDifficulty.MEDIUM,
            targetCount = 2,
            pointsValue = 35,
            rewardType = ChallengeRewardType.PIECE_THEME,
            rewardKey = "piece_brass_carved",
            rewardLabel = "Carved Brass Pieces"
        ),
        ChallengeDefinition(
            definitionId = "daily_win_alquerque",
            period = ChallengePeriod.DAILY,
            title = "Diagonal Duel",
            description = "Win 1 competitive match of Alquerque.",
            objectiveType = ChallengeObjectiveType.WIN_GAME_MATCH,
            difficulty = ChallengeDifficulty.MEDIUM,
            gameId = GameId.ALQUERQUE,
            targetCount = 1,
            pointsValue = 30,
            rewardType = ChallengeRewardType.PROFILE_FRAME,
            rewardKey = "frame_terracotta_ring",
            rewardLabel = "Terracotta Ring Frame"
        ),
        ChallengeDefinition(
            definitionId = "daily_complete_tutorial",
            period = ChallengePeriod.DAILY,
            title = "Sharpen Your Craft",
            description = "Complete any interactive game tutorial.",
            objectiveType = ChallengeObjectiveType.COMPLETE_TUTORIAL,
            difficulty = ChallengeDifficulty.EASY,
            targetCount = 1,
            pointsValue = 15,
            rewardType = ChallengeRewardType.PROFILE_BADGE,
            rewardKey = "badge_scholar",
            rewardLabel = "Board Scholar Badge"
        ),
        ChallengeDefinition(
            definitionId = "daily_win_as_goat",
            period = ChallengePeriod.DAILY,
            title = "Steady Herd",
            description = "Win a Puli Meka match playing as the Goats.",
            objectiveType = ChallengeObjectiveType.WIN_AS_ROLE,
            difficulty = ChallengeDifficulty.HARD,
            gameId = GameId.PULI_MEKA,
            playedRoleTag = "GOAT",
            targetCount = 1,
            pointsValue = 45,
            rewardType = ChallengeRewardType.PROFILE_FRAME,
            rewardKey = "frame_ivory_guardian",
            rewardLabel = "Ivory Guardian Frame"
        ),
        ChallengeDefinition(
            definitionId = "daily_win_three_matches",
            period = ChallengePeriod.DAILY,
            title = "Daily Hat-Trick",
            description = "Win 3 competitive matches across any DesiAata boards today.",
            objectiveType = ChallengeObjectiveType.WIN_MATCHES,
            difficulty = ChallengeDifficulty.HARD,
            targetCount = 3,
            pointsValue = 50,
            rewardType = ChallengeRewardType.BOARD_THEME,
            rewardKey = "theme_royal_teak",
            rewardLabel = "Royal Teak Finish"
        ),
        ChallengeDefinition(
            definitionId = "daily_complete_chowka_bara",
            period = ChallengePeriod.DAILY,
            title = "Cowrie Sprint",
            description = "Complete 1 competitive match of Chowka Bara.",
            objectiveType = ChallengeObjectiveType.COMPLETE_GAME_MATCH,
            difficulty = ChallengeDifficulty.EASY,
            gameId = GameId.CHOWKA_BARA,
            targetCount = 1,
            pointsValue = 20,
            rewardType = ChallengeRewardType.PROFILE_BADGE,
            rewardKey = "badge_cowrie_toss",
            rewardLabel = "Cowrie Sprinter Badge"
        ),
        ChallengeDefinition(
            definitionId = "daily_clean_endurance_match",
            period = ChallengePeriod.DAILY,
            title = "Full Focus Duel",
            description = "Complete a competitive match with at least 12 recorded moves and no abandonment.",
            objectiveType = ChallengeObjectiveType.COMPLETE_MIN_MOVES_MATCH,
            difficulty = ChallengeDifficulty.MEDIUM,
            targetCount = 1,
            pointsValue = 30,
            rewardType = ChallengeRewardType.PIECE_THEME,
            rewardKey = "piece_sandalwood",
            rewardLabel = "Sandalwood Piece Polish"
        )
    )

    val WEEKLY_POOL: List<ChallengeDefinition> = listOf(
        ChallengeDefinition(
            definitionId = "weekly_win_five_matches",
            period = ChallengePeriod.WEEKLY,
            title = "Fivefold Victory",
            description = "Win 5 competitive matches this week.",
            objectiveType = ChallengeObjectiveType.WIN_MATCHES,
            difficulty = ChallengeDifficulty.MEDIUM,
            targetCount = 5,
            pointsValue = 80,
            rewardType = ChallengeRewardType.PROFILE_FRAME,
            rewardKey = "frame_antique_gold",
            rewardLabel = "Antique Gold Frame"
        ),
        ChallengeDefinition(
            definitionId = "weekly_play_four_games",
            period = ChallengePeriod.WEEKLY,
            title = "Four-Kingdom Tour",
            description = "Complete competitive matches in 4 different games this week.",
            objectiveType = ChallengeObjectiveType.PLAY_DISTINCT_GAMES,
            difficulty = ChallengeDifficulty.MEDIUM,
            targetCount = 4,
            pointsValue = 90,
            rewardType = ChallengeRewardType.BOARD_THEME,
            rewardKey = "theme_temple_marble",
            rewardLabel = "Temple Marble Board"
        ),
        ChallengeDefinition(
            definitionId = "weekly_complete_tournament",
            period = ChallengePeriod.WEEKLY,
            title = "Bracket Contender",
            description = "Complete 1 offline tournament this week.",
            objectiveType = ChallengeObjectiveType.COMPLETE_TOURNAMENT,
            difficulty = ChallengeDifficulty.HARD,
            targetCount = 1,
            pointsValue = 120,
            rewardType = ChallengeRewardType.TOURNAMENT_RECOGNITION,
            rewardKey = "crest_weekly_champion",
            rewardLabel = "Weekly Bracket Crest"
        ),
        ChallengeDefinition(
            definitionId = "weekly_win_medium_ai",
            period = ChallengePeriod.WEEKLY,
            title = "Tactical Counterplay",
            description = "Defeat a Medium (or higher) offline AI opponent twice this week.",
            objectiveType = ChallengeObjectiveType.WIN_VS_AI,
            difficulty = ChallengeDifficulty.MEDIUM,
            aiDifficulty = AIDifficulty.MEDIUM,
            targetCount = 2,
            pointsValue = 85,
            rewardType = ChallengeRewardType.PIECE_THEME,
            rewardKey = "piece_jade_royal",
            rewardLabel = "Royal Jade Pieces"
        ),
        ChallengeDefinition(
            definitionId = "weekly_unlock_achievement",
            period = ChallengePeriod.WEEKLY,
            title = "Milestone Seeker",
            description = "Have at least 3 achievements unlocked on your local profile.",
            objectiveType = ChallengeObjectiveType.UNLOCK_ACHIEVEMENT,
            difficulty = ChallengeDifficulty.EASY,
            targetCount = 3,
            pointsValue = 60,
            rewardType = ChallengeRewardType.PROFILE_BADGE,
            rewardKey = "badge_milestone_seeker",
            rewardLabel = "Milestone Seeker Badge"
        )
    )

    val SPECIAL_CHALLENGES: List<ChallengeDefinition> = listOf(
        ChallengeDefinition(
            definitionId = "special_first_tournament",
            period = ChallengePeriod.SPECIAL,
            title = "Local Cup Laureate",
            description = "Complete your first offline tournament across any format.",
            objectiveType = ChallengeObjectiveType.COMPLETE_TOURNAMENT,
            difficulty = ChallengeDifficulty.MEDIUM,
            targetCount = 1,
            pointsValue = 150,
            rewardType = ChallengeRewardType.TOURNAMENT_RECOGNITION,
            rewardKey = "crest_local_cup",
            rewardLabel = "Local Cup Laureate Crest"
        ),
        ChallengeDefinition(
            definitionId = "special_all_eight_explorer",
            period = ChallengePeriod.SPECIAL,
            title = "Heritage Master",
            description = "Complete at least 1 competitive match in all 8 DesiAata games.",
            objectiveType = ChallengeObjectiveType.PLAY_DISTINCT_GAMES,
            difficulty = ChallengeDifficulty.HARD,
            targetCount = 8,
            pointsValue = 250,
            rewardType = ChallengeRewardType.BOARD_THEME,
            rewardKey = "theme_maharaja_obsidian",
            rewardLabel = "Maharaja Obsidian Theme"
        ),
        ChallengeDefinition(
            definitionId = "special_hard_ai_triumph",
            period = ChallengePeriod.SPECIAL,
            title = "Defy the Grand Strategist",
            description = "Defeat a Hard or Expert offline AI opponent in any strategic game.",
            objectiveType = ChallengeObjectiveType.WIN_VS_AI,
            difficulty = ChallengeDifficulty.HARD,
            aiDifficulty = AIDifficulty.HARD,
            targetCount = 1,
            pointsValue = 180,
            rewardType = ChallengeRewardType.PROFILE_FRAME,
            rewardKey = "frame_chakra_sovereign",
            rewardLabel = "Chakra Sovereign Frame"
        )
    )

    fun allDefinitions(): List<ChallengeDefinition> = DAILY_POOL + WEEKLY_POOL + SPECIAL_CHALLENGES

    fun byId(definitionId: String): ChallengeDefinition? =
        allDefinitions().firstOrNull { it.definitionId == definitionId }
}
