package com.example.domain.tournament

import com.example.core.model.GameId
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.ceil
import kotlin.math.log2
import kotlin.math.pow

/**
 * Pure, deterministic offline tournament engine supporting:
 * - Single Elimination (with BYEs for odd / non-power-of-two counts)
 * - Double Elimination (Winners + Losers + Grand Final + optional GF Reset)
 * - Round Robin (circle-method schedule with odd-count BYEs)
 * - League (multi-leg Round Robin with configurable points scoring)
 *
 * All bracket progression and standings calculations live strictly here—never in Compose UI.
 */
@Singleton
class TournamentEngine @Inject constructor() {

    companion object {
        const val BYE_SENTINEL = "__BYE__"
        const val SLOT_A = "A"
        const val SLOT_B = "B"

        /**
         * Games whose AI opponents implement genuine game-specific strategy/search.
         * Snakes & Ladders uses only a fair chance-based auto-roller, NOT strategic AI.
         */
        val VERIFIED_AI_GAMES: Set<GameId> = setOf(
            GameId.PULI_MEKA,
            GameId.NAVAKANKARI,
            GameId.ALQUERQUE,
            GameId.CHOWKA_BARA,
            GameId.ASHTA_CHAMMA,
            GameId.PACHISI,
            GameId.PAGADE
        )

        fun supportsVerifiedAi(gameId: GameId): Boolean = gameId in VERIFIED_AI_GAMES
    }

    fun validate(config: TournamentConfiguration): TournamentValidationResult {
        val errors = mutableListOf<String>()
        if (config.name.trim().isEmpty()) {
            errors += "Tournament name cannot be empty."
        }
        val count = config.participants.size
        if (count < config.format.minParticipants || count > config.format.maxParticipants) {
            errors += "${config.format.displayName} requires ${config.format.minParticipants}–${config.format.maxParticipants} participants."
        }
        val duplicateIds = config.participants.groupBy { it.participantId }.filterValues { it.size > 1 }.keys
        if (duplicateIds.isNotEmpty()) {
            errors += "Duplicate participant entries are not allowed."
        }
        val profileIds = config.participants
            .filter { it.type == ParticipantType.LOCAL_PROFILE && !it.playerId.isNullOrBlank() }
            .map { it.playerId!! }
        if (profileIds.size != profileIds.toSet().size) {
            errors += "A local player profile cannot enter the same tournament twice."
        }
        if (config.participants.any { it.displayName.trim().isEmpty() }) {
            errors += "Every participant must have a display name."
        }
        val hasAi = config.participants.any { it.type == ParticipantType.VERIFIED_AI }
        if (hasAi && !supportsVerifiedAi(config.gameId)) {
            errors += "${config.gameId.stableKey} uses a chance-based auto-roller, not strategic AI. Add human players for this tournament."
        }
        if (config.format == TournamentFormat.LEAGUE && config.leagueLegs !in 1..4) {
            errors += "League rounds must be between 1 and 4 legs."
        }
        if (config.winPoints <= config.drawPoints || config.drawPoints < config.lossPoints) {
            errors += "Scoring must satisfy winPoints > drawPoints >= lossPoints."
        }
        return if (errors.isEmpty()) TournamentValidationResult.Valid
        else TournamentValidationResult.Invalid(errors)
    }

