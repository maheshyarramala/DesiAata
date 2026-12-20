package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import com.example.core.designsystem.DesiAataTheme
import com.example.domain.backup.BackupCompatibilityStatus
import com.example.domain.backup.BackupMetaPreferences
import com.example.domain.backup.BackupPreview
import com.example.domain.backup.BackupRecordCounts
import com.example.domain.backup.RestoreMode
import com.example.feature.backup.BackupUiEvent
import com.example.feature.backup.BackupUiState
import com.example.feature.backup.DataBackupScreen
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xhdpi")
class Bundle8BackupPreviewUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `preview card renders counts mode radios and emits restore confirmation event`() {
        val events = mutableListOf<BackupUiEvent>()
        val preview = BackupPreview(
            sourceLabel = "desiaata_backup_20250315.desiaata",
            createdAtEpochMs = 1_742_000_000_000L,
            appVersionName = "1.0.0",
            backupFormatVersion = 1,
            databaseSchemaVersion = 7,
            fileSizeBytes = 12_480L,
            encrypted = true,
            counts = BackupRecordCounts(
                profiles = 3,
                puliMekaMatches = 2,
                traditionalMatches = 7,
                activeMatches = 4,
                completedMatches = 5,
                tournaments = 2,
                challenges = 6,
                achievements = 8,
                series = 1
            ),
            compatibilityStatus = BackupCompatibilityStatus.FULLY_COMPATIBLE,
            compatibilityMessage = "Integrity verified. Ready for Full Restore or Merge Import."
        )

        composeRule.setContent {
            DesiAataTheme {
                DataBackupScreen(
                    uiState = BackupUiState(
                        isLoading = false,
                        meta = BackupMetaPreferences(reminderEnabled = true, reminderIntervalDays = 14),
                        currentCounts = preview.counts,
                        preview = preview,
                        selectedRestoreMode = RestoreMode.FULL_RESTORE,
                        showRestoreConfirmDialog = false
                    ),
                    onBackClick = {},
                    onEvent = { events += it },
                    onExportClick = {},
                    onShareClick = {},
                    onImportClick = {},
                    onToggleReminderClick = {}
                )
            }
        }

        composeRule.onNodeWithTag("data_backup_screen")
            .performScrollToNode(hasTestTag("backup_preview_card"))
        composeRule.onNodeWithTag("backup_preview_card").assertIsDisplayed()
        composeRule.onNodeWithText("Fully Compatible").assertIsDisplayed()
        composeRule.onNodeWithText("Profiles: 3", substring = true).assertIsDisplayed()

        composeRule.onNodeWithTag("data_backup_screen")
            .performScrollToNode(hasTestTag("restore_mode_merge_import"))
        composeRule.onNodeWithTag("restore_mode_merge_import").performClick()
        assertTrue("Expected SelectRestoreMode(MERGE_IMPORT), got: $events", events.any { it == BackupUiEvent.SelectRestoreMode(RestoreMode.MERGE_IMPORT) })

        composeRule.onNodeWithTag("data_backup_screen")
            .performScrollToNode(hasTestTag("backup_preview_restore_button"))
        composeRule.onNodeWithTag("backup_preview_restore_button").performClick()
        assertTrue("Expected RequestRestoreConfirmation, got: $events", events.any { it == BackupUiEvent.RequestRestoreConfirmation })
    }

    @Test
    fun `restore confirmation dialog displays and emits confirm event`() {
        val events = mutableListOf<BackupUiEvent>()
        composeRule.setContent {
            DesiAataTheme {
                DataBackupScreen(
                    uiState = BackupUiState(
                        isLoading = false,
                        selectedRestoreMode = RestoreMode.FULL_RESTORE,
                        showRestoreConfirmDialog = true,
                        errorMessage = "Integrity check failed for profiles.json."
                    ),
                    onBackClick = {},
                    onEvent = { events += it },
                    onExportClick = {},
                    onShareClick = {},
                    onImportClick = {},
                    onToggleReminderClick = {}
                )
            }
        }

        composeRule.onNodeWithTag("backup_feedback_banner").assertIsDisplayed()
        composeRule.onNodeWithText("Confirm Full Restore?").assertIsDisplayed()
        composeRule.onNodeWithTag("backup_restore_confirm_button").performClick()
        assertEquals(listOf(BackupUiEvent.ConfirmRestore), events)
    }
}
