package com.example.domain.challenge

import com.example.domain.ai.AIDifficulty
import javax.inject.Inject
import javax.inject.Singleton

data class ChallengeEvaluationUpdate(
    val updated: ChallengeInstance,
    val newlyCompleted: Boolean,
    val changed: Boolean
)

/**
 * Pure challenge validator computing real progress from persisted match, tutorial,
 * tournament, and achievement facts. Never completes merely by opening a screen.
 */
@Singleton
class ChallengeEngine @Inject constructor() {

    fun evaluate(
        instance: ChallengeInstance,
        facts: ChallengeEvaluationFacts,
        nowEpochMs: Long
    ): ChallengeEvaluationUpdate {
        val isExpired = instance.period != ChallengePeriod.SPECIAL && nowEpochMs >= instance.expiresAtEpochMs
        if (instance.status == ChallengeStatus.COMPLETED) {
            return ChallengeEvaluationUpdate(updated = instance, newlyCompleted = false, changed = false)
        }

        val rawProgress = when (instance.objectiveType) {
            ChallengeObjectiveType.COMPLETE_MATCHES -> facts.completedMatchCount
            ChallengeObjectiveType.WIN_MATCHES -> facts.wonMatchCount
            ChallengeObjectiveType.WIN_GAME_MATCH -> instance.gameId?.let { facts.winsByGame[it] ?: 0 } ?: facts.wonMatchCount
            ChallengeObjectiveType.COMPLETE_GAME_MATCH -> instance.gameId?.let { facts.matchesByGame[it] ?: 0 } ?: facts.completedMatchCount
            ChallengeObjectiveType.WIN_VS_AI -> {
                val minDiff = instance.aiDifficulty ?: AIDifficulty.EASY
                facts.aiWinsByMinDifficulty[minDiff] ?: 0
            }
            ChallengeObjectiveType.WIN_AS_ROLE -> {
                val tag = instance.playedRoleTag.orEmpty()
                facts.winsByRoleTag[tag] ?: 0
            }
            ChallengeObjectiveType.PLAY_DISTINCT_GAMES -> facts.distinctGamesPlayed
            ChallengeObjectiveType.COMPLETE_TUTORIAL -> facts.completedTutorialsCount
            ChallengeObjectiveType.COMPLETE_TOURNAMENT -> facts.completedTournamentsCount
            ChallengeObjectiveType.UNLOCK_ACHIEVEMENT -> facts.unlockedAchievementsCount
            ChallengeObjectiveType.COMPLETE_MIN_MOVES_MATCH -> facts.cleanLongMatchesCount
        }

        // Never regress previously persisted progress (handles clock adjustments safely)
        val mergedProgress = maxOf(instance.currentProgress, rawProgress).coerceIn(0, instance.targetCount)

        val nextStatus = when {
            mergedProgress >= instance.targetCount && !isExpired -> ChallengeStatus.COMPLETED
            isExpired -> ChallengeStatus.EXPIRED
            mergedProgress > 0 -> ChallengeStatus.IN_PROGRESS
            else -> ChallengeStatus.AVAILABLE
        }

        val completedAt = when {
            nextStatus == ChallengeStatus.COMPLETED -> instance.completedAtEpochMs ?: nowEpochMs
            else -> instance.completedAtEpochMs
        }

        val updated = instance.copy(
            currentProgress = mergedProgress,
            status = nextStatus,
            completedAtEpochMs = completedAt
        )
        val changed = updated.currentProgress != instance.currentProgress ||
            updated.status != instance.status ||
            updated.completedAtEpochMs != instance.completedAtEpochMs
        val newlyCompleted = instance.status != ChallengeStatus.COMPLETED && nextStatus == ChallengeStatus.COMPLETED

        return ChallengeEvaluationUpdate(
            updated = updated,
            newlyCompleted = newlyCompleted,
            changed = changed
        )
    }

    fun difficultyRank(difficulty: AIDifficulty): Int = when (difficulty) {
        AIDifficulty.EASY -> 1
        AIDifficulty.MEDIUM -> 2
        AIDifficulty.HARD -> 3
        AIDifficulty.EXPERT -> 4
    }
}