    fun createTournament(
        config: TournamentConfiguration,
        nowEpochMs: Long = System.currentTimeMillis()
    ): TournamentSnapshot {
        val validation = validate(config)
        require(validation is TournamentValidationResult.Valid) {
            (validation as TournamentValidationResult.Invalid).errors.joinToString("; ")
        }

        val participants = config.participants.mapIndexed { index, input ->
            TournamentParticipant(
                tournamentId = config.tournamentId,
                participantId = input.participantId,
                displayName = input.displayName.trim(),
                type = input.type,
                playerId = input.playerId,
                avatar = input.avatar,
                colorToken = input.colorToken,
                aiDifficulty = if (input.type == ParticipantType.VERIFIED_AI) {
                    input.aiDifficulty ?: config.aiDifficulty
                } else null,
                seedNumber = index + 1
            )
        }

        val (rounds, rawMatches) = when (config.format) {
            TournamentFormat.SINGLE_ELIMINATION -> buildSingleElimination(config.tournamentId, participants)
            TournamentFormat.DOUBLE_ELIMINATION -> buildDoubleElimination(config.tournamentId, participants, config.grandFinalResetEnabled)
            TournamentFormat.ROUND_RABIN -> buildRoundRobin(config.tournamentId, participants, BracketType.ROUND_ROBIN, legs = 1)
            TournamentFormat.LEAGUE -> buildRoundRobin(config.tournamentId, participants, BracketType.LEAGUE, legs = config.leagueLegs)
        }

        val metadata = TournamentMetadata(
            tournamentId = config.tournamentId,
            name = config.name.trim(),
            gameId = config.gameId,
            format = config.format,
            status = TournamentStatus.IN_PROGRESS,
            rulesetId = config.rulesetId,
            aiDifficulty = config.aiDifficulty,
            participantCount = participants.size,
            winPoints = config.winPoints,
            drawPoints = config.drawPoints,
            lossPoints = config.lossPoints,
            leagueLegs = if (config.format == TournamentFormat.LEAGUE) config.leagueLegs else 1,
            grandFinalResetEnabled = config.grandFinalResetEnabled,
            currentRound = 1,
            championParticipantId = null,
            runnerUpParticipantId = null,
            scheduledStartEpochMs = config.scheduledStartEpochMs,
            durationLabel = config.durationLabel,
            createdAtEpochMs = nowEpochMs,
            updatedAtEpochMs = nowEpochMs,
            completedAtEpochMs = null
        )

        val initial = TournamentSnapshot(
            metadata = metadata,
            participants = participants,
            rounds = rounds,
            matches = rawMatches,
            standings = emptyList()
        )
        return resolveAndRecompute(initial, nowEpochMs)
    }

