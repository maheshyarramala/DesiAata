package com.example.domain.achievements

import com.example.core.model.GameId
import com.example.core.model.MatchMode
import com.example.core.model.MatchOutcome
import com.example.domain.ai.AIDifficulty

enum class AchievementCategory(val displayName: String) {
    GENERAL("Milestones"),
    AI_MASTERY("AI Mastery"),
    PULI_MEKA("Puli Meka"),
    TRADITIONAL("Traditional Games"),
    EXPLORATION("Realm Explorer"),
    COMPETITIVE("Competitive")
}

data class AchievementDefinition(
    val code: String,
    val title: String,
    val description: String,
    val category: AchievementCategory,
    val iconKey: String,
    val targetProgress: Int = 1,
    val gameId: GameId? = null
)

data class PlayerAchievement(
    val definition: AchievementDefinition,
    val currentProgress: Int,
    val isUnlocked: Boolean,
    val unlockedAtEpochMs: Long?
) {
    val progressFraction: Float
        get() = if (definition.targetProgress <= 0) {
            if (isUnlocked) 1f else 0f
        } else {
            (currentProgress.toFloat() / definition.targetProgress.toFloat()).coerceIn(0f, 1f)
        }
}

data class UnlockedAchievementBanner(
    val code: String,
    val title: String,
    val description: String,
    val category: AchievementCategory,
    val iconKey: String,
    val playerName: String
)

data class MatchCompletionContext(
    val matchId: String,
    val gameId: GameId,
    val playerId: String,
    val playerName: String,
    val outcome: MatchOutcome,
    val matchMode: MatchMode,
    val aiDifficulty: AIDifficulty? = null,
    val isPracticeMode: Boolean = false,
    val isReplay: Boolean = false,
    val playedRoleTag: String? = null,
    val moveCount: Int = 0,
    val captureCount: Int = 0,
    val durationMs: Long = 0L,
    val rulesetId: String = "",
    val completedAtEpochMs: Long = System.currentTimeMillis()
)
