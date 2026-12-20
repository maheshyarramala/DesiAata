package com.example.domain.achievements

import com.example.core.database.entity.AchievementEntity
import com.example.core.database.entity.PlayerGameStatisticsEntity
import com.example.core.model.GameId
import com.example.core.model.MatchMode
import com.example.core.model.MatchOutcome
import com.example.core.model.PlayerStatistics
import com.example.domain.ai.AIDifficulty
import javax.inject.Inject
import javax.inject.Singleton

data class AchievementEvaluationOutcome(
    val updatedEntities: List<AchievementEntity>,
    val newlyUnlocked: List<AchievementDefinition>
)

@Singleton
class AchievementEngine @Inject constructor() {

    fun evaluate(
        playerId: String,
        context: MatchCompletionContext?,
        overallStats: PlayerStatistics,
        perGameStats: List<PlayerGameStatisticsEntity>,
        existingEntities: List<AchievementEntity>,
        nowEpochMs: Long = System.currentTimeMillis()
    ): AchievementEvaluationOutcome {
        val existingByCode = existingEntities.associateBy { it.code }

        // Strictly reject Practice mode, Replay mode, or Abandoned sessions from mutating progression.
        if (context != null && (context.isPracticeMode || context.isReplay || context.outcome == MatchOutcome.ABANDONED)) {
            return AchievementEvaluationOutcome(
                updatedEntities = emptyList(),
                newlyUnlocked = emptyList()
            )
        }

        val gameMap = perGameStats.associateBy { it.gameId }
        val totalMatches = maxOf(overallStats.totalMatches, perGameStats.sumOf { it.totalMatches })
        val totalWins = maxOf(overallStats.wins, perGameStats.sumOf { it.wins })
        val bestStreak = maxOf(overallStats.bestWinStreak, perGameStats.maxOfOrNull { it.bestWinStreak } ?: 0)
        val totalAiWins = perGameStats.sumOf { it.hvaiWins }
        val hardOrExpertWins = perGameStats.sumOf { it.hardWins + it.expertWins }
        val expertWins = perGameStats.sumOf { it.expertWins }
        val distinctGamesPlayed = perGameStats.count { it.totalMatches > 0 }.let { countFromPerGame ->
            if (countFromPerGame > 0) countFromPerGame else if (totalMatches > 0) 1 else 0
        }

        fun gameWins(gameId: GameId): Int = gameMap[gameId.stableKey]?.wins ?: 0

        val isVictory = context?.outcome == MatchOutcome.WIN
        val isAiContextWin = isVictory && context?.matchMode == MatchMode.HUMAN_VS_AI
        val contextDifficulty = context?.aiDifficulty

        val updatedList = mutableListOf<AchievementEntity>()
        val unlockedNow = mutableListOf<AchievementDefinition>()

        AchievementCatalog.ALL.forEach { def ->
            val prior = existingByCode[def.code]
            val wasUnlocked = prior?.isUnlocked == true

            val rawProgress = when (def.code) {
                "FIRST_MATCH_COMPLETE" -> totalMatches.coerceAtMost(1)
                "FIRST_VICTORY" -> totalWins.coerceAtMost(1)
                "VETERAN_5_MATCHES" -> totalMatches.coerceAtMost(def.targetProgress)
                "GRAND_15_MATCHES" -> totalMatches.coerceAtMost(def.targetProgress)
                "WIN_STREAK_3" -> bestStreak.coerceAtMost(def.targetProgress)
                "WIN_STREAK_5" -> bestStreak.coerceAtMost(def.targetProgress)
                "AI_CHALLENGER_FIRST" -> (totalAiWins + if (isAiContextWin && totalAiWins == 0) 1 else 0).coerceAtMost(1)
                "AI_HARD_VICTORY" -> {
                    val contextQualifies = isAiContextWin && (contextDifficulty == AIDifficulty.HARD || contextDifficulty == AIDifficulty.EXPERT)
                    (hardOrExpertWins + if (contextQualifies && hardOrExpertWins == 0) 1 else 0).coerceAtMost(1)
                }
                "AI_EXPERT_VICTORY" -> {
                    val contextQualifies = isAiContextWin && contextDifficulty == AIDifficulty.EXPERT
                    (expertWins + if (contextQualifies && expertWins == 0) 1 else 0).coerceAtMost(1)
                }
                "AI_FIVE_WINS" -> totalAiWins.coerceAtMost(def.targetProgress)
                "PULI_MEKA_FIRST_WIN" -> gameWins(GameId.PULI_MEKA).coerceAtMost(1)
                "PULI_MEKA_TIGER_HUNTER" -> {
                    val wonAsTiger = isVictory && context?.gameId == GameId.PULI_MEKA && context.playedRoleTag == "TIGER"
                    if (wasUnlocked || wonAsTiger) 1 else 0
                }
                "PULI_MEKA_GOAT_HERD" -> {
                    val wonAsGoat = isVictory && context?.gameId == GameId.PULI_MEKA && context.playedRoleTag == "GOAT"
                    if (wasUnlocked || wonAsGoat) 1 else 0
                }
                "NAVAKANKARI_MILL_MASTER" -> gameWins(GameId.NAVAKANKARI).coerceAtMost(1)
                "ALQUERQUE_LEAPER" -> gameWins(GameId.ALQUERQUE).coerceAtMost(1)
                "CHOWKA_BARA_VICTORY" -> gameWins(GameId.CHOWKA_BARA).coerceAtMost(1)
                "ASHTA_CHAMMA_VICTORY" -> gameWins(GameId.ASHTA_CHAMMA).coerceAtMost(1)
                "PACHISI_CHARKONI_VICTORY" -> gameWins(GameId.PACHISI).coerceAtMost(1)
                "PAGADE_SOVEREIGN" -> gameWins(GameId.PAGADE).coerceAtMost(1)
                "PARAMAPADA_ASCENT" -> gameWins(GameId.SNAKES_AND_LADDERS).coerceAtMost(1)
                "EXPLORER_FOUR_GAMES" -> distinctGamesPlayed.coerceAtMost(def.targetProgress)
                "EXPLORER_ALL_EIGHT" -> distinctGamesPlayed.coerceAtMost(def.targetProgress)
                else -> prior?.currentProgress ?: 0
            }

            val finalProgress = maxOf(prior?.currentProgress ?: 0, rawProgress).coerceIn(0, def.targetProgress)
            val nowUnlocked = wasUnlocked || finalProgress >= def.targetProgress
            val unlockTime = when {
                wasUnlocked -> prior?.unlockedAtEpochMs ?: nowEpochMs
                nowUnlocked -> context?.completedAtEpochMs ?: nowEpochMs
                else -> null
            }

            if (!wasUnlocked && nowUnlocked) {
                unlockedNow += def
            }

            val entity = AchievementEntity(
                achievementId = prior?.achievementId ?: "${playerId}_${def.code}",
                playerId = playerId,
                gameId = def.gameId?.stableKey,
                code = def.code,
                title = def.title,
                description = def.description,
                category = def.category.name,
                iconKey = def.iconKey,
                targetProgress = def.targetProgress,
                currentProgress = finalProgress,
                isUnlocked = nowUnlocked,
                unlockedAtEpochMs = unlockTime
            )
            if (prior == null ||
                prior.currentProgress != entity.currentProgress ||
                prior.isUnlocked != entity.isUnlocked ||
                prior.title != entity.title ||
                prior.category != entity.category
            ) {
                updatedList += entity
            }
        }

        return AchievementEvaluationOutcome(
            updatedEntities = updatedList,
            newlyUnlocked = unlockedNow
        )
    }
}
