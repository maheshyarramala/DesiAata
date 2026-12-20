package com.example.domain.challenge

import com.example.core.model.GameId
import com.example.domain.ai.AIDifficulty

enum class ChallengePeriod(val displayName: String) {
    DAILY("Daily"),
    WEEKLY("Weekly"),
    SPECIAL("Special");

    companion object {
        fun fromKey(key: String?): ChallengePeriod =
            entries.firstOrNull { it.name == key } ?: DAILY
    }
}

enum class ChallengeStatus(val displayName: String) {
    AVAILABLE("Available"),
    IN_PROGRESS("In Progress"),
    COMPLETED("Completed"),
    EXPIRED("Expired");

    companion object {
        fun fromKey(key: String?): ChallengeStatus =
            entries.firstOrNull { it.name == key } ?: AVAILABLE
    }
}

enum class ChallengeDifficulty(val displayName: String) {
    EASY("Easy"),
    MEDIUM("Medium"),
    HARD("Hard");

    companion object {
        fun fromKey(key: String?): ChallengeDifficulty =
            entries.firstOrNull { it.name == key } ?: EASY
    }
}

enum class ChallengeObjectiveType {
    COMPLETE_MATCHES,
    WIN_MATCHES,
    WIN_GAME_MATCH,
    COMPLETE_GAME_MATCH,
    WIN_VS_AI,
    WIN_AS_ROLE,
    PLAY_DISTINCT_GAMES,
    COMPLETE_TUTORIAL,
    COMPLETE_TOURNAMENT,
    UNLOCK_ACHIEVEMENT,
    COMPLETE_MIN_MOVES_MATCH;

    companion object {
        fun fromKey(key: String?): ChallengeObjectiveType =
            entries.firstOrNull { it.name == key } ?: COMPLETE_MATCHES
    }
}

enum class ChallengeRewardType(val displayName: String) {
    ACHIEVEMENT("Achievement"),
    PROFILE_BADGE("Profile Badge"),
    PROFILE_FRAME("Profile Frame"),
    BOARD_THEME("Board Theme"),
    PIECE_THEME("Piece Theme"),
    TOURNAMENT_RECOGNITION("Tournament Crest");

    companion object {
        fun fromKey(key: String?): ChallengeRewardType =
            entries.firstOrNull { it.name == key } ?: PROFILE_BADGE
    }
}

data class ChallengeReward(
    val rewardId: String,
    val playerId: String,
    val challengeId: String,
    val rewardType: ChallengeRewardType,
    val rewardKey: String,
    val rewardLabel: String,
    val pointsAwarded: Int,
    val claimedAtEpochMs: Long
)

data class ChallengeDefinition(
    val definitionId: String,
    val period: ChallengePeriod,
    val title: String,
    val description: String,
    val objectiveType: ChallengeObjectiveType,
    val difficulty: ChallengeDifficulty,
    val gameId: GameId? = null,
    val aiDifficulty: AIDifficulty? = null,
    val playedRoleTag: String? = null,
    val targetCount: Int,
    val pointsValue: Int,
    val rewardType: ChallengeRewardType,
    val rewardKey: String,
    val rewardLabel: String
)

data class ChallengeInstance(
    val challengeId: String,
    val definitionId: String,
    val playerId: String,
    val period: ChallengePeriod,
    val periodKey: String,
    val gameId: GameId?,
    val title: String,
    val description: String,
    val objectiveType: ChallengeObjectiveType,
    val difficulty: ChallengeDifficulty,
    val aiDifficulty: AIDifficulty?,
    val playedRoleTag: String?,
    val targetCount: Int,
    val currentProgress: Int,
    val pointsValue: Int,
    val status: ChallengeStatus,
    val rewardType: ChallengeRewardType,
    val rewardKey: String,
    val rewardLabel: String,
    val rewardClaimed: Boolean,
    val startsAtEpochMs: Long,
    val expiresAtEpochMs: Long,
    val completedAtEpochMs: Long?
) {
    val progressFraction: Float
        get() = if (targetCount <= 0) 0f else (currentProgress.toFloat() / targetCount.toFloat()).coerceIn(0f, 1f)

    val isClaimable: Boolean
        get() = status == ChallengeStatus.COMPLETED && !rewardClaimed
}

data class ChallengeEvaluationFacts(
    val periodStartEpochMs: Long,
    val periodEndEpochMs: Long,
    val completedMatchCount: Int,
    val wonMatchCount: Int,
    val matchesByGame: Map<GameId, Int>,
    val winsByGame: Map<GameId, Int>,
    val aiWinsByMinDifficulty: Map<AIDifficulty, Int>,
    val winsByRoleTag: Map<String, Int>,
    val distinctGamesPlayed: Int,
    val completedTutorialsCount: Int,
    val completedTournamentsCount: Int,
    val unlockedAchievementsCount: Int,
    val cleanLongMatchesCount: Int
)
