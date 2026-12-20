package com.example.data.tournament

import androidx.room.withTransaction
import com.example.core.common.IoDispatcher
import com.example.core.database.DesiAataDatabase
import com.example.core.database.dao.CompetitiveDao
import com.example.core.database.dao.TournamentDao
import com.example.core.database.entity.CompetitiveMatchLinkEntity
import com.example.core.database.entity.TournamentEntity
import com.example.core.database.entity.TournamentMatchEntity
import com.example.core.database.entity.TournamentParticipantEntity
import com.example.core.database.entity.TournamentRoundEntity
import com.example.core.database.entity.TournamentStandingEntity
import com.example.core.model.GameId
import com.example.core.model.MatchMode
import com.example.core.model.PlayerAvatar
import com.example.domain.achievements.AchievementCategory
import com.example.domain.achievements.AchievementRepository
import com.example.domain.achievements.AchievementUnlockNotifier
import com.example.domain.achievements.UnlockedAchievementBanner
import com.example.domain.ai.AIDifficulty
import com.example.domain.competitive.CompetitiveLinkType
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
import com.example.domain.tournament.BracketType
import com.example.domain.tournament.LaunchedTournamentMatch
import com.example.domain.tournament.ParticipantType
import com.example.domain.tournament.TournamentConfiguration
import com.example.domain.tournament.TournamentEngine
import com.example.domain.tournament.TournamentFormat
import com.example.domain.tournament.TournamentMatch
import com.example.domain.tournament.TournamentMatchResultInput
import com.example.domain.tournament.TournamentMatchStatus
import com.example.domain.tournament.TournamentMetadata
import com.example.domain.tournament.TournamentParticipant
import com.example.domain.tournament.TournamentRepository
import com.example.domain.tournament.TournamentResult
import com.example.domain.tournament.TournamentRound
import com.example.domain.tournament.TournamentSnapshot
import com.example.domain.tournament.TournamentStanding
import com.example.domain.tournament.TournamentStatus
import com.example.domain.tournament.TournamentValidationResult
import com.example.feature.traditional.TraditionalGameSessionController
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class OfflineTournamentRepository @Inject constructor(
    private val database: DesiAataDatabase,
    private val tournamentDao: TournamentDao,
    private val competitiveDao: CompetitiveDao,
    private val tournamentEngine: TournamentEngine,
    private val puliMekaEngine: PuliMekaEngine,
    private val puliMekaMatchRepository: PuliMekaMatchRepository,
    private val traditionalMatchRepository: TraditionalMatchRepository,
    private val sessionController: TraditionalGameSessionController,
    private val achievementRepository: AchievementRepository,
    private val achievementUnlockNotifier: AchievementUnlockNotifier,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher
) : TournamentRepository {

    override fun observeAllTournaments(): Flow<List<TournamentMetadata>> =
        tournamentDao.observeAllTournaments().map { list -> list.map { it.toDomain() } }

    override fun observeTournamentSnapshot(tournamentId: String): Flow<TournamentSnapshot?> =
        combine(
            tournamentDao.observeTournamentById(tournamentId),
            tournamentDao.observeParticipants(tournamentId),
            tournamentDao.observeRounds(tournamentId),
            tournamentDao.observeMatches(tournamentId),
            tournamentDao.observeStandings(tournamentId)
        ) { entity, participants, rounds, matches, standings ->
            entity ?: return@combine null
            TournamentSnapshot(
                metadata = entity.toDomain(),
                participants = participants.map { it.toDomain() },
                rounds = rounds.map { it.toDomain() },
                matches = matches.map { it.toDomain() },
                standings = standings.map { it.toDomain() }
            )
        }

    override suspend fun getTournamentSnapshot(tournamentId: String): TournamentSnapshot? =
        withContext(ioDispatcher) {
            val entity = tournamentDao.getTournamentById(tournamentId) ?: return@withContext null
            TournamentSnapshot(
                metadata = entity.toDomain(),
                participants = tournamentDao.getParticipants(tournamentId).map { it.toDomain() },
                rounds = tournamentDao.getRounds(tournamentId).map { it.toDomain() },
                matches = tournamentDao.getMatches(tournamentId).map { it.toDomain() },
                standings = tournamentDao.getStandings(tournamentId).map { it.toDomain() }
            )
        }

    override suspend fun createTournament(config: TournamentConfiguration): Result<TournamentSnapshot> =
        withContext(ioDispatcher) {
            runCatching {
                when (val validation = tournamentEngine.validate(config)) {
                    is TournamentValidationResult.Invalid ->
                        throw IllegalArgumentException(validation.errors.joinToString("\n"))
                    TournamentValidationResult.Valid -> Unit
                }
                val snapshot = tournamentEngine.createTournament(config)
                database.withTransaction {
                    tournamentDao.insertTournament(snapshot.metadata.toEntity())
                    tournamentDao.insertParticipants(snapshot.participants.map { it.toEntity() })
                    tournamentDao.insertRounds(snapshot.rounds.map { it.toEntity() })
                    tournamentDao.insertMatches(snapshot.matches.map { it.toEntity() })
                    tournamentDao.upsertStandings(snapshot.standings.map { it.toEntity() })
                }
                snapshot
            }
        }

    override suspend fun launchTournamentMatch(tournamentMatchId: String): Result<LaunchedTournamentMatch> =
        withContext(ioDispatcher) {
            runCatching {
                val matchEntity = tournamentDao.getMatchById(tournamentMatchId)
                    ?: throw IllegalArgumentException("Tournament match not found.")
                val snapshot = getTournamentSnapshot(matchEntity.tournamentId)
                    ?: throw IllegalArgumentException("Tournament not found.")
                val match = snapshot.matches.firstOrNull { it.tournamentMatchId == tournamentMatchId }
                    ?: throw IllegalArgumentException("Tournament match missing.")
                require(!match.isBye && match.status != TournamentMatchStatus.COMPLETED) {
                    "This match is already completed or is a BYE."
                }
                val pA = match.participantAId?.let { snapshot.participantById[it] }
                    ?: throw IllegalStateException("Waiting for opponent in slot A.")
                val pB = match.participantBId?.let { snapshot.participantById[it] }
                    ?: throw IllegalStateException("Waiting for opponent in slot B.")

                // If a real game match is already in progress for this fixture, resume it directly!
                val existingLink = match.linkedGameMatchId?.let { competitiveDao.getMatchLink(it) }
                if (match.status == TournamentMatchStatus.IN_PROGRESS &&
                    existingLink != null &&
                    !existingLink.resultProcessed
                ) {
                    return@runCatching LaunchedTournamentMatch(
                        gameIdKey = snapshot.metadata.gameId.stableKey,
                        gameMatchId = existingLink.gameMatchId,
                        tournamentId = snapshot.metadata.tournamentId,
                        tournamentMatchId = tournamentMatchId
                    )
                }

                // Prevent AI vs AI unplayable fixtures by ensuring slot A is human when only one is AI
                val humanA = pA.type != ParticipantType.VERIFIED_AI
                val humanB = pB.type != ParticipantType.VERIFIED_AI
                val seatA = if (!humanA && humanB) pB else pA
                val seatB = if (!humanA && humanB) pA else pB
                val isAiMatch = seatA.type == ParticipantType.VERIFIED_AI || seatB.type == ParticipantType.VERIFIED_AI
                val aiDiff = seatB.aiDifficulty ?: seatA.aiDifficulty ?: snapshot.metadata.aiDifficulty ?: AIDifficulty.MEDIUM
                val gameId = snapshot.metadata.gameId
                val now = System.currentTimeMillis()

                val gameMatchId = if (gameId == GameId.PULI_MEKA) {
                    puliMekaMatchRepository.ensureRulesetsSeeded()
                    val ruleset = puliMekaMatchRepository.getRuleset(snapshot.metadata.rulesetId)
                    val newId = "pm_t_${UUID.randomUUID()}"
                    val initState = puliMekaEngine.initializeGame(newId, ruleset, nowEpochMs = now)
                    val pmDiff = PuliMekaDifficulty.entries.firstOrNull { it.name == aiDiff.name } ?: PuliMekaDifficulty.MEDIUM
                    val humanRole = if (seatA.type != ParticipantType.VERIFIED_AI) PuliMekaPlayer.GOAT else PuliMekaPlayer.TIGER
                    val assignment = PuliMekaPlayerAssignment(
                        tigerPlayerName = if (humanRole == PuliMekaPlayer.TIGER) seatA.displayName else seatB.displayName,
                        goatPlayerName = if (humanRole == PuliMekaPlayer.GOAT) seatA.displayName else seatB.displayName,
                        tigerPlayerId = if (humanRole == PuliMekaPlayer.TIGER) seatA.playerId else seatB.playerId,
                        goatPlayerId = if (humanRole == PuliMekaPlayer.GOAT) seatA.playerId else seatB.playerId,
                        isPracticeMode = false,
                        matchMode = if (isAiMatch) PuliMekaMatchMode.HUMAN_VS_AI else PuliMekaMatchMode.HUMAN_VS_HUMAN,
                        humanRole = humanRole,
                        aiDifficulty = if (isAiMatch) pmDiff else null
                    )
                    puliMekaMatchRepository.saveMatchSnapshot(initState, assignment)
                    newId
                } else {
                    val newId = "${gameId.stableKey.lowercase()}_t_${UUID.randomUUID()}"
                    val players = listOf(
                        TraditionalPlayerConfig(
                            seatIndex = 0,
                            displayName = seatA.displayName,
                            colorToken = TraditionalColorToken.entries.firstOrNull { it.name == seatA.colorToken }
                                ?: TraditionalColorToken.AMBER_GOLD,
                            isAi = seatA.type == ParticipantType.VERIFIED_AI,
                            playerId = seatA.playerId
                        ),
                        TraditionalPlayerConfig(
                            seatIndex = 1,
                            displayName = seatB.displayName,
                            colorToken = TraditionalColorToken.entries.firstOrNull { it.name == seatB.colorToken }
                                ?: TraditionalColorToken.TERRACOTTA,
                            isAi = seatB.type == ParticipantType.VERIFIED_AI,
                            playerId = seatB.playerId
                        )
                    )
                    val config = TraditionalMatchConfig(
                        isPracticeMode = false,
                        players = players,
                        matchMode = if (isAiMatch) MatchMode.HUMAN_VS_AI else MatchMode.HUMAN_VS_HUMAN,
                        aiDifficulty = if (isAiMatch) aiDiff.name else null
                    )
                    val snap = sessionController.initializeSession(
                        gameId = gameId,
                        matchId = newId,
                        rulesetId = snapshot.metadata.rulesetId,
                        matchConfig = config
                    )
                    traditionalMatchRepository.saveMatchSnapshot(
                        sessionController.toSavedMatch(snap, moves = emptyList(), isPaused = false)
                    )
                    newId
                }

                database.withTransaction {
                    val updatedMatch = matchEntity.copy(
                        status = TournamentMatchStatus.IN_PROGRESS.name,
                        linkedGameMatchId = gameMatchId
                    )
                    tournamentDao.upsertMatches(listOf(updatedMatch))
                    competitiveDao.upsertMatchLink(
                        CompetitiveMatchLinkEntity(
                            gameMatchId = gameMatchId,
                            gameId = gameId.stableKey,
                            linkType = CompetitiveLinkType.TOURNAMENT.name,
                            tournamentId = snapshot.metadata.tournamentId,
                            tournamentMatchId = tournamentMatchId,
                            participantASlotName = pA.displayName,
                            participantBSlotName = pB.displayName,
                            resultProcessed = false,
                            createdAtEpochMs = now
                        )
                    )
                }

                LaunchedTournamentMatch(
                    gameIdKey = gameId.stableKey,
                    gameMatchId = gameMatchId,
                    tournamentId = snapshot.metadata.tournamentId,
                    tournamentMatchId = tournamentMatchId
                )
            }
        }

    override suspend fun applyMatchResult(result: TournamentMatchResultInput): Result<TournamentResult> =
        withContext(ioDispatcher) {
            runCatching {
                val matchEntity = tournamentDao.getMatchById(result.tournamentMatchId)
                    ?: throw IllegalArgumentException("Tournament match not found.")
                val snapshot = getTournamentSnapshot(matchEntity.tournamentId)
                    ?: throw IllegalArgumentException("Tournament not found.")

                val outcome = tournamentEngine.applyMatchResult(snapshot, result)
                val updated = outcome.snapshot

                database.withTransaction {
                    tournamentDao.updateTournament(updated.metadata.toEntity())
                    tournamentDao.upsertParticipants(updated.participants.map { it.toEntity() })
                    tournamentDao.upsertRounds(updated.rounds.map { it.toEntity() })
                    tournamentDao.upsertMatches(updated.matches.map { it.toEntity() })
                    tournamentDao.deleteStandingsForTournament(updated.metadata.tournamentId)
                    tournamentDao.upsertStandings(updated.standings.map { it.toEntity() })
                }

                // Restrained in-app notifications + real achievement unlocks
                val banners = mutableListOf<UnlockedAchievementBanner>()
                val winner = result.winnerParticipantId?.let { updated.participantById[it] }
                if (outcome.tournamentCompleted) {
                    val champ = updated.champion
                    if (champ != null) {
                        banners += UnlockedAchievementBanner(
                            code = "TOURNAMENT_VICTORY_${updated.metadata.tournamentId}",
                            title = "Champion: ${champ.displayName}",
                            description = "${updated.metadata.name} complete (${updated.metadata.format.displayName}).",
                            category = AchievementCategory.COMPETITIVE,
                            iconKey = "crown",
                            playerName = champ.displayName
                        )
                        if (champ.playerId != null) {
                            banners += achievementRepository.unlockAchievementByCode(
                                champ.playerId,
                                champ.displayName,
                                "TOURNAMENT_CHAMPION",
                                result.completedAtEpochMs
                            )
                            if (updated.metadata.format == TournamentFormat.ROUND_RABIN ||
                                updated.metadata.format == TournamentFormat.LEAGUE
                            ) {
                                banners += achievementRepository.unlockAchievementByCode(
                                    champ.playerId,
                                    champ.displayName,
                                    "TOURNAMENT_ROUND_ROBIN_KING",
                                    result.completedAtEpochMs
                                )
                            }
                        }
                    }
                } else if (outcome.roundAdvanced) {
                    banners += UnlockedAchievementBanner(
                        code = "TOURNAMENT_ROUND_${updated.metadata.tournamentId}_${updated.metadata.currentRound}",
                        title = "Round ${updated.metadata.currentRound} Ready",
                        description = winner?.let { "${it.displayName} advanced in ${updated.metadata.name}." }
                            ?: "${updated.metadata.name} progressed to the next round.",
                        category = AchievementCategory.COMPETITIVE,
                        iconKey = "trophy",
                        playerName = updated.metadata.name
                    )
                }

                // Unlock TOURNAMENT_DEBUT for any human local profile participating in this completed match
                val finishedMatch = updated.matches.firstOrNull { it.tournamentMatchId == result.tournamentMatchId }
                if (finishedMatch != null && finishedMatch.status == TournamentMatchStatus.COMPLETED) {
                    listOfNotNull(finishedMatch.participantAId, finishedMatch.participantBId)
                        .mapNotNull { updated.participantById[it] }
                        .filter { it.type == ParticipantType.LOCAL_PROFILE && !it.playerId.isNullOrBlank() }
                        .forEach { p ->
                            banners += achievementRepository.unlockAchievementByCode(
                                p.playerId!!,
                                p.displayName,
                                "TOURNAMENT_DEBUT",
                                result.completedAtEpochMs
                            )
                        }
                }

                if (banners.isNotEmpty()) {
                    achievementUnlockNotifier.notifyUnlocked(banners)
                }

                outcome
            }
        }

    override suspend fun deleteTournament(tournamentId: String) {
        withContext(ioDispatcher) {
            tournamentDao.deleteTournament(tournamentId)
        }
    }

    private fun TournamentEntity.toDomain() = TournamentMetadata(
        tournamentId = tournamentId,
        name = name,
        gameId = GameId.fromKey(gameId) ?: GameId.PULI_MEKA,
        format = TournamentFormat.fromKey(format),
        status = TournamentStatus.fromKey(status),
        rulesetId = rulesetId,
        aiDifficulty = AIDifficulty.fromStorageKey(aiDifficulty),
        participantCount = participantCount,
        winPoints = winPoints,
        drawPoints = drawPoints,
        lossPoints = lossPoints,
        leagueLegs = leagueLegs,
        grandFinalResetEnabled = grandFinalResetEnabled,
        currentRound = currentRound,
        championParticipantId = championParticipantId,
        runnerUpParticipantId = runnerUpParticipantId,
        scheduledStartEpochMs = scheduledStartEpochMs,
        durationLabel = durationLabel,
        createdAtEpochMs = createdAtEpochMs,
        updatedAtEpochMs = updatedAtEpochMs,
        completedAtEpochMs = completedAtEpochMs
    )

    private fun TournamentMetadata.toEntity() = TournamentEntity(
        tournamentId = tournamentId,
        name = name,
        gameId = gameId.stableKey,
        format = format.name,
        status = status.name,
        rulesetId = rulesetId,
        aiDifficulty = aiDifficulty?.name,
        participantCount = participantCount,
        winPoints = winPoints,
        drawPoints = drawPoints,
        lossPoints = lossPoints,
        leagueLegs = leagueLegs,
        grandFinalResetEnabled = grandFinalResetEnabled,
        currentRound = currentRound,
        championParticipantId = championParticipantId,
        runnerUpParticipantId = runnerUpParticipantId,
        scheduledStartEpochMs = scheduledStartEpochMs,
        durationLabel = durationLabel,
        createdAtEpochMs = createdAtEpochMs,
        updatedAtEpochMs = updatedAtEpochMs,
        completedAtEpochMs = completedAtEpochMs
    )

    private fun TournamentParticipantEntity.toDomain() = TournamentParticipant(
        tournamentId = tournamentId,
        participantId = participantId,
        displayName = displayName,
        type = ParticipantType.fromKey(participantType),
        playerId = playerId,
        avatar = PlayerAvatar.fromId(avatarId),
        colorToken = colorToken,
        aiDifficulty = AIDifficulty.fromStorageKey(aiDifficulty),
        seedNumber = seedNumber,
        isEliminated = isEliminated,
        lossesCount = lossesCount
    )

    private fun TournamentParticipant.toEntity() = TournamentParticipantEntity(
        tournamentId = tournamentId,
        participantId = participantId,
        displayName = displayName,
        participantType = type.name,
        playerId = playerId,
        avatarId = avatar.id,
        colorToken = colorToken,
        aiDifficulty = aiDifficulty?.name,
        seedNumber = seedNumber,
        isEliminated = isEliminated,
        lossesCount = lossesCount
    )

    private fun TournamentRoundEntity.toDomain() = TournamentRound(
        tournamentId = tournamentId,
        bracketType = BracketType.fromKey(bracketType),
        roundNumber = roundNumber,
        name = name,
        isCompleted = isCompleted
    )

    private fun TournamentRound.toEntity() = TournamentRoundEntity(
        tournamentId = tournamentId,
        bracketType = bracketType.name,
        roundNumber = roundNumber,
        name = name,
        isCompleted = isCompleted
    )

    private fun TournamentMatchEntity.toDomain() = TournamentMatch(
        tournamentMatchId = tournamentMatchId,
        tournamentId = tournamentId,
        matchKey = matchKey,
        bracketType = BracketType.fromKey(bracketType),
        roundNumber = roundNumber,
        matchOrder = matchOrder,
        participantAId = participantAId,
        participantBId = participantBId,
        status = TournamentMatchStatus.fromKey(status),
        isBye = isBye,
        winnerParticipantId = winnerParticipantId,
        loserParticipantId = loserParticipantId,
        isDraw = isDraw,
        resultApplied = resultApplied,
        linkedGameMatchId = linkedGameMatchId,
        nextWinnerMatchKey = nextWinnerMatchKey,
        nextWinnerSlot = nextWinnerSlot,
        nextLoserMatchKey = nextLoserMatchKey,
        nextLoserSlot = nextLoserSlot,
        moveCount = moveCount,
        durationMs = durationMs,
        summaryNote = summaryNote,
        completedAtEpochMs = completedAtEpochMs
    )

    private fun TournamentMatch.toEntity() = TournamentMatchEntity(
        tournamentMatchId = tournamentMatchId,
        tournamentId = tournamentId,
        matchKey = matchKey,
        bracketType = bracketType.name,
        roundNumber = roundNumber,
        matchOrder = matchOrder,
        participantAId = participantAId,
        participantBId = participantBId,
        status = status.name,
        isBye = isBye,
        winnerParticipantId = winnerParticipantId,
        loserParticipantId = loserParticipantId,
        isDraw = isDraw,
        resultApplied = resultApplied,
        linkedGameMatchId = linkedGameMatchId,
        nextWinnerMatchKey = nextWinnerMatchKey,
        nextWinnerSlot = nextWinnerSlot,
        nextLoserMatchKey = nextLoserMatchKey,
        nextLoserSlot = nextLoserSlot,
        moveCount = moveCount,
        durationMs = durationMs,
        summaryNote = summaryNote,
        completedAtEpochMs = completedAtEpochMs
    )

    private fun TournamentStandingEntity.toDomain() = TournamentStanding(
        tournamentId = tournamentId,
        participantId = participantId,
        rank = rank,
        matchesPlayed = matchesPlayed,
        wins = wins,
        draws = draws,
        losses = losses,
        points = points,
        winPercentage = winPercentage,
        tieBreakerScore = tieBreakerScore
    )

    private fun TournamentStanding.toEntity() = TournamentStandingEntity(
        tournamentId = tournamentId,
        participantId = participantId,
        rank = rank,
        matchesPlayed = matchesPlayed,
        wins = wins,
        draws = draws,
        losses = losses,
        points = points,
        winPercentage = winPercentage,
        tieBreakerScore = tieBreakerScore
    )
}