    /**
     * Applies a real completed match result idempotently.
     * Duplicate applications for the same match are safely ignored.
     */
    fun applyMatchResult(
        snapshot: TournamentSnapshot,
        result: TournamentMatchResultInput
    ): TournamentResult {
        val targetIndex = snapshot.matches.indexOfFirst { it.tournamentMatchId == result.tournamentMatchId }
        require(targetIndex >= 0) { "Tournament match ${result.tournamentMatchId} not found." }
        val target = snapshot.matches[targetIndex]

        if (target.resultApplied || target.status == TournamentMatchStatus.COMPLETED || target.isBye) {
            return TournamentResult(
                snapshot = snapshot,
                winnerAdvanced = false,
                roundAdvanced = false,
                tournamentCompleted = snapshot.metadata.status == TournamentStatus.COMPLETED
            )
        }

        val participantA = target.participantAId ?: error("Participant A missing on match ${target.matchKey}")
        val participantB = target.participantBId ?: error("Participant B missing on match ${target.matchKey}")
        require(participantA != BYE_SENTINEL && participantB != BYE_SENTINEL) {
            "Cannot manually apply result to a BYE match."
        }

        val isElimination = snapshot.metadata.format == TournamentFormat.SINGLE_ELIMINATION ||
            snapshot.metadata.format == TournamentFormat.DOUBLE_ELIMINATION

        if (result.isDraw) {
            if (isElimination) {
                val resetMatch = target.copy(
                    status = TournamentMatchStatus.READY,
                    linkedGameMatchId = null,
                    summaryNote = "Ended in a draw — rematch required to advance."
                )
                val nextMatches = snapshot.matches.toMutableList().also { it[targetIndex] = resetMatch }
                val updated = snapshot.copy(
                    matches = nextMatches,
                    metadata = snapshot.metadata.copy(updatedAtEpochMs = result.completedAtEpochMs)
                )
                return TournamentResult(
                    snapshot = updated,
                    winnerAdvanced = false,
                    roundAdvanced = false,
                    tournamentCompleted = false,
                    drawRequiresRematch = true
                )
            } else {
                val doneMatch = target.copy(
                    status = TournamentMatchStatus.COMPLETED,
                    isDraw = true,
                    winnerParticipantId = null,
                    loserParticipantId = null,
                    resultApplied = true,
                    linkedGameMatchId = result.linkedGameMatchId ?: target.linkedGameMatchId,
                    moveCount = result.moveCount,
                    durationMs = result.durationMs,
                    summaryNote = result.summaryNote ?: "Draw",
                    completedAtEpochMs = result.completedAtEpochMs
                )
                val nextMatches = snapshot.matches.toMutableList().also { it[targetIndex] = doneMatch }
                val updated = resolveAndRecompute(snapshot.copy(matches = nextMatches), result.completedAtEpochMs)
                return TournamentResult(
                    snapshot = updated,
                    winnerAdvanced = false,
                    roundAdvanced = updated.metadata.currentRound > snapshot.metadata.currentRound,
                    tournamentCompleted = updated.metadata.status == TournamentStatus.COMPLETED
                )
            }
        }

        val winnerId = requireNotNull(result.winnerParticipantId) {
            "Winner participant ID is required for non-draw match results."
        }
        require(winnerId == participantA || winnerId == participantB) {
            "Winner $winnerId is not a participant in match ${target.matchKey}."
        }
        val loserId = if (winnerId == participantA) participantB else participantA

        val doneMatch = target.copy(
            status = TournamentMatchStatus.COMPLETED,
            isDraw = false,
            winnerParticipantId = winnerId,
            loserParticipantId = loserId,
            resultApplied = true,
            linkedGameMatchId = result.linkedGameMatchId ?: target.linkedGameMatchId,
            moveCount = result.moveCount,
            durationMs = result.durationMs,
            summaryNote = result.summaryNote,
            completedAtEpochMs = result.completedAtEpochMs
        )

        val nextMatches = snapshot.matches.toMutableList().also { it[targetIndex] = doneMatch }
        val advanced = propagateSlot(
            matches = nextMatches,
            targetKey = doneMatch.nextWinnerMatchKey,
            targetSlot = doneMatch.nextWinnerSlot,
            participantId = winnerId
        )

        if (doneMatch.nextLoserMatchKey != null && doneMatch.nextLoserSlot != null) {
            propagateSlot(
                matches = nextMatches,
                targetKey = doneMatch.nextLoserMatchKey,
                targetSlot = doneMatch.nextLoserSlot,
                participantId = loserId
            )
        }

        // Special Double Elimination Grand Final Reset logic:
        if (snapshot.metadata.format == TournamentFormat.DOUBLE_ELIMINATION &&
            doneMatch.matchKey == "GF1_M0" &&
            snapshot.metadata.grandFinalResetEnabled
        ) {
            val gf2Index = nextMatches.indexOfFirst { it.matchKey == "GF2_M0" }
            if (gf2Index >= 0) {
                if (winnerId == participantB) {
                    // Losers bracket champion defeated Winners bracket champion -> reset final!
                    nextMatches[gf2Index] = nextMatches[gf2Index].copy(
                        participantAId = participantA,
                        participantBId = participantB,
                        status = TournamentMatchStatus.READY,
                        summaryNote = "Bracket reset! Winner takes the title."
                    )
                } else {
                    // Undefeated Winners champion won GF1 -> GF2 unnecessary
                    nextMatches[gf2Index] = nextMatches[gf2Index].copy(
                        status = TournamentMatchStatus.BYE,
                        isBye = true,
                        summaryNote = "Not required — Winners champion won Grand Final."
                    )
                }
            }
        }

        val updated = resolveAndRecompute(snapshot.copy(matches = nextMatches), result.completedAtEpochMs)
        return TournamentResult(
            snapshot = updated,
            winnerAdvanced = advanced || doneMatch.nextWinnerMatchKey != null,
            roundAdvanced = updated.metadata.currentRound > snapshot.metadata.currentRound,
            tournamentCompleted = updated.metadata.status == TournamentStatus.COMPLETED
        )
    }

