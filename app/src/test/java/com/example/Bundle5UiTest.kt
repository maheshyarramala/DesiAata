package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import com.example.domain.game.GameRepository
import com.example.domain.player.PlayerRepository
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import kotlinx.coroutines.runBlocking
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import javax.inject.Inject

@HiltAndroidTest
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = HiltTestApplication::class)
class Bundle5UiTest {

    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    @Inject
    lateinit var gameRepository: GameRepository

    @Inject
    lateinit var playerRepository: PlayerRepository

    @Before
    fun setUp() {
        hiltRule.inject()
        runBlocking {
            gameRepository.ensureCatalogSeeded()
            playerRepository.ensureDefaultPlayerExists()
            playerRepository.setOnboardingCompleted(true)
        }
        waitForTag("home_hero_banner")
    }

    @Test
    fun `profile creates switches profile and opens achievements analytics and history`() {
        composeTestRule.onNodeWithTag("nav_profile").performClick()
        waitForTag("create_profile_button")

        composeTestRule.onNodeWithTag("create_profile_button").performClick()
        waitForTag("create_profile_nickname_input")
        composeTestRule.onNodeWithTag("create_profile_nickname_input").performTextInput("Vikram")
        composeTestRule.onNodeWithTag("create_profile_confirm_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("profile_screen")
            .performScrollToNode(hasTestTag("profile_nickname_text"))
        waitForTag("profile_nickname_text")
        composeTestRule.onNodeWithTag("profile_nickname_text").assertTextEquals("Vikram")

        // Verify Bundle 5 gameplay safety toggles
        composeTestRule.onNodeWithTag("profile_screen")
            .performScrollToNode(hasTestTag("animations_toggle_switch"))
        composeTestRule.onNodeWithTag("animations_toggle_switch").assertIsDisplayed()
        composeTestRule.onNodeWithTag("profile_screen")
            .performScrollToNode(hasTestTag("confirm_restart_toggle_switch"))
        composeTestRule.onNodeWithTag("confirm_restart_toggle_switch").assertIsDisplayed()
        composeTestRule.onNodeWithTag("profile_screen")
            .performScrollToNode(hasTestTag("confirm_exit_toggle_switch"))
        composeTestRule.onNodeWithTag("confirm_exit_toggle_switch").assertIsDisplayed()

        // Navigate to Achievements
        composeTestRule.onNodeWithTag("profile_screen")
            .performScrollToNode(hasTestTag("profile_open_achievements"))
        composeTestRule.onNodeWithTag("profile_open_achievements").performClick()
        waitForTag("achievements_screen_list")
        composeTestRule.onNodeWithText("27 Milestones Unlocked", substring = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("achievement_filter_all").assertIsDisplayed()
        composeTestRule.onNodeWithTag("achievements_back_button").performClick()

        // Navigate to Per-Game Statistics & Canvas Charts
        waitForTag("profile_open_statistics")
        composeTestRule.onNodeWithTag("profile_open_statistics").performClick()
        waitForTag("statistics_screen_list")
        composeTestRule.onNodeWithTag("statistics_screen_list")
            .performScrollToNode(hasTestTag("chart_outcome_donut"))
        composeTestRule.onNodeWithTag("chart_outcome_donut").assertIsDisplayed()
        composeTestRule.onNodeWithTag("statistics_open_history_button").performClick()

        // Navigate to Match History
        waitForTag("match_history_list")
        composeTestRule.onNodeWithTag("match_history_list").assertIsDisplayed()
        composeTestRule.onNodeWithTag("history_back_button").performClick()
    }

    @Test
    fun `device leaderboard renders sort options and traditional AI setup distinguishes strategic vs Snakes fair dice`() {
        composeTestRule.onNodeWithTag("nav_leaderboard").performClick()
        waitForTag("leaderboard_local_banner")
        composeTestRule.onNodeWithTag("leaderboard_screen")
            .performScrollToNode(hasTestTag("leaderboard_sort_win_rate"))
        composeTestRule.onNodeWithTag("leaderboard_sort_win_rate").performClick()
        composeTestRule.onNodeWithTag("leaderboard_sort_best_streak").assertIsDisplayed()

        // Open Navakankari Setup and switch to Play vs AI to verify 4 AI difficulty tiers
        composeTestRule.onNodeWithTag("nav_games").performClick()
        waitForTag("games_catalog_grid")
        composeTestRule.onNodeWithTag("games_catalog_grid")
            .performScrollToNode(hasTestTag("game_card_NAVAKANKARI"))
        waitForTag("game_card_NAVAKANKARI")
        composeTestRule.onNodeWithTag("game_card_NAVAKANKARI").performClick()
        waitForTag("traditional_play_offline_button")
        composeTestRule.onNodeWithTag("traditional_play_offline_button").performClick()
        waitForTag("setup_mode_HUMAN_VS_AI")
        composeTestRule.onNodeWithTag("setup_mode_HUMAN_VS_AI").performClick()
        waitForTag("setup_difficulty_EXPERT")
        composeTestRule.onNodeWithTag("setup_difficulty_EXPERT").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("traditional_setup_back_button").performClick()
        waitForTag("traditional_intro_back_button")
        composeTestRule.onNodeWithTag("traditional_intro_back_button").performClick()

        // Open Snakes & Ladders Setup and verify Fair Automated Opponent notice
        waitForTag("games_catalog_grid")
        composeTestRule.onNodeWithTag("games_catalog_grid")
            .performScrollToNode(hasTestTag("games_search_input"))
        composeTestRule.onNodeWithTag("games_search_input").performTextInput("Snakes")
        composeTestRule.onNodeWithTag("games_catalog_grid")
            .performScrollToNode(hasTestTag("game_card_SNAKES_AND_LADDERS"))
        composeTestRule.onNodeWithTag("game_card_SNAKES_AND_LADDERS").performClick()
        waitForTag("traditional_play_offline_button")
        composeTestRule.onNodeWithTag("traditional_play_offline_button").performClick()
        waitForTag("setup_mode_HUMAN_VS_AI")
        composeTestRule.onNodeWithTag("setup_mode_HUMAN_VS_AI").performClick()
        waitForTag("setup_fair_dice_notice")
        composeTestRule.onNodeWithTag("setup_fair_dice_notice").performScrollTo().assertIsDisplayed()
    }

    private fun waitForTag(tag: String) {
        composeTestRule.waitForIdle()
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            composeTestRule.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()
        }
    }
}
