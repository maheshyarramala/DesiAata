package com.example.data.challenge

import androidx.room.withTransaction
import com.example.core.common.IoDispatcher
import com.example.core.database.DesiAataDatabase
import com.example.core.database.dao.AchievementDao
import com.example.core.database.dao.ChallengeDao
import com.example.core.database.dao.MatchParticipantDao
import com.example.core.database.dao.PlayerDao
import com.example.core.database.dao.PuliMekaDao
import com.example.core.database.dao.TournamentDao
import com.example.core.database.entity.ChallengeInstanceEntity
import com.example.core.database.entity.ChallengeRewardEntity
import com.example.core.model.GameId
import com.example.core.model.MatchMode
import com.example.core.model.MatchOutcome
import com.example.domain.achievements.AchievementCategory
import com.example.domain.achievements.AchievementRepository
import com.example.domain.achievements.AchievementUnlockNotifier
import com.example.domain.achievements.UnlockedAchievementBanner
import com.example.domain.ai.AIDifficulty
import com.example.domain.challenge.ChallengeDifficulty
import com.example.domain.challenge.ChallengeEngine
import com.example.domain.challenge.ChallengeEvaluationFacts
import com.example.domain.challenge.ChallengeInstance
import com.example.domain.challenge.ChallengeObjectiveType
import com.example.domain.challenge.ChallengePeriod
import com.example.domain.challenge.ChallengeRepository
import com.example.domain.challenge.ChallengeReward
import com.example.domain.challenge.ChallengeRewardType
import com.example.domain.challenge.ChallengeScheduler
import com.example.domain.challenge.ChallengeStatus
import com.example.domain.tournament.TournamentStatus
import com.example.domain.tutorial.TutorialRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class OfflineChallengeRepository @Inject constructor(
    private val database: DesiAataDatabase,
    private val challengeDao: ChallengeDao,
    private val matchParticipantDao: MatchParticipantDao,
    private val puliMekaDao: PuliMekaDao,
    private val tournamentDao: TournamentDao,
    private val achievementDao: AchievementDao,
    private val playerDao: PlayerDao,
    private val tutorialRepository: TutorialRepository,
    private val scheduler: ChallengeScheduler,
    private val engine: ChallengeEngine,
    private val achievementRepository: AchievementRepository,
    private val achievementUnlockNotifier: AchievementUnlockNotifier,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher
) : ChallengeRepository {

    override fun observeChallengesForPlayer(playerId: String): Flow<List<ChallengeInstance>> =
        challengeDao.observeChallengesForPlayer(playerId).map { list -> list.map { it.toDomain() } }

    override fun observeRewardsForPlayer(playerId: String): Flow<List<ChallengeReward>> =
        challengeDao.observeRewardsForPlayer(playerId).map { list -> list.map { it.toDomain() } }

    override suspend fun ensureAndRefreshChallenges(playerId: String, nowEpochMs: Long) {
        withContext(ioDispatcher) {
            val generated = scheduler.generateInstancesForPlayer(playerId, nowEpochMs)
            challengeDao.insertChallengesIgnore(generated.map { it.toEntity(nowEpochMs) })

            val allInstances = challengeDao.getChallengesForPlayer(playerId).map { it.toDomain() }
            if (allInstances.isEmpty()) return@withContext

            val participants = matchParticipantDao.getParticipantsForPlayer(playerId)
                .filter { it.outcome != MatchOutcome.ABANDONED.name }
            val puliRoleByMatchId: Map<String, String?> = puliMekaDao.getCompletedMatches().associate { match ->
                match.matchId to match.winnerRole
            }
            val playerParticipations = tournamentDao.getParticipationsForPlayer(playerId)
                .map { it.tournamentId }.toSet()
            val allTournaments = tournamentDao.getAllTournaments()
            val unlockedAchievements = achievementDao.getAchievementsForPlayer(playerId).count { it.isUnlocked }
            val completedTutorials = tutorialRepository.observeAllProgress().first().values.count {
                it.status == com.example.domain.tutorial.TutorialStatus.COMPLETED
            }

            val updates = mutableListOf<ChallengeInstanceEntity>()
            val completedBanners = mutableListOf<UnlockedAchievementBanner>()
            val playerName = playerDao.getPlayerById(playerId)?.nickname ?: "Player"

            for (instance in allInstances) {
                val periodMatches = participants.filter { row ->
                    row.completedAtEpochMs in instance.startsAtEpochMs until instance.expiresAtEpochMs
                }
                val periodCompletedTournaments = allTournaments.count { t ->
                    t.status == TournamentStatus.COMPLETED.name &&
                        t.tournamentId in playerParticipations &&
                        (t.completedAtEpochMs ?: t.updatedAtEpochMs) in instance.startsAtEpochMs until instance.expiresAtEpochMs
                }

                val matchesByGame = mutableMapOf<GameId, Int>()
                val winsByGame = mutableMapOf<GameId, Int>()
                val aiWinsByMinDiff = mutableMapOf<AIDifficulty, Int>()
                val winsByRole = mutableMapOf<String, Int>()
                var cleanLongMatches = 0

                periodMatches.forEach { row ->
                    val gId = GameId.fromKey(row.gameId) ?: return@forEach
                    matchesByGame[gId] = (matchesByGame[gId] ?: 0) + 1
                    val won = row.outcome == MatchOutcome.WIN.name
                    if (won) {
                        winsByGame[gId] = (winsByGame[gId] ?: 0) + 1
                        if (row.matchMode == MatchMode.HUMAN_VS_AI.name) {
                            val diff = AIDifficulty.fromStorageKey(row.aiDifficulty) ?: AIDifficulty.EASY
                            val rank = engine.difficultyRank(diff)
                            AIDifficulty.entries.forEach { threshold ->
                                if (rank >= engine.difficultyRank(threshold)) {
                                    aiWinsByMinDiff[threshold] = (aiWinsByMinDiff[threshold] ?: 0) + 1
                                }
                            }
                        }
                        if (gId == GameId.PULI_MEKA) {
                            val winningRole = puliRoleByMatchId[row.matchId]
                            if (winningRole != null) {
                                winsByRole[winningRole] = (winsByRole[winningRole] ?: 0) + 1
                            }
                        }
                    }
                    if (row.moveCount >= 12) {
                        cleanLongMatches++
                    }
                }

                val facts = ChallengeEvaluationFacts(
                    periodStartEpochMs = instance.startsAtEpochMs,
                    periodEndEpochMs = instance.expiresAtEpochMs,
                    completedMatchCount = periodMatches.size,
                    wonMatchCount = periodMatches.count { it.outcome == MatchOutcome.WIN.name },
                    matchesByGame = matchesByGame,
                    winsByGame = winsByGame,
                    aiWinsByMinDifficulty = aiWinsByMinDiff,
                    winsByRoleTag = winsByRole,
                    distinctGamesPlayed = matchesByGame.keys.size,
                    completedTutorialsCount = completedTutorials,
                    completedTournamentsCount = periodCompletedTournaments,
                    unlockedAchievementsCount = unlockedAchievements,
                    cleanLongMatchesCount = cleanLongMatches
                )

                val eval = engine.evaluate(instance, facts, nowEpochMs)
                if (eval.changed) {
                    updates += eval.updated.toEntity(nowEpochMs)
                }
                if (eval.newlyCompleted) {
                    completedBanners += UnlockedAchievementBanner(
                        code = "CHALLENGE_DONE_${eval.updated.challengeId}",
                        title = "Challenge Complete!",
                        description = "${eval.updated.title} — claim ${eval.updated.rewardLabel}.",
                        category = AchievementCategory.COMPETITIVE,
                        iconKey = "streak",
                        playerName = playerName
                    )
                }
            }

            if (updates.isNotEmpty()) {
                challengeDao.upsertChallenges(updates)
            }
            if (completedBanners.isNotEmpty()) {
                achievementUnlockNotifier.notifyUnlocked(completedBanners)
            }
        }
    }

    override suspend fun claimReward(playerId: String, challengeId: String): Result<ChallengeReward> =
        withContext(ioDispatcher) {
            runCatching {
                val now = System.currentTimeMillis()
                val claimedReward = database.withTransaction {
                    val entity = challengeDao.getChallengeById(challengeId)
                        ?: throw IllegalArgumentException("Challenge not found.")
                    require(entity.playerId == playerId) { "Challenge does not belong to active profile." }
                    require(entity.status == ChallengeStatus.COMPLETED.name) {
                        "Complete this challenge before claiming its reward."
                    }
                    val existing = challengeDao.getRewardForChallenge(playerId, challengeId)
                    if (existing != null || entity.rewardClaimed) {
                        throw IllegalStateException("Reward has already been claimed.")
                    }

                    val rewardEntity = ChallengeRewardEntity(
                        rewardId = "rew_${UUID.randomUUID()}",
                        playerId = playerId,
                        challengeId = challengeId,
                        rewardType = entity.rewardType,
                        rewardKey = entity.rewardKey,
                        rewardLabel = entity.rewardLabel,
                        pointsAwarded = entity.pointsValue,
                        claimedAtEpochMs = now
                    )
                    val inserted = challengeDao.insertRewardIgnore(rewardEntity)
                    if (inserted == -1L) {
                        throw IllegalStateException("Reward has already been claimed.")
                    }
                    challengeDao.updateChallenge(entity.copy(rewardClaimed = true))
                    rewardEntity.toDomain()
                }

                val playerName = playerDao.getPlayerById(playerId)?.nickname ?: "Player"
                val banners = achievementRepository.unlockAchievementByCode(
                    playerId = playerId,
                    playerName = playerName,
                    code = "CHALLENGE_FIRST_COMPLETE",
                    unlockedAtEpochMs = now
                )
                achievementUnlockNotifier.notifyUnlocked(banners)
                claimedReward
            }
        }

    private fun ChallengeInstanceEntity.toDomain() = ChallengeInstance(
        challengeId = challengeId,
        definitionId = definitionId,
        playerId = playerId,
        period = ChallengePeriod.fromKey(period),
        periodKey = periodKey,
        gameId = gameId?.let { GameId.fromKey(it) },
        title = title,
        description = description,
        objectiveType = ChallengeObjectiveType.fromKey(objectiveType),
        difficulty = ChallengeDifficulty.fromKey(difficulty),
        aiDifficulty = AIDifficulty.fromStorageKey(aiDifficulty),
        playedRoleTag = playedRoleTag,
        targetCount = targetCount,
        currentProgress = currentProgress,
        pointsValue = pointsValue,
        status = ChallengeStatus.fromKey(status),
        rewardType = ChallengeRewardType.fromKey(rewardType),
        rewardKey = rewardKey,
        rewardLabel = rewardLabel,
        rewardClaimed = rewardClaimed,
        startsAtEpochMs = startsAtEpochMs,
        expiresAtEpochMs = expiresAtEpochMs,
        completedAtEpochMs = completedAtEpochMs
    )

    private fun ChallengeInstance.toEntity(nowEpochMs: Long) = ChallengeInstanceEntity(
        challengeId = challengeId,
        definitionId = definitionId,
        playerId = playerId,
        period = period.name,
        periodKey = periodKey,
        gameId = gameId?.stableKey,
        title = title,
        description = description,
        objectiveType = objectiveType.name,
        difficulty = difficulty.name,
        aiDifficulty = aiDifficulty?.name,
        playedRoleTag = playedRoleTag,
        targetCount = targetCount,
        currentProgress = currentProgress,
        pointsValue = pointsValue,
        status = status.name,
        rewardType = rewardType.name,
        rewardKey = rewardKey,
        rewardLabel = rewardLabel,
        rewardClaimed = rewardClaimed,
        startsAtEpochMs = startsAtEpochMs,
        expiresAtEpochMs = expiresAtEpochMs,
        completedAtEpochMs = completedAtEpochMs,
        createdAtEpochMs = nowEpochMs
    )

    private fun ChallengeRewardEntity.toDomain() = ChallengeReward(
        rewardId = rewardId,
        playerId = playerId,
        challengeId = challengeId,
        rewardType = ChallengeRewardType.fromKey(rewardType),
        rewardKey = rewardKey,
        rewardLabel = rewardLabel,
        pointsAwarded = pointsAwarded,
        claimedAtEpochMs = claimedAtEpochMs
    )
}
