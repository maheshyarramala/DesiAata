package com.example.core.database

import android.content.Context
import androidx.room.Room
import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import androidx.test.platform.app.InstrumentationRegistry
import com.example.core.datastore.PreferencesDataSource
import com.example.core.model.GameId
import com.example.data.game.LocalGameRepository
import com.example.data.game.OfflineTraditionalMatchRepository
import com.example.data.player.OfflinePlayerRepository
import com.example.data.statistics.OfflineStatisticsRepository
import com.example.domain.game.GameRegistry
import com.example.domain.game.engine.TraditionalColorToken
import com.example.domain.game.engine.TraditionalMatchConfig
import com.example.domain.game.engine.TraditionalMatchStatus
import com.example.domain.game.engine.TraditionalPlayerConfig
import com.example.domain.game.games.alquerque.AlquerqueEngine
import com.example.domain.game.games.ashtachamma.AshtaChammaEngine
import com.example.domain.game.games.chowkabara.ChowkaBaraEngine
import com.example.domain.game.games.navakankari.NavakankariEngine
import com.example.domain.game.games.pachisi.PachisiEngine
import com.example.domain.game.games.pagade.PagadeEngine
import com.example.domain.game.games.snakesandladders.SnakesAndLaddersEngine
import com.example.domain.statistics.StatisticsCalculator
import com.example.feature.traditional.TraditionalEngineStateHolder
import com.example.feature.traditional.TraditionalGameSessionController
import com.example.feature.traditional.TraditionalSessionActionResult
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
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
class TraditionalMatchPersistenceAndMigrationTest {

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
    fun `migrate 4 to 5 adds traditional match tables updates 7 games to PLAYABLE and preserves Puli Meka data`() {
        helper.createDatabase(MIGRATION_V5_DB, 4).apply {
            execSQL(
                """
                INSERT INTO games (
                    game_id, display_name, traditional_origin, short_description, detailed_description,
                    min_players, max_players, player_count_label, category, artwork_id, ruleset_id,
                    availability_status, offline_supported, ai_support_status, version, implementation_order, is_featured
                ) VALUES (
                    'PULI_MEKA', 'Puli Meka', 'South India', 'Hunt', 'Details',
                    1, 2, '1-2 Players', 'STRATEGY_HUNT', 'art_puli_meka', 'puli_meka_standard_3v15',
                    'PLAYABLE', 1, 'AVAILABLE_OFFLINE', '1.0.0', 1, 1
                )
                """.trimIndent()
            )
            execSQL(
                """
                INSERT INTO games (
                    game_id, display_name, traditional_origin, short_description, detailed_description,
                    min_players, max_players, player_count_label, category, artwork_id, ruleset_id,
                    availability_status, offline_supported, ai_support_status, version, implementation_order, is_featured
                ) VALUES (
                    'NAVAKANKARI', 'Navakankari', 'Ancient India', 'Mills', 'Details',
                    2, 2, '2 Players', 'ALIGNMENT', 'art_navakankari', 'navakankari_9_stones',
                    'PLANNED', 1, 'PLANNED_BASIC', '0.1.0-foundation', 4, 0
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
                    is_practice_mode, match_mode, human_role, ai_difficulty,
                    current_turn, current_phase, capture_count, move_count,
                    match_status, winner_role, winner_reason, started_at_epoch_ms, updated_at_epoch_ms
                ) VALUES (
                    'pm_preserved_1', 'puli_meka_standard_3v15', '{}', 'Tiger', 'Goat',
                    0, 'HUMAN_VS_AI', 'GOAT', 'TACTICAL',
                    'GOAT', 'GOAT_PLACEMENT', 1, 7, 'PAUSED', NULL, NULL, 1000, 2000
                )
                """.trimIndent()
            )
            close()
        }

        val v5Db = helper.runMigrationsAndValidate(
            MIGRATION_V5_DB,
            5,
            true,
            DatabaseMigrations.MIGRATION_4_5
        )

        v5Db.query("SELECT availability_status, ai_support_status, version FROM games WHERE game_id = 'NAVAKANKARI'").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("PLAYABLE", cursor.getString(0))
            assertEquals("NOT_APPLICABLE", cursor.getString(1))
            assertEquals("1.0.0", cursor.getString(2))
        }
        v5Db.query("SELECT availability_status, ai_support_status FROM games WHERE game_id = 'PULI_MEKA'").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("PLAYABLE", cursor.getString(0))
            assertEquals("AVAILABLE_OFFLINE", cursor.getString(1))
        }
        v5Db.query("SELECT match_id, match_mode, ai_difficulty, move_count FROM puli_meka_matches WHERE match_id = 'pm_preserved_1'").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("pm_preserved_1", cursor.getString(0))
            assertEquals("HUMAN_VS_AI", cursor.getString(1))
            assertEquals("TACTICAL", cursor.getString(2))
            assertEquals(7, cursor.getInt(3))
        }
        v5Db.query("SELECT name FROM sqlite_master WHERE type = 'table' AND name IN ('traditional_matches', 'traditional_moves')").use { cursor ->
            assertEquals(2, cursor.count)
        }
        v5Db.close()
    }

    @Test
    fun `traditional repository saves resumes reconstructs moves and excludes practice mode from stats`() = runTest {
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
        val traditionalRepo = OfflineTraditionalMatchRepository(
            traditionalMatchDao = db.traditionalMatchDao(),
            gameRepository = gameRepo,
            playerRepository = playerRepo,
            statisticsRepository = statsRepo,
            ioDispatcher = testDispatcher
        )
        val controller = TraditionalGameSessionController(
            navakankariEngine = NavakankariEngine(),
            alquerqueEngine = AlquerqueEngine(),
            snakesEngine = SnakesAndLaddersEngine(),
            chowkaBaraEngine = ChowkaBaraEngine(),
            ashtaChammaEngine = AshtaChammaEngine(),
            pachisiEngine = PachisiEngine(),
            pagadeEngine = PagadeEngine()
        )

        gameRepo.ensureCatalogSeeded()
        playerRepo.ensureDefaultPlayerExists()
        val activePlayer = playerRepo.observeActivePlayer().first()

        val config = TraditionalMatchConfig(
            isPracticeMode = true,
            players = listOf(
                TraditionalPlayerConfig(0, activePlayer.nickname, TraditionalColorToken.AMBER_GOLD),
                TraditionalPlayerConfig(1, "Opponent", TraditionalColorToken.TERRACOTTA)
            )
        )

        // 1. Initialize Navakankari Practice match, make 2 moves, save snapshot
        var snap = controller.initializeSession(
            gameId = GameId.NAVAKANKARI,
            matchId = "trad_nava_1",
            rulesetId = "navakankari_9_stones",
            matchConfig = config,
            nowEpochMs = 1_000L
        )
        val res1 = controller.handleNodeTap(snap, "O0", 1_100L) as TraditionalSessionActionResult.Updated
        snap = res1.snapshot
        val res2 = controller.handleNodeTap(snap, "M0", 1_200L) as TraditionalSessionActionResult.Updated
        snap = res2.snapshot
        val moves = res1.appendedMoves + res2.appendedMoves

        traditionalRepo.saveMatchSnapshot(controller.toSavedMatch(snap, moves, isPaused = true))

        // 2. Verify active match lookup and exact restoration
        val loaded = traditionalRepo.getMatchById("trad_nava_1")
        assertNotNull(loaded)
        assertEquals(2, loaded!!.moves.size)
        assertEquals(TraditionalMatchStatus.PAUSED, loaded.matchStatus)

        val restored = controller.restoreFromSaved(loaded)
        val restoredState = (restored.holder as TraditionalEngineStateHolder.Navakankari).state
        assertEquals(mapOf("O0" to 0, "M0" to 1), restoredState.boardOccupancy)

        // 3. Reconstruct at move 1 (Practice Undo / Replay verification)
        val (atMove1, verified) = controller.reconstructAtMoveCount(loaded, 1)
        assertTrue(verified)
        val stateAt1 = (atMove1.holder as TraditionalEngineStateHolder.Navakankari).state
        assertEquals(mapOf("O0" to 0), stateAt1.boardOccupancy)

        // 4. Practice completed match does NOT increment competitive stats; competitive completed match DOES!
        val practiceCompleted = controller.toSavedMatch(
            snap.copy(isCompleted = true, winnerSeatIndex = 0, winnerName = activePlayer.nickname, endReason = "Won", updatedAtEpochMs = 5_000L),
            moves
        )
        traditionalRepo.recordCompletedMatch(practiceCompleted)
        val statsAfterPractice = statsRepo.observePlayerStatistics(activePlayer.playerId).first()
        assertEquals(0, statsAfterPractice.totalMatches)

        val compSnap = controller.initializeSession(
            gameId = GameId.CHOWKA_BARA,
            matchId = "trad_cb_comp",
            rulesetId = "chowka_bara_5x5_classic",
            matchConfig = config.copy(isPracticeMode = false),
            nowEpochMs = 10_000L
        ).copy(
            isCompleted = true,
            winnerSeatIndex = 0,
            winnerName = activePlayer.nickname,
            endReason = "Finished all 4 pawns",
            moveCount = 32,
            updatedAtEpochMs = 50_000L
        )
        traditionalRepo.recordCompletedMatch(controller.toSavedMatch(compSnap, emptyList()))

        val statsAfterCompetitive = statsRepo.observePlayerStatistics(activePlayer.playerId).first()
        assertEquals(1, statsAfterCompetitive.totalMatches)
        assertEquals(1, statsAfterCompetitive.wins)

        traditionalRepo.deleteMatch("trad_nava_1")
        assertNull(traditionalRepo.getMatchById("trad_nava_1"))
    }

    companion object {
        private const val MIGRATION_V5_DB = "desiaata-migration-v5-test.db"
    }
}
