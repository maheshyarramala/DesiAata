package com.example.core.database

import android.content.Context
import androidx.room.Room
import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import androidx.test.platform.app.InstrumentationRegistry
import com.example.core.database.entity.MatchParticipantEntity
import com.example.core.datastore.PreferencesDataSource
import com.example.core.model.DeleteProfileMode
import com.example.core.model.GameId
import com.example.core.model.MatchMode
import com.example.core.model.MatchOutcome
import com.example.core.model.MatchRecord
import com.example.core.model.PlayerAvatar
import com.example.core.model.ThemePreference
import com.example.data.achievements.OfflineAchievementRepository
import com.example.data.game.LocalGameRepository
import com.example.data.player.OfflinePlayerRepository
import com.example.data.statistics.OfflineStatisticsRepository
import com.example.domain.achievements.AchievementEngine
import com.example.domain.achievements.AchievementUnlockNotifier
import com.example.domain.achievements.MatchCompletionContext
import com.example.domain.ai.AIDifficulty
import com.example.domain.game.GameRegistry
import com.example.domain.statistics.LeaderboardSortBy
import com.example.domain.statistics.MatchSourceType
import com.example.domain.statistics.ParticipantMatchCompletionRequest
import com.example.domain.statistics.StatisticsCalculator
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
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
class ProfileAndBundle5PersistenceTest {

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
    private lateinit var prefs: PreferencesDataSource
    private lateinit var gameRepo: LocalGameRepository
    private lateinit var playerRepo: OfflinePlayerRepository
    private lateinit var achievementRepo: OfflineAchievementRepository
    private lateinit var statsRepo: OfflineStatisticsRepository
    private lateinit var notifier: AchievementUnlockNotifier

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, DesiAataDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        prefs = PreferencesDataSource(context)
        gameRepo = LocalGameRepository(db.gameDao(), GameRegistry(), testDispatcher)
        playerRepo = OfflinePlayerRepository(
            database = db,
            playerDao = db.playerDao(),
            statisticsDao = db.playerStatisticsDao(),
            userSettingsDao = db.userSettingsDao(),
            matchParticipantDao = db.matchParticipantDao(),
            preferencesDataSource = prefs,
            ioDispatcher = testDispatcher
        )
        val calc = StatisticsCalculator()
        achievementRepo = OfflineAchievementRepository(
            achievementDao = db.achievementDao(),
            matchHistoryDao = db.matchHistoryDao(),
            matchParticipantDao = db.matchParticipantDao(),
            playerGameStatisticsDao = db.playerGameStatisticsDao(),
            statisticsCalculator = calc,
            achievementEngine = AchievementEngine(),
            ioDispatcher = testDispatcher
        )
        notifier = AchievementUnlockNotifier()
        statsRepo = OfflineStatisticsRepository(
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
            achievementUnlockNotifier = notifier,
            ioDispatcher = testDispatcher
        )
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `migrate 5 to 6 preserves players settings matches and updates AI support statuses`() {
        helper.createDatabase(MIGRATION_V6_DB, 5).apply {
            execSQL(
                """
                INSERT INTO players (player_id, nickname, avatar_id, created_at_epoch_ms, updated_at_epoch_ms)
                VALUES ('p_legacy', 'Legacy Hero', 'tiger_crest', 1000, 1000)
                """.trimIndent()
            )
            execSQL(
                """
                INSERT INTO user_settings (player_id, theme_preference, sound_enabled, haptics_enabled, language_code, updated_at_epoch_ms)
                VALUES ('p_legacy', 'DARK', 0, 1, 'en', 1000)
                """.trimIndent()
            )
            execSQL(
                """
                INSERT INTO games (
                    game_id, display_name, traditional_origin, short_description, detailed_description,
                    min_players, max_players, player_count_label, category, artwork_id, ruleset_id,
                    availability_status, offline_supported, ai_support_status, version, implementation_order, is_featured
                ) VALUES (
                    'NAVAKANKARI', 'Navakankari', 'India', 'Mills', 'Details',
                    2, 2, '2 Players', 'ALIGNMENT', 'art_nava', 'navakankari_9_stones',
                    'PLAYABLE', 1, 'NOT_APPLICABLE', '1.0.0', 4, 0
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
                    'SNAKES_AND_LADDERS', 'Snakes & Ladders', 'India', 'Dice', 'Details',
                    2, 4, '2-4 Players', 'BOARD_RACE', 'art_snakes', 'snakes_classic_100',
                    'PLAYABLE', 1, 'NOT_APPLICABLE', '1.0.0', 6, 0
                )
                """.trimIndent()
            )
            close()
        }

        val v6Db = helper.runMigrationsAndValidate(
            MIGRATION_V6_DB,
            6,
            true,
            DatabaseMigrations.MIGRATION_5_6
        )

        v6Db.query("SELECT nickname, preferred_color_token, is_guest, is_deleted FROM players WHERE player_id = 'p_legacy'").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("Legacy Hero", cursor.getString(0))
            assertEquals("AMBER_GOLD", cursor.getString(1))
            assertEquals(0, cursor.getInt(2))
            assertEquals(0, cursor.getInt(3))
        }
        v6Db.query("SELECT animations_enabled, confirm_exit_enabled, confirm_restart_enabled FROM user_settings WHERE player_id = 'p_legacy'").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals(1, cursor.getInt(0))
            assertEquals(1, cursor.getInt(1))
            assertEquals(1, cursor.getInt(2))
        }
        v6Db.query("SELECT ai_support_status FROM games WHERE game_id = 'NAVAKANKARI'").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("AVAILABLE_OFFLINE", cursor.getString(0))
        }
        v6Db.query("SELECT ai_support_status FROM games WHERE game_id = 'SNAKES_AND_LADDERS'").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("AUTOMATED_OPPONENT", cursor.getString(0))
        }
        v6Db.query("SELECT name FROM sqlite_master WHERE type = 'table' AND name IN ('match_participants', 'player_game_statistics')").use { cursor ->
            assertEquals(2, cursor.count)
        }
        v6Db.close()
    }

    @Test
    fun `multi profile CRUD switching settings isolation and safe deletion work reliably`() = runTest {
        gameRepo.ensureCatalogSeeded()
        playerRepo.ensureDefaultPlayerExists()

        val defaultProfile = playerRepo.observeActivePlayer().first()
        playerRepo.updateThemePreference(ThemePreference.LIGHT)
        playerRepo.updateAnimationsEnabled(false)

        val second = playerRepo.createProfile(
            nickname = "Meera",
            avatar = PlayerAvatar.PEACOCK_CROWN,
            preferredColorToken = "ROYAL_INDIGO",
            isGuest = false
        )
        val guest = playerRepo.createProfile(
            nickname = "Visitor",
            avatar = PlayerAvatar.COWRIE_SHELL,
            preferredColorToken = "FOREST_EMERALD",
            isGuest = true
        )

        val allProfiles = playerRepo.observeAllProfiles().first()
        assertEquals(3, allProfiles.size)
        assertTrue(allProfiles.any { it.playerId == guest.playerId && it.isGuest })

        // Switch active profile to Meera and customize her own theme
        playerRepo.switchActiveProfile(second.playerId)
        assertEquals("Meera", playerRepo.observeActivePlayer().first().nickname)
        playerRepo.updateThemePreference(ThemePreference.DARK)
        playerRepo.updateConfirmExitEnabled(false)

        // Switching back to default preserves default's LIGHT theme & animations=false
        playerRepo.switchActiveProfile(defaultProfile.playerId)
        val defaultPrefs = playerRepo.observeUserPreferences().first()
        assertEquals(ThemePreference.LIGHT, defaultPrefs.themePreference)
        assertEquals(false, defaultPrefs.animationsEnabled)
        assertEquals(true, defaultPrefs.confirmExitEnabled)

        // Record a participant match for Guest then anonymize Guest deletion
        val participant = MatchParticipantEntity(
            matchId = "anon_test_match",
            seatIndex = 0,
            playerId = guest.playerId,
            displayName = guest.nickname,
            gameId = GameId.CHOWKA_BARA.stableKey,
            isAi = false,
            outcome = MatchOutcome.WIN.name,
            matchMode = MatchMode.HUMAN_VS_HUMAN.name,
            aiDifficulty = null,
            sourceType = MatchSourceType.TRADITIONAL.name,
            moveCount = 12,
            captureCount = 2,
            durationMs = 45_000L,
            rulesetId = "chowka_bara_5x5_classic",
            rulesetVersion = "1.0.0",
            startedAtEpochMs = 10_000L,
            completedAtEpochMs = 55_000L
        )
        db.matchParticipantDao().upsertParticipants(listOf(participant))
        playerRepo.deleteProfile(guest.playerId, DeleteProfileMode.ANONYMIZE_HISTORY)

        val remainingParticipants = db.matchParticipantDao().getParticipantsForMatch("anon_test_match")
        assertEquals(1, remainingParticipants.size)
        assertNull(remainingParticipants.first().playerId)
        assertEquals("Former Player", remainingParticipants.first().displayName)

        // Delete active profile with DELETE_WITH_HISTORY switches back or recreates fallback
        playerRepo.deleteProfile(second.playerId, DeleteProfileMode.DELETE_WITH_HISTORY)
        assertEquals(1, playerRepo.observeAllProfiles().first().size)
        playerRepo.deleteProfile(defaultProfile.playerId, DeleteProfileMode.DELETE_WITH_HISTORY)
        val recreated = playerRepo.observeAllProfiles().first()
        assertEquals(1, recreated.size)
        assertEquals(OfflinePlayerRepository.DEFAULT_NICKNAME, recreated.first().nickname)
    }

    @Test
    fun `participant match completion updates both human profiles per-game stats achievements and leaderboard`() = runTest {
        gameRepo.ensureCatalogSeeded()
        playerRepo.ensureDefaultPlayerExists()

        val seat0 = playerRepo.observeActivePlayer().first()
        val seat1 = playerRepo.createProfile("Arjun", PlayerAvatar.CHAKRA_SHIELD, "TERRACOTTA", isGuest = false)

        val request = ParticipantMatchCompletionRequest(
            primaryMatch = MatchRecord(
                matchId = "hvh_multi_1",
                gameId = GameId.NAVAKANKARI,
                playerId = seat0.playerId,
                matchMode = MatchMode.HUMAN_VS_HUMAN,
                outcome = MatchOutcome.WIN,
                winnerId = seat0.playerId,
                moveCount = 28,
                durationMs = 150_000L,
                startTimeEpochMs = 10_000L,
                endTimeEpochMs = 160_000L,
                playerCount = 2,
                gameEngineVersion = "1.0.0"
            ),
            participants = listOf(
                MatchParticipantEntity(
                    matchId = "hvh_multi_1",
                    seatIndex = 0,
                    playerId = seat0.playerId,
                    displayName = seat0.nickname,
                    gameId = GameId.NAVAKANKARI.stableKey,
                    isAi = false,
                    outcome = MatchOutcome.WIN.name,
                    matchMode = MatchMode.HUMAN_VS_HUMAN.name,
                    aiDifficulty = null,
                    sourceType = MatchSourceType.TRADITIONAL.name,
                    moveCount = 28,
                    captureCount = 5,
                    durationMs = 150_000L,
                    rulesetId = "navakankari_9_stones",
                    rulesetVersion = "1.0.0",
                    startedAtEpochMs = 10_000L,
                    completedAtEpochMs = 160_000L
                ),
                MatchParticipantEntity(
                    matchId = "hvh_multi_1",
                    seatIndex = 1,
                    playerId = seat1.playerId,
                    displayName = seat1.nickname,
                    gameId = GameId.NAVAKANKARI.stableKey,
                    isAi = false,
                    outcome = MatchOutcome.LOSS.name,
                    matchMode = MatchMode.HUMAN_VS_HUMAN.name,
                    aiDifficulty = null,
                    sourceType = MatchSourceType.TRADITIONAL.name,
                    moveCount = 28,
                    captureCount = 3,
                    durationMs = 150_000L,
                    rulesetId = "navakankari_9_stones",
                    rulesetVersion = "1.0.0",
                    startedAtEpochMs = 10_000L,
                    completedAtEpochMs = 160_000L
                )
            ),
            achievementContexts = listOf(
                MatchCompletionContext(
                    matchId = "hvh_multi_1",
                    gameId = GameId.NAVAKANKARI,
                    playerId = seat0.playerId,
                    playerName = seat0.nickname,
                    outcome = MatchOutcome.WIN,
                    matchMode = MatchMode.HUMAN_VS_HUMAN,
                    moveCount = 28,
                    captureCount = 5,
                    durationMs = 150_000L,
                    rulesetId = "navakankari_9_stones",
                    completedAtEpochMs = 160_000L
                ),
                MatchCompletionContext(
                    matchId = "hvh_multi_1",
                    gameId = GameId.NAVAKANKARI,
                    playerId = seat1.playerId,
                    playerName = seat1.nickname,
                    outcome = MatchOutcome.LOSS,
                    matchMode = MatchMode.HUMAN_VS_HUMAN,
                    moveCount = 28,
                    captureCount = 3,
                    durationMs = 150_000L,
                    rulesetId = "navakankari_9_stones",
                    completedAtEpochMs = 160_000L
                )
            )
        )

        val emittedBanners = mutableListOf<List<com.example.domain.achievements.UnlockedAchievementBanner>>()
        val bannerJob = backgroundScope.launch(kotlinx.coroutines.Dispatchers.Unconfined) {
            notifier.unlockEvents.collect { emittedBanners.add(it) }
        }
        statsRepo.recordParticipantMatch(request)
        bannerJob.cancel()

        val seat0GameStats = statsRepo.observePlayerGameStatistics(seat0.playerId).first()
        val seat1GameStats = statsRepo.observePlayerGameStatistics(seat1.playerId).first()
        assertEquals(1, seat0GameStats.first().wins)
        assertEquals(1, seat1GameStats.first().losses)

        val seat0Achievements = achievementRepo.observeAchievementsForPlayer(seat0.playerId).first()
        val seat1Achievements = achievementRepo.observeAchievementsForPlayer(seat1.playerId).first()
        assertTrue(seat0Achievements.first { it.definition.code == "NAVAKANKARI_MILL_MASTER" }.isUnlocked)
        assertTrue(seat1Achievements.first { it.definition.code == "FIRST_MATCH_COMPLETE" }.isUnlocked)

        val leaderboard = statsRepo.observeLeaderboardEntries(LeaderboardSortBy.WINS).first()
        assertEquals(2, leaderboard.size)
        assertEquals(seat0.playerId, leaderboard.first().playerId)
        assertEquals(1, leaderboard.first().rank)
        assertEquals(1, leaderboard.first().wins)
        assertEquals(seat1.playerId, leaderboard[1].playerId)
        assertEquals(2, leaderboard[1].rank)
        assertTrue(emittedBanners.isNotEmpty())
    }

    companion object {
        private const val MIGRATION_V6_DB = "desiaata-migration-v6-test.db"
    }
}
