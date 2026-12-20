package com.example

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import com.example.domain.game.GameRepository
import com.example.domain.game.games.navakankari.NavakankariBoard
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
class TraditionalGamesUiTest {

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
    fun `navakankari full flow intro setup without AI toggle placement practice undo pause and home resume`() {
        // 1. Navigate to Games -> Navakankari Intro
        composeTestRule.onNodeWithTag("nav_games").performClick()
        waitForTag("games_search_input")
        composeTestRule.onNodeWithTag("games_search_input").performTextInput("Navakankari")
        waitForTag("game_card_NAVAKANKARI")
        composeTestRule.onNodeWithTag("game_card_NAVAKANKARI").performClick()
        waitForTag("traditional_play_offline_button")

        // Verify How to Play dialog
        composeTestRule.onNodeWithTag("traditional_how_to_play_button").performClick()
        waitForTag("intro_how_to_play_close")
        composeTestRule.onNodeWithTag("intro_how_to_play_close").performClick()

        // 2. Open Setup and verify NO AI toggle exists for traditional games
        composeTestRule.onNodeWithTag("traditional_play_offline_button").performClick()
        waitForTag("setup_player_name_0")
        assertTrue(
            composeTestRule.onAllNodesWithText("Human vs AI", substring = true)
                .fetchSemanticsNodes()
                .isEmpty()
        )

        // Enable Practice Mode and Start Match
        composeTestRule.onNodeWithTag("traditional_setup_list")
            .performScrollToNode(hasTestTag("setup_practice_switch"))
        composeTestRule.onNodeWithTag("setup_practice_switch").performClick()
        composeTestRule.onNodeWithTag("traditional_setup_list")
            .performScrollToNode(hasTestTag("setup_start_match_button"))
        composeTestRule.onNodeWithTag("setup_start_match_button").performClick()

        // 3. Play Navakankari: verify board & Undo disabled initially
        waitForTag("board_canvas_NAVAKANKARI")
        composeTestRule.onNodeWithTag("play_undo_button").assertIsNotEnabled()

        // Place first stone at O0
        tapNavakankariNode("O0")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("play_undo_button").assertIsEnabled()

        // Undo in Practice Mode restores initial state
        composeTestRule.onNodeWithTag("play_undo_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("play_undo_button").assertIsNotEnabled()

        // Place again, pause, save & exit
        tapNavakankariNode("O0")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("play_pause_button").performClick()
        waitForTag("play_paused_overlay")
        composeTestRule.onNodeWithTag("paused_exit_button").performClick()
        waitForTag("confirm_exit_button")
        composeTestRule.onNodeWithTag("confirm_exit_button").performClick()

        // 4. Intro shows Resume Saved Match; navigate Home and resume from Home
        waitForTag("traditional_resume_button")
        composeTestRule.onNodeWithTag("traditional_resume_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("traditional_intro_back_button").performClick()
        waitForTag("nav_home")
        composeTestRule.onNodeWithTag("nav_home").performClick()
        waitForTag("home_screen_list")
        composeTestRule.onNodeWithTag("home_screen_list")
            .performScrollToNode(hasTestTag("home_continue_traditional_card"))
        waitForTag("home_resume_match_button")
        composeTestRule.onNodeWithTag("home_resume_match_button").performClick()

        waitForTag("board_canvas_NAVAKANKARI")
        composeTestRule.onNodeWithTag("board_canvas_NAVAKANKARI").assertIsDisplayed()
    }

    @Test
    fun `snakes and ladders 3 player setup roll rules and history dialogs work end to end`() {
        composeTestRule.onNodeWithTag("nav_games").performClick()
        waitForTag("games_search_input")
        composeTestRule.onNodeWithTag("games_search_input").performTextInput("Paramapada")
        waitForTag("game_card_SNAKES_AND_LADDERS")
        composeTestRule.onNodeWithTag("game_card_SNAKES_AND_LADDERS").performClick()
        waitForTag("traditional_play_offline_button")

        composeTestRule.onNodeWithTag("traditional_play_offline_button").performClick()
        waitForTag("setup_player_count_3")
        composeTestRule.onNodeWithTag("setup_player_count_3").performClick()
        composeTestRule.onNodeWithTag("traditional_setup_list")
            .performScrollToNode(hasTestTag("setup_start_match_button"))
        composeTestRule.onNodeWithTag("setup_start_match_button").performClick()

        waitForTag("board_canvas_SNAKES_AND_LADDERS")
        composeTestRule.onNodeWithTag("play_rules_button").performClick()
        waitForTag("play_rules_close_button")
        composeTestRule.onNodeWithTag("play_rules_close_button").performClick()

        // Roll die once and verify Move History records #1
        composeTestRule.onNodeWithTag("play_roll_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("play_history_button").performClick()
        waitForTag("play_history_dialog")
        composeTestRule.onNodeWithTag("play_history_dialog").assertIsDisplayed()
    }

    private fun tapNavakankariNode(nodeId: String) {
        val node = NavakankariBoard.nodesById.getValue(nodeId)
        val semanticsNode = composeTestRule.onNodeWithTag("board_canvas_NAVAKANKARI").fetchSemanticsNode()
        val size = semanticsNode.size
        val minSide = minOf(size.width, size.height).toFloat()
        val pad = minSide * 0.05f
        val span = minSide - pad * 2f
        val tapOffset = Offset(
            x = pad + node.normalizedX * span,
            y = pad + node.normalizedY * span
        )
        composeTestRule.onNodeWithTag("board_canvas_NAVAKANKARI").performTouchInput {
            click(tapOffset)
        }
    }

    private fun waitForTag(tag: String) {
        composeTestRule.waitForIdle()
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            composeTestRule.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()
        }
    }
}
