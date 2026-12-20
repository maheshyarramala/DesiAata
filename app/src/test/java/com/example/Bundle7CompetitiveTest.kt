package com.example

import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.platform.app.InstrumentationRegistry
import com.example.core.database.DatabaseMigrations
import com.example.core.database.DesiAataDatabase
import com.example.core.model.GameId
import com.example.core.model.MatchMode
import com.example.core.model.MatchOutcome
import com.example.core.model.MatchRecord
import com.example.core.model.PlayerAvatar
import com.example.core.model.PlayerProfile
import com.example.domain.ai.AIDifficulty
import com.example.domain.challenge.ChallengeDifficulty
import com.example.domain.challenge.ChallengeEngine
import com.example.domain.challenge.ChallengeEvaluationFacts
import com.example.domain.challenge.ChallengeInstance
import com.example.domain.challenge.ChallengeObjectiveType
import com.example.domain.challenge.ChallengePeriod
import com.example.domain.challenge.ChallengeRewardType
import com.example.domain.challenge.ChallengeScheduler
import com.example.domain.challenge.ChallengeStatus
import com.example.domain.competitive.SeriesEngine
import com.example.domain.competitive.SeriesRecord
import com.example.domain.competitive.SeriesResultSubmission
import com.example.domain.competitive.SeriesStatus
import com.example.domain.statistics.DateRangeFilter
import com.example.domain.statistics.LeaderboardCategory
import com.example.domain.statistics.LeaderboardCalculator
import com.example.domain.statistics.LeaderboardQuery
import com.example.domain.statistics.LeaderboardSortBy
import com.example.domain.statistics.OpponentTypeFilter
import com.example.domain.statistics.StatisticsCalculator
import com.example.domain.tournament.BracketType
import com.example.domain.tournament.ParticipantType
import com.example.domain.tournament.TournamentConfiguration
import com.example.domain.tournament.TournamentEngine
import com.example.domain.tournament.TournamentFormat
import com.example.domain.tournament.TournamentMatchResultInput
import com.example.domain.tournament.TournamentMatchStatus
import com.example.domain.tournament.TournamentParticipantInput
import com.example.domain.tournament.TournamentStatus
import com.example.domain.tournament.TournamentValidationResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Calendar
import java.util.TimeZone

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Bundle7CompetitiveTest {

    @get:Rule
    val migrationHelper: MigrationTestHelper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        DesiAataDatabase::class.java,
        emptyList(),
        FrameworkSQLiteOpenHelperFactory()
    )

    private val tournamentEngine = TournamentEngine()
    private val challengeScheduler = ChallengeScheduler()
    private val challengeEngine = ChallengeEngine()
    private val leaderboardCalculator = LeaderboardCalculator(StatisticsCalculator())
    private val seriesEngine = SeriesEngine()

    private fun participants(count: Int, includeAi: Boolean = false): List<TournamentParticipantInput> =
        (1..count).map { i ->
            val isAi = includeAi && i == count
            TournamentParticipantInput(
                participantId = "p$i",
                displayName = if (isAi) "AI Bot" else "Player $i",
                type = if (isAi) ParticipantType.VERIFIED_AI else ParticipantType.LOCAL_PROFILE,
                playerId = if (isAi) null else "player_$i",
                aiDifficulty = if (isAi) AIDifficulty.MEDIUM else null
            )
        }

    private fun config(
        format: TournamentFormat,
        count: Int,
        gameId: GameId = GameId.PULI_MEKA,
        leagueLegs: Int = 2,
        includeAi: Boolean = false,
        grandFinalReset: Boolean = true
    ) = TournamentConfiguration(
        tournamentId = "t_${format.name}_$count",
        name = "Test ${format.displayName}",
        gameId = gameId,
        format = format,
        rulesetId = "default",
        aiDifficulty = if (includeAi) AIDifficulty.MEDIUM else null,
        participants = participants(count, includeAi),
        leagueLegs = leagueLegs,
        grandFinalResetEnabled = grandFinalReset,
        scheduledStartEpochMs = 1_700_000_000_000L
    )

    @Test
    fun `tournament validation rejects empty name duplicates and Snakes AI`() {
        val emptyName = config(TournamentFormat.SINGLE_ELIMINATION, 4).copy(name = "   ")
        assertTrue(tournamentEngine.validate(emptyName) is TournamentValidationResult.Invalid)

        val dupProfile = config(TournamentFormat.SINGLE_ELIMINATION, 3).copy(
            participants = listOf(
                TournamentParticipantInput("a", "A", ParticipantType.LOCAL_PROFILE, playerId = "same"),
                TournamentParticipantInput("b", "B", ParticipantType.LOCAL_PROFILE, playerId = "same"),
                TournamentParticipantInput("c", "C", ParticipantType.GUEST)
            )
        )
        assertTrue(tournamentEngine.validate(dupProfile) is TournamentValidationResult.Invalid)

        val snakesAi = config(
            TournamentFormat.SINGLE_ELIMINATION,
            4,
            gameId = GameId.SNAKES_AND_LADDERS,
            includeAi = true
        )
        val snakesValidation = tournamentEngine.validate(snakesAi)
        assertTrue(snakesValidation is TournamentValidationResult.Invalid)

        val validPuliAi = config(
            TournamentFormat.SINGLE_ELIMINATION,
            4,
            gameId = GameId.PULI_MEKA,
            includeAi = true
        )
        assertTrue(tournamentEngine.validate(validPuliAi) is TournamentValidationResult.Valid)
    }

    @Test
    fun `single elimination handles 4 3 5 and 7 players with automatic BYEs and idempotent results`() {
        for (count in listOf(3, 4, 5, 7)) {
            var snap = tournamentEngine.createTournament(config(TournamentFormat.SINGLE_ELIMINATION, count), 100L)
            assertEquals(TournamentStatus.IN_PROGRESS, snap.metadata.status)
            if (count == 4) {
                assertEquals(0, snap.matches.count { it.isBye })
                assertEquals(3, snap.totalRealMatchCount)
            } else {
                assertTrue("Expected BYEs for $count players", snap.matches.any { it.isBye })
            }

            var guard = 0
            while (snap.metadata.status != TournamentStatus.COMPLETED && guard < 20) {
                guard++
                val next = snap.nextReadyMatch ?: break
                val res = tournamentEngine.applyMatchResult(
                    snap,
                    TournamentMatchResultInput(
                        tournamentMatchId = next.tournamentMatchId,
                        winnerParticipantId = next.participantAId,
                        completedAtEpochMs = 100L + guard
                    )
                )
                assertTrue(res.snapshot.matches.first { it.tournamentMatchId == next.tournamentMatchId }.resultApplied)
                // Re-applying identical result must be strictly idempotent
                val dup = tournamentEngine.applyMatchResult(
                    res.snapshot,
                    TournamentMatchResultInput(
                        tournamentMatchId = next.tournamentMatchId,
                        winnerParticipantId = next.participantBId,
                        completedAtEpochMs = 999L
                    )
                )
                assertFalse(dup.winnerAdvanced)
                assertEquals(res.snapshot, dup.snapshot)
                snap = res.snapshot
            }
            assertEquals(TournamentStatus.COMPLETED, snap.metadata.status)
            assertNotNull(snap.metadata.championParticipantId)
            assertNotNull(snap.metadata.runnerUpParticipantId)
        }
    }

    @Test
    fun `single elimination draw requests rematch instead of advancing`() {
        val snap = tournamentEngine.createTournament(config(TournamentFormat.SINGLE_ELIMINATION, 4), 10L)
        val first = snap.nextReadyMatch!!
        val res = tournamentEngine.applyMatchResult(
            snap,
            TournamentMatchResultInput(first.tournamentMatchId, winnerParticipantId = null, isDraw = true, completedAtEpochMs = 20L)
        )
        assertTrue(res.drawRequiresRematch)
        assertFalse(res.winnerAdvanced)
        assertEquals(TournamentMatchStatus.READY, res.snapshot.matches.first { it.tournamentMatchId == first.tournamentMatchId }.status)
    }

    @Test
    fun `double elimination 4 players supports GF1 win and GF2 bracket reset`() {
        // Case 1: Winners champ wins GF1 -> GF2 skipped
        var snap = tournamentEngine.createTournament(config(TournamentFormat.DOUBLE_ELIMINATION, 4), 10L)
        while (snap.metadata.status != TournamentStatus.COMPLETED) {
            val next = snap.nextReadyMatch!!
            snap = tournamentEngine.applyMatchResult(
                snap,
                TournamentMatchResultInput(next.tournamentMatchId, next.participantAId, completedAtEpochMs = 50L)
            ).snapshot
        }
        val gf2Skipped = snap.matches.first { it.matchKey == "GF2_M0" }
        assertTrue(gf2Skipped.isBye)
        assertEquals(TournamentStatus.COMPLETED, snap.metadata.status)

        // Case 2: Losers champ wins GF1 -> GF2 triggered for reset
        var resetSnap = tournamentEngine.createTournament(config(TournamentFormat.DOUBLE_ELIMINATION, 4), 10L)
        while (true) {
            val next = resetSnap.nextReadyMatch!!
            val winner = if (next.matchKey == "GF1_M0") next.participantBId else next.participantAId
            resetSnap = tournamentEngine.applyMatchResult(
                resetSnap,
                TournamentMatchResultInput(next.tournamentMatchId, winner, completedAtEpochMs = 60L)
            ).snapshot
            if (next.matchKey == "GF1_M0") break
        }
        assertEquals(TournamentStatus.IN_PROGRESS, resetSnap.metadata.status)
        val gf2Ready = resetSnap.matches.first { it.matchKey == "GF2_M0" }
        assertEquals(TournamentMatchStatus.READY, gf2Ready.status)
        val finalRes = tournamentEngine.applyMatchResult(
            resetSnap,
            TournamentMatchResultInput(gf2Ready.tournamentMatchId, gf2Ready.participantBId, completedAtEpochMs = 70L)
        )
        assertTrue(finalRes.tournamentCompleted)
        assertEquals(gf2Ready.participantBId, finalRes.snapshot.metadata.championParticipantId)
    }

    @Test
    fun `double elimination 3 and 8 players complete cleanly`() {
        for (count in listOf(3, 8)) {
            var snap = tournamentEngine.createTournament(config(TournamentFormat.DOUBLE_ELIMINATION, count), 100L)
            var guard = 0
            while (snap.metadata.status != TournamentStatus.COMPLETED && guard < 40) {
                guard++
                val next = snap.nextReadyMatch ?: break
                snap = tournamentEngine.applyMatchResult(
                    snap,
                    TournamentMatchResultInput(next.tournamentMatchId, next.participantAId, completedAtEpochMs = 100L + guard)
                ).snapshot
            }
            assertEquals("DE $count players should complete", TournamentStatus.COMPLETED, snap.metadata.status)
            assertNotNull(snap.metadata.championParticipantId)
        }
    }

    @Test
    fun `round robin odd and even counts and multi-leg league compute points and tie-breakers`() {
        val rrOdd = tournamentEngine.createTournament(config(TournamentFormat.ROUND_RABIN, 3), 10L)
        assertEquals(3, rrOdd.totalRealMatchCount)
        assertTrue(rrOdd.matches.any { it.isBye })

        val rrEven = tournamentEngine.createTournament(config(TournamentFormat.ROUND_RABIN, 4), 10L)
        assertEquals(6, rrEven.totalRealMatchCount)
        assertEquals(0, rrEven.matches.count { it.isBye })

        var league = tournamentEngine.createTournament(config(TournamentFormat.LEAGUE, 4, leagueLegs = 2), 10L)
        assertEquals(12, league.totalRealMatchCount)
        assertTrue(league.matches.all { it.bracketType == BracketType.LEAGUE })

        var step = 0
        while (league.metadata.status != TournamentStatus.COMPLETED) {
            val next = league.nextReadyMatch!!
            // Make p1 always win, p2 beat p3 & p4, p3 draw p4
            val isDraw = setOf(next.participantAId, next.participantBId) == setOf("p3", "p4")
            val winner = when {
                isDraw -> null
                next.participantAId == "p1" || next.participantBId == "p1" -> "p1"
                next.participantAId == "p2" || next.participantBId == "p2" -> "p2"
                else -> next.participantAId
            }
            league = tournamentEngine.applyMatchResult(
                league,
                TournamentMatchResultInput(next.tournamentMatchId, winner, isDraw = isDraw, completedAtEpochMs = 20L + step++)
            ).snapshot
        }
        assertEquals(TournamentStatus.COMPLETED, league.metadata.status)
        assertEquals("p1", league.standings[0].participantId)
        assertEquals(18, league.standings[0].points) // 6 wins * 3
        assertEquals("p2", league.standings[1].participantId)
        assertEquals(12, league.standings[1].points) // 4 wins * 3
        assertEquals(2, league.standings[2].draws)
        assertEquals(2, league.standings[2].points)
    }

    @Test
    fun `challenge scheduler is deterministic and timezone aware`() {
        val utc = TimeZone.getTimeZone("UTC")
        val ist = TimeZone.getTimeZone("Asia/Kolkata")
        val cal = Calendar.getInstance(utc).apply {
            set(2025, Calendar.MARCH, 15, 22, 30, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val ts = cal.timeInMillis
        val utcDay = challengeScheduler.dailyWindow(ts, utc)
        val istDay = challengeScheduler.dailyWindow(ts, ist) // Next calendar day in IST (+5:30)
        assertEquals("DAY_2025-03-15", utcDay.periodKey)
        assertEquals("DAY_2025-03-16", istDay.periodKey)

        val firstGen = challengeScheduler.generateInstancesForPlayer("p1", ts, utc)
        val secondGen = challengeScheduler.generateInstancesForPlayer("p1", ts, utc)
        assertEquals(firstGen.map { it.challengeId }, secondGen.map { it.challengeId })
        assertEquals(3, firstGen.count { it.period == ChallengePeriod.DAILY })
        assertEquals(3, firstGen.count { it.period == ChallengePeriod.WEEKLY })
        assertTrue(firstGen.any { it.period == ChallengePeriod.SPECIAL })
    }

    @Test
    fun `challenge engine tracks progress completion expiry and prevents regression`() {
        val base = ChallengeInstance(
            challengeId = "c1",
            definitionId = "d1",
            playerId = "p1",
            period = ChallengePeriod.DAILY,
            periodKey = "DAY_2025-03-15",
            gameId = null,
            title = "Win 2",
            description = "Win 2 matches",
            objectiveType = ChallengeObjectiveType.WIN_MATCHES,
            difficulty = ChallengeDifficulty.EASY,
            aiDifficulty = null,
            playedRoleTag = null,
            targetCount = 2,
            currentProgress = 1,
            pointsValue = 50,
            status = ChallengeStatus.IN_PROGRESS,
            rewardType = ChallengeRewardType.PROFILE_BADGE,
            rewardKey = "badge_w2",
            rewardLabel = "Winner",
            rewardClaimed = false,
            startsAtEpochMs = 1_000L,
            expiresAtEpochMs = 10_000L,
            completedAtEpochMs = null
        )
        // Lower fact count must NOT regress persisted progress
        val noRegress = challengeEngine.evaluate(base, facts(won = 0), nowEpochMs = 2_000L)
        assertEquals(1, noRegress.updated.currentProgress)
        assertEquals(ChallengeStatus.IN_PROGRESS, noRegress.updated.status)

        // Meeting target before expiry completes
        val completed = challengeEngine.evaluate(base, facts(won = 2), nowEpochMs = 3_000L)
        assertTrue(completed.newlyCompleted)
        assertEquals(ChallengeStatus.COMPLETED, completed.updated.status)
        assertEquals(3_000L, completed.updated.completedAtEpochMs)

        // Re-evaluating after expiry keeps COMPLETED status
        val staysDone = challengeEngine.evaluate(completed.updated, facts(won = 0), nowEpochMs = 50_000L)
        assertFalse(staysDone.changed)
        assertEquals(ChallengeStatus.COMPLETED, staysDone.updated.status)

        // Incomplete challenge past expiry becomes EXPIRED
        val expired = challengeEngine.evaluate(base, facts(won = 1), nowEpochMs = 20_000L)
        assertEquals(ChallengeStatus.EXPIRED, expired.updated.status)
    }

    @Test
    fun `leaderboard calculator enforces filters abandoned exclusion min matches and ties`() {
        val now = 1_750_000_000_000L
        val profiles = listOf(
            PlayerProfile("p1", "Asha", PlayerAvatar.TIGER_CREST, "AMBER_GOLD", false, 1L, 1L),
            PlayerProfile("p2", "Bala", PlayerAvatar.PEACOCK_CROWN, "TEAL", false, 2L, 2L),
            PlayerProfile("p3", "Chitra", PlayerAvatar.LOTUS_SEAL, "CRIMSON", false, 3L, 3L)
        )
        val matchesByPlayer = mapOf(
            "p1" to listOf(
                match("m1", "p1", GameId.PULI_MEKA, MatchOutcome.WIN, MatchMode.HUMAN_VS_AI, now - 1000),
                match("m2", "p1", GameId.PULI_MEKA, MatchOutcome.WIN, MatchMode.HUMAN_VS_AI, now - 2000),
                match("m3", "p1", GameId.PULI_MEKA, MatchOutcome.LOSS, MatchMode.HUMAN_VS_HUMAN, now - 3000),
                match("m4", "p1", GameId.PULI_MEKA, MatchOutcome.ABANDONED, MatchMode.HUMAN_VS_HUMAN, now - 4000)
            ),
            "p2" to listOf(
                match("m5", "p2", GameId.PULI_MEKA, MatchOutcome.WIN, MatchMode.HUMAN_VS_HUMAN, now - 1000),
                match("m6", "p2", GameId.ALQUERQUE, MatchOutcome.LOSS, MatchMode.HUMAN_VS_AI, now - 40L * 24 * 60 * 60 * 1000L)
            ),
            "p3" to listOf(
                match("m7", "p3", GameId.ALQUERQUE, MatchOutcome.WIN, MatchMode.HUMAN_VS_AI, now - 1000),
                match("m8", "p3", GameId.ALQUERQUE, MatchOutcome.WIN, MatchMode.HUMAN_VS_AI, now - 2000),
                match("m9", "p3", GameId.ALQUERQUE, MatchOutcome.WIN, MatchMode.HUMAN_VS_AI, now - 3000)
            )
        )
        // Win rate sort with minMatchesForWinRate=3: p2 has 1/1 (100%?) wait 1/2=50%, p3 has 3/3=100%, p1 has 2/3=66.7% (ABANDONED excluded)
        val winRateBoard = leaderboardCalculator.calculate(
            profiles = profiles,
            activePlayerId = "p1",
            matchesByPlayer = matchesByPlayer,
            tournamentWinsByPlayer = mapOf("p1" to 2, "p2" to 2, "p3" to 0),
            challengePointsByPlayer = mapOf("p1" to 100, "p2" to 300, "p3" to 150),
            query = LeaderboardQuery(
                category = LeaderboardCategory.MATCH_STANDINGS,
                sortBy = LeaderboardSortBy.WIN_RATE,
                minMatchesForWinRate = 3,
                nowEpochMs = now
            )
        )
        assertEquals("p3", winRateBoard[0].playerId)
        assertEquals("p1", winRateBoard[1].playerId)
        assertEquals(3, winRateBoard[1].totalMatches) // ABANDONED excluded
        assertEquals("p2", winRateBoard[2].playerId)

        // Category separation: Challenges sorts by challengePoints
        val challengesBoard = leaderboardCalculator.calculate(
            profiles, "p1", matchesByPlayer, emptyMap(),
            mapOf("p1" to 100, "p2" to 300, "p3" to 150),
            LeaderboardQuery(category = LeaderboardCategory.CHALLENGES, nowEpochMs = now)
        )
        assertEquals(listOf("p2", "p3", "p1"), challengesBoard.map { it.playerId })

        // Date range + opponent filter
        val recentAi = leaderboardCalculator.calculate(
            profiles, "p1", matchesByPlayer, emptyMap(), emptyMap(),
            LeaderboardQuery(
                opponentFilter = OpponentTypeFilter.HUMAN_VS_AI,
                dateRange = DateRangeFilter.LAST_7_DAYS,
                nowEpochMs = now
            )
        )
        assertEquals(3, recentAi.first { it.playerId == "p3" }.totalMatches)
        assertEquals(0, recentAi.first { it.playerId == "p2" }.totalMatches)

        // Tied wins share rank 1
        val tied = leaderboardCalculator.calculate(
            profiles, "p1",
            mapOf(
                "p1" to listOf(match("t1", "p1", GameId.PAGADE, MatchOutcome.WIN, MatchMode.HUMAN_VS_HUMAN, now)),
                "p2" to listOf(match("t2", "p2", GameId.PAGADE, MatchOutcome.WIN, MatchMode.HUMAN_VS_HUMAN, now))
            ),
            emptyMap(), emptyMap(),
            LeaderboardQuery(sortBy = LeaderboardSortBy.WINS, nowEpochMs = now)
        )
        assertEquals(1, tied[0].rank)
        assertEquals(1, tied[1].rank)
        assertEquals(3, tied[2].rank)
    }

    @Test
    fun `series engine handles Best-of 3 5 7 draws and duplicate match protection`() {
        assertEquals(2, seriesEngine.winsRequired(3))
        assertEquals(3, seriesEngine.winsRequired(5))
        assertEquals(4, seriesEngine.winsRequired(7))
        assertFalse(seriesEngine.isValidBestOf(4))

        var series = SeriesRecord(
            seriesId = "s1",
            title = "Weekend Bo3",
            gameId = GameId.NAVAKANKARI,
            rulesetId = "default",
            bestOf = 3,
            matchMode = MatchMode.HUMAN_VS_HUMAN,
            aiDifficulty = null,
            playerAId = "p1",
            playerAName = "Asha",
            playerBId = "p2",
            playerBName = "Bala",
            playerBIsAi = false,
            playerAWins = 0,
            playerBWins = 0,
            draws = 0,
            status = SeriesStatus.IN_PROGRESS,
            winnerSlot = null,
            winnerName = null,
            createdAtEpochMs = 1L,
            updatedAtEpochMs = 1L,
            completedAtEpochMs = null
        )
        val recorded = mutableListOf<com.example.domain.competitive.SeriesMatchRecord>()

        val g1 = seriesEngine.applyResult(series, recorded, SeriesResultSubmission("s1", "gm1", "A", false, 20, 10L))
        assertFalse(g1.seriesJustCompleted)
        series = g1.series
        recorded += g1.recordedMatch!!

        // Duplicate match ID ignored
        val dup = seriesEngine.applyResult(series, recorded, SeriesResultSubmission("s1", "gm1", "B", false, 22, 11L))
        assertTrue(dup.duplicateIgnored)
        assertNull(dup.recordedMatch)

        // Draw increments draw count without finishing series
        val g2 = seriesEngine.applyResult(series, recorded, SeriesResultSubmission("s1", "gm2", null, true, 30, 12L))
        series = g2.series
        recorded += g2.recordedMatch!!
        assertEquals(1, series.draws)
        assertEquals(SeriesStatus.IN_PROGRESS, series.status)

        // Second win finishes Best-of-3
        val g3 = seriesEngine.applyResult(series, recorded, SeriesResultSubmission("s1", "gm3", "A", false, 18, 13L))
        assertTrue(g3.seriesJustCompleted)
        assertEquals(SeriesStatus.COMPLETED, g3.series.status)
        assertEquals("A", g3.series.winnerSlot)
        assertEquals("Asha", g3.series.winnerName)
    }

    @Test
    fun `room migration 6 to 7 preserves existing player data and creates competitive tables`() {
        val dbName = "bundle7_mig_6_7.db"
        migrationHelper.createDatabase(dbName, 6).apply {
            execSQL(
                """
                INSERT INTO players (
                    player_id, nickname, avatar_id, preferred_color_token, is_guest, is_deleted,
                    created_at_epoch_ms, updated_at_epoch_ms
                ) VALUES ('p_legacy', 'Kiran', 'LOTUS', 'AMBER_GOLD', 0, 0, 1000, 1000)
                """.trimIndent()
            )
            close()
        }

        val v7 = migrationHelper.runMigrationsAndValidate(dbName, 7, true, DatabaseMigrations.MIGRATION_6_7)
        v7.query("SELECT nickname FROM players WHERE player_id = 'p_legacy'").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("Kiran", cursor.getString(0))
        }
        v7.query("SELECT name FROM sqlite_master WHERE type='table' AND name IN ('tournaments','challenge_instances','series','competitive_match_links')").use { cursor ->
            assertEquals(4, cursor.count)
        }
        v7.close()
    }

    private fun facts(won: Int) = ChallengeEvaluationFacts(
        periodStartEpochMs = 0L,
        periodEndEpochMs = 100_000L,
        completedMatchCount = won,
        wonMatchCount = won,
        matchesByGame = emptyMap(),
        winsByGame = emptyMap(),
        aiWinsByMinDifficulty = emptyMap(),
        winsByRoleTag = emptyMap(),
        distinctGamesPlayed = 1,
        completedTutorialsCount = 0,
        completedTournamentsCount = 0,
        unlockedAchievementsCount = 0,
        cleanLongMatchesCount = 0
    )

    private fun match(
        id: String,
        playerId: String,
        gameId: GameId,
        outcome: MatchOutcome,
        mode: MatchMode,
        endMs: Long
    ) = MatchRecord(
        matchId = id,
        gameId = gameId,
        playerId = playerId,
        startTimeEpochMs = endMs - 60_000L,
        endTimeEpochMs = endMs,
        durationMs = 60_000L,
        playerCount = 2,
        outcome = outcome,
        winnerId = if (outcome == MatchOutcome.WIN) playerId else null,
        moveCount = 20,
        gameEngineVersion = "1.0.0",
        matchMode = mode,
        aiDifficulty = if (mode == MatchMode.HUMAN_VS_AI) AIDifficulty.MEDIUM.name else null
    )
}
