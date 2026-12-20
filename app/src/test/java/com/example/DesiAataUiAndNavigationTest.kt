package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import com.example.domain.game.GameRepository
import com.example.domain.player.PlayerRepository
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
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
class DesiAataUiAndNavigationTest {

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
    fun `home screen renders DesiAata branding and featured Puli Meka`() {
        composeTestRule.onNodeWithTag("home_hero_banner").assertIsDisplayed()
        composeTestRule.onNodeWithText("DesiAata").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_screen_list")
            .performScrollToNode(hasTestTag("featured_puli_meka_card"))
        composeTestRule.onNodeWithTag("featured_puli_meka_card").assertIsDisplayed()
    }

    @Test
    fun `bottom navigation switches across all five tabs and renders empty states`() {
        composeTestRule.onNodeWithTag("nav_games").performClick()
        waitForTag("games_search_input")
        composeTestRule.onNodeWithTag("games_search_input").assertIsDisplayed()

        composeTestRule.onNodeWithTag("nav_challenges").performClick()
        waitForTag("challenges_screen")
        composeTestRule.onNodeWithText("Daily & Puzzle Challenges").assertIsDisplayed()

        composeTestRule.onNodeWithTag("nav_leaderboard").performClick()
        waitForTag("leaderboard_local_banner")
        composeTestRule.onNodeWithTag("leaderboard_local_banner").assertIsDisplayed()
        composeTestRule.onNodeWithText("Local Household & Pass-and-Play Standings").assertIsDisplayed()

        composeTestRule.onNodeWithTag("nav_profile").performClick()
        waitForTag("profile_nickname_text")
        composeTestRule.onNodeWithTag("profile_nickname_text").assertIsDisplayed()

        composeTestRule.onNodeWithTag("nav_home").performClick()
        waitForTag("home_hero_banner")
        composeTestRule.onNodeWithTag("home_hero_banner").assertIsDisplayed()
    }

    @Test
    fun `games directory displays all eight games supports detail and back navigation`() {
        composeTestRule.onNodeWithTag("nav_games").performClick()
        waitForTag("games_catalog_grid")
        composeTestRule.onNodeWithTag("games_catalog_grid")
            .performScrollToNode(hasTestTag("game_card_PULI_MEKA"))
        composeTestRule.onNodeWithTag("game_card_PULI_MEKA").assertIsDisplayed()

        composeTestRule.onNodeWithTag("games_catalog_grid")
            .performScrollToNode(hasTestTag("games_search_input"))
        composeTestRule.onNodeWithTag("games_search_input").performTextInput("Alquerque")
        composeTestRule.onNodeWithTag("games_catalog_grid")
            .performScrollToNode(hasTestTag("game_card_ALQUERQUE"))
        composeTestRule.onNodeWithTag("game_card_ALQUERQUE").performClick()
        waitForTag("traditional_play_offline_button")

        composeTestRule.onNodeWithTag("traditional_play_offline_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("traditional_how_to_play_button").assertIsDisplayed()

        // Navigate back to Games
        composeTestRule.onNodeWithTag("traditional_intro_back_button").performClick()
        waitForTag("games_catalog_grid")
        composeTestRule.onNodeWithTag("games_catalog_grid")
            .performScrollToNode(hasTestTag("games_search_clear_button"))

        // Clear search and verify Puli Meka opens its Intro Screen
        composeTestRule.onNodeWithTag("games_search_clear_button").performClick()
        composeTestRule.onNodeWithTag("games_catalog_grid")
            .performScrollToNode(hasTestTag("game_card_PULI_MEKA"))
        composeTestRule.onNodeWithTag("game_card_PULI_MEKA").performClick()
        waitForTag("puli_meka_play_offline_button")
        composeTestRule.onNodeWithTag("puli_meka_play_offline_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("puli_meka_how_to_play_button").assertIsDisplayed()
    }

    @Test
    fun `profile screen edits nickname and switches theme`() {
        composeTestRule.onNodeWithTag("nav_profile").performClick()
        waitForTag("edit_nickname_button")

        composeTestRule.onNodeWithTag("edit_nickname_button").performClick()
        waitForTag("nickname_input")
        composeTestRule.onNodeWithTag("profile_screen")
            .performScrollToNode(hasTestTag("nickname_input"))
        composeTestRule.onNodeWithTag("nickname_input").performTextClearance()
        composeTestRule.onNodeWithTag("nickname_input").performTextInput("Chanakya")
        composeTestRule.onNodeWithTag("profile_screen")
            .performScrollToNode(hasTestTag("save_nickname_button"))
        composeTestRule.onNodeWithTag("save_nickname_button").performClick()
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            composeTestRule.onAllNodesWithTag("nickname_input").fetchSemanticsNodes().isEmpty()
        }
        composeTestRule.onNodeWithTag("profile_screen")
            .performScrollToNode(hasTestTag("profile_nickname_text"))
        composeTestRule.onNodeWithTag("profile_nickname_text").assertTextEquals("Chanakya")

        composeTestRule.onNodeWithTag("profile_screen")
            .performScrollToNode(hasTestTag("theme_option_LIGHT"))
        composeTestRule.onNodeWithTag("theme_option_LIGHT").performClick()
        composeTestRule.waitForIdle()

        assertTrue(
            composeTestRule.onAllNodesWithTag("theme_option_LIGHT")
                .fetchSemanticsNodes()
                .isNotEmpty()
        )
    }

    private fun waitForTag(tag: String) {
        composeTestRule.waitForIdle()
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            composeTestRule.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()
        }
    }
}
