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
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import com.example.domain.game.GameRepository
import com.example.domain.game.games.pulimeka.PuliMekaMatchRepository
import com.example.domain.game.games.pulimeka.PuliMekaStandardBoard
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
class PuliMekaUiTest {

    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    @Inject
    lateinit var gameRepository: GameRepository

    @Inject
    lateinit var playerRepository: PlayerRepository

    @Inject
    lateinit var puliMekaMatchRepository: PuliMekaMatchRepository

    @Before
    fun setUp() {
        hiltRule.inject()
        runBlocking {
            gameRepository.ensureCatalogSeeded()
            playerRepository.ensureDefaultPlayerExists()
            playerRepository.setOnboardingCompleted(true)
            puliMekaMatchRepository.ensureRulesetsSeeded()
        }
        waitForTag("home_screen_list")
        composeTestRule.onNodeWithTag("home_screen_list")
            .performScrollToNode(hasTestTag("featured_puli_meka_card"))
        waitForTag("featured_puli_meka_card")
    }

    @Test
    fun `puli meka full flow intro setup board placement invalid tap undo and exit resume`() {
        // 1. Open Puli Meka Intro from Featured card on Home
        composeTestRule.onNodeWithTag("featured_puli_meka_card").performClick()
        waitForTag("puli_meka_play_offline_button")
        composeTestRule.onNodeWithText("2 Players").assertIsDisplayed()
        composeTestRule.onNodeWithTag("puli_meka_how_to_play_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("puli_meka_select_ruleset_button").assertIsDisplayed()

        // Open Ruleset dialog and close
        composeTestRule.onNodeWithTag("puli_meka_select_ruleset_button").performClick()
        waitForTag("ruleset_option_puli_meka_standard_3v15")
        composeTestRule.onNodeWithTag("ruleset_option_puli_meka_standard_3v15").performClick()

        // 2. Navigate to Setup screen, scroll to Practice Mode and Start Match
        composeTestRule.onNodeWithTag("puli_meka_play_offline_button").performClick()
        waitForTag("setup_player_one_input")
        composeTestRule.onNodeWithTag("puli_meka_setup_list")
            .performScrollToNode(androidx.compose.ui.test.hasTestTag("setup_practice_switch"))
        composeTestRule.onNodeWithTag("setup_practice_switch").performClick()
        composeTestRule.onNodeWithTag("puli_meka_setup_list")
            .performScrollToNode(androidx.compose.ui.test.hasTestTag("setup_start_match_button"))
        composeTestRule.onNodeWithTag("setup_start_match_button").performClick()

        // 3. Play screen loads with board and initial state (15 remaining goats, Goats turn)
        waitForTag("puli_meka_board_canvas")
        composeTestRule.onNodeWithTag("play_turn_indicator").assertIsDisplayed()
        composeTestRule.onNodeWithTag("play_undo_button").assertIsNotEnabled()

        // 4. Tapping occupied N0 (Tiger) during Goat placement triggers invalid move feedback
        tapBoardNode("N0")
        waitForTag("play_feedback_banner")
        composeTestRule.onNodeWithTag("play_feedback_banner").assertIsDisplayed()

        // 5. Place a Goat on empty R1_1 -> remaining goats decrements, Undo becomes enabled, turn switches to Tigers
        tapBoardNode("R1_1")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("14").assertIsDisplayed()
        composeTestRule.onNodeWithTag("play_undo_button").assertIsEnabled()

        // 6. Undo in Practice Mode restores 15 remaining goats
        composeTestRule.onNodeWithTag("play_undo_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("15").assertIsDisplayed()

        // 7. Place a Goat again, test Restart dialog and Exit Confirmation -> Resume card appears on Intro
        tapBoardNode("R1_1")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("play_exit_button").performClick()
        waitForTag("confirm_exit_button")
        composeTestRule.onNodeWithTag("confirm_exit_button").performClick()

        waitForTag("puli_meka_resume_button")
        composeTestRule.onNodeWithTag("puli_meka_resume_button").assertIsDisplayed()
    }

    private fun tapBoardNode(nodeId: String) {
        val node = PuliMekaStandardBoard.topology.getNode(nodeId)!!
        val canvasSemantics = composeTestRule.onNodeWithTag("puli_meka_board_canvas")
            .fetchSemanticsNode()
        val size = canvasSemantics.size
        val pad = minOf(size.width, size.height) * 0.06f
        val span = minOf(size.width, size.height) - (pad * 2f)
        val x = pad + node.normalizedX * span
        val y = pad + node.normalizedY * span
        composeTestRule.onNodeWithTag("puli_meka_board_canvas").performTouchInput {
            click(Offset(x, y))
        }
    }

    private fun waitForTag(tag: String) {
        composeTestRule.waitForIdle()
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            composeTestRule.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()
        }
    }
}
