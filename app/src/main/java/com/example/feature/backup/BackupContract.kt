package com.example.feature.backup

import android.net.Uri
import com.example.domain.backup.BackupMetaPreferences
import com.example.domain.backup.BackupPreview
import com.example.domain.backup.BackupProgress
import com.example.domain.backup.BackupRecordCounts
import com.example.domain.backup.RestoreMode
import com.example.domain.backup.RestoreSummary
import com.example.domain.backup.SafetyBackupInfo

sealed interface PendingBackupSource {
    data class FromUri(val uri: Uri, val displayLabel: String) : PendingBackupSource
    data class FromFile(val absolutePath: String, val displayLabel: String) : PendingBackupSource
}

enum class PasswordDialogMode {
    EXPORT_OPTIONAL,
    LOCAL_BACKUP_OPTIONAL,
    UNLOCK_IMPORT
}

data class BackupUiState(
    val isLoading: Boolean = true,
    val progress: BackupProgress = BackupProgress.Idle,
    val meta: BackupMetaPreferences = BackupMetaPreferences(),
    val currentCounts: BackupRecordCounts = BackupRecordCounts(),
    val safetyBackups: List<SafetyBackupInfo> = emptyList(),
    val pendingSource: PendingBackupSource? = null,
    val preview: BackupPreview? = null,
    val selectedRestoreMode: RestoreMode = RestoreMode.FULL_RESTORE,
    val importPassword: String = "",
    val showRestoreConfirmDialog: Boolean = false,
    val passwordDialogMode: PasswordDialogMode? = null,
    val exportPasswordDraft: String = "",
    val pendingExportUri: Uri? = null,
    val lastRestoreSummary: RestoreSummary? = null,
    val statusMessage: String? = null,
    val errorMessage: String? = null
)

sealed interface BackupUiEvent {
    data object Refresh : BackupUiEvent
    data object RequestLocalBackup : BackupUiEvent
    data class RequestExportToUri(val uri: Uri) : BackupUiEvent
    data object ConfirmPasswordDialog : BackupUiEvent
    data object SkipOptionalPassword : BackupUiEvent
    data class UpdatePasswordDraft(val value: String) : BackupUiEvent
    data object DismissPasswordDialog : BackupUiEvent
    data class OnImportUriSelected(val uri: Uri) : BackupUiEvent
    data class OnSelectSafetyBackup(val safety: SafetyBackupInfo) : BackupUiEvent
    data class SelectRestoreMode(val mode: RestoreMode) : BackupUiEvent
    data object RequestRestoreConfirmation : BackupUiEvent
    data object DismissRestoreConfirmation : BackupUiEvent
    data object ConfirmRestore : BackupUiEvent
    data object ClearPreview : BackupUiEvent
    data class ToggleReminder(val enabled: Boolean) : BackupUiEvent
    data class SelectReminderInterval(val days: Int) : BackupUiEvent
    data object DismissFeedback : BackupUiEvent
}