    private fun resolveAndRecompute(
        snapshot: TournamentSnapshot,
        nowEpochMs: Long
    ): TournamentSnapshot {
        val matches = snapshot.matches.toMutableList()

        // Propagate BYEs and READY statuses until fixed point.
        var changed = true
        var guard = 0
        while (changed && guard < 40) {
            changed = false
            guard++
            for (i in matches.indices) {
                val m = matches[i]
                if (m.status == TournamentMatchStatus.COMPLETED || m.resultApplied) continue
                if (m.matchKey == "GF2_M0" && m.isBye) continue

                val a = m.participantAId
                val b = m.participantBId

                // Both slots BYE -> propagate BYE forward
                if (a == BYE_SENTINEL && b == BYE_SENTINEL) {
                    if (!m.isBye || m.status != TournamentMatchStatus.BYE) {
                        matches[i] = m.copy(isBye = true, status = TournamentMatchStatus.BYE, winnerParticipantId = BYE_SENTINEL)
                        propagateSlot(matches, m.nextWinnerMatchKey, m.nextWinnerSlot, BYE_SENTINEL)
                        propagateSlot(matches, m.nextLoserMatchKey, m.nextLoserSlot, BYE_SENTINEL)
                        changed = true
                    }
                    continue
                }

                // One slot real player, other slot BYE -> auto-advance real player
                if (a != null && a != BYE_SENTINEL && b == BYE_SENTINEL) {
                    matches[i] = m.copy(
                        isBye = true,
                        status = TournamentMatchStatus.BYE,
                        winnerParticipantId = a,
                        loserParticipantId = BYE_SENTINEL,
                        summaryNote = "Automatic BYE advance"
                    )
                    propagateSlot(matches, m.nextWinnerMatchKey, m.nextWinnerSlot, a)
                    propagateSlot(matches, m.nextLoserMatchKey, m.nextLoserSlot, BYE_SENTINEL)
                    changed = true
                    continue
                }
                if (b != null && b != BYE_SENTINEL && a == BYE_SENTINEL) {
                    matches[i] = m.copy(
                        isBye = true,
                        status = TournamentMatchStatus.BYE,
                        winnerParticipantId = b,
                        loserParticipantId = BYE_SENTINEL,
                        summaryNote = "Automatic BYE advance"
                    )
                    propagateSlot(matches, m.nextWinnerMatchKey, m.nextWinnerSlot, b)
                    propagateSlot(matches, m.nextLoserMatchKey, m.nextLoserSlot, BYE_SENTINEL)
                    changed = true
                    continue
                }

                // Both real players assigned -> mark READY (unless already IN_PROGRESS)
                if (a != null && b != null && a != BYE_SENTINEL && b != BYE_SENTINEL) {
                    if (m.status == TournamentMatchStatus.PENDING) {
                        matches[i] = m.copy(status = TournamentMatchStatus.READY)
                        changed = true
                    }
                }
            }
        }

        // Update participant loss counts and elimination status
        val realCompleted = matches.filter { !it.isBye && it.status == TournamentMatchStatus.COMPLETED }
        val lossesByParticipant = mutableMapOf<String, Int>()
        realCompleted.forEach { m ->
            val loser = m.loserParticipantId
            if (loser != null && loser != BYE_SENTINEL) {
                lossesByParticipant[loser] = (lossesByParticipant[loser] ?: 0) + 1
            }
        }
        val updatedParticipants = snapshot.participants.map { p ->
            val losses = lossesByParticipant[p.participantId] ?: 0
            val eliminated = when (snapshot.metadata.format) {
                TournamentFormat.SINGLE_ELIMINATION -> losses >= 1
                TournamentFormat.DOUBLE_ELIMINATION -> losses >= 2
                TournamentFormat.ROUND_RABIN, TournamentFormat.LEAGUE -> false
            }
            p.copy(lossesCount = losses, isEliminated = eliminated)
        }

        // Update round completion flags
        val updatedRounds = snapshot.rounds.map { round ->
            val roundMatches = matches.filter {
                it.bracketType == round.bracketType && it.roundNumber == round.roundNumber
            }
            val complete = roundMatches.isNotEmpty() && roundMatches.all {
                it.status == TournamentMatchStatus.COMPLETED || it.status == TournamentMatchStatus.BYE
            }
            round.copy(isCompleted = complete)
        }

        // Recompute standings deterministically
        val standings = computeStandings(snapshot.metadata, updatedParticipants, realCompleted)

        // Determine completion, champion, runner-up
        val (championId, runnerUpId, isCompleted) = determineOutcome(
            metadata = snapshot.metadata,
            matches = matches,
            standings = standings
        )

        val currentRound = matches
            .filter { !it.isBye && (it.status == TournamentMatchStatus.READY || it.status == TournamentMatchStatus.IN_PROGRESS || it.status == TournamentMatchStatus.PENDING) }
            .minOfOrNull { it.roundNumber }
            ?: (updatedRounds.maxOfOrNull { it.roundNumber } ?: 1)

        val updatedMeta = snapshot.metadata.copy(
            status = if (isCompleted) TournamentStatus.COMPLETED else TournamentStatus.IN_PROGRESS,
            currentRound = currentRound,
            championParticipantId = championId,
            runnerUpParticipantId = runnerUpId,
            updatedAtEpochMs = nowEpochMs,
            completedAtEpochMs = if (isCompleted) snapshot.metadata.completedAtEpochMs ?: nowEpochMs else null
        )

        return snapshot.copy(
            metadata = updatedMeta,
            participants = updatedParticipants,
            rounds = updatedRounds,
            matches = matches,
            standings = standings
        )
    }

