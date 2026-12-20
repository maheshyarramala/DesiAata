package com.example.feature.backup

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.domain.backup.BackupCompatibilityStatus
import com.example.domain.backup.BackupError
import com.example.domain.backup.BackupRepository
import com.example.domain.backup.BackupResult
import com.example.domain.backup.RestoreMode
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class BackupViewModel @Inject constructor(
    private val backupRepository: BackupRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(BackupUiState())
    val uiState: StateFlow<BackupUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            backupRepository.observeBackupPreferences().collect { meta ->
                _uiState.update { it.copy(meta = meta) }
            }
        }
        viewModelScope.launch {
            backupRepository.progress.collect { progress ->
                _uiState.update { it.copy(progress = progress) }
            }
        }
        refreshSummary()
    }

    fun refreshSummary() {
        viewModelScope.launch {
            val counts = backupRepository.getCurrentDataCounts()
            val safety = backupRepository.listSafetyBackups()
            _uiState.update {
                it.copy(
                    isLoading = false,
                    currentCounts = counts,
                    safetyBackups = safety
                )
            }
        }
    }

    fun onEvent(event: BackupUiEvent) {
        when (event) {
            BackupUiEvent.Refresh -> refreshSummary()
            BackupUiEvent.RequestLocalBackup -> {
                _uiState.update {
                    it.copy(
                        passwordDialogMode = PasswordDialogMode.LOCAL_BACKUP_OPTIONAL,
                        exportPasswordDraft = "",
                        errorMessage = null,
                        statusMessage = null
                    )
                }
            }
            is BackupUiEvent.RequestExportToUri -> {
                _uiState.update {
                    it.copy(
                        pendingExportUri = event.uri,
                        passwordDialogMode = PasswordDialogMode.EXPORT_OPTIONAL,
                        exportPasswordDraft = "",
                        errorMessage = null,
                        statusMessage = null
                    )
                }
            }
            is BackupUiEvent.UpdatePasswordDraft -> {
                _uiState.update { it.copy(exportPasswordDraft = event.value) }
            }
            BackupUiEvent.DismissPasswordDialog -> {
                _uiState.update {
                    it.copy(
                        passwordDialogMode = null,
                        exportPasswordDraft = "",
                        pendingExportUri = null
                    )
                }
            }
            BackupUiEvent.SkipOptionalPassword -> {
                val mode = _uiState.value.passwordDialogMode
                val uri = _uiState.value.pendingExportUri
                _uiState.update {
                    it.copy(passwordDialogMode = null, exportPasswordDraft = "", pendingExportUri = null)
                }
                when (mode) {
                    PasswordDialogMode.LOCAL_BACKUP_OPTIONAL -> runLocalBackup(password = null)
                    PasswordDialogMode.EXPORT_OPTIONAL -> if (uri != null) runExportBackup(uri, password = null)
                    else -> Unit
                }
            }
            BackupUiEvent.ConfirmPasswordDialog -> {
                val mode = _uiState.value.passwordDialogMode
                val draft = _uiState.value.exportPasswordDraft
                val uri = _uiState.value.pendingExportUri
                val source = _uiState.value.pendingSource
                if (draft.isBlank()) {
                    _uiState.update { it.copy(errorMessage = "Enter a password or tap Continue Without Password.") }
                    return
                }
                if (draft.length < 4 && mode != PasswordDialogMode.UNLOCK_IMPORT) {
                    _uiState.update { it.copy(errorMessage = "Use a backup password of at least 4 characters.") }
                    return
                }
                _uiState.update {
                    it.copy(passwordDialogMode = null, exportPasswordDraft = "", pendingExportUri = null)
                }
                when (mode) {
                    PasswordDialogMode.LOCAL_BACKUP_OPTIONAL -> runLocalBackup(password = draft)
                    PasswordDialogMode.EXPORT_OPTIONAL -> if (uri != null) runExportBackup(uri, password = draft)
                    PasswordDialogMode.UNLOCK_IMPORT -> {
                        if (source != null) {
                            _uiState.update { it.copy(importPassword = draft) }
                            inspectPendingSource(source, draft)
                        }
                    }
                    null -> Unit
                }
            }
            is BackupUiEvent.OnImportUriSelected -> {
                val source = PendingBackupSource.FromUri(event.uri, "Selected Backup")
                _uiState.update {
                    it.copy(
                        pendingSource = source,
                        importPassword = "",
                        preview = null,
                        lastRestoreSummary = null,
                        errorMessage = null,
                        statusMessage = null
                    )
                }
                inspectPendingSource(source, password = null)
            }
            is BackupUiEvent.OnSelectSafetyBackup -> {
                val source = PendingBackupSource.FromFile(event.safety.absolutePath, event.safety.fileName)
                _uiState.update {
                    it.copy(
                        pendingSource = source,
                        importPassword = "",
                        preview = null,
                        lastRestoreSummary = null,
                        errorMessage = null,
                        statusMessage = null
                    )
                }
                inspectPendingSource(source, password = null)
            }
            is BackupUiEvent.SelectRestoreMode -> {
                _uiState.update { it.copy(selectedRestoreMode = event.mode) }
            }
            BackupUiEvent.RequestRestoreConfirmation -> {
                val preview = _uiState.value.preview ?: return
                if (preview.compatibilityStatus == BackupCompatibilityStatus.UNSUPPORTED_FUTURE_VERSION ||
                    preview.compatibilityStatus == BackupCompatibilityStatus.CORRUPTED
                ) {
                    _uiState.update { it.copy(errorMessage = preview.compatibilityMessage) }
                    return
                }
                if (preview.compatibilityStatus == BackupCompatibilityStatus.PASSWORD_REQUIRED) {
                    _uiState.update {
                        it.copy(passwordDialogMode = PasswordDialogMode.UNLOCK_IMPORT, exportPasswordDraft = "")
                    }
                    return
                }
                _uiState.update { it.copy(showRestoreConfirmDialog = true) }
            }
            BackupUiEvent.DismissRestoreConfirmation -> {
                _uiState.update { it.copy(showRestoreConfirmDialog = false) }
            }
            BackupUiEvent.ConfirmRestore -> {
                val source = _uiState.value.pendingSource ?: return
                val mode = _uiState.value.selectedRestoreMode
                val password = _uiState.value.importPassword.takeIf { it.isNotBlank() }
                _uiState.update { it.copy(showRestoreConfirmDialog = false, errorMessage = null, statusMessage = null) }
                runRestore(source, mode, password)
            }
            BackupUiEvent.ClearPreview -> {
                _uiState.update {
                    it.copy(pendingSource = null, preview = null, importPassword = "", showRestoreConfirmDialog = false)
                }
            }
            is BackupUiEvent.ToggleReminder -> {
                viewModelScope.launch {
                    val interval = _uiState.value.meta.reminderIntervalDays
                    backupRepository.updateReminderSettings(event.enabled, interval)
                    _uiState.update {
                        it.copy(
                            statusMessage = if (event.enabled) {
                                "Local backup reminders enabled (every $interval days)."
                            } else {
                                "Backup reminders turned off."
                            }
                        )
                    }
                }
            }
            is BackupUiEvent.SelectReminderInterval -> {
                viewModelScope.launch {
                    val enabled = _uiState.value.meta.reminderEnabled
                    backupRepository.updateReminderSettings(enabled, event.days)
                    _uiState.update {
                        it.copy(statusMessage = "Reminder interval updated to every ${event.days} days.")
                    }
                }
            }
            BackupUiEvent.DismissFeedback -> {
                _uiState.update { it.copy(statusMessage = null, errorMessage = null) }
            }
        }
    }

    fun prepareShareUri(onReady: (Uri) -> Unit) {
        viewModelScope.launch {
            when (val result = backupRepository.getShareableBackupUri()) {
                is BackupResult.Success -> onReady(result.data)
                is BackupResult.Failure -> _uiState.update { it.copy(errorMessage = result.error.message) }
            }
        }
    }

    private fun runLocalBackup(password: String?) {
        viewModelScope.launch {
            when (val result = backupRepository.createLocalBackup(password)) {
                is BackupResult.Success -> {
                    val info = result.data
                    val encLabel = if (info.encrypted) " (Encrypted AES-256-GCM)" else ""
                    _uiState.update {
                        it.copy(
                            statusMessage = "Backup saved: ${info.fileName}$encLabel",
                            errorMessage = null
                        )
                    }
                    refreshSummary()
                }
                is BackupResult.Failure -> {
                    _uiState.update { it.copy(errorMessage = result.error.message, statusMessage = null) }
                }
            }
        }
    }

    private fun runExportBackup(destinationUri: Uri, password: String?) {
        viewModelScope.launch {
            when (val result = backupRepository.exportBackupToUri(destinationUri, password)) {
                is BackupResult.Success -> {
                    val encLabel = if (result.data.encrypted) " (Password Protected)" else ""
                    _uiState.update {
                        it.copy(
                            statusMessage = "Exported ${result.data.fileName}$encLabel successfully.",
                            errorMessage = null
                        )
                    }
                    refreshSummary()
                }
                is BackupResult.Failure -> {
                    _uiState.update { it.copy(errorMessage = result.error.message, statusMessage = null) }
                }
            }
        }
    }

    private fun inspectPendingSource(source: PendingBackupSource, password: String?) {
        viewModelScope.launch {
            val result = when (source) {
                is PendingBackupSource.FromUri -> backupRepository.inspectBackupFromUri(source.uri, password)
                is PendingBackupSource.FromFile -> backupRepository.inspectBackupFromFile(source.absolutePath, password)
            }
            when (result) {
                is BackupResult.Success -> {
                    val preview = result.data
                    _uiState.update {
                        it.copy(
                            preview = preview,
                            passwordDialogMode = if (preview.compatibilityStatus == BackupCompatibilityStatus.PASSWORD_REQUIRED) {
                                PasswordDialogMode.UNLOCK_IMPORT
                            } else null,
                            errorMessage = null
                        )
                    }
                }
                is BackupResult.Failure -> {
                    val needsRetry = result.error is BackupError.WrongPassword
                    _uiState.update {
                        it.copy(
                            errorMessage = result.error.message,
                            passwordDialogMode = if (needsRetry) PasswordDialogMode.UNLOCK_IMPORT else null,
                            preview = if (needsRetry) it.preview else null
                        )
                    }
                }
            }
        }
    }

    private fun runRestore(source: PendingBackupSource, mode: RestoreMode, password: String?) {
        viewModelScope.launch {
            val result = when (source) {
                is PendingBackupSource.FromUri -> backupRepository.restoreBackupFromUri(source.uri, mode, password)
                is PendingBackupSource.FromFile -> backupRepository.restoreBackupFromFile(source.absolutePath, mode, password)
            }
            when (result) {
                is BackupResult.Success -> {
                    val summary = result.data
                    _uiState.update {
                        it.copy(
                            lastRestoreSummary = summary,
                            preview = null,
                            pendingSource = null,
                            importPassword = "",
                            statusMessage = "${mode.displayName} complete: ${summary.profilesRestored} profile(s), ${summary.matchesRestored} match(es), ${summary.tournamentsRestored} tournament(s).",
                            errorMessage = null
                        )
                    }
                    refreshSummary()
                }
                is BackupResult.Failure -> {
                    _uiState.update {
                        it.copy(
                            errorMessage = result.error.message,
                            statusMessage = null
                        )
                    }
                }
            }
        }
    }
}
