package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.core.database.DesiAataDatabase
import com.example.core.datastore.PreferencesDataSource
import com.example.core.model.AppLanguage
import com.example.core.model.GameCategory
import com.example.core.model.GameId
import com.example.core.model.MatchOutcome
import com.example.core.model.MatchRecord
import com.example.core.model.PlayerAvatar
import com.example.core.model.PlayerProfile
import com.example.core.model.ThemePreference
import com.example.core.model.UserPreferences
import com.example.data.game.LocalGameRepository
import com.example.data.player.OfflinePlayerRepository
import com.example.data.statistics.OfflineStatisticsRepository
import com.example.domain.game.GameRegistry
import com.example.domain.game.GameRepository
import com.example.domain.statistics.StatisticsCalculator
import com.example.feature.games.GamesUiEvent
import com.example.feature.games.GamesViewModel
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PersistenceAndViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var context: Context
    private lateinit var database: DesiAataDatabase
    private lateinit var preferencesDataSource: PreferencesDataSource

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, DesiAataDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        preferencesDataSource = PreferencesDataSource(context)
    }

    @After
    fun tearDown() {
        database.close()
        Dispatchers.resetMain()
    }

    @Test
    fun `application class initializes and strings match DesiAata`() {
        val app = ApplicationProvider.getApplicationContext<DesiAataApplication>()
        assertTrue(app is DesiAataApplication)
        assertEquals("DesiAata", app.getString(R.string.app_name))
    }

    @Test
    fun `datastore persists theme sound haptics and language preferences`() = runTest {
        preferencesDataSource.setThemePreference(ThemePreference.LIGHT)
        preferencesDataSource.setSoundEnabled(false)
        preferencesDataSource.setHapticsEnabled(false)
        preferencesDataSource.setLanguage(AppLanguage.TELUGU)

        val prefs = preferencesDataSource.userPreferences.first()
        assertEquals(ThemePreference.LIGHT, prefs.themePreference)
        assertFalse(prefs.soundEnabled)
        assertFalse(prefs.hapticsEnabled)
        assertEquals(AppLanguage.TELUGU, prefs.language)
    }

    @Test
    fun `offline repositories persist profile updates and recalculate real match statistics`() = runTest {
        val registry = GameRegistry()
        val gameRepo = LocalGameRepository(database.gameDao(), registry, testDispatcher)
        val playerRepo = OfflinePlayerRepository(
            database = database,
            playerDao = database.playerDao(),
            statisticsDao = database.playerStatisticsDao(),
            userSettingsDao = database.userSettingsDao(),
            matchParticipantDao = database.matchParticipantDao(),
            preferencesDataSource = preferencesDataSource,
            ioDispatcher = testDispatcher
        )
        val calc = StatisticsCalculator()
        val achievementRepo = com.example.data.achievements.OfflineAchievementRepository(
            achievementDao = database.achievementDao(),
            matchHistoryDao = database.matchHistoryDao(),
            matchParticipantDao = database.matchParticipantDao(),
            playerGameStatisticsDao = database.playerGameStatisticsDao(),
            statisticsCalculator = calc,
            achievementEngine = com.example.domain.achievements.AchievementEngine(),
            ioDispatcher = testDispatcher
        )
        val statsRepo = OfflineStatisticsRepository(
            database = database,
            matchHistoryDao = database.matchHistoryDao(),
            playerStatisticsDao = database.playerStatisticsDao(),
            playerGameStatisticsDao = database.playerGameStatisticsDao(),
            matchParticipantDao = database.matchParticipantDao(),
            playerDao = database.playerDao(),
            puliMekaDao = database.puliMekaDao(),
            traditionalMatchDao = database.traditionalMatchDao(),
            calculator = calc,
            leaderboardCalculator = com.example.domain.statistics.LeaderboardCalculator(calc),
            tournamentDao = database.tournamentDao(),
            challengeDao = database.challengeDao(),
            achievementRepository = achievementRepo,
            achievementUnlockNotifier = com.example.domain.achievements.AchievementUnlockNotifier(),
            ioDispatcher = testDispatcher
        )

        gameRepo.ensureCatalogSeeded()
        playerRepo.ensureDefaultPlayerExists()
        playerRepo.updateNickname("Vijayanagara")
        playerRepo.updateAvatar(PlayerAvatar.ROYAL_ELEPHANT)
        playerRepo.updateThemePreference(ThemePreference.SYSTEM)

        val profile: PlayerProfile = playerRepo.observeActivePlayer().first()
        assertEquals("Vijayanagara", profile.nickname)
        assertEquals(PlayerAvatar.ROYAL_ELEPHANT, profile.avatar)

        val prefs: UserPreferences = playerRepo.observeUserPreferences().first()
        assertEquals(ThemePreference.SYSTEM, prefs.themePreference)

        statsRepo.recordMatch(
            MatchRecord(
                matchId = "real_m1",
                gameId = GameId.PULI_MEKA,
                playerId = profile.playerId,
                startTimeEpochMs = 1_000L,
                endTimeEpochMs = 61_000L,
                durationMs = 60_000L,
                playerCount = 2,
                outcome = MatchOutcome.WIN,
                winnerId = profile.playerId,
                moveCount = 24,
                gameEngineVersion = "0.1.0-foundation"
            )
        )

        val stats = statsRepo.observePlayerStatistics(profile.playerId).first()
        assertEquals(1, stats.totalMatches)
        assertEquals(1, stats.wins)
        assertEquals(100f, stats.winPercentage, 0.01f)
        assertEquals(GameId.PULI_MEKA, stats.mostPlayedGameId)
    }

    @Test
    fun `games view model filters catalog using mocked repository`() = runTest {
        val registry = GameRegistry()
        val mockGameRepository = mockk<GameRepository>()
        every { mockGameRepository.observeAllGames() } returns flowOf(registry.getAllGames())

        val mockPlayerRepository = mockk<com.example.domain.player.PlayerRepository>()
        every { mockPlayerRepository.observeUserPreferences() } returns flowOf(
            com.example.core.model.UserPreferences(
                activePlayerId = "p1",
                themePreference = com.example.core.model.ThemePreference.DARK,
                soundEnabled = true,
                hapticsEnabled = true,
                language = com.example.core.model.AppLanguage.ENGLISH
            )
        )
        every { mockPlayerRepository.observeActivePlayer() } returns flowOf(
            com.example.core.model.PlayerProfile(
                playerId = "p1",
                nickname = "Test Player",
                avatar = com.example.core.model.PlayerAvatar.TIGER_CREST,
                createdAtEpochMs = 1L,
                updatedAtEpochMs = 1L
            )
        )
        val mockStatsRepository = mockk<com.example.domain.statistics.StatisticsRepository>()
        every { mockStatsRepository.observeMatchHistory(any()) } returns flowOf(emptyList())

        val mockEntitlementRepo = mockk<com.example.domain.monetization.PlayEntitlementRepository>()
        every { mockEntitlementRepo.entitlement } returns kotlinx.coroutines.flow.MutableStateFlow(
            com.example.domain.monetization.EntitlementSnapshot()
        )
        val mockAdsManager = mockk<com.example.data.ads.AdsManager>()
        every { mockAdsManager.consentState } returns kotlinx.coroutines.flow.MutableStateFlow(
            com.example.domain.ads.ConsentState()
        )
        every { mockAdsManager.adConfig } returns com.example.domain.ads.AdConfig(
            useTestIds = true,
            bannerUnitId = com.example.domain.ads.AdConfig.OFFICIAL_TEST_BANNER_ID,
            interstitialUnitId = com.example.domain.ads.AdConfig.OFFICIAL_TEST_INTERSTITIAL_ID,
            rewardedUnitId = com.example.domain.ads.AdConfig.OFFICIAL_TEST_REWARDED_ID
        )
        every { mockAdsManager.evaluateBannerEligibility(any()) } returns
            com.example.domain.ads.AdEligibilityResult.Blocked(
                com.example.domain.ads.BlockedReason.CONSENT_REQUIRED_OR_UNAVAILABLE
            )

        val viewModel = GamesViewModel(
            mockGameRepository,
            mockPlayerRepository,
            mockStatsRepository,
            mockEntitlementRepo,
            mockAdsManager
        )
        val collectJob = launch(testDispatcher) { viewModel.uiState.collect {} }

        assertEquals(8, viewModel.uiState.value.filteredGames.size)

        viewModel.onEvent(GamesUiEvent.CategorySelected(GameCategory.ALIGNMENT))
        assertEquals(listOf(GameId.NAVAKANKARI), viewModel.uiState.value.filteredGames.map { it.id })

        viewModel.onEvent(GamesUiEvent.ClearFilters)
        viewModel.onEvent(GamesUiEvent.SearchQueryChanged("Puli"))
        assertEquals(listOf(GameId.PULI_MEKA), viewModel.uiState.value.filteredGames.map { it.id })

        collectJob.cancel()
    }
}
