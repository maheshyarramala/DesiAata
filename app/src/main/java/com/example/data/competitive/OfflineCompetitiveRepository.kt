package com.example.data.competitive

import androidx.room.withTransaction
import com.example.core.common.IoDispatcher
import com.example.core.database.DesiAataDatabase
import com.example.core.database.dao.CompetitiveDao
import com.example.core.database.dao.TournamentDao
import com.example.core.database.entity.CompetitiveMatchLinkEntity
import com.example.core.database.entity.SeriesEntity
import com.example.core.database.entity.SeriesMatchEntity
import com.example.core.datastore.PreferencesDataSource
import com.example.core.model.GameId
import com.example.core.model.MatchMode
import com.example.domain.achievements.AchievementCategory
import com.example.domain.achievements.AchievementRepository
import com.example.domain.achievements.AchievementUnlockNotifier
import com.example.domain.achievements.UnlockedAchievementBanner
import com.example.domain.ai.AIDifficulty
import com.example.domain.challenge.ChallengeRepository
import com.example.domain.competitive.CompetitiveLinkType
import com.example.domain.competitive.CompetitiveRepository
import com.example.domain.competitive.LaunchedCompetitiveMatch
import com.example.domain.competitive.QuickMatchPreferences
import com.example.domain.competitive.SeriesEngine
import com.example.domain.competitive.SeriesMatchRecord
import com.example.domain.competitive.SeriesRecord
import com.example.domain.competitive.SeriesResultSubmission
import com.example.domain.competitive.SeriesStatus
import com.example.domain.game.TraditionalMatchRepository
import com.example.domain.game.engine.TraditionalColorToken
import com.example.domain.game.engine.TraditionalMatchConfig
import com.example.domain.game.engine.TraditionalPlayerConfig
import com.example.domain.game.games.pulimeka.PuliMekaEngine
import com.example.domain.game.games.pulimeka.PuliMekaMatchMode
import com.example.domain.game.games.pulimeka.PuliMekaMatchRepository
import com.example.domain.game.games.pulimeka.PuliMekaPlayer
import com.example.domain.game.games.pulimeka.PuliMekaPlayerAssignment
import com.example.domain.game.games.pulimeka.ai.PuliMekaDifficulty
import com.example.domain.player.PlayerRepository
import com.example.domain.tournament.TournamentMatchResultInput
import com.example.domain.tournament.TournamentRepository
import com.example.feature.traditional.TraditionalGameSessionController
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class OfflineCompetitiveRepository @Inject constructor(
    private val database: DesiAataDatabase,
    private val competitiveDao: CompetitiveDao,
    private val tournamentDao: TournamentDao,
    private val tournamentRepository: TournamentRepository,
    private val challengeRepository: ChallengeRepository,
    private val seriesEngine: SeriesEngine,
    private val puliMekaEngine: PuliMekaEngine,
    private val puliMekaMatchRepository: PuliMekaMatchRepository,
    private val traditionalMatchRepository: TraditionalMatchRepository,
    private val sessionController: TraditionalGameSessionController,
    private val playerRepository: PlayerRepository,
    private val preferencesDataSource: PreferencesDataSource,
    private val achievementRepository: AchievementRepository,
    private val achievementUnlockNotifier: AchievementUnlockNotifier,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher
) : CompetitiveRepository {

    override fun observeAllSeries(): Flow<List<SeriesRecord>> =
        competitiveDao.observeAllSeries().map { list -> list.map { it.toDomain() } }

    override fun observeSeries(seriesId: String): Flow<SeriesRecord?> =
        competitiveDao.observeSeriesById(seriesId).map { it?.toDomain() }

    override fun observeSeriesMatches(seriesId: String): Flow<List<SeriesMatchRecord>> =
        competitiveDao.observeMatchesForSeries(seriesId).map { list -> list.map { it.toDomain() } }

    override suspend fun createSeries(
        title: String,
        gameId: GameId,
        rulesetId: String,
        bestOf: Int,
        matchMode: MatchMode,
        aiDifficulty: AIDifficulty?,
        playerAId: String?,
        playerAName: String,
        playerBId: String?,
        playerBName: String
    ): Result<SeriesRecord> = withContext(ioDispatcher) {
        runCatching {
            require(seriesEngine.isValidBestOf(bestOf)) { "Series must be Best of 3, 5, or 7." }
            val now = System.currentTimeMillis()
            val entity = SeriesEntity(
                seriesId = "ser_${UUID.randomUUID()}",
                title = title.trim().ifBlank { "Best of $bestOf" },
                gameId = gameId.stableKey,
                rulesetId = rulesetId,
                bestOf = bestOf,
                matchMode = matchMode.name,
                aiDifficulty = if (matchMode == MatchMode.HUMAN_VS_AI) (aiDifficulty ?: AIDifficulty.MEDIUM).name else null,
                playerAId = playerAId,
                playerAName = playerAName.trim().ifBlank { "Player 1" },
                playerBId = if (matchMode == MatchMode.HUMAN_VS_AI) null else playerBId,
                playerBName = playerBName.trim().ifBlank {
                    if (matchMode == MatchMode.HUMAN_VS_AI) "DesiAata AI" else "Player 2"
                },
                playerBIsAi = matchMode == MatchMode.HUMAN_VS_AI,
                status = SeriesStatus.IN_PROGRESS.name,
                createdAtEpochMs = now,
                updatedAtEpochMs = now
            )
            competitiveDao.insertSeries(entity)
            entity.toDomain()
        }
    }

    override suspend fun launchNextSeriesMatch(seriesId: String): Result<LaunchedCompetitiveMatch> =
        withContext(ioDispatcher) {
            runCatching {
                val series = competitiveDao.getSeriesById(seriesId)?.toDomain()
                    ?: throw IllegalArgumentException("Series not found.")
                require(series.status != SeriesStatus.COMPLETED) { "This series is already complete." }

                val gameMatchId = launchMatchInternal(
                    gameId = series.gameId,
                    rulesetId = series.rulesetId,
                    matchMode = series.matchMode,
                    aiDifficulty = series.aiDifficulty,
                    playerAId = series.playerAId,
                    playerAName = series.playerAName,
                    playerBId = series.playerBId,
                    playerBName = series.playerBName,
                    prefix = "s"
                )
                competitiveDao.upsertMatchLink(
                    CompetitiveMatchLinkEntity(
                        gameMatchId = gameMatchId,
                        gameId = series.gameId.stableKey,
                        linkType = CompetitiveLinkType.SERIES.name,
                        seriesId = seriesId,
                        participantASlotName = series.playerAName,
                        participantBSlotName = series.playerBName,
                        resultProcessed = false,
                        createdAtEpochMs = System.currentTimeMillis()
                    )
                )
                LaunchedCompetitiveMatch(
                    gameIdKey = series.gameId.stableKey,
                    gameMatchId = gameMatchId,
                    linkType = CompetitiveLinkType.SERIES
                )
            }
        }

    override suspend fun deleteSeries(seriesId: String) {
        withContext(ioDispatcher) {
            competitiveDao.deleteSeries(seriesId)
        }
    }

    override suspend fun launchQuickMatch(prefs: QuickMatchPreferences): Result<LaunchedCompetitiveMatch> =
        withContext(ioDispatcher) {
            runCatching {
                saveQuickMatchPreferences(prefs)
                val activePlayer = playerRepository.observeActivePlayer().first()
                val rulesetId = prefs.rulesetId ?: defaultRulesetFor(prefs.gameId)
                val opponentName = if (prefs.matchMode == MatchMode.HUMAN_VS_AI) {
                    if (prefs.gameId == GameId.SNAKES_AND_LADDERS) "Auto Bot"
                    else "DesiAata AI (${prefs.aiDifficulty.displayName})"
                } else {
                    "Guest Player"
                }
                val gameMatchId = launchMatchInternal(
                    gameId = prefs.gameId,
                    rulesetId = rulesetId,
                    matchMode = prefs.matchMode,
                    aiDifficulty = if (prefs.matchMode == MatchMode.HUMAN_VS_AI) prefs.aiDifficulty else null,
                    playerAId = activePlayer.playerId,
                    playerAName = activePlayer.nickname,
                    playerBId = null,
                    playerBName = opponentName,
                    prefix = "q"
                )
                LaunchedCompetitiveMatch(
                    gameIdKey = prefs.gameId.stableKey,
                    gameMatchId = gameMatchId,
                    linkType = CompetitiveLinkType.CHALLENGE
                )
            }
        }

    override suspend fun getQuickMatchPreferences(): QuickMatchPreferences =
        withContext(ioDispatcher) {
            preferencesDataSource.getQuickMatchPreferences()
        }

    override suspend fun saveQuickMatchPreferences(prefs: QuickMatchPreferences) {
        withContext(ioDispatcher) {
            preferencesDataSource.saveQuickMatchPreferences(prefs)
        }
    }

    override suspend fun getMatchLinkLabel(gameMatchId: String): String? =
        withContext(ioDispatcher) {
            val link = competitiveDao.getMatchLink(gameMatchId) ?: return@withContext null
            when (link.linkType) {
                CompetitiveLinkType.TOURNAMENT.name -> "Tournament Match"
                CompetitiveLinkType.SERIES.name -> "Series Match"
                CompetitiveLinkType.CHALLENGE.name -> "Challenge Match"
                else -> null
            }
        }

    override suspend fun onRealMatchCompleted(
        gameMatchId: String,
        gameId: GameId,
        winnerSeatIndex: Int?,
        winnerName: String?,
        isDraw: Boolean,
        isPracticeMode: Boolean,
        moveCount: Int,
        durationMs: Long,
        participatingPlayerIds: List<String>,
        completedAtEpochMs: Long
    ) {
        if (isPracticeMode) return // Strictly isolate Practice mode from all competitive progression.

        withContext(ioDispatcher) {
            val link = competitiveDao.getMatchLink(gameMatchId)
            if (link != null && !link.resultProcessed) {
                when (link.linkType) {
                    CompetitiveLinkType.TOURNAMENT.name -> {
                        val tMatchId = link.tournamentMatchId
                        if (tMatchId != null) {
                            val matchEntity = tournamentDao.getMatchById(tMatchId)
                            val snapshot = matchEntity?.let { tournamentRepository.getTournamentSnapshot(it.tournamentId) }
                            if (matchEntity != null && snapshot != null) {
                                val winnerParticipantId = if (isDraw) {
                                    null
                                } else {
                                    val pA = matchEntity.participantAId?.let { snapshot.participantById[it] }
                                    val pB = matchEntity.participantBId?.let { snapshot.participantById[it] }
                                    when {
                                        winnerName != null && pA?.displayName.equals(winnerName, ignoreCase = true) -> pA?.participantId
                                        winnerName != null && pB?.displayName.equals(winnerName, ignoreCase = true) -> pB?.participantId
                                        winnerSeatIndex == 0 -> pA?.participantId
                                        winnerSeatIndex == 1 -> pB?.participantId
                                        else -> null
                                    }
                                }
                                tournamentRepository.applyMatchResult(
                                    TournamentMatchResultInput(
                                        tournamentMatchId = tMatchId,
                                        winnerParticipantId = winnerParticipantId,
                                        isDraw = isDraw,
                                        moveCount = moveCount,
                                        durationMs = durationMs,
                                        summaryNote = if (isDraw) "Draw — rematch required" else winnerName?.let { "$it won ($moveCount moves)" },
                                        linkedGameMatchId = gameMatchId,
                                        completedAtEpochMs = completedAtEpochMs
                                    )
                                )
                            }
                        }
                        competitiveDao.markMatchLinkProcessed(gameMatchId)
                    }

                    CompetitiveLinkType.SERIES.name -> {
                        val seriesId = link.seriesId
                        if (seriesId != null) {
                            val outcome = database.withTransaction {
                                val seriesEntity = competitiveDao.getSeriesById(seriesId) ?: return@withTransaction null
                                val series = seriesEntity.toDomain()
                                val existingMatches = competitiveDao.getMatchesForSeries(seriesId).map { it.toDomain() }
                                val slot = if (isDraw) {
                                    null
                                } else {
                                    when {
                                        winnerName != null && winnerName.equals(series.playerAName, ignoreCase = true) -> "A"
                                        winnerName != null && winnerName.equals(series.playerBName, ignoreCase = true) -> "B"
                                        winnerSeatIndex == 0 -> "A"
                                        winnerSeatIndex == 1 -> "B"
                                        else -> null
                                    }
                                }
                                val eval = seriesEngine.applyResult(
                                    series = series,
                                    existingMatches = existingMatches,
                                    submission = SeriesResultSubmission(
                                        seriesId = seriesId,
                                        linkedGameMatchId = gameMatchId,
                                        winnerSlot = slot,
                                        isDraw = isDraw,
                                        moveCount = moveCount,
                                        completedAtEpochMs = completedAtEpochMs
                                    )
                                )
                                if (!eval.duplicateIgnored && eval.recordedMatch != null) {
                                    competitiveDao.insertSeriesMatchIgnore(eval.recordedMatch.toEntity())
                                    competitiveDao.updateSeries(eval.series.toEntity())
                                }
                                competitiveDao.markMatchLinkProcessed(gameMatchId)
                                eval
                            }

                            if (outcome != null && outcome.seriesJustCompleted) {
                                val champName = outcome.series.winnerName ?: "Winner"
                                val banners = mutableListOf(
                                    UnlockedAchievementBanner(
                                        code = "SERIES_WIN_${outcome.series.seriesId}",
                                        title = "Series Winner: $champName",
                                        description = "${outcome.series.title} (${outcome.series.playerAWins}-${outcome.series.playerBWins})",
                                        category = AchievementCategory.COMPETITIVE,
                                        iconKey = "flame",
                                        playerName = champName
                                    )
                                )
                                val winnerPlayerId = if (outcome.series.winnerSlot == "A") {
                                    outcome.series.playerAId
                                } else {
                                    outcome.series.playerBId
                                }
                                if (winnerPlayerId != null) {
                                    banners += achievementRepository.unlockAchievementByCode(
                                        playerId = winnerPlayerId,
                                        playerName = champName,
                                        code = "SERIES_CHAMPION",
                                        unlockedAtEpochMs = completedAtEpochMs
                                    )
                                }
                                achievementUnlockNotifier.notifyUnlocked(banners)
                            }
                        }
                    }

                    else -> competitiveDao.markMatchLinkProcessed(gameMatchId)
                }
            }

            // Refresh daily, weekly & special challenges from real persisted match events
            participatingPlayerIds.distinct().forEach { pid ->
                challengeRepository.ensureAndRefreshChallenges(pid, completedAtEpochMs)
            }
        }
    }

    private suspend fun launchMatchInternal(
        gameId: GameId,
        rulesetId: String,
        matchMode: MatchMode,
        aiDifficulty: AIDifficulty?,
        playerAId: String?,
        playerAName: String,
        playerBId: String?,
        playerBName: String,
        prefix: String
    ): String {
        val now = System.currentTimeMillis()
        val isAi = matchMode == MatchMode.HUMAN_VS_AI
        val effDiff = if (isAi) (aiDifficulty ?: AIDifficulty.MEDIUM) else null

        return if (gameId == GameId.PULI_MEKA) {
            puliMekaMatchRepository.ensureRulesetsSeeded()
            val ruleset = puliMekaMatchRepository.getRuleset(rulesetId)
            val newId = "pm_${prefix}_${UUID.randomUUID()}"
            val state = puliMekaEngine.initializeGame(newId, ruleset, nowEpochMs = now)
            val pmDiff = effDiff?.let { d -> PuliMekaDifficulty.entries.firstOrNull { it.name == d.name } }
            val assignment = PuliMekaPlayerAssignment(
                tigerPlayerName = playerBName,
                goatPlayerName = playerAName,
                tigerPlayerId = if (isAi) null else playerBId,
                goatPlayerId = playerAId,
                isPracticeMode = false,
                matchMode = if (isAi) PuliMekaMatchMode.HUMAN_VS_AI else PuliMekaMatchMode.HUMAN_VS_HUMAN,
                humanRole = PuliMekaPlayer.GOAT,
                aiDifficulty = pmDiff
            )
            puliMekaMatchRepository.saveMatchSnapshot(state, assignment)
            newId
        } else {
            val newId = "${gameId.stableKey.lowercase()}_${prefix}_${UUID.randomUUID()}"
            val players = listOf(
                TraditionalPlayerConfig(
                    seatIndex = 0,
                    displayName = playerAName,
                    colorToken = TraditionalColorToken.AMBER_GOLD,
                    isAi = false,
                    playerId = playerAId
                ),
                TraditionalPlayerConfig(
                    seatIndex = 1,
                    displayName = playerBName,
                    colorToken = TraditionalColorToken.TERRACOTTA,
                    isAi = isAi,
                    playerId = if (isAi) null else playerBId
                )
            )
            val config = TraditionalMatchConfig(
                isPracticeMode = false,
                players = players,
                matchMode = matchMode,
                aiDifficulty = effDiff?.name
            )
            val snap = sessionController.initializeSession(
                gameId = gameId,
                matchId = newId,
                rulesetId = rulesetId,
                matchConfig = config
            )
            traditionalMatchRepository.saveMatchSnapshot(
                sessionController.toSavedMatch(snap, moves = emptyList(), isPaused = false)
            )
            newId
        }
    }

    private fun defaultRulesetFor(gameId: GameId): String =
        if (gameId == GameId.PULI_MEKA) "classic_3_vs_15"
        else sessionController.getAvailableRulesets(gameId).firstOrNull()?.rulesetId.orEmpty()

    private fun SeriesEntity.toDomain() = SeriesRecord(
        seriesId = seriesId,
        title = title,
        gameId = GameId.fromKey(gameId) ?: GameId.PULI_MEKA,
        rulesetId = rulesetId,
        bestOf = bestOf,
        matchMode = MatchMode.entries.firstOrNull { it.name == matchMode } ?: MatchMode.HUMAN_VS_HUMAN,
        aiDifficulty = AIDifficulty.fromStorageKey(aiDifficulty),
        playerAId = playerAId,
        playerAName = playerAName,
        playerBId = playerBId,
        playerBName = playerBName,
        playerBIsAi = playerBIsAi,
        playerAWins = playerAWins,
        playerBWins = playerBWins,
        draws = draws,
        status = SeriesStatus.fromKey(status),
        winnerSlot = winnerSlot,
        winnerName = winnerName,
        createdAtEpochMs = createdAtEpochMs,
        updatedAtEpochMs = updatedAtEpochMs,
        completedAtEpochMs = completedAtEpochMs
    )

    private fun SeriesRecord.toEntity() = SeriesEntity(
        seriesId = seriesId,
        title = title,
        gameId = gameId.stableKey,
        rulesetId = rulesetId,
        bestOf = bestOf,
        matchMode = matchMode.name,
        aiDifficulty = aiDifficulty?.name,
        playerAId = playerAId,
        playerAName = playerAName,
        playerBId = playerBId,
        playerBName = playerBName,
        playerBIsAi = playerBIsAi,
        playerAWins = playerAWins,
        playerBWins = playerBWins,
        draws = draws,
        status = status.name,
        winnerSlot = winnerSlot,
        winnerName = winnerName,
        createdAtEpochMs = createdAtEpochMs,
        updatedAtEpochMs = updatedAtEpochMs,
        completedAtEpochMs = completedAtEpochMs
    )

    private fun SeriesMatchEntity.toDomain() = SeriesMatchRecord(
        seriesMatchId = seriesMatchId,
        seriesId = seriesId,
        gameNumber = gameNumber,
        linkedGameMatchId = linkedGameMatchId,
        winnerSlot = winnerSlot,
        isDraw = isDraw,
        moveCount = moveCount,
        completedAtEpochMs = completedAtEpochMs
    )

    private fun SeriesMatchRecord.toEntity() = SeriesMatchEntity(
        seriesMatchId = seriesMatchId,
        seriesId = seriesId,
        gameNumber = gameNumber,
        linkedGameMatchId = linkedGameMatchId,
        winnerSlot = winnerSlot,
        isDraw = isDraw,
        moveCount = moveCount,
        completedAtEpochMs = completedAtEpochMs
    )
}
