package com.example

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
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
class PuliMekaAiUiTest {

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
    fun `setup Play Against AI flows into match AI responds automatically undo rolls back and resume restores AI mode`() {
        // 1. Navigate to Puli Meka Intro -> Setup
        composeTestRule.onNodeWithTag("featured_puli_meka_card").performClick()
        waitForTag("puli_meka_play_offline_button")
        composeTestRule.onNodeWithTag("puli_meka_play_offline_button").performClick()
        waitForTag("setup_mode_HUMAN_VS_AI")

        // 2. Select Play Against AI -> Easy difficulty -> Play as Goats -> Practice Mode -> Start
        composeTestRule.onNodeWithTag("setup_mode_HUMAN_VS_AI").performClick()
        composeTestRule.onNodeWithTag("puli_meka_setup_list")
            .performScrollToNode(hasTestTag("setup_difficulty_EASY"))
        composeTestRule.onNodeWithTag("setup_difficulty_EASY").performClick()

        composeTestRule.onNodeWithTag("puli_meka_setup_list")
            .performScrollToNode(hasTestTag("setup_practice_switch"))
        composeTestRule.onNodeWithTag("setup_practice_switch").performClick()

        composeTestRule.onNodeWithTag("puli_meka_setup_list")
            .performScrollToNode(hasTestTag("setup_start_match_button"))
        composeTestRule.onNodeWithTag("setup_start_match_button").performClick()

        // 3. Play screen opens in vs AI mode
        waitForTag("puli_meka_board_canvas")
        composeTestRule.onNodeWithText("vs AI (Easy) • Practice").assertIsDisplayed()

        // 4. Human places a Goat at R1_1 -> AI automatically plays Tiger's reply (moveCount becomes 2, turn returns to Goats)
        tapBoardNode("R1_1")
        composeTestRule.waitUntil(timeoutMillis = 6_000) {
            composeTestRule.onAllNodesWithText("2").fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithText("14").assertIsDisplayed()
        composeTestRule.onNodeWithTag("play_undo_button").assertIsEnabled()

        // 5. Undo rolls back both AI's reply and human's placement back to Move 0 (15 Goats to place)
        composeTestRule.onNodeWithTag("play_undo_button").performClick()
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            composeTestRule.onAllNodesWithText("15").fetchSemanticsNodes().isNotEmpty()
        }

        // 6. Place again, wait for AI move, then Save & Exit -> Resume card shows vs AI badge
        tapBoardNode("R1_1")
        composeTestRule.waitUntil(timeoutMillis = 6_000) {
            composeTestRule.onAllNodesWithText("2").fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("play_exit_button").performClick()
        waitForTag("confirm_exit_button")
        composeTestRule.onNodeWithTag("confirm_exit_button").performClick()

        waitForTag("puli_meka_resume_button")
        composeTestRule.onNodeWithText("vs AI • Easy").assertIsDisplayed()
        composeTestRule.onNodeWithTag("puli_meka_resume_button").performClick()

        waitForTag("puli_meka_board_canvas")
        composeTestRule.onNodeWithText("vs AI (Easy) • Practice").assertIsDisplayed()
        composeTestRule.onNodeWithText("14").assertIsDisplayed()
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
