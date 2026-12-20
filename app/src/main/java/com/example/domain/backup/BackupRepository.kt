package com.example.domain.backup

import android.net.Uri
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

interface BackupRepository {
    val progress: StateFlow<BackupProgress>
    fun observeBackupPreferences(): Flow<BackupMetaPreferences>
    suspend fun getCurrentDataCounts(): BackupRecordCounts
    suspend fun listSafetyBackups(): List<SafetyBackupInfo>

    suspend fun createLocalBackup(password: String? = null): BackupResult<CreatedBackupInfo>
    suspend fun exportBackupToUri(destinationUri: Uri, password: String? = null): BackupResult<CreatedBackupInfo>
    suspend fun getShareableBackupUri(internalPath: String? = null): BackupResult<Uri>

    suspend fun inspectBackupFromUri(sourceUri: Uri, password: String? = null): BackupResult<BackupPreview>
    suspend fun inspectBackupFromFile(absolutePath: String, password: String? = null): BackupResult<BackupPreview>

    suspend fun restoreBackupFromUri(
        sourceUri: Uri,
        mode: RestoreMode,
        password: String? = null
    ): BackupResult<RestoreSummary>

    suspend fun restoreBackupFromFile(
        absolutePath: String,
        mode: RestoreMode,
        password: String? = null
    ): BackupResult<RestoreSummary>

    suspend fun updateReminderSettings(enabled: Boolean, intervalDays: Int)
}