    private fun determineOutcome(
        metadata: TournamentMetadata,
        matches: List<TournamentMatch>,
        standings: List<TournamentStanding>
    ): Triple<String?, String?, Boolean> = when (metadata.format) {
        TournamentFormat.SINGLE_ELIMINATION -> {
            val finalMatch = matches.filter { it.bracketType == BracketType.WINNERS }
                .maxByOrNull { it.roundNumber }
            if (finalMatch != null && finalMatch.status == TournamentMatchStatus.COMPLETED && finalMatch.winnerParticipantId != null) {
                Triple(finalMatch.winnerParticipantId, finalMatch.loserParticipantId, true)
            } else {
                Triple(null, null, false)
            }
        }
        TournamentFormat.DOUBLE_ELIMINATION -> {
            val gf1 = matches.firstOrNull { it.matchKey == "GF1_M0" }
            val gf2 = matches.firstOrNull { it.matchKey == "GF2_M0" }
            when {
                gf1 == null || gf1.status != TournamentMatchStatus.COMPLETED -> Triple(null, null, false)
                !metadata.grandFinalResetEnabled -> Triple(gf1.winnerParticipantId, gf1.loserParticipantId, true)
                gf1.winnerParticipantId == gf1.participantAId -> Triple(gf1.winnerParticipantId, gf1.loserParticipantId, true)
                gf2 != null && gf2.status == TournamentMatchStatus.COMPLETED -> Triple(gf2.winnerParticipantId, gf2.loserParticipantId, true)
                else -> Triple(null, null, false)
            }
        }
        TournamentFormat.ROUND_RABIN, TournamentFormat.LEAGUE -> {
            val realMatches = matches.filter { !it.isBye }
            val allDone = realMatches.isNotEmpty() && realMatches.all { it.status == TournamentMatchStatus.COMPLETED }
            if (allDone) {
                Triple(standings.getOrNull(0)?.participantId, standings.getOrNull(1)?.participantId, true)
            } else {
                Triple(null, null, false)
            }
        }
    }

    fun computeStandings(
        metadata: TournamentMetadata,
        participants: List<TournamentParticipant>,
        completedRealMatches: List<TournamentMatch>
    ): List<TournamentStanding> {
        data class Acc(
            var played: Int = 0,
            var wins: Int = 0,
            var draws: Int = 0,
            var losses: Int = 0
        )

        val accMap = participants.associate { it.participantId to Acc() }
        val h2hWins = mutableMapOf<Pair<String, String>, Int>()

        completedRealMatches.forEach { m ->
            val a = m.participantAId ?: return@forEach
            val b = m.participantBId ?: return@forEach
            val accA = accMap[a] ?: return@forEach
            val accB = accMap[b] ?: return@forEach
            accA.played++
            accB.played++
            if (m.isDraw) {
                accA.draws++
                accB.draws++
            } else if (m.winnerParticipantId == a) {
                accA.wins++
                accB.losses++
                h2hWins[a to b] = (h2hWins[a to b] ?: 0) + 1
            } else if (m.winnerParticipantId == b) {
                accB.wins++
                accA.losses++
                h2hWins[b to a] = (h2hWins[b to a] ?: 0) + 1
            }
        }

        val raw = participants.map { p ->
            val acc = accMap[p.participantId] ?: Acc()
            val pts = acc.wins * metadata.winPoints + acc.draws * metadata.drawPoints + acc.losses * metadata.lossPoints
            val winPct = if (acc.played > 0) (acc.wins.toFloat() / acc.played.toFloat()) * 100f else 0f
            val tbScore = acc.wins * 10 - acc.losses * 2
            Triple(
                p,
                TournamentStanding(
                    tournamentId = metadata.tournamentId,
                    participantId = p.participantId,
                    rank = 1,
                    matchesPlayed = acc.played,
                    wins = acc.wins,
                    draws = acc.draws,
                    losses = acc.losses,
                    points = pts,
                    winPercentage = winPct,
                    tieBreakerScore = tbScore
                ),
                acc
            )
        }

        val sorted = raw.sortedWith { (p1, s1, _), (p2, s2, _) ->
            when {
                s1.points != s2.points -> s2.points.compareTo(s1.points)
                s1.wins != s2.wins -> s2.wins.compareTo(s1.wins)
                else -> {
                    val h2h1 = h2hWins[p1.participantId to p2.participantId] ?: 0
                    val h2h2 = h2hWins[p2.participantId to p1.participantId] ?: 0
                    when {
                        h2h1 != h2h2 -> h2h2.compareTo(h2h1)
                        s1.winPercentage != s2.winPercentage -> s2.winPercentage.compareTo(s1.winPercentage)
                        s1.losses != s2.losses -> s1.losses.compareTo(s2.losses)
                        else -> p1.seedNumber.compareTo(p2.seedNumber)
                    }
                }
            }
        }

        return sorted.mapIndexed { index, (_, standing, _) ->
            standing.copy(rank = index + 1)
        }
    }

