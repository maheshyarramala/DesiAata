package com.example.core.database

import android.content.Context
import androidx.room.Room
import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import androidx.test.platform.app.InstrumentationRegistry
import com.example.core.datastore.PreferencesDataSource
import com.example.core.model.GameId
import com.example.core.model.MatchMode
import com.example.core.model.MatchOutcome
import com.example.data.game.LocalGameRepository
import com.example.data.player.OfflinePlayerRepository
import com.example.data.pulimeka.OfflinePuliMekaMatchRepository
import com.example.data.statistics.OfflineStatisticsRepository
import com.example.domain.game.GameRegistry
import com.example.domain.game.games.pulimeka.PuliMekaActionResult
import com.example.domain.game.games.pulimeka.PuliMekaEngine
import com.example.domain.game.games.pulimeka.PuliMekaMatchMode
import com.example.domain.game.games.pulimeka.PuliMekaMatchStatus
import com.example.domain.game.games.pulimeka.PuliMekaMove
import com.example.domain.game.games.pulimeka.PuliMekaMoveType
import com.example.domain.game.games.pulimeka.PuliMekaMoveValidator
import com.example.domain.game.games.pulimeka.PuliMekaPieceType
import com.example.domain.game.games.pulimeka.PuliMekaPlayer
import com.example.domain.game.games.pulimeka.PuliMekaPlayerAssignment
import com.example.domain.game.games.pulimeka.PuliMekaRulesetCatalog
import com.example.domain.game.games.pulimeka.PuliMekaStandardBoard
import com.example.domain.game.games.pulimeka.ai.PuliMekaDifficulty
import com.example.domain.statistics.StatisticsCalculator
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PuliMekaPersistenceAndMigrationTest {

    @get:Rule
    val helper: MigrationTestHelper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        DesiAataDatabase::class.java,
        emptyList(),
        FrameworkSQLiteOpenHelperFactory()
    )

    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var context: Context
    private lateinit var db: DesiAataDatabase

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, DesiAataDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `migrate 2 to 3 adds puli meka tables and updates Puli Meka row to PLAYABLE`() {
        helper.createDatabase(MIGRATION_TEST_DB, 2).apply {
            execSQL(
                """
                INSERT INTO games (
                    game_id, display_name, traditional_origin, short_description, detailed_description,
                    min_players, max_players, player_count_label, category, artwork_id, ruleset_id,
                    availability_status, offline_supported, ai_support_status, version, implementation_order, is_featured
                ) VALUES (
                    'PULI_MEKA', 'Puli Meka', 'South India', 'Hunt', 'Details',
                    2, 2, '2 Players', 'STRATEGY_HUNT', 'art_puli_meka', 'puli_meka_standard_3v15',
                    'NEXT_IN_DEVELOPMENT', 1, 'PLANNED_BASIC_AND_ADVANCED', '0.1.0-foundation', 1, 1
                )
                """.trimIndent()
            )
            close()
        }

        val v3Db = helper.runMigrationsAndValidate(
            MIGRATION_TEST_DB,
            3,
            true,
            DatabaseMigrations.MIGRATION_2_3
        )

        v3Db.query("SELECT availability_status, version FROM games WHERE game_id = 'PULI_MEKA'").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("PLAYABLE", cursor.getString(0))
            assertEquals("1.0.0", cursor.getString(1))
        }
        v3Db.query("SELECT name FROM sqlite_master WHERE type = 'table' AND name IN ('puli_meka_rulesets', 'puli_meka_matches', 'puli_meka_moves')").use { cursor ->
            assertEquals(3, cursor.count)
        }
        v3Db.close()
    }

    @Test
    fun `migrate 3 to 4 adds AI columns and preserves existing match rows`() {
        helper.createDatabase(MIGRATION_V4_DB, 3).apply {
            execSQL(
                """
                INSERT INTO games (
                    game_id, display_name, traditional_origin, short_description, detailed_description,
                    min_players, max_players, player_count_label, category, artwork_id, ruleset_id,
                    availability_status, offline_supported, ai_support_status, version, implementation_order, is_featured
                ) VALUES (
                    'PULI_MEKA', 'Puli Meka', 'South India', 'Hunt', 'Details',
                    2, 2, '2 Players', 'STRATEGY_HUNT', 'art_puli_meka', 'puli_meka_standard_3v15',
                    'PLAYABLE', 1, 'NOT_APPLICABLE', '1.0.0', 1, 1
                )
                """.trimIndent()
            )
            execSQL(
                """
                INSERT INTO puli_meka_rulesets (
                    ruleset_id, version, display_name, description, topology_id,
                    total_goats, capture_threshold, serialized_ruleset_json
                ) VALUES (
                    'puli_meka_standard_3v15', '1.0.0', 'Classic', 'Desc', 'puli_meka_23_node_classic',
                    15, 5, '{}'
                )
                """.trimIndent()
            )
            execSQL(
                """
                INSERT INTO puli_meka_matches (
                    match_id, ruleset_id, serialized_state_json, tiger_player_name, goat_player_name,
                    is_practice_mode, current_turn, current_phase, capture_count, move_count,
                    match_status, winner_role, winner_reason, started_at_epoch_ms, updated_at_epoch_ms
                ) VALUES (
                    'legacy_match_1', 'puli_meka_standard_3v15', '{}', 'Asha', 'Vikram',
                    0, 'GOAT', 'GOAT_PLACEMENT', 0, 0, 'PAUSED', NULL, NULL, 1000, 2000
                )
                """.trimIndent()
            )
            close()
        }

        val v4Db = helper.runMigrationsAndValidate(
            MIGRATION_V4_DB,
            4,
            true,
            DatabaseMigrations.MIGRATION_3_4
        )

        v4Db.query("SELECT ai_support_status, player_count_label FROM games WHERE game_id = 'PULI_MEKA'").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("AVAILABLE_OFFLINE", cursor.getString(0))
            assertEquals("1-2 Players", cursor.getString(1))
        }
        v4Db.query("SELECT match_mode, ai_difficulty FROM puli_meka_matches WHERE match_id = 'legacy_match_1'").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("HUMAN_VS_HUMAN", cursor.getString(0))
            assertTrue(cursor.isNull(1))
        }
        v4Db.close()
    }

    @Test
    fun `saveMatchSnapshot resumes exact board state and recordCompletedMatch syncs Puli Meka and global statistics`() = runTest {
        val registry = GameRegistry()
        val gameRepo = LocalGameRepository(db.gameDao(), registry, testDispatcher)
        val prefs = PreferencesDataSource(context)
        val playerRepo = OfflinePlayerRepository(
            database = db,
            playerDao = db.playerDao(),
            statisticsDao = db.playerStatisticsDao(),
            userSettingsDao = db.userSettingsDao(),
            matchParticipantDao = db.matchParticipantDao(),
            preferencesDataSource = prefs,
            ioDispatcher = testDispatcher
        )
        val calc = StatisticsCalculator()
        val achievementRepo = com.example.data.achievements.OfflineAchievementRepository(
            achievementDao = db.achievementDao(),
            matchHistoryDao = db.matchHistoryDao(),
            matchParticipantDao = db.matchParticipantDao(),
            playerGameStatisticsDao = db.playerGameStatisticsDao(),
            statisticsCalculator = calc,
            achievementEngine = com.example.domain.achievements.AchievementEngine(),
            ioDispatcher = testDispatcher
        )
        val statsRepo = OfflineStatisticsRepository(
            database = db,
            matchHistoryDao = db.matchHistoryDao(),
            playerStatisticsDao = db.playerStatisticsDao(),
            playerGameStatisticsDao = db.playerGameStatisticsDao(),
            matchParticipantDao = db.matchParticipantDao(),
            playerDao = db.playerDao(),
            puliMekaDao = db.puliMekaDao(),
            traditionalMatchDao = db.traditionalMatchDao(),
            calculator = calc,
            leaderboardCalculator = com.example.domain.statistics.LeaderboardCalculator(calc),
            tournamentDao = db.tournamentDao(),
            challengeDao = db.challengeDao(),
            achievementRepository = achievementRepo,
            achievementUnlockNotifier = com.example.domain.achievements.AchievementUnlockNotifier(),
            ioDispatcher = testDispatcher
        )
        val puliRepo = OfflinePuliMekaMatchRepository(
            puliMekaDao = db.puliMekaDao(),
            gameRepository = gameRepo,
            playerRepository = playerRepo,
            statisticsRepository = statsRepo,
            ioDispatcher = testDispatcher
        )

        gameRepo.ensureCatalogSeeded()
        playerRepo.ensureDefaultPlayerExists()
        puliRepo.ensureRulesetsSeeded()
        val activePlayer = playerRepo.observeActivePlayer().first()

        val engine = PuliMekaEngine(PuliMekaMoveValidator())
        val ruleset = PuliMekaRulesetCatalog.CLASSIC_3_VS_15
        val topology = PuliMekaStandardBoard.topology
        val assignment = PuliMekaPlayerAssignment(
            tigerPlayerName = activePlayer.nickname,
            goatPlayerName = "Arjun",
            isPracticeMode = false
        )

        var state = engine.initializeGame("pm_persist_1", ruleset, topology, nowEpochMs = 10_000L)
        state = (engine.applyGoatPlacement(state, "R1_1", nowEpochMs = 11_000L) as PuliMekaActionResult.Success).newState
        val capMove = PuliMekaMove(
            moveNumber = state.moveCount + 1,
            turnNumber = state.turnNumber,
            player = PuliMekaPlayer.TIGER,
            pieceType = PuliMekaPieceType.TIGER,
            moveType = PuliMekaMoveType.CAPTURE,
            fromNodeId = "N0",
            toNodeId = "R2_1",
            capturedNodeId = "R1_1",
            timestampEpochMs = 12_000L
        )
        state = (engine.applyMove(state, capMove, topology, ruleset, 12_000L) as PuliMekaActionResult.Success).newState
        puliRepo.saveMatchSnapshot(state.copy(matchStatus = PuliMekaMatchStatus.PAUSED), assignment)

        val activeLoaded = puliRepo.getActiveMatch()
        assertNotNull(activeLoaded)
        assertEquals(state.boardOccupancy, activeLoaded?.state?.boardOccupancy)
        assertEquals(1, activeLoaded?.state?.capturedGoatCount)
        assertEquals(14, activeLoaded?.state?.remainingGoatsToPlace)
        assertEquals(2, activeLoaded?.moves?.size)

        val pairs = listOf(
            "R3_1" to Triple("R2_1", "R4_1", "R3_1"),
            "R2_2" to Triple("R1_2", "R3_2", "R2_2"),
            "R2_3" to Triple("R1_3", "R3_3", "R2_3"),
            "R4_2" to Triple("R4_1", "R4_3", "R4_2")
        )
        var t = 13_000L
        pairs.forEach { (goatNode, tigerTriple) ->
            state = (engine.applyGoatPlacement(state, goatNode, nowEpochMs = t) as PuliMekaActionResult.Success).newState
            t += 1_000L
            val m = PuliMekaMove(
                moveNumber = state.moveCount + 1,
                turnNumber = state.turnNumber,
                player = PuliMekaPlayer.TIGER,
                pieceType = PuliMekaPieceType.TIGER,
                moveType = PuliMekaMoveType.CAPTURE,
                fromNodeId = tigerTriple.first,
                toNodeId = tigerTriple.second,
                capturedNodeId = tigerTriple.third,
                timestampEpochMs = t
            )
            state = (engine.applyMove(state, m, topology, ruleset, t) as PuliMekaActionResult.Success).newState
            t += 1_000L
        }

        assertEquals(PuliMekaMatchStatus.COMPLETED, state.matchStatus)
        puliRepo.recordCompletedMatch(state, assignment)

        val puliStats = puliRepo.observePuliMekaStatistics().first()
        assertEquals(1, puliStats.matchesPlayed)
        assertEquals(1, puliStats.humanVsHumanMatches)
        assertEquals(0, puliStats.humanVsAiMatches)
        assertEquals(1, puliStats.tigerVictories)
        assertEquals(0, puliStats.goatVictories)
        assertEquals(5, puliStats.totalCaptures)

        val globalStats = statsRepo.observePlayerStatistics(activePlayer.playerId).first()
        assertEquals(1, globalStats.totalMatches)
        assertEquals(1, globalStats.wins)
        assertEquals(GameId.PULI_MEKA, globalStats.mostPlayedGameId)

        val replayMatch = puliRepo.getMatchById("pm_persist_1")
        assertNotNull(replayMatch)
        val reconstructed = engine.reconstructFromMoves(
            matchId = replayMatch!!.state.matchId,
            ruleset = replayMatch.ruleset,
            topology = topology,
            moves = replayMatch.moves,
            createdAtEpochMs = replayMatch.state.createdAtEpochMs
        )
        assertTrue(reconstructed is PuliMekaActionResult.Success)
        assertEquals(
            replayMatch.state.boardOccupancy,
            (reconstructed as PuliMekaActionResult.Success).newState.boardOccupancy
        )

        val globalRecords = statsRepo.observeMatchHistory(activePlayer.playerId).first()
        assertEquals(MatchOutcome.WIN, globalRecords.first().outcome)
        assertEquals(MatchMode.HUMAN_VS_HUMAN, globalRecords.first().matchMode)
    }

    @Test
    fun `ai match persists difficulty role and distinguishes HvAI stats without fake players`() = runTest {
        val registry = GameRegistry()
        val gameRepo = LocalGameRepository(db.gameDao(), registry, testDispatcher)
        val prefs = PreferencesDataSource(context)
        val playerRepo = OfflinePlayerRepository(
            database = db,
            playerDao = db.playerDao(),
            statisticsDao = db.playerStatisticsDao(),
            userSettingsDao = db.userSettingsDao(),
            matchParticipantDao = db.matchParticipantDao(),
            preferencesDataSource = prefs,
            ioDispatcher = testDispatcher
        )
        val calc = StatisticsCalculator()
        val achievementRepo = com.example.data.achievements.OfflineAchievementRepository(
            achievementDao = db.achievementDao(),
            matchHistoryDao = db.matchHistoryDao(),
            matchParticipantDao = db.matchParticipantDao(),
            playerGameStatisticsDao = db.playerGameStatisticsDao(),
            statisticsCalculator = calc,
            achievementEngine = com.example.domain.achievements.AchievementEngine(),
            ioDispatcher = testDispatcher
        )
        val statsRepo = OfflineStatisticsRepository(
            database = db,
            matchHistoryDao = db.matchHistoryDao(),
            playerStatisticsDao = db.playerStatisticsDao(),
            playerGameStatisticsDao = db.playerGameStatisticsDao(),
            matchParticipantDao = db.matchParticipantDao(),
            playerDao = db.playerDao(),
            puliMekaDao = db.puliMekaDao(),
            traditionalMatchDao = db.traditionalMatchDao(),
            calculator = calc,
            leaderboardCalculator = com.example.domain.statistics.LeaderboardCalculator(calc),
            tournamentDao = db.tournamentDao(),
            challengeDao = db.challengeDao(),
            achievementRepository = achievementRepo,
            achievementUnlockNotifier = com.example.domain.achievements.AchievementUnlockNotifier(),
            ioDispatcher = testDispatcher
        )
        val puliRepo = OfflinePuliMekaMatchRepository(
            puliMekaDao = db.puliMekaDao(),
            gameRepository = gameRepo,
            playerRepository = playerRepo,
            statisticsRepository = statsRepo,
            ioDispatcher = testDispatcher
        )

        gameRepo.ensureCatalogSeeded()
        playerRepo.ensureDefaultPlayerExists()
        puliRepo.ensureRulesetsSeeded()
        val activePlayer = playerRepo.observeActivePlayer().first()

        val engine = PuliMekaEngine(PuliMekaMoveValidator())
        val ruleset = PuliMekaRulesetCatalog.CLASSIC_3_VS_15
        val topology = PuliMekaStandardBoard.topology
        val aiAssignment = PuliMekaPlayerAssignment(
            tigerPlayerName = activePlayer.nickname,
            goatPlayerName = "DesiAata AI (Hard)",
            isPracticeMode = false,
            matchMode = PuliMekaMatchMode.HUMAN_VS_AI,
            humanRole = PuliMekaPlayer.TIGER,
            aiDifficulty = PuliMekaDifficulty.HARD
        )

        var state = engine.initializeGame("pm_ai_persist_1", ruleset, topology, nowEpochMs = 20_000L)
        state = (engine.applyGoatPlacement(state, "R1_1", nowEpochMs = 21_000L) as PuliMekaActionResult.Success).newState
        puliRepo.saveMatchSnapshot(state.copy(matchStatus = PuliMekaMatchStatus.PAUSED), aiAssignment)

        val resumed = puliRepo.getActiveMatch()
        assertNotNull(resumed)
        assertTrue(resumed!!.assignment.isAiMatch)
        assertEquals(PuliMekaMatchMode.HUMAN_VS_AI, resumed.assignment.matchMode)
        assertEquals(PuliMekaPlayer.TIGER, resumed.assignment.humanRole)
        assertEquals(PuliMekaDifficulty.HARD, resumed.assignment.aiDifficulty)

        val steps = listOf(
            null to Triple("N0", "R2_1", "R1_1"),
            "R3_1" to Triple("R2_1", "R4_1", "R3_1"),
            "R2_2" to Triple("R1_2", "R3_2", "R2_2"),
            "R2_3" to Triple("R1_3", "R3_3", "R2_3"),
            "R4_2" to Triple("R4_1", "R4_3", "R4_2")
        )
        var t = 22_000L
        steps.forEach { (goatNode, tigerTriple) ->
            if (goatNode != null) {
                state = (engine.applyGoatPlacement(state, goatNode, nowEpochMs = t) as PuliMekaActionResult.Success).newState
                t += 1_000L
            }
            val cap = PuliMekaMove(
                moveNumber = state.moveCount + 1,
                turnNumber = state.turnNumber,
                player = PuliMekaPlayer.TIGER,
                pieceType = PuliMekaPieceType.TIGER,
                moveType = PuliMekaMoveType.CAPTURE,
                fromNodeId = tigerTriple.first,
                toNodeId = tigerTriple.second,
                capturedNodeId = tigerTriple.third,
                timestampEpochMs = t
            )
            state = (engine.applyMove(state, cap, topology, ruleset, t) as PuliMekaActionResult.Success).newState
            t += 1_000L
        }

        assertEquals(PuliMekaMatchStatus.COMPLETED, state.matchStatus)
        puliRepo.recordCompletedMatch(state, aiAssignment)

        val puliStats = puliRepo.observePuliMekaStatistics().first()
        assertEquals(1, puliStats.matchesPlayed)
        assertEquals(0, puliStats.humanVsHumanMatches)
        assertEquals(1, puliStats.humanVsAiMatches)
        assertEquals(1, puliStats.humanAiWins)
        assertEquals(0, puliStats.humanAiLosses)

        val history = statsRepo.observeMatchHistory(activePlayer.playerId).first()
        assertEquals(1, history.size)
        assertEquals(MatchMode.HUMAN_VS_AI, history.first().matchMode)
        assertEquals("HARD", history.first().aiDifficulty)
        assertEquals(1, history.first().playerCount)

        // Confirm only the single real human PlayerEntity exists in database (AI is never stored as a fake player)
        val playersCount = db.query("SELECT COUNT(*) FROM players", null).use { c ->
            assertTrue(c.moveToFirst())
            c.getInt(0)
        }
        assertEquals(1, playersCount)
    }

    companion object {
        private const val MIGRATION_TEST_DB = "puli-meka-migration-v3.db"
        private const val MIGRATION_V4_DB = "puli-meka-migration-v4.db"
    }
}
