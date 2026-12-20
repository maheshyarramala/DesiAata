package com.example.data.statistics

import androidx.room.withTransaction
import com.example.core.common.IoDispatcher
import com.example.core.database.DesiAataDatabase
import com.example.core.database.dao.MatchHistoryDao
import com.example.core.database.dao.MatchParticipantDao
import com.example.core.database.dao.PlayerDao
import com.example.core.database.dao.PlayerGameStatisticsDao
import com.example.core.database.dao.PlayerStatisticsDao
import com.example.core.database.dao.PuliMekaDao
import com.example.core.database.dao.TraditionalMatchDao
import com.example.core.database.entity.MatchHistoryEntity
import com.example.core.database.entity.MatchParticipantEntity
import com.example.core.database.entity.PlayerGameStatisticsEntity
import com.example.core.database.entity.PlayerStatisticsEntity
import com.example.core.model.GameId
import com.example.core.model.MatchMode
import com.example.core.model.MatchOutcome
import com.example.core.model.MatchRecord
import com.example.core.model.PlayerAvatar
import com.example.core.model.PlayerStatistics
import com.example.domain.achievements.AchievementRepository
import com.example.domain.achievements.AchievementUnlockNotifier
import com.example.domain.achievements.MatchCompletionContext
import com.example.domain.ai.AIDifficulty
import com.example.domain.statistics.EnrichedMatchHistoryItem
import com.example.domain.statistics.LeaderboardSortBy
import com.example.domain.statistics.LocalLeaderboardEntry
import com.example.domain.statistics.MatchDetailRecord
import com.example.domain.statistics.MatchParticipantSummary
import com.example.domain.statistics.MatchSourceType
import com.example.domain.statistics.ParticipantMatchCompletionRequest
import com.example.domain.statistics.StatisticsCalculator
import com.example.domain.statistics.StatisticsRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class OfflineStatisticsRepository @Inject constructor(
    private val database: DesiAataDatabase,
    private val matchHistoryDao: MatchHistoryDao,
    private val playerStatisticsDao: PlayerStatisticsDao,
    private val playerGameStatisticsDao: PlayerGameStatisticsDao,
    private val matchParticipantDao: MatchParticipantDao,
    private val playerDao: PlayerDao,
    private val puliMekaDao: PuliMekaDao,
    private val traditionalMatchDao: TraditionalMatchDao,
    private val calculator: StatisticsCalculator,
    private val leaderboardCalculator: com.example.domain.statistics.LeaderboardCalculator,
    private val tournamentDao: com.example.core.database.dao.TournamentDao,
    private val challengeDao: com.example.core.database.dao.ChallengeDao,
    private val achievementRepository: AchievementRepository,
    private val achievementUnlockNotifier: AchievementUnlockNotifier,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher
) : StatisticsRepository {

    override fun observePlayerStatistics(playerId: String): Flow<PlayerStatistics> =
        combine(
            matchHistoryDao.observeMatchesForPlayer(playerId),
            matchParticipantDao.observeParticipantsForPlayer(playerId)
        ) { historyRows, participantRows ->
            val merged = mergeToMatchRecords(playerId, historyRows, participantRows)
            calculator.calculate(merged)
        }

    override fun observeMatchHistory(playerId: String): Flow<List<MatchRecord>> =
        combine(
            matchHistoryDao.observeMatchesForPlayer(playerId),
            matchParticipantDao.observeParticipantsForPlayer(playerId)
        ) { historyRows, participantRows ->
            mergeToMatchRecords(playerId, historyRows, participantRows)
        }

    override fun observeEnrichedMatchHistory(playerId: String): Flow<List<EnrichedMatchHistoryItem>> =
        combine(
            matchHistoryDao.observeMatchesForPlayer(playerId),
            matchParticipantDao.observeParticipantsForPlayer(playerId),
            matchParticipantDao.observeAllParticipants()
        ) { historyRows, playerParticipants, allParticipants ->
            val participantsByMatch = allParticipants.groupBy { it.matchId }
            val byMatchId = LinkedHashMap<String, EnrichedMatchHistoryItem>()

            historyRows.forEach { entity ->
                val gameId = GameId.fromKey(entity.gameId) ?: return@forEach
                val mode = MatchMode.entries.firstOrNull { it.name == entity.matchMode } ?: MatchMode.HUMAN_VS_HUMAN
                val outcome = MatchOutcome.entries.firstOrNull { it.name == entity.outcome } ?: MatchOutcome.ABANDONED
                val difficulty = AIDifficulty.fromStorageKey(entity.aiDifficulty)
                val matchParticipants = participantsByMatch[entity.matchId].orEmpty()
                val opponentSummary = buildOpponentSummary(
                    playerId = playerId,
                    matchParticipants = matchParticipants,
                    mode = mode,
                    difficulty = difficulty,
                    playerCount = entity.playerCount
                )
                byMatchId[entity.matchId] = EnrichedMatchHistoryItem(
                    matchId = entity.matchId,
                    gameId = gameId,
                    playerId = playerId,
                    playerName = matchParticipants.firstOrNull { it.playerId == playerId }?.displayName ?: "Player",
                    opponentSummary = opponentSummary,
                    outcome = outcome,
                    matchMode = mode,
                    aiDifficulty = difficulty,
                    sourceType = if (gameId == GameId.PULI_MEKA) MatchSourceType.PULI_MEKA else MatchSourceType.TRADITIONAL,
                    moveCount = entity.moveCount,
                    captureCount = matchParticipants.firstOrNull { it.playerId == playerId }?.captureCount ?: 0,
                    durationMs = entity.durationMs,
                    rulesetId = matchParticipants.firstOrNull()?.rulesetId ?: "",
                    rulesetVersion = entity.gameEngineVersion,
                    startedAtEpochMs = entity.startTimeEpochMs,
                    completedAtEpochMs = entity.endTimeEpochMs,
                    participants = matchParticipants.toParticipantSummaries()
                )
            }

            playerParticipants.forEach { entity ->
                val gameId = GameId.fromKey(entity.gameId) ?: return@forEach
                val mode = MatchMode.entries.firstOrNull { it.name == entity.matchMode } ?: MatchMode.HUMAN_VS_HUMAN
                val outcome = MatchOutcome.entries.firstOrNull { it.name == entity.outcome } ?: MatchOutcome.ABANDONED
                val difficulty = AIDifficulty.fromStorageKey(entity.aiDifficulty)
                val sourceType = if (entity.sourceType == MatchSourceType.PULI_MEKA.name || gameId == GameId.PULI_MEKA) {
                    MatchSourceType.PULI_MEKA
                } else {
                    MatchSourceType.TRADITIONAL
                }
                val matchParticipants = participantsByMatch[entity.matchId].orEmpty()
                val opponentSummary = buildOpponentSummary(
                    playerId = playerId,
                    matchParticipants = matchParticipants,
                    mode = mode,
                    difficulty = difficulty,
                    playerCount = matchParticipants.size.coerceAtLeast(2)
                )
                byMatchId[entity.matchId] = EnrichedMatchHistoryItem(
                    matchId = entity.matchId,
                    gameId = gameId,
                    playerId = playerId,
                    playerName = entity.displayName,
                    opponentSummary = opponentSummary,
                    outcome = outcome,
                    matchMode = mode,
                    aiDifficulty = difficulty,
                    sourceType = sourceType,
                    moveCount = entity.moveCount,
                    captureCount = entity.captureCount,
                    durationMs = entity.durationMs,
                    rulesetId = entity.rulesetId,
                    rulesetVersion = entity.rulesetVersion,
                    startedAtEpochMs = entity.startedAtEpochMs,
                    completedAtEpochMs = entity.completedAtEpochMs,
                    participants = matchParticipants.toParticipantSummaries()
                )
            }

            byMatchId.values.sortedByDescending { it.completedAtEpochMs }
        }

    override fun observeMatchDetail(matchId: String, sourceType: MatchSourceType): Flow<MatchDetailRecord?> =
        when (sourceType) {
            MatchSourceType.PULI_MEKA -> combine(
                puliMekaDao.observeMatchWithMoves(matchId),
                matchParticipantDao.observeParticipantsForMatch(matchId)
            ) { puliMatch, participants ->
                val match = puliMatch?.match ?: return@combine null
                val mode = if (match.matchMode == MatchMode.HUMAN_VS_AI.name) {
                    MatchMode.HUMAN_VS_AI
                } else {
                    MatchMode.HUMAN_VS_HUMAN
                }
                val difficulty = AIDifficulty.fromStorageKey(match.aiDifficulty)
                val primaryOutcome = participants.firstOrNull { !it.isAi }?.outcome?.let { raw ->
                    MatchOutcome.entries.firstOrNull { it.name == raw }
                } ?: when (match.winnerRole) {
                    "DRAW" -> MatchOutcome.DRAW
                    null -> MatchOutcome.ABANDONED
                    else -> MatchOutcome.WIN
                }
                val winnerName = when (match.winnerRole) {
                    "TIGER" -> match.tigerPlayerName
                    "GOAT" -> match.goatPlayerName
                    "DRAW" -> "Draw"
                    else -> null
                }
                val movePreviews = puliMatch.moves
                    .sortedByDescending { it.moveNumber }
                    .take(8)
                    .map { move ->
                        val actionLabel = when (move.moveType) {
                            "PLACE_GOAT" -> "Placed Goat at ${move.toNodeId}"
                            "CAPTURE" -> "Tiger jumped ${move.fromNodeId} -> ${move.toNodeId} (captured ${move.capturedNodeId})"
                            else -> "${move.player} moved ${move.fromNodeId} -> ${move.toNodeId}"
                        }
                        "#${move.moveNumber}: $actionLabel"
                    }
                MatchDetailRecord(
                    summary = EnrichedMatchHistoryItem(
                        matchId = match.matchId,
                        gameId = GameId.PULI_MEKA,
                        playerId = participants.firstOrNull { !it.isAi }?.playerId ?: "",
                        playerName = participants.firstOrNull { !it.isAi }?.displayName ?: match.goatPlayerName,
                        opponentSummary = "${match.tigerPlayerName} vs ${match.goatPlayerName}",
                        outcome = primaryOutcome,
                        matchMode = mode,
                        aiDifficulty = difficulty,
                        sourceType = MatchSourceType.PULI_MEKA,
                        moveCount = match.moveCount,
                        captureCount = match.captureCount,
                        durationMs = (match.updatedAtEpochMs - match.startedAtEpochMs).coerceAtLeast(1_000L),
                        rulesetId = match.rulesetId,
                        rulesetVersion = "1.0.0",
                        startedAtEpochMs = match.startedAtEpochMs,
                        completedAtEpochMs = match.updatedAtEpochMs,
                        participants = participants.toParticipantSummaries()
                    ),
                    winnerName = winnerName,
                    winnerReason = match.winnerReason,
                    isReplayAvailable = puliMatch.moves.isNotEmpty(),
                    recentMovePreviews = movePreviews
                )
            }

            MatchSourceType.TRADITIONAL -> combine(
                traditionalMatchDao.observeMatchWithMoves(matchId),
                matchParticipantDao.observeParticipantsForMatch(matchId)
            ) { tradMatch, participants ->
                val match = tradMatch?.match ?: return@combine null
                val gameId = GameId.fromKey(match.gameId) ?: return@combine null
                val mode = MatchMode.entries.firstOrNull { it.name == match.matchMode } ?: MatchMode.HUMAN_VS_HUMAN
                val difficulty = AIDifficulty.fromStorageKey(match.aiDifficulty)
                val primaryOutcome = participants.firstOrNull { !it.isAi }?.outcome?.let { raw ->
                    MatchOutcome.entries.firstOrNull { it.name == raw }
                } ?: when {
                    match.winnerSeatIndex != null -> MatchOutcome.WIN
                    match.matchStatus == "COMPLETED" -> MatchOutcome.DRAW
                    else -> MatchOutcome.ABANDONED
                }
                val endTime = match.completedAtEpochMs ?: match.updatedAtEpochMs
                val movePreviews = tradMatch.moves
                    .sortedByDescending { it.moveNumber }
                    .take(8)
                    .map { move -> "#${move.moveNumber} (${move.playerName}): ${move.actionSummary}" }

                MatchDetailRecord(
                    summary = EnrichedMatchHistoryItem(
                        matchId = match.matchId,
                        gameId = gameId,
                        playerId = participants.firstOrNull { !it.isAi }?.playerId ?: "",
                        playerName = participants.firstOrNull { !it.isAi }?.displayName ?: match.currentPlayerName,
                        opponentSummary = if (participants.isNotEmpty()) {
                            participants.joinToString(" • ") { it.displayName }
                        } else {
                            "${match.playerCount} Players"
                        },
                        outcome = primaryOutcome,
                        matchMode = mode,
                        aiDifficulty = difficulty,
                        sourceType = MatchSourceType.TRADITIONAL,
                        moveCount = match.moveCount,
                        captureCount = match.captureCount,
                        durationMs = (endTime - match.startedAtEpochMs).coerceAtLeast(1_000L),
                        rulesetId = match.rulesetId,
                        rulesetVersion = match.rulesetVersion,
                        startedAtEpochMs = match.startedAtEpochMs,
                        completedAtEpochMs = endTime,
                        participants = participants.toParticipantSummaries()
                    ),
                    winnerName = match.winnerName,
                    winnerReason = match.winnerReason,
                    isReplayAvailable = tradMatch.moves.isNotEmpty(),
                    recentMovePreviews = movePreviews
                )
            }
        }

    override fun observePlayerGameStatistics(playerId: String): Flow<List<PlayerGameStatisticsEntity>> =
        playerGameStatisticsDao.observeStatsForPlayer(playerId)

    override fun observeLeaderboardEntries(sortBy: LeaderboardSortBy): Flow<List<LocalLeaderboardEntry>> =
        combine(
            playerDao.observeActivePlayers(),
            playerStatisticsDao.observeAllStatistics()
        ) { players, statsList ->
            val statsByPlayer = statsList.associateBy { it.playerId }
            val unsorted = players.map { player ->
                val stats = statsByPlayer[player.playerId]
                LocalLeaderboardEntry(
                    rank = 0,
                    playerId = player.playerId,
                    nickname = player.nickname,
                    avatar = PlayerAvatar.fromId(player.avatarId),
                    preferredColorToken = player.preferredColorToken,
                    isGuest = player.isGuest,
                    isActive = false,
                    totalMatches = stats?.totalMatches ?: 0,
                    wins = stats?.wins ?: 0,
                    losses = stats?.losses ?: 0,
                    draws = stats?.draws ?: 0,
                    winPercentage = stats?.winPercentage ?: 0f,
                    bestWinStreak = stats?.bestWinStreak ?: 0,
                    currentWinStreak = stats?.currentWinStreak ?: 0,
                    favoriteGameId = stats?.mostPlayedGameId?.let { GameId.fromKey(it) }
                )
            }
            val comparator = when (sortBy) {
                LeaderboardSortBy.WINS -> compareByDescending<LocalLeaderboardEntry> { it.wins }
                    .thenByDescending { it.winPercentage }
                    .thenByDescending { it.totalMatches }
                    .thenBy { it.nickname.lowercase() }
                LeaderboardSortBy.WIN_RATE -> compareByDescending<LocalLeaderboardEntry> { it.totalMatches > 0 }
                    .thenByDescending { it.winPercentage }
                    .thenByDescending { it.wins }
                    .thenByDescending { it.totalMatches }
                    .thenBy { it.nickname.lowercase() }
                LeaderboardSortBy.MATCHES -> compareByDescending<LocalLeaderboardEntry> { it.totalMatches }
                    .thenByDescending { it.wins }
                    .thenBy { it.nickname.lowercase() }
                LeaderboardSortBy.BEST_STREAK -> compareByDescending<LocalLeaderboardEntry> { it.bestWinStreak }
                    .thenByDescending { it.wins }
                    .thenByDescending { it.totalMatches }
                    .thenBy { it.nickname.lowercase() }
                LeaderboardSortBy.AI_WINS -> compareByDescending<LocalLeaderboardEntry> { it.aiWins }
                    .thenByDescending { it.wins }
                    .thenBy { it.nickname.lowercase() }
                LeaderboardSortBy.TOURNAMENT_WINS -> compareByDescending<LocalLeaderboardEntry> { it.tournamentWins }
                    .thenByDescending { it.wins }
                    .thenBy { it.nickname.lowercase() }
                LeaderboardSortBy.CHALLENGE_POINTS -> compareByDescending<LocalLeaderboardEntry> { it.challengePoints }
                    .thenByDescending { it.wins }
                    .thenBy { it.nickname.lowercase() }
            }
            unsorted.sortedWith(comparator).mapIndexed { index, entry ->
                entry.copy(rank = index + 1)
            }
        }

    override fun observeFilteredLeaderboard(
        query: com.example.domain.statistics.LeaderboardQuery,
        activePlayerId: String
    ): Flow<List<LocalLeaderboardEntry>> = combine(
        playerDao.observeActivePlayers(),
        matchParticipantDao.observeAllParticipants(),
        tournamentDao.observeAllTournaments(),
        tournamentDao.observeAllParticipants(),
        challengeDao.observeAllRewards()
    ) { players, allParticipants, allTournaments, allTournamentParticipants, allRewards ->
        val profiles = players.map { p ->
            com.example.core.model.PlayerProfile(
                playerId = p.playerId,
                nickname = p.nickname,
                avatar = PlayerAvatar.fromId(p.avatarId),
                preferredColorToken = p.preferredColorToken,
                isGuest = p.isGuest,
                createdAtEpochMs = p.createdAtEpochMs,
                updatedAtEpochMs = p.updatedAtEpochMs
            )
        }
        val matchesByPlayer = allParticipants
            .filter { !it.isAi && it.playerId != null }
            .groupBy { it.playerId!! }
            .mapValues { (pid, rows) ->
                rows.mapNotNull { row ->
                    val gId = GameId.fromKey(row.gameId) ?: return@mapNotNull null
                    val outcome = MatchOutcome.entries.firstOrNull { it.name == row.outcome } ?: MatchOutcome.ABANDONED
                    val mode = MatchMode.entries.firstOrNull { it.name == row.matchMode } ?: MatchMode.HUMAN_VS_HUMAN
                    MatchRecord(
                        matchId = row.matchId,
                        gameId = gId,
                        playerId = pid,
                        startTimeEpochMs = row.startedAtEpochMs,
                        endTimeEpochMs = row.completedAtEpochMs,
                        durationMs = row.durationMs,
                        playerCount = 2,
                        outcome = outcome,
                        winnerId = null,
                        moveCount = row.moveCount,
                        gameEngineVersion = row.rulesetVersion,
                        matchMode = mode,
                        aiDifficulty = row.aiDifficulty
                    )
                }
            }

        val playerByParticipant = allTournamentParticipants.associate {
            (it.tournamentId to it.participantId) to it.playerId
        }
        val tournamentWinsByPlayer = mutableMapOf<String, Int>()
        allTournaments
            .filter { it.status == "COMPLETED" && it.championParticipantId != null }
            .forEach { t ->
                val pid = playerByParticipant[t.tournamentId to t.championParticipantId!!]
                if (pid != null) {
                    tournamentWinsByPlayer[pid] = (tournamentWinsByPlayer[pid] ?: 0) + 1
                }
            }

        val challengePointsByPlayer = allRewards
            .groupBy { it.playerId }
            .mapValues { (_, list) -> list.sumOf { it.pointsAwarded } }

        leaderboardCalculator.calculate(
            profiles = profiles,
            activePlayerId = activePlayerId,
            matchesByPlayer = matchesByPlayer,
            tournamentWinsByPlayer = tournamentWinsByPlayer,
            challengePointsByPlayer = challengePointsByPlayer,
            query = query
        )
    }

    override suspend fun recordMatch(match: MatchRecord) {
        withContext(ioDispatcher) {
            database.withTransaction {
                matchHistoryDao.insertMatch(match.toEntity())
                recomputeAllAggregatesForPlayer(match.playerId)
            }
            if (match.outcome != MatchOutcome.ABANDONED) {
                val player = playerDao.getPlayerById(match.playerId)
                val unlocked = achievementRepository.evaluateAndPersist(
                    MatchCompletionContext(
                        matchId = match.matchId,
                        gameId = match.gameId,
                        playerId = match.playerId,
                        playerName = player?.nickname ?: "Player",
                        outcome = match.outcome,
                        matchMode = match.matchMode,
                        aiDifficulty = AIDifficulty.fromStorageKey(match.aiDifficulty),
                        moveCount = match.moveCount,
                        durationMs = match.durationMs,
                        completedAtEpochMs = match.endTimeEpochMs
                    )
                )
                achievementUnlockNotifier.notifyUnlocked(unlocked)
            }
        }
    }

    override suspend fun recordParticipantMatch(request: ParticipantMatchCompletionRequest) {
        withContext(ioDispatcher) {
            val targetPlayerIds = (request.participants.mapNotNull { it.playerId } + request.primaryMatch.playerId)
                .distinct()

            database.withTransaction {
                matchHistoryDao.insertMatch(request.primaryMatch.toEntity())
                if (request.participants.isNotEmpty()) {
                    matchParticipantDao.upsertParticipants(request.participants)
                }
                targetPlayerIds.forEach { pid ->
                    recomputeAllAggregatesForPlayer(pid)
                }
            }

            val unlockedBanners = request.achievementContexts.flatMap { ctx ->
                achievementRepository.evaluateAndPersist(ctx)
            }
            achievementUnlockNotifier.notifyUnlocked(unlockedBanners)
        }
    }

    override suspend fun clearHistory(playerId: String) {
        withContext(ioDispatcher) {
            database.withTransaction {
                matchHistoryDao.clearMatchesForPlayer(playerId)
                matchParticipantDao.deleteParticipantsForPlayer(playerId)
                playerGameStatisticsDao.clearStatsForPlayer(playerId)
                playerStatisticsDao.upsertStatistics(
                    PlayerStatisticsEntity(
                        playerId = playerId,
                        totalMatches = 0,
                        wins = 0,
                        losses = 0,
                        draws = 0,
                        winPercentage = 0f,
                        mostPlayedGameId = null,
                        bestWinStreak = 0,
                        currentWinStreak = 0,
                        updatedAtEpochMs = System.currentTimeMillis()
                    )
                )
            }
        }
    }

    private suspend fun recomputeAllAggregatesForPlayer(playerId: String) {
        val historyRows = matchHistoryDao.getMatchesForPlayer(playerId)
        val participantRows = matchParticipantDao.getParticipantsForPlayer(playerId)
        val mergedRecords = mergeToMatchRecords(playerId, historyRows, participantRows)
        val stats = calculator.calculate(mergedRecords)
        val now = System.currentTimeMillis()

        playerStatisticsDao.upsertStatistics(
            PlayerStatisticsEntity(
                playerId = playerId,
                totalMatches = stats.totalMatches,
                wins = stats.wins,
                losses = stats.losses,
                draws = stats.draws,
                winPercentage = stats.winPercentage,
                mostPlayedGameId = stats.mostPlayedGameId?.stableKey,
                bestWinStreak = stats.bestWinStreak,
                currentWinStreak = stats.currentWinStreak,
                updatedAtEpochMs = now
            )
        )

        val participantsByMatchId = participantRows.associateBy { it.matchId }
        val perGameEntities = mergedRecords
            .groupBy { it.gameId }
            .map { (gameId, gameMatches) ->
                val gStats = calculator.calculate(gameMatches)
                val hvh = gameMatches.filter { it.matchMode == MatchMode.HUMAN_VS_HUMAN }
                val hvai = gameMatches.filter { it.matchMode == MatchMode.HUMAN_VS_AI }
                fun diffStats(diff: AIDifficulty): Pair<Int, Int> {
                    val sub = hvai.filter { it.aiDifficulty == diff.name }
                    return sub.size to sub.count { it.outcome == MatchOutcome.WIN }
                }
                val (easyM, easyW) = diffStats(AIDifficulty.EASY)
                val (medM, medW) = diffStats(AIDifficulty.MEDIUM)
                val (hardM, hardW) = diffStats(AIDifficulty.HARD)
                val (expM, expW) = diffStats(AIDifficulty.EXPERT)

                PlayerGameStatisticsEntity(
                    playerId = playerId,
                    gameId = gameId.stableKey,
                    totalMatches = gStats.totalMatches,
                    wins = gStats.wins,
                    losses = gStats.losses,
                    draws = gStats.draws,
                    hvhMatches = hvh.size,
                    hvhWins = hvh.count { it.outcome == MatchOutcome.WIN },
                    hvaiMatches = hvai.size,
                    hvaiWins = hvai.count { it.outcome == MatchOutcome.WIN },
                    easyMatches = easyM,
                    easyWins = easyW,
                    mediumMatches = medM,
                    mediumWins = medW,
                    hardMatches = hardM,
                    hardWins = hardW,
                    expertMatches = expM,
                    expertWins = expW,
                    totalCaptures = gameMatches.sumOf { participantsByMatchId[it.matchId]?.captureCount ?: 0 },
                    totalMoves = gameMatches.sumOf { it.moveCount },
                    totalDurationMs = gameMatches.sumOf { it.durationMs },
                    bestWinStreak = gStats.bestWinStreak,
                    currentWinStreak = gStats.currentWinStreak,
                    updatedAtEpochMs = now
                )
            }

        playerGameStatisticsDao.clearStatsForPlayer(playerId)
        if (perGameEntities.isNotEmpty()) {
            playerGameStatisticsDao.upsertAll(perGameEntities)
        }
    }

    private fun mergeToMatchRecords(
        playerId: String,
        historyRows: List<MatchHistoryEntity>,
        participantRows: List<MatchParticipantEntity>
    ): List<MatchRecord> {
        val byMatchId = LinkedHashMap<String, MatchRecord>()
        historyRows.mapNotNull { it.toDomainOrNull() }.forEach { record ->
            byMatchId[record.matchId] = record
        }
        participantRows.forEach { entity ->
            val gameId = GameId.fromKey(entity.gameId) ?: return@forEach
            val outcome = MatchOutcome.entries.firstOrNull { it.name == entity.outcome } ?: MatchOutcome.ABANDONED
            val mode = MatchMode.entries.firstOrNull { it.name == entity.matchMode } ?: MatchMode.HUMAN_VS_HUMAN
            byMatchId[entity.matchId] = MatchRecord(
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
        return byMatchId.values.sortedByDescending { it.startTimeEpochMs }
    }

    private fun buildOpponentSummary(
        playerId: String,
        matchParticipants: List<MatchParticipantEntity>,
        mode: MatchMode,
        difficulty: AIDifficulty?,
        playerCount: Int
    ): String {
        val others = matchParticipants.filter { it.playerId != playerId }
        if (others.isNotEmpty()) {
            return when {
                others.size == 1 && others.first().isAi -> {
                    val aiLabel = difficulty?.displayName ?: "Offline"
                    "vs ${others.first().displayName} ($aiLabel AI)"
                }
                others.size == 1 -> "vs ${others.first().displayName}"
                else -> "vs ${others.joinToString(", ") { it.displayName }}"
            }
        }
        return if (mode == MatchMode.HUMAN_VS_AI) {
            "vs ${difficulty?.displayName ?: "Offline"} AI"
        } else {
            "Local ${playerCount}P Match"
        }
    }

    private fun List<MatchParticipantEntity>.toParticipantSummaries(): List<MatchParticipantSummary> =
        sortedBy { it.seatIndex }.map { entity ->
            MatchParticipantSummary(
                seatIndex = entity.seatIndex,
                playerId = entity.playerId,
                displayName = entity.displayName,
                isAi = entity.isAi,
                outcome = MatchOutcome.entries.firstOrNull { it.name == entity.outcome } ?: MatchOutcome.ABANDONED
            )
        }
}

fun MatchRecord.toEntity(): MatchHistoryEntity = MatchHistoryEntity(
    matchId = matchId,
    gameId = gameId.stableKey,
    playerId = playerId,
    startTimeEpochMs = startTimeEpochMs,
    endTimeEpochMs = endTimeEpochMs,
    durationMs = durationMs,
    playerCount = playerCount,
    outcome = outcome.name,
    winnerId = winnerId,
    moveCount = moveCount,
    gameEngineVersion = gameEngineVersion,
    matchMode = matchMode.name,
    aiDifficulty = aiDifficulty
)

fun MatchHistoryEntity.toDomainOrNull(): MatchRecord? {
    val parsedGame = GameId.fromKey(gameId) ?: return null
    val parsedOutcome = MatchOutcome.entries.firstOrNull { it.name == outcome } ?: MatchOutcome.ABANDONED
    val parsedMode = MatchMode.entries.firstOrNull { it.name == matchMode } ?: MatchMode.HUMAN_VS_HUMAN
    return MatchRecord(
        matchId = matchId,
        gameId = parsedGame,
        playerId = playerId,
        startTimeEpochMs = startTimeEpochMs,
        endTimeEpochMs = endTimeEpochMs,
        durationMs = durationMs,
        playerCount = playerCount,
        outcome = parsedOutcome,
        winnerId = winnerId,
        moveCount = moveCount,
        gameEngineVersion = gameEngineVersion,
        matchMode = parsedMode,
        aiDifficulty = aiDifficulty
    )
}