    private fun propagateSlot(
        matches: MutableList<TournamentMatch>,
        targetKey: String?,
        targetSlot: String?,
        participantId: String
    ): Boolean {
        if (targetKey == null || targetSlot == null) return false
        val idx = matches.indexOfFirst { it.matchKey == targetKey }
        if (idx < 0) return false
        val current = matches[idx]
        matches[idx] = if (targetSlot == SLOT_A) {
            current.copy(participantAId = participantId)
        } else {
            current.copy(participantBId = participantId)
        }
        return true
    }

    private fun buildSingleElimination(
        tournamentId: String,
        participants: List<TournamentParticipant>
    ): Pair<List<TournamentRound>, List<TournamentMatch>> {
        val n = participants.size
        val bracketSize = nextPowerOfTwo(n).coerceAtLeast(2)
        val totalRounds = log2(bracketSize.toDouble()).toInt().coerceAtLeast(1)
        val seededSlots = standardSeedOrder(bracketSize).map { seed ->
            participants.getOrNull(seed - 1)?.participantId ?: BYE_SENTINEL
        }

        val rounds = mutableListOf<TournamentRound>()
        val matches = mutableListOf<TournamentMatch>()

        for (round in 1..totalRounds) {
            val matchCount = bracketSize / 2.0.pow(round).toInt()
            val roundName = when (totalRounds - round) {
                0 -> "Final"
                1 -> "Semifinals"
                2 -> "Quarterfinals"
                else -> "Round $round"
            }
            rounds += TournamentRound(tournamentId, BracketType.WINNERS, round, roundName, false)

            for (m in 0 until matchCount) {
                val key = "W${round}_M$m"
                val nextKey = if (round < totalRounds) "W${round + 1}_M${m / 2}" else null
                val nextSlot = if (round < totalRounds) {
                    if (m % 2 == 0) SLOT_A else SLOT_B
                } else null

                val slotA = if (round == 1) seededSlots[m * 2] else null
                val slotB = if (round == 1) seededSlots[m * 2 + 1] else null

                matches += TournamentMatch(
                    tournamentMatchId = "${tournamentId}_$key",
                    tournamentId = tournamentId,
                    matchKey = key,
                    bracketType = BracketType.WINNERS,
                    roundNumber = round,
                    matchOrder = m,
                    participantAId = slotA,
                    participantBId = slotB,
                    status = TournamentMatchStatus.PENDING,
                    nextWinnerMatchKey = nextKey,
                    nextWinnerSlot = nextSlot
                )
            }
        }
        return rounds to matches
    }

