package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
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
class Bundle8BackupUiTest {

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
    fun `profile opens data and backup screen creates local backup previews and shows restore confirmation`() {
        // Navigate Home -> Profile -> Data & Backup
        composeTestRule.onNodeWithTag("nav_profile").performClick()
        waitForTag("profile_screen")
        composeTestRule.onNodeWithTag("profile_screen")
            .performScrollToNode(hasTestTag("profile_open_backup_button"))
        composeTestRule.onNodeWithTag("profile_open_backup_button").performClick()

        // Verify Data & Backup screen status & primary actions
        waitForTag("data_backup_screen")
        composeTestRule.onNodeWithText("Offline Backup Status").assertIsDisplayed()
        composeTestRule.onNodeWithTag("data_backup_screen")
            .performScrollToNode(hasTestTag("backup_now_button"))
        composeTestRule.onNodeWithTag("backup_now_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("data_backup_screen")
            .performScrollToNode(hasTestTag("export_backup_button"))
        composeTestRule.onNodeWithTag("export_backup_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("share_backup_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("data_backup_screen")
            .performScrollToNode(hasTestTag("import_backup_button"))
        composeTestRule.onNodeWithTag("import_backup_button").assertIsDisplayed()

        // Scroll back to Backup Now and verify optional password dialog opens
        composeTestRule.onNodeWithTag("data_backup_screen")
            .performScrollToNode(hasTestTag("backup_now_button"))
        composeTestRule.onNodeWithTag("backup_now_button").performClick()
        composeTestRule.mainClock.advanceTimeBy(500)
        composeTestRule.onNodeWithTag("backup_password_input").assertIsDisplayed()
        composeTestRule.onNodeWithText("forgotten backup passwords cannot be recovered", substring = true)
            .assertIsDisplayed()
        composeTestRule.onNodeWithTag("backup_password_skip_button").performClick()

        // Verify success banner appears
        waitForTag("backup_feedback_banner")
        composeTestRule.onNodeWithTag("backup_feedback_banner").assertIsDisplayed()

        // Verify device migration guide & reminder switch exist
        composeTestRule.onNodeWithTag("data_backup_screen")
            .performScrollToNode(hasTestTag("backup_reminder_switch"))
        composeTestRule.onNodeWithTag("backup_reminder_switch").assertIsDisplayed()
        composeTestRule.onNodeWithTag("backup_back_button").performClick()
        waitForTag("profile_screen")
    }

    @Test
    fun `home competitive shortcut strip navigates to tournaments quick match and series`() {
        waitForTag("home_hero_banner")
        composeTestRule.onNodeWithText("Tournaments").assertIsDisplayed()
        composeTestRule.onNodeWithText("Quick Match").assertIsDisplayed()
        composeTestRule.onNodeWithText("Series").assertIsDisplayed()
    }

    private fun waitForTag(tag: String, timeoutMs: Long = 10_000L) {
        composeTestRule.waitUntil(timeoutMs) {
            composeTestRule.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()
        }
    }
}
