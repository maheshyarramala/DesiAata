package com.example.data.pulimeka

import com.example.core.common.IoDispatcher
import com.example.core.database.dao.PuliMekaDao
import com.example.core.database.entity.MatchParticipantEntity
import com.example.core.database.entity.PuliMekaMatchEntity
import com.example.core.database.entity.PuliMekaMatchWithMoves
import com.example.core.database.entity.PuliMekaMoveEntity
import com.example.core.database.entity.PuliMekaRulesetEntity
import com.example.core.model.GameId
import com.example.core.model.MatchMode
import com.example.core.model.MatchOutcome
import com.example.core.model.MatchRecord
import com.example.domain.achievements.MatchCompletionContext
import com.example.domain.ai.AIDifficulty
import com.example.domain.game.GameRepository
import com.example.domain.game.games.pulimeka.PuliMekaGameState
import com.example.domain.game.games.pulimeka.PuliMekaMatchMode
import com.example.domain.game.games.pulimeka.PuliMekaMatchRepository
import com.example.domain.game.games.pulimeka.PuliMekaMatchStatus
import com.example.domain.game.games.pulimeka.PuliMekaMove
import com.example.domain.game.games.pulimeka.PuliMekaMoveType
import com.example.domain.game.games.pulimeka.PuliMekaPieceType
import com.example.domain.game.games.pulimeka.PuliMekaPlayer
import com.example.domain.game.games.pulimeka.PuliMekaPlayerAssignment
import com.example.domain.game.games.pulimeka.PuliMekaRuleset
import com.example.domain.game.games.pulimeka.PuliMekaRulesetCatalog
import com.example.domain.game.games.pulimeka.PuliMekaSavedMatch
import com.example.domain.game.games.pulimeka.PuliMekaStatsSummary
import com.example.domain.game.games.pulimeka.PuliMekaWinner
import com.example.domain.game.games.pulimeka.ai.PuliMekaDifficulty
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
class OfflinePuliMekaMatchRepository @Inject constructor(
    private val puliMekaDao: PuliMekaDao,
    private val gameRepository: GameRepository,
    private val playerRepository: PlayerRepository,
    private val statisticsRepository: StatisticsRepository,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher
) : PuliMekaMatchRepository {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    override suspend fun ensureRulesetsSeeded() {
        withContext(ioDispatcher) {
            val entities = PuliMekaRulesetCatalog.ALL_RULESETS.map { ruleset ->
                PuliMekaRulesetEntity(
                    rulesetId = ruleset.rulesetId,
                    version = ruleset.version,
                    displayName = ruleset.displayName,
                    description = ruleset.description,
                    topologyId = ruleset.topologyId,
                    totalGoats = ruleset.totalGoats,
                    captureThreshold = ruleset.captureThreshold,
                    serializedRulesetJson = json.encodeToString(ruleset)
                )
            }
            puliMekaDao.upsertRulesets(entities)
        }
    }

    override fun observeRulesets(): Flow<List<PuliMekaRuleset>> =
        puliMekaDao.observeRulesets().map { entities ->
            if (entities.isEmpty()) {
                PuliMekaRulesetCatalog.ALL_RULESETS
            } else {
                entities.mapNotNull { entity ->
                    runCatching {
                        json.decodeFromString<PuliMekaRuleset>(entity.serializedRulesetJson)
                    }.getOrNull()
                }.ifEmpty { PuliMekaRulesetCatalog.ALL_RULESETS }
            }
        }

    override suspend fun getRuleset(rulesetId: String): PuliMekaRuleset =
        withContext(ioDispatcher) {
            ensureRulesetsSeeded()
            val entity = puliMekaDao.getRulesetById(rulesetId)
            entity?.let {
                runCatching { json.decodeFromString<PuliMekaRuleset>(it.serializedRulesetJson) }.getOrNull()
            } ?: PuliMekaRulesetCatalog.getById(rulesetId)
        }

    override fun observeActiveMatch(): Flow<PuliMekaSavedMatch?> =
        puliMekaDao.observeActiveMatch().map { it?.toSavedMatchOrNull() }

    override suspend fun getActiveMatch(): PuliMekaSavedMatch? =
        withContext(ioDispatcher) {
            puliMekaDao.getActiveMatch()?.toSavedMatchOrNull()
        }

    override suspend fun getMatchById(matchId: String): PuliMekaSavedMatch? =
        withContext(ioDispatcher) {
            puliMekaDao.getMatchWithMoves(matchId)?.toSavedMatchOrNull()
        }

    override fun observeMatchById(matchId: String): Flow<PuliMekaSavedMatch?> =
        puliMekaDao.observeMatchWithMoves(matchId).map { it?.toSavedMatchOrNull() }

    override fun observePuliMekaStatistics(): Flow<PuliMekaStatsSummary> =
        puliMekaDao.observeCompletedMatches().map { completedRows ->
            val savedMatches = completedRows.mapNotNull { it.toSavedMatchOrNull() }
            if (savedMatches.isEmpty()) {
                return@map PuliMekaStatsSummary()
            }

            val total = savedMatches.size
            val hvhMatches = savedMatches.count { !it.assignment.isAiMatch }
            val hvAiMatches = savedMatches.count { it.assignment.isAiMatch }
            val humanAiWins = savedMatches.count {
                it.assignment.isAiMatch &&
                    (it.state.winner as? PuliMekaWinner.PlayerVictory)?.winner == it.assignment.humanRole
            }
            val humanAiLosses = savedMatches.count {
                it.assignment.isAiMatch &&
                    (it.state.winner as? PuliMekaWinner.PlayerVictory)?.winner == it.assignment.aiRole
            }
            val tigerWins = savedMatches.count {
                (it.state.winner as? PuliMekaWinner.PlayerVictory)?.winner == PuliMekaPlayer.TIGER
            }
            val goatWins = savedMatches.count {
                (it.state.winner as? PuliMekaWinner.PlayerVictory)?.winner == PuliMekaPlayer.GOAT
            }
            val draws = savedMatches.count { it.state.winner is PuliMekaWinner.Draw }
            val totalCaptures = savedMatches.sumOf { it.state.capturedGoatCount }
            val avgDuration = savedMatches.map { match ->
                (match.state.updatedAtEpochMs - match.state.createdAtEpochMs).coerceAtLeast(0L)
            }.average().toLong()
            val avgMoves = savedMatches.map { it.state.moveCount }.average().toFloat()

            PuliMekaStatsSummary(
                matchesPlayed = total,
                humanVsHumanMatches = hvhMatches,
                humanVsAiMatches = hvAiMatches,
                humanAiWins = humanAiWins,
                humanAiLosses = humanAiLosses,
                tigerVictories = tigerWins,
                goatVictories = goatWins,
                draws = draws,
                tigerWinPercentage = (tigerWins.toFloat() / total.toFloat()) * 100f,
                goatWinPercentage = (goatWins.toFloat() / total.toFloat()) * 100f,
                totalCaptures = totalCaptures,
                averageDurationMs = avgDuration,
                averageMovesPerMatch = avgMoves,
                recentCompletedMatches = savedMatches.take(10)
            )
        }

    override suspend fun saveMatchSnapshot(
        state: PuliMekaGameState,
        assignment: PuliMekaPlayerAssignment
    ) {
        withContext(ioDispatcher) {
            ensureRulesetsSeeded()
            val entity = state.toEntity(assignment)
            val moveEntities = state.moveHistory.sortedBy { it.moveNumber }.map { move ->
                move.toEntity(state.matchId)
            }
            puliMekaDao.saveMatchWithMoves(entity, moveEntities)
        }
    }

    override suspend fun recordCompletedMatch(
        state: PuliMekaGameState,
        assignment: PuliMekaPlayerAssignment
    ) {
        withContext(ioDispatcher) {
            saveMatchSnapshot(state, assignment)

            if (state.matchStatus != PuliMekaMatchStatus.COMPLETED) return@withContext
            if (assignment.isPracticeMode) return@withContext

            gameRepository.ensureCatalogSeeded()
            playerRepository.ensureDefaultPlayerExists()
            val activePlayer = playerRepository.observeActivePlayer().first()

            val durationMs = (state.updatedAtEpochMs - state.createdAtEpochMs).coerceAtLeast(1_000L)
            val recordMode = if (assignment.isAiMatch) MatchMode.HUMAN_VS_AI else MatchMode.HUMAN_VS_HUMAN
            val aiDiff = assignment.aiDifficulty?.let { AIDifficulty.fromPuliMekaDifficulty(it) }

            fun outcomeForRole(role: PuliMekaPlayer): MatchOutcome = when (val winner = state.winner) {
                is PuliMekaWinner.Draw, null -> MatchOutcome.DRAW
                is PuliMekaWinner.PlayerVictory -> if (winner.winner == role) MatchOutcome.WIN else MatchOutcome.LOSS
            }

            val explicitTigerId = assignment.tigerPlayerId
            val explicitGoatId = assignment.goatPlayerId
            val fallbackPrimaryRole = when {
                assignment.isAiMatch -> assignment.humanRole
                explicitTigerId != null -> PuliMekaPlayer.TIGER
                explicitGoatId != null -> PuliMekaPlayer.GOAT
                activePlayer.nickname.equals(assignment.goatPlayerName, ignoreCase = true) -> PuliMekaPlayer.GOAT
                else -> PuliMekaPlayer.TIGER
            }

            val resolvedTigerId = when {
                assignment.isAiTurn(PuliMekaPlayer.TIGER) -> null
                explicitTigerId != null -> explicitTigerId
                fallbackPrimaryRole == PuliMekaPlayer.TIGER -> activePlayer.playerId
                else -> null
            }
            val resolvedGoatId = when {
                assignment.isAiTurn(PuliMekaPlayer.GOAT) -> null
                explicitGoatId != null -> explicitGoatId
                fallbackPrimaryRole == PuliMekaPlayer.GOAT -> activePlayer.playerId
                else -> null
            }

            val participants = listOf(
                MatchParticipantEntity(
                    matchId = state.matchId,
                    seatIndex = 0,
                    playerId = resolvedTigerId,
                    displayName = assignment.tigerPlayerName,
                    gameId = GameId.PULI_MEKA.stableKey,
                    isAi = assignment.isAiTurn(PuliMekaPlayer.TIGER),
                    outcome = outcomeForRole(PuliMekaPlayer.TIGER).name,
                    matchMode = recordMode.name,
                    aiDifficulty = aiDiff?.name,
                    sourceType = MatchSourceType.PULI_MEKA.name,
                    moveCount = state.moveCount,
                    captureCount = state.capturedGoatCount,
                    durationMs = durationMs,
                    rulesetId = state.rulesetId,
                    rulesetVersion = state.rulesetVersion,
                    startedAtEpochMs = state.createdAtEpochMs,
                    completedAtEpochMs = state.updatedAtEpochMs
                ),
                MatchParticipantEntity(
                    matchId = state.matchId,
                    seatIndex = 1,
                    playerId = resolvedGoatId,
                    displayName = assignment.goatPlayerName,
                    gameId = GameId.PULI_MEKA.stableKey,
                    isAi = assignment.isAiTurn(PuliMekaPlayer.GOAT),
                    outcome = outcomeForRole(PuliMekaPlayer.GOAT).name,
                    matchMode = recordMode.name,
                    aiDifficulty = aiDiff?.name,
                    sourceType = MatchSourceType.PULI_MEKA.name,
                    moveCount = state.moveCount,
                    captureCount = state.capturedGoatCount,
                    durationMs = durationMs,
                    rulesetId = state.rulesetId,
                    rulesetVersion = state.rulesetVersion,
                    startedAtEpochMs = state.createdAtEpochMs,
                    completedAtEpochMs = state.updatedAtEpochMs
                )
            )

            val primaryPlayerId = resolvedTigerId ?: resolvedGoatId ?: activePlayer.playerId
            val primaryRole = if (primaryPlayerId == resolvedGoatId && resolvedTigerId != primaryPlayerId) {
                PuliMekaPlayer.GOAT
            } else {
                fallbackPrimaryRole
            }
            val primaryOutcome = outcomeForRole(primaryRole)
            val winnerName = when (val winner = state.winner) {
                is PuliMekaWinner.PlayerVictory -> assignment.nameFor(winner.winner)
                is PuliMekaWinner.Draw, null -> null
            }

            val achievementContexts = participants
                .filter { !it.isAi && it.playerId != null }
                .distinctBy { it.playerId }
                .map { participant ->
                    val role = if (participant.seatIndex == 0) PuliMekaPlayer.TIGER else PuliMekaPlayer.GOAT
                    MatchCompletionContext(
                        matchId = state.matchId,
                        gameId = GameId.PULI_MEKA,
                        playerId = participant.playerId!!,
                        playerName = participant.displayName,
                        outcome = outcomeForRole(role),
                        matchMode = recordMode,
                        aiDifficulty = aiDiff,
                        isPracticeMode = assignment.isPracticeMode,
                        isReplay = false,
                        playedRoleTag = role.name,
                        moveCount = state.moveCount,
                        captureCount = state.capturedGoatCount,
                        durationMs = durationMs,
                        rulesetId = state.rulesetId,
                        completedAtEpochMs = state.updatedAtEpochMs
                    )
                }

            statisticsRepository.recordParticipantMatch(
                ParticipantMatchCompletionRequest(
                    primaryMatch = MatchRecord(
                        matchId = state.matchId,
                        gameId = GameId.PULI_MEKA,
                        playerId = primaryPlayerId,
                        startTimeEpochMs = state.createdAtEpochMs,
                        endTimeEpochMs = state.updatedAtEpochMs,
                        durationMs = durationMs,
                        playerCount = if (assignment.isAiMatch) 1 else 2,
                        outcome = primaryOutcome,
                        winnerId = winnerName,
                        moveCount = state.moveCount,
                        gameEngineVersion = state.rulesetVersion,
                        matchMode = recordMode,
                        aiDifficulty = aiDiff?.name
                    ),
                    participants = participants,
                    achievementContexts = achievementContexts
                )
            )
        }
    }

    override suspend fun deleteMatch(matchId: String) {
        withContext(ioDispatcher) {
            puliMekaDao.deleteMatch(matchId)
        }
    }

    private fun PuliMekaGameState.toEntity(
        assignment: PuliMekaPlayerAssignment
    ): PuliMekaMatchEntity {
        val (winnerRole, winnerReason) = when (val w = winner) {
            is PuliMekaWinner.PlayerVictory -> w.winner.name to w.reason
            is PuliMekaWinner.Draw -> "DRAW" to w.reason
            null -> null to null
        }
        return PuliMekaMatchEntity(
            matchId = matchId,
            rulesetId = rulesetId,
            serializedStateJson = json.encodeToString(this),
            tigerPlayerName = assignment.tigerPlayerName,
            goatPlayerName = assignment.goatPlayerName,
            isPracticeMode = assignment.isPracticeMode,
            currentTurn = currentPlayer.name,
            currentPhase = phase.name,
            captureCount = capturedGoatCount,
            moveCount = moveCount,
            matchStatus = matchStatus.name,
            winnerRole = winnerRole,
            winnerReason = winnerReason,
            startedAtEpochMs = createdAtEpochMs,
            updatedAtEpochMs = updatedAtEpochMs,
            matchMode = assignment.matchMode.name,
            humanRole = if (assignment.isAiMatch) assignment.humanRole.name else null,
            aiDifficulty = assignment.aiDifficulty?.name
        )
    }

    private fun PuliMekaMove.toEntity(matchId: String): PuliMekaMoveEntity =
        PuliMekaMoveEntity(
            matchId = matchId,
            moveNumber = moveNumber,
            turnNumber = turnNumber,
            player = player.name,
            pieceType = pieceType.name,
            moveType = moveType.name,
            fromNodeId = fromNodeId,
            toNodeId = toNodeId,
            capturedNodeId = capturedNodeId,
            timestampEpochMs = timestampEpochMs
        )

    private fun PuliMekaMatchWithMoves.toSavedMatchOrNull(): PuliMekaSavedMatch? {
        val decodedState = runCatching {
            json.decodeFromString<PuliMekaGameState>(match.serializedStateJson)
        }.getOrNull() ?: return null

        val parsedMode = PuliMekaMatchMode.entries.firstOrNull { it.name == match.matchMode }
            ?: PuliMekaMatchMode.HUMAN_VS_HUMAN
        val parsedHumanRole = match.humanRole?.let { raw ->
            PuliMekaPlayer.entries.firstOrNull { it.name == raw }
        } ?: PuliMekaPlayer.GOAT
        val parsedDifficulty = match.aiDifficulty?.let { raw ->
            PuliMekaDifficulty.entries.firstOrNull { it.name == raw }
        }

        val assignment = PuliMekaPlayerAssignment(
            tigerPlayerName = match.tigerPlayerName,
            goatPlayerName = match.goatPlayerName,
            isPracticeMode = match.isPracticeMode,
            matchMode = parsedMode,
            humanRole = parsedHumanRole,
            aiDifficulty = parsedDifficulty
        )

        val decodedMoves = moves.sortedBy { it.moveNumber }.mapNotNull { entity ->
            val player = PuliMekaPlayer.entries.firstOrNull { it.name == entity.player } ?: return@mapNotNull null
            val pieceType = PuliMekaPieceType.entries.firstOrNull { it.name == entity.pieceType } ?: return@mapNotNull null
            val moveType = PuliMekaMoveType.entries.firstOrNull { it.name == entity.moveType } ?: return@mapNotNull null
            PuliMekaMove(
                moveNumber = entity.moveNumber,
                turnNumber = entity.turnNumber,
                player = player,
                pieceType = pieceType,
                moveType = moveType,
                fromNodeId = entity.fromNodeId,
                toNodeId = entity.toNodeId,
                capturedNodeId = entity.capturedNodeId,
                timestampEpochMs = entity.timestampEpochMs
            )
        }

        val effectiveMoves = if (decodedMoves.isNotEmpty()) decodedMoves else decodedState.moveHistory
        return PuliMekaSavedMatch(
            state = decodedState.copy(moveHistory = effectiveMoves),
            assignment = assignment,
            ruleset = PuliMekaRulesetCatalog.getById(match.rulesetId),
            moves = effectiveMoves
        )
    }
}