    private fun buildDoubleElimination(
        tournamentId: String,
        participants: List<TournamentParticipant>,
        resetEnabled: Boolean
    ): Pair<List<TournamentRound>, List<TournamentMatch>> {
        val n = participants.size
        val rounds = mutableListOf<TournamentRound>()
        val matches = mutableListOf<TournamentMatch>()

        if (n == 2) {
            rounds += TournamentRound(tournamentId, BracketType.WINNERS, 1, "Winners Final", false)
            rounds += TournamentRound(tournamentId, BracketType.GRAND_FINAL, 1, "Grand Final", false)
            matches += TournamentMatch(
                tournamentMatchId = "${tournamentId}_W1_M0",
                tournamentId = tournamentId,
                matchKey = "W1_M0",
                bracketType = BracketType.WINNERS,
                roundNumber = 1,
                matchOrder = 0,
                participantAId = participants[0].participantId,
                participantBId = participants[1].participantId,
                status = TournamentMatchStatus.READY,
                nextWinnerMatchKey = "GF1_M0",
                nextWinnerSlot = SLOT_A,
                nextLoserMatchKey = "GF1_M0",
                nextLoserSlot = SLOT_B
            )
            matches += TournamentMatch(
                tournamentMatchId = "${tournamentId}_GF1_M0",
                tournamentId = tournamentId,
                matchKey = "GF1_M0",
                bracketType = BracketType.GRAND_FINAL,
                roundNumber = 1,
                matchOrder = 0,
                participantAId = null,
                participantBId = null,
                status = TournamentMatchStatus.PENDING
            )
            if (resetEnabled) {
                matches += TournamentMatch(
                    tournamentMatchId = "${tournamentId}_GF2_M0",
                    tournamentId = tournamentId,
                    matchKey = "GF2_M0",
                    bracketType = BracketType.GRAND_FINAL,
                    roundNumber = 2,
                    matchOrder = 0,
                    participantAId = null,
                    participantBId = null,
                    status = TournamentMatchStatus.PENDING,
                    summaryNote = "Bracket reset (played only if Losers winner takes GF1)"
                )
            }
            return rounds to matches
        }

        // Standard exact Double Elimination for size 4 (3–4 players) or size 8 (5–8 players)
        val bracketSize = nextPowerOfTwo(n).coerceIn(4, 8)
        val wRounds = log2(bracketSize.toDouble()).toInt()
        val seededSlots = standardSeedOrder(bracketSize).map { seed ->
            participants.getOrNull(seed - 1)?.participantId ?: BYE_SENTINEL
        }

        // Winners Bracket rounds
        for (r in 1..wRounds) {
            val matchCount = bracketSize / 2.0.pow(r).toInt()
            val label = when {
                r == wRounds -> "Winners Final"
                r == wRounds - 1 -> "Winners Semis"
                else -> "Winners R$r"
            }
            rounds += TournamentRound(tournamentId, BracketType.WINNERS, r, label, false)

            for (m in 0 until matchCount) {
                val key = "W${r}_M$m"
                val nextWKey = if (r < wRounds) "W${r + 1}_M${m / 2}" else "GF1_M0"
                val nextWSlot = if (r < wRounds) (if (m % 2 == 0) SLOT_A else SLOT_B) else SLOT_A

                val (nextLKey, nextLSlot) = when {
                    r == 1 -> "L1_M${m / 2}" to (if (m % 2 == 0) SLOT_A else SLOT_B)
                    r == wRounds -> "L${(wRounds - 1) * 2}_M0" to SLOT_A
                    else -> {
                        val targetRound = (r - 1) * 2
                        val crossedOrder = (matchCount - 1) - m
                        "L${targetRound}_M$crossedOrder" to SLOT_A
                    }
                }

                matches += TournamentMatch(
                    tournamentMatchId = "${tournamentId}_$key",
                    tournamentId = tournamentId,
                    matchKey = key,
                    bracketType = BracketType.WINNERS,
                    roundNumber = r,
                    matchOrder = m,
                    participantAId = if (r == 1) seededSlots[m * 2] else null,
                    participantBId = if (r == 1) seededSlots[m * 2 + 1] else null,
                    status = TournamentMatchStatus.PENDING,
                    nextWinnerMatchKey = nextWKey,
                    nextWinnerSlot = nextWSlot,
                    nextLoserMatchKey = nextLKey,
                    nextLoserSlot = nextLSlot
                )
            }
        }

        // Losers Bracket rounds: total = 2 * (wRounds - 1)
        val totalLoserRounds = 2 * (wRounds - 1)
        for (lr in 1..totalLoserRounds) {
            val matchCount = bracketSize / 2.0.pow(ceil(lr / 2.0) + 1).toInt()
            val label = if (lr == totalLoserRounds) "Losers Final" else "Losers R$lr"
            rounds += TournamentRound(tournamentId, BracketType.LOSERS, lr, label, false)

            for (m in 0 until matchCount) {
                val key = "L${lr}_M$m"
                val (nextWKey, nextWSlot) = when {
                    lr == totalLoserRounds -> "GF1_M0" to SLOT_B
                    lr % 2 == 1 -> "L${lr + 1}_M$m" to SLOT_B // advances into even round vs W-dropout
                    else -> "L${lr + 1}_M${m / 2}" to (if (m % 2 == 0) SLOT_A else SLOT_B)
                }

                matches += TournamentMatch(
                    tournamentMatchId = "${tournamentId}_$key",
                    tournamentId = tournamentId,
                    matchKey = key,
                    bracketType = BracketType.LOSERS,
                    roundNumber = lr,
                    matchOrder = m,
                    participantAId = null,
                    participantBId = null,
                    status = TournamentMatchStatus.PENDING,
                    nextWinnerMatchKey = nextWKey,
                    nextWinnerSlot = nextWSlot
                )
            }
        }

        // Grand Final (+ optional Reset)
        rounds += TournamentRound(tournamentId, BracketType.GRAND_FINAL, 1, "Grand Final", false)
        matches += TournamentMatch(
            tournamentMatchId = "${tournamentId}_GF1_M0",
            tournamentId = tournamentId,
            matchKey = "GF1_M0",
            bracketType = BracketType.GRAND_FINAL,
            roundNumber = 1,
            matchOrder = 0,
            participantAId = null,
            participantBId = null,
            status = TournamentMatchStatus.PENDING
        )
        if (resetEnabled) {
            matches += TournamentMatch(
                tournamentMatchId = "${tournamentId}_GF2_M0",
                tournamentId = tournamentId,
                matchKey = "GF2_M0",
                bracketType = BracketType.GRAND_FINAL,
                roundNumber = 2,
                matchOrder = 0,
                participantAId = null,
                participantBId = null,
                status = TournamentMatchStatus.PENDING,
                summaryNote = "Bracket reset (played only if Losers winner takes GF1)"
            )
        }

        return rounds to matches
    }

