package com.example.data.achievements

import com.example.core.common.IoDispatcher
import com.example.core.database.dao.AchievementDao
import com.example.core.database.dao.MatchHistoryDao
import com.example.core.database.dao.MatchParticipantDao
import com.example.core.database.dao.PlayerGameStatisticsDao
import com.example.core.model.GameId
import com.example.core.model.MatchMode
import com.example.core.model.MatchOutcome
import com.example.core.model.MatchRecord
import com.example.data.statistics.toDomainOrNull
import com.example.domain.achievements.AchievementCatalog
import com.example.domain.achievements.AchievementEngine
import com.example.domain.achievements.AchievementRepository
import com.example.domain.achievements.MatchCompletionContext
import com.example.domain.achievements.PlayerAchievement
import com.example.domain.achievements.UnlockedAchievementBanner
import com.example.domain.statistics.StatisticsCalculator
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class OfflineAchievementRepository @Inject constructor(
    private val achievementDao: AchievementDao,
    private val matchHistoryDao: MatchHistoryDao,
    private val matchParticipantDao: MatchParticipantDao,
    private val playerGameStatisticsDao: PlayerGameStatisticsDao,
    private val statisticsCalculator: StatisticsCalculator,
    private val achievementEngine: AchievementEngine,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher
) : AchievementRepository {

    override fun observeAchievementsForPlayer(playerId: String): Flow<List<PlayerAchievement>> =
        achievementDao.observeAchievementsForPlayer(playerId).map { entities ->
            val byCode = entities.associateBy { it.code }
            AchievementCatalog.ALL.map { def ->
                val stored = byCode[def.code]
                PlayerAchievement(
                    definition = def,
                    currentProgress = stored?.currentProgress ?: 0,
                    isUnlocked = stored?.isUnlocked ?: false,
                    unlockedAtEpochMs = stored?.unlockedAtEpochMs
                )
            }
        }

    override suspend fun evaluateAndPersist(context: MatchCompletionContext): List<UnlockedAchievementBanner> =
        withContext(ioDispatcher) {
            val combinedMatches = loadMergedPlayerMatches(context.playerId)
            val overallStats = statisticsCalculator.calculate(combinedMatches)
            val perGameStats = playerGameStatisticsDao.getStatsForPlayer(context.playerId)
            val existing = achievementDao.getAchievementsForPlayer(context.playerId)

            val outcome = achievementEngine.evaluate(
                playerId = context.playerId,
                context = context,
                overallStats = overallStats,
                perGameStats = perGameStats,
                existingEntities = existing,
                nowEpochMs = context.completedAtEpochMs
            )

            if (outcome.updatedEntities.isNotEmpty()) {
                achievementDao.upsertAchievements(outcome.updatedEntities)
            }

            outcome.newlyUnlocked.map { def ->
                UnlockedAchievementBanner(
                    code = def.code,
                    title = def.title,
                    description = def.description,
                    category = def.category,
                    iconKey = def.iconKey,
                    playerName = context.playerName
                )
            }
        }

    override suspend fun reconcilePlayerAchievements(playerId: String, playerName: String) {
        withContext(ioDispatcher) {
            val combinedMatches = loadMergedPlayerMatches(playerId)
            val overallStats = statisticsCalculator.calculate(combinedMatches)
            val perGameStats = playerGameStatisticsDao.getStatsForPlayer(playerId)
            val existing = achievementDao.getAchievementsForPlayer(playerId)

            val outcome = achievementEngine.evaluate(
                playerId = playerId,
                context = null,
                overallStats = overallStats,
                perGameStats = perGameStats,
                existingEntities = existing
            )
            if (outcome.updatedEntities.isNotEmpty()) {
                achievementDao.upsertAchievements(outcome.updatedEntities)
            }
        }
    }

    override suspend fun unlockAchievementByCode(
        playerId: String,
        playerName: String,
        code: String,
        unlockedAtEpochMs: Long
    ): List<UnlockedAchievementBanner> = withContext(ioDispatcher) {
        val def = AchievementCatalog.byCode(code) ?: return@withContext emptyList()
        val existing = achievementDao.getAchievementByCode(playerId, code)
        if (existing?.isUnlocked == true) return@withContext emptyList()
        val entity = com.example.core.database.entity.AchievementEntity(
            achievementId = existing?.achievementId ?: "${playerId}_${def.code}",
            playerId = playerId,
            gameId = def.gameId?.stableKey,
            code = def.code,
            title = def.title,
            description = def.description,
            category = def.category.name,
            iconKey = def.iconKey,
            targetProgress = def.targetProgress,
            currentProgress = def.targetProgress,
            isUnlocked = true,
            unlockedAtEpochMs = unlockedAtEpochMs
        )
        achievementDao.upsertAchievements(listOf(entity))
        listOf(
            UnlockedAchievementBanner(
                code = def.code,
                title = def.title,
                description = def.description,
                category = def.category,
                iconKey = def.iconKey,
                playerName = playerName
            )
        )
    }

    private suspend fun loadMergedPlayerMatches(playerId: String): List<MatchRecord> {
        val participantRecords = matchParticipantDao.getParticipantsForPlayer(playerId).mapNotNull { entity ->
            val gameId = GameId.fromKey(entity.gameId) ?: return@mapNotNull null
            val outcome = MatchOutcome.entries.firstOrNull { it.name == entity.outcome } ?: MatchOutcome.ABANDONED
            val mode = MatchMode.entries.firstOrNull { it.name == entity.matchMode } ?: MatchMode.HUMAN_VS_HUMAN
            MatchRecord(
                matchId = entity.matchId,
                gameId = gameId,
                playerId = playerId,
                startTimeEpochMs = entity.startedAtEpochMs,
                endTimeEpochMs = entity.completedAtEpochMs,
                durationMs = entity.durationMs,
                playerCount = 2,
                outcome = outcome,
                winnerId = null,
                moveCount = entity.moveCount,
                gameEngineVersion = entity.rulesetVersion,
                matchMode = mode,
                aiDifficulty = entity.aiDifficulty
            )
        }
        val historyRecords = matchHistoryDao.getMatchesForPlayer(playerId).mapNotNull { it.toDomainOrNull() }
        val byMatchId = LinkedHashMap<String, MatchRecord>()
        historyRecords.forEach { byMatchId[it.matchId] = it }
        participantRecords.forEach { byMatchId[it.matchId] = it }
        return byMatchId.values.toList()
    }
}
