package com.example.data.game

import com.example.core.common.IoDispatcher
import com.example.core.database.dao.TraditionalMatchDao
import com.example.core.database.entity.MatchParticipantEntity
import com.example.core.database.entity.TraditionalMatchEntity
import com.example.core.database.entity.TraditionalMatchWithMoves
import com.example.core.database.entity.TraditionalMoveEntity
import com.example.core.model.GameId
import com.example.core.model.MatchMode
import com.example.core.model.MatchOutcome
import com.example.core.model.MatchRecord
import com.example.domain.achievements.MatchCompletionContext
import com.example.domain.ai.AIDifficulty
import com.example.domain.game.GameRepository
import com.example.domain.game.TraditionalGameStatsSummary
import com.example.domain.game.TraditionalMatchRepository
import com.example.domain.game.TraditionalMoveRecord
import com.example.domain.game.TraditionalSavedMatch
import com.example.domain.game.engine.TraditionalMatchConfig
import com.example.domain.game.engine.TraditionalMatchStatus
import com.example.domain.player.PlayerRepository
import com.example.domain.statistics.MatchSourceType
import com.example.domain.statistics.ParticipantMatchCompletionRequest
import com.example.domain.statistics.StatisticsRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class OfflineTraditionalMatchRepository @Inject constructor(
    private val traditionalMatchDao: TraditionalMatchDao,
    private val gameRepository: GameRepository,
    private val playerRepository: PlayerRepository,
    private val statisticsRepository: StatisticsRepository,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher
) : TraditionalMatchRepository {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    override fun observeLatestActiveMatch(): Flow<TraditionalSavedMatch?> =
        traditionalMatchDao.observeLatestActiveMatch().map { it?.toDomainOrNull() }

    override fun observeActiveMatchForGame(gameId: GameId): Flow<TraditionalSavedMatch?> =
        traditionalMatchDao.observeActiveMatchForGame(gameId.stableKey).map { it?.toDomainOrNull() }

    override suspend fun getActiveMatchForGame(gameId: GameId): TraditionalSavedMatch? =
        withContext(ioDispatcher) {
            traditionalMatchDao.getActiveMatchForGame(gameId.stableKey)?.toDomainOrNull()
        }

    override suspend fun getMatchById(matchId: String): TraditionalSavedMatch? =
        withContext(ioDispatcher) {
            traditionalMatchDao.getMatchWithMoves(matchId)?.toDomainOrNull()
        }

    override fun observeMatchById(matchId: String): Flow<TraditionalSavedMatch?> =
        traditionalMatchDao.observeMatchWithMoves(matchId).map { it?.toDomainOrNull() }

    override fun observeGameStatistics(gameId: GameId): Flow<TraditionalGameStatsSummary> =
        traditionalMatchDao.observeCompletedMatchesForGame(gameId.stableKey).map { rows ->
            val savedMatches = rows.mapNotNull { it.toDomainOrNull() }
            if (savedMatches.isEmpty()) {
                return@map TraditionalGameStatsSummary(gameId = gameId)
            }
            val total = savedMatches.size
            val draws = savedMatches.count { it.winnerSeatIndex == null }
            val totalCaptures = savedMatches.sumOf { it.captureCount }
            val avgDuration = savedMatches.map { match ->
                ((match.completedAtEpochMs ?: match.updatedAtEpochMs) - match.startedAtEpochMs).coerceAtLeast(0L)
            }.average().toLong()
            val avgMoves = savedMatches.map { it.moveCount }.average().toFloat()

            TraditionalGameStatsSummary(
                gameId = gameId,
                matchesPlayed = total,
                humanVsHumanMatches = savedMatches.count { it.matchMode == MatchMode.HUMAN_VS_HUMAN },
                humanVsAiMatches = savedMatches.count { it.matchMode == MatchMode.HUMAN_VS_AI },
                draws = draws,
                totalCaptures = totalCaptures,
                averageDurationMs = avgDuration,
                averageMovesPerMatch = avgMoves,
                recentCompletedMatches = savedMatches.take(10)
            )
        }

    override suspend fun saveMatchSnapshot(savedMatch: TraditionalSavedMatch) {
        withContext(ioDispatcher) {
            traditionalMatchDao.saveMatchWithMoves(
                match = savedMatch.toEntity(),
                moves = savedMatch.moves.sortedBy { it.moveNumber }.map { it.toEntity(savedMatch.matchId) }
            )
        }
    }

    override suspend fun recordCompletedMatch(savedMatch: TraditionalSavedMatch) {
        withContext(ioDispatcher) {
            saveMatchSnapshot(savedMatch)
            if (savedMatch.matchStatus != TraditionalMatchStatus.COMPLETED) return@withContext
            if (savedMatch.matchConfig.isPracticeMode) return@withContext

            gameRepository.ensureCatalogSeeded()
            playerRepository.ensureDefaultPlayerExists()
            val activePlayer = playerRepository.observeActivePlayer().first()

            val endMs = savedMatch.completedAtEpochMs ?: savedMatch.updatedAtEpochMs
            val durationMs = (endMs - savedMatch.startedAtEpochMs).coerceAtLeast(1_000L)
            val resolvedDifficulty: AIDifficulty? = savedMatch.aiDifficulty
                ?: AIDifficulty.fromStorageKey(savedMatch.matchConfig.aiDifficulty)
            val humanPlayers = savedMatch.matchConfig.players.filter { !it.isAi }
            val anyExplicitIds = humanPlayers.any { it.playerId != null }

            fun outcomeForSeat(seatIndex: Int): MatchOutcome = when {
                savedMatch.winnerSeatIndex == null -> MatchOutcome.DRAW
                savedMatch.winnerSeatIndex == seatIndex -> MatchOutcome.WIN
                else -> MatchOutcome.LOSS
            }

            val participants = savedMatch.matchConfig.players.map { seat ->
                val resolvedPlayerId = when {
                    seat.isAi -> null
                    seat.playerId != null -> seat.playerId
                    !anyExplicitIds && seat.displayName.equals(activePlayer.nickname, ignoreCase = true) ->
                        activePlayer.playerId
                    !anyExplicitIds && seat.seatIndex == humanPlayers.firstOrNull()?.seatIndex ->
                        activePlayer.playerId
                    else -> null
                }
                MatchParticipantEntity(
                    matchId = savedMatch.matchId,
                    seatIndex = seat.seatIndex,
                    playerId = resolvedPlayerId,
                    displayName = seat.displayName,
                    gameId = savedMatch.gameId.stableKey,
                    isAi = seat.isAi,
                    outcome = outcomeForSeat(seat.seatIndex).name,
                    matchMode = savedMatch.matchMode.name,
                    aiDifficulty = resolvedDifficulty?.name,
                    sourceType = MatchSourceType.TRADITIONAL.name,
                    moveCount = savedMatch.moveCount,
                    captureCount = savedMatch.captureCount,
                    durationMs = durationMs,
                    rulesetId = savedMatch.rulesetId,
                    rulesetVersion = savedMatch.rulesetVersion,
                    startedAtEpochMs = savedMatch.startedAtEpochMs,
                    completedAtEpochMs = endMs
                )
            }

            val primaryParticipant = participants.firstOrNull { !it.isAi && it.playerId != null }
            val primaryPlayerId = primaryParticipant?.playerId ?: activePlayer.playerId
            val primarySeatIndex = primaryParticipant?.seatIndex ?: humanPlayers.firstOrNull()?.seatIndex ?: 0
            val primaryOutcome = outcomeForSeat(primarySeatIndex)

            val achievementContexts = participants
                .filter { !it.isAi && it.playerId != null }
                .distinctBy { it.playerId }
                .map { participant ->
                    MatchCompletionContext(
                        matchId = savedMatch.matchId,
                        gameId = savedMatch.gameId,
                        playerId = participant.playerId!!,
                        playerName = participant.displayName,
                        outcome = outcomeForSeat(participant.seatIndex),
                        matchMode = savedMatch.matchMode,
                        aiDifficulty = resolvedDifficulty,
                        isPracticeMode = savedMatch.matchConfig.isPracticeMode,
                        isReplay = false,
                        playedRoleTag = "SEAT_${participant.seatIndex}",
                        moveCount = savedMatch.moveCount,
                        captureCount = savedMatch.captureCount,
                        durationMs = durationMs,
                        rulesetId = savedMatch.rulesetId,
                        completedAtEpochMs = endMs
                    )
                }

            statisticsRepository.recordParticipantMatch(
                ParticipantMatchCompletionRequest(
                    primaryMatch = MatchRecord(
                        matchId = savedMatch.matchId,
                        gameId = savedMatch.gameId,
                        playerId = primaryPlayerId,
                        startTimeEpochMs = savedMatch.startedAtEpochMs,
                        endTimeEpochMs = endMs,
                        durationMs = durationMs,
                        playerCount = savedMatch.matchConfig.players.size,
                        outcome = primaryOutcome,
                        winnerId = savedMatch.winnerName,
                        moveCount = savedMatch.moveCount,
                        gameEngineVersion = savedMatch.rulesetVersion,
                        matchMode = savedMatch.matchMode,
                        aiDifficulty = resolvedDifficulty?.name
                    ),
                    participants = participants,
                    achievementContexts = achievementContexts
                )
            )
        }
    }

    override suspend fun deleteMatch(matchId: String) {
        withContext(ioDispatcher) {
            traditionalMatchDao.deleteMatch(matchId)
        }
    }

    private fun TraditionalSavedMatch.toEntity(): TraditionalMatchEntity = TraditionalMatchEntity(
        matchId = matchId,
        gameId = gameId.stableKey,
        rulesetId = rulesetId,
        rulesetVersion = rulesetVersion,
        playerCount = matchConfig.players.size,
        serializedPlayersJson = json.encodeToString(matchConfig),
        serializedRulesetJson = serializedRulesetJson,
        serializedStateJson = serializedStateJson,
        isPracticeMode = matchConfig.isPracticeMode,
        matchMode = matchMode.name,
        aiDifficulty = aiDifficulty?.name ?: matchConfig.aiDifficulty,
        currentPlayerIndex = currentPlayerIndex,
        currentPlayerName = currentPlayerName,
        currentPhase = currentPhase,
        lastRollSummary = lastRollSummary,
        moveCount = moveCount,
        captureCount = captureCount,
        matchStatus = matchStatus.name,
        winnerSeatIndex = winnerSeatIndex,
        winnerName = winnerName,
        winnerReason = winnerReason,
        startedAtEpochMs = startedAtEpochMs,
        updatedAtEpochMs = updatedAtEpochMs,
        completedAtEpochMs = completedAtEpochMs
    )

    private fun TraditionalMoveRecord.toEntity(matchId: String): TraditionalMoveEntity =
        TraditionalMoveEntity(
            matchId = matchId,
            moveNumber = moveNumber,
            turnNumber = turnNumber,
            seatIndex = seatIndex,
            playerName = playerName,
            actionType = actionType,
            actionSummary = actionSummary,
            rollSummary = rollSummary,
            serializedMoveJson = serializedMoveJson,
            timestampEpochMs = timestampEpochMs
        )

    private fun TraditionalMatchWithMoves.toDomainOrNull(): TraditionalSavedMatch? {
        val parsedGameId = GameId.fromKey(match.gameId) ?: return null
        val parsedConfig = runCatching {
            json.decodeFromString<TraditionalMatchConfig>(match.serializedPlayersJson)
        }.getOrNull() ?: return null
        val parsedStatus = TraditionalMatchStatus.entries.firstOrNull { it.name == match.matchStatus }
            ?: TraditionalMatchStatus.IN_PROGRESS
        val parsedMode = MatchMode.entries.firstOrNull { it.name == match.matchMode }
            ?: MatchMode.HUMAN_VS_HUMAN
        val parsedDifficulty = AIDifficulty.fromStorageKey(match.aiDifficulty)
            ?: AIDifficulty.fromStorageKey(parsedConfig.aiDifficulty)

        val domainMoves = moves.sortedBy { it.moveNumber }.map { move ->
            TraditionalMoveRecord(
                moveNumber = move.moveNumber,
                turnNumber = move.turnNumber,
                seatIndex = move.seatIndex,
                playerName = move.playerName,
                actionType = move.actionType,
                actionSummary = move.actionSummary,
                rollSummary = move.rollSummary,
                serializedMoveJson = move.serializedMoveJson,
                timestampEpochMs = move.timestampEpochMs
            )
        }

        return TraditionalSavedMatch(
            matchId = match.matchId,
            gameId = parsedGameId,
            rulesetId = match.rulesetId,
            rulesetVersion = match.rulesetVersion,
            serializedRulesetJson = match.serializedRulesetJson,
            serializedStateJson = match.serializedStateJson,
            matchConfig = parsedConfig,
            matchMode = parsedMode,
            aiDifficulty = parsedDifficulty,
            currentPlayerIndex = match.currentPlayerIndex,
            currentPlayerName = match.currentPlayerName,
            currentPhase = match.currentPhase,
            lastRollSummary = match.lastRollSummary,
            moveCount = match.moveCount,
            captureCount = match.captureCount,
            matchStatus = parsedStatus,
            winnerSeatIndex = match.winnerSeatIndex,
            winnerName = match.winnerName,
            winnerReason = match.winnerReason,
            startedAtEpochMs = match.startedAtEpochMs,
            updatedAtEpochMs = match.updatedAtEpochMs,
            completedAtEpochMs = match.completedAtEpochMs,
            moves = domainMoves
        )
    }
}