    private fun buildRoundRobin(
        tournamentId: String,
        participants: List<TournamentParticipant>,
        bracketType: BracketType,
        legs: Int
    ): Pair<List<TournamentRound>, List<TournamentMatch>> {
        val ids = participants.map { it.participantId }.toMutableList()
        if (ids.size % 2 == 1) {
            ids += BYE_SENTINEL
        }
        val mCount = ids.size
        val roundsPerLeg = mCount - 1
        val rounds = mutableListOf<TournamentRound>()
        val matches = mutableListOf<TournamentMatch>()

        for (leg in 0 until legs) {
            val rotating = ids.toMutableList()
            for (r in 0 until roundsPerLeg) {
                val roundNumber = leg * roundsPerLeg + r + 1
                val label = if (legs > 1) "Leg ${leg + 1} • Round ${r + 1}" else "Round ${r + 1}"
                rounds += TournamentRound(tournamentId, bracketType, roundNumber, label, false)

                var matchOrder = 0
                for (i in 0 until mCount / 2) {
                    val rawA = rotating[i]
                    val rawB = rotating[mCount - 1 - i]
                    // Alternate home/away across legs
                    val a = if (leg % 2 == 0) rawA else rawB
                    val b = if (leg % 2 == 0) rawB else rawA
                    if (a == BYE_SENTINEL || b == BYE_SENTINEL) {
                        val real = if (a == BYE_SENTINEL) b else a
                        if (real != BYE_SENTINEL) {
                            val key = "${bracketType.name.take(2)}${roundNumber}_BYE_$matchOrder"
                            matches += TournamentMatch(
                                tournamentMatchId = "${tournamentId}_$key",
                                tournamentId = tournamentId,
                                matchKey = key,
                                bracketType = bracketType,
                                roundNumber = roundNumber,
                                matchOrder = matchOrder++,
                                participantAId = real,
                                participantBId = BYE_SENTINEL,
                                status = TournamentMatchStatus.BYE,
                                isBye = true,
                                summaryNote = "Scheduled rest round (BYE)"
                            )
                        }
                    } else {
                        val key = "${bracketType.name.take(2)}${roundNumber}_M$matchOrder"
                        matches += TournamentMatch(
                            tournamentMatchId = "${tournamentId}_$key",
                            tournamentId = tournamentId,
                            matchKey = key,
                            bracketType = bracketType,
                            roundNumber = roundNumber,
                            matchOrder = matchOrder++,
                            participantAId = a,
                            participantBId = b,
                            status = TournamentMatchStatus.READY
                        )
                    }
                }

                // Circle rotation keeping index 0 anchored
                val last = rotating.removeAt(rotating.lastIndex)
                rotating.add(1, last)
            }
        }
        return rounds to matches
    }

    private fun nextPowerOfTwo(n: Int): Int {
        var p = 1
        while (p < n) p = p shl 1
        return p
    }

    /**
     * Generates standard tournament seeding order so top seeds meet as late as possible.
     * Example for 8: [1, 8, 4, 5, 2, 7, 3, 6].
     */
    private fun standardSeedOrder(size: Int): List<Int> {
        var order = listOf(1)
        while (order.size < size) {
            val nextSize = order.size * 2
            order = order.flatMap { seed -> listOf(seed, nextSize + 1 - seed) }
        }
        return order
    }
}
