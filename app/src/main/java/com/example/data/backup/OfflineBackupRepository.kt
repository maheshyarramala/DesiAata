package com.example.data.backup

import android.content.Context
import android.net.Uri
import android.os.StatFs
import android.provider.OpenableColumns
import androidx.core.content.FileProvider
import com.example.BuildConfig
import com.example.core.common.IoDispatcher
import com.example.core.datastore.PreferencesDataSource
import com.example.domain.backup.BackupCompatibilityStatus
import com.example.domain.backup.BackupConstants
import com.example.domain.backup.BackupError
import com.example.domain.backup.BackupMetaPreferences
import com.example.domain.backup.BackupPreview
import com.example.domain.backup.BackupProgress
import com.example.domain.backup.BackupRecordCounts
import com.example.domain.backup.BackupRepository
import com.example.domain.backup.BackupResult
import com.example.domain.backup.CreatedBackupInfo
import com.example.domain.backup.RestoreMode
import com.example.domain.backup.RestoreSummary
import com.example.domain.backup.SafetyBackupInfo
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class OfflineBackupRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val backupManager: BackupManager,
    private val archiveWriter: BackupArchiveWriter,
    private val archiveReader: BackupArchiveReader,
    private val validator: BackupValidator,
    private val restoreCoordinator: BackupRestoreCoordinator,
    private val preferencesDataSource: PreferencesDataSource,
    private val reminderScheduler: BackupReminderScheduler,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher
) : BackupRepository {

    private val _progress = MutableStateFlow<BackupProgress>(BackupProgress.Idle)
    override val progress: StateFlow<BackupProgress> = _progress.asStateFlow()

    private val backupsDir: File
        get() = File(context.filesDir, "backups").apply { mkdirs() }

    private val tempDir: File
        get() = File(context.cacheDir, "backup_temp").apply { mkdirs() }

    override fun observeBackupPreferences(): Flow<BackupMetaPreferences> =
        preferencesDataSource.backupPreferences

    override suspend fun getCurrentDataCounts(): BackupRecordCounts = withContext(ioDispatcher) {
        backupManager.readCurrentCounts()
    }

    override suspend fun listSafetyBackups(): List<SafetyBackupInfo> = withContext(ioDispatcher) {
        backupsDir.listFiles { file ->
            file.isFile && file.name.startsWith("safety_pre_restore_") && file.name.endsWith(".${BackupConstants.BACKUP_FILE_EXTENSION}")
        }?.sortedByDescending { it.lastModified() }
            ?.map { file ->
                SafetyBackupInfo(
                    fileName = file.name,
                    absolutePath = file.absolutePath,
                    createdAtEpochMs = file.lastModified(),
                    sizeBytes = file.length()
                )
            }.orEmpty()
    }

    override suspend fun createLocalBackup(password: String?): BackupResult<CreatedBackupInfo> =
        withContext(ioDispatcher) {
            try {
                if (!hasMinimumFreeSpace(MIN_REQUIRED_STORAGE_BYTES)) {
                    return@withContext BackupResult.Failure(BackupError.InsufficientStorage())
                }
                _progress.value = BackupProgress.Running("Capturing consistent snapshot…", 0.25f)
                val now = System.currentTimeMillis()
                val snapshot = backupManager.captureConsistentSnapshot(
                    appVersionName = BuildConfig.VERSION_NAME,
                    createdAtEpochMs = now
                )
                val fileName = buildBackupFileName("desiaata_backup", now)
                val targetFile = File(backupsDir, fileName)
                val tempFile = File(tempDir, "$fileName.tmp")

                _progress.value = BackupProgress.Running(
                    if (!password.isNullOrBlank()) "Encrypting archive…" else "Writing backup archive…",
                    0.65f
                )
                val writeResult = BufferedOutputStream(FileOutputStream(tempFile)).use { out ->
                    archiveWriter.write(
                        snapshot = snapshot,
                        outputStream = out,
                        appId = BuildConfig.APPLICATION_ID,
                        appVersionName = BuildConfig.VERSION_NAME,
                        appVersionCode = BuildConfig.VERSION_CODE,
                        password = password?.takeIf { it.isNotBlank() }
                    )
                }
                if (targetFile.exists()) targetFile.delete()
                if (!tempFile.renameTo(targetFile)) {
                    tempFile.copyTo(targetFile, overwrite = true)
                    tempFile.delete()
                }
                pruneOldFiles(prefix = "desiaata_backup_", keep = 5)

                val summary = formatCountsSummary(writeResult.manifest.recordCounts)
                preferencesDataSource.saveLastBackupRecord(
                    epochMs = now,
                    sizeBytes = targetFile.length(),
                    summary = summary,
                    fileName = targetFile.name,
                    internalPath = targetFile.absolutePath
                )

                _progress.value = BackupProgress.Idle
                BackupResult.Success(
                    CreatedBackupInfo(
                        fileName = targetFile.name,
                        internalPath = targetFile.absolutePath,
                        sizeBytes = targetFile.length(),
                        createdAtEpochMs = now,
                        encrypted = writeResult.manifest.encrypted,
                        counts = writeResult.manifest.recordCounts,
                        summary = summary
                    )
                )
            } catch (t: Throwable) {
                _progress.value = BackupProgress.Idle
                cleanupTempDir()
                BackupResult.Failure(BackupError.IoFailure(t.message ?: "Failed to create local backup."))
            }
        }

    override suspend fun exportBackupToUri(
        destinationUri: Uri,
        password: String?
    ): BackupResult<CreatedBackupInfo> = withContext(ioDispatcher) {
        val localResult = createLocalBackup(password)
        if (localResult is BackupResult.Failure) return@withContext localResult
        val info = (localResult as BackupResult.Success).data

        try {
            _progress.value = BackupProgress.Running("Exporting .desiaata file…", 0.85f)
            val sourceFile = File(info.internalPath)
            val outStream = context.contentResolver.openOutputStream(destinationUri)
                ?: return@withContext BackupResult.Failure(
                    BackupError.IoFailure("Selected export destination could not be opened for writing.")
                )
            outStream.use { dest ->
                BufferedInputStream(FileInputStream(sourceFile)).use { src ->
                    src.copyTo(dest)
                }
            }
            _progress.value = BackupProgress.Idle
            BackupResult.Success(info)
        } catch (t: Throwable) {
            _progress.value = BackupProgress.Idle
            BackupResult.Failure(BackupError.IoFailure(t.message ?: "Failed to export backup to selected destination."))
        }
    }

    override suspend fun getShareableBackupUri(internalPath: String?): BackupResult<Uri> =
        withContext(ioDispatcher) {
            try {
                val targetPath = internalPath ?: preferencesDataSource.getBackupPreferences().lastBackupInternalPath
                val file = if (!targetPath.isNullOrBlank() && File(targetPath).exists()) {
                    File(targetPath)
                } else {
                    when (val created = createLocalBackup(password = null)) {
                        is BackupResult.Success -> File(created.data.internalPath)
                        is BackupResult.Failure -> return@withContext created
                    }
                }
                val uri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    file
                )
                BackupResult.Success(uri)
            } catch (t: Throwable) {
                BackupResult.Failure(BackupError.IoFailure(t.message ?: "Unable to prepare backup file for sharing."))
            }
        }

    override suspend fun inspectBackupFromUri(
        sourceUri: Uri,
        password: String?
    ): BackupResult<BackupPreview> = withContext(ioDispatcher) {
        try {
            val sizeBytes = queryDocumentSize(sourceUri)
            val displayName = queryDisplayName(sourceUri) ?: "Imported backup.${BackupConstants.BACKUP_FILE_EXTENSION}"
            if (sizeBytes > BackupConstants.MAX_ARCHIVE_BYTES) {
                return@withContext BackupResult.Failure(
                    BackupError.SecurityViolation("Selected file exceeds the 64 MB safety limit.")
                )
            }
            val input = context.contentResolver.openInputStream(sourceUri)
                ?: return@withContext BackupResult.Failure(BackupError.InvalidArchive("Could not open the selected file."))
            input.use { stream ->
                inspectStream(stream, sizeBytes, displayName, password)
            }
        } catch (t: Throwable) {
            BackupResult.Failure(BackupError.InvalidArchive(t.message ?: "Could not inspect selected backup file."))
        }
    }

    override suspend fun inspectBackupFromFile(
        absolutePath: String,
        password: String?
    ): BackupResult<BackupPreview> = withContext(ioDispatcher) {
        val file = File(absolutePath)
        if (!file.exists() || !file.isFile) {
            return@withContext BackupResult.Failure(BackupError.InvalidArchive("Backup file was not found."))
        }
        try {
            BufferedInputStream(FileInputStream(file)).use { stream ->
                inspectStream(stream, file.length(), file.name, password)
            }
        } catch (t: Throwable) {
            BackupResult.Failure(BackupError.InvalidArchive(t.message ?: "Could not read backup file."))
        }
    }

    private fun inspectStream(
        stream: java.io.InputStream,
        sizeBytes: Long,
        sourceLabel: String,
        password: String?
    ): BackupResult<BackupPreview> {
        val outerResult = archiveReader.readOuterArchive(stream, sizeBytes)
        if (outerResult is BackupResult.Failure) return outerResult
        val outer = (outerResult as BackupResult.Success).data
        val manifest = outer.manifest

        if (manifest.backupFormatVersion > BackupConstants.BACKUP_FORMAT_VERSION ||
            manifest.databaseSchemaVersion > BackupConstants.DATABASE_SCHEMA_VERSION
        ) {
            return BackupResult.Success(
                BackupPreview(
                    sourceLabel = sourceLabel,
                    createdAtEpochMs = manifest.createdAtEpochMs,
                    appVersionName = manifest.appVersionName,
                    backupFormatVersion = manifest.backupFormatVersion,
                    databaseSchemaVersion = manifest.databaseSchemaVersion,
                    fileSizeBytes = outer.totalArchiveBytes,
                    encrypted = manifest.encrypted,
                    counts = manifest.recordCounts,
                    compatibilityStatus = BackupCompatibilityStatus.UNSUPPORTED_FUTURE_VERSION,
                    compatibilityMessage = "Created by a newer version of DesiAata (format v${manifest.backupFormatVersion}, schema v${manifest.databaseSchemaVersion}). Update the app to restore."
                )
            )
        }

        if (manifest.encrypted && password.isNullOrBlank()) {
            return BackupResult.Success(
                BackupPreview(
                    sourceLabel = sourceLabel,
                    createdAtEpochMs = manifest.createdAtEpochMs,
                    appVersionName = manifest.appVersionName,
                    backupFormatVersion = manifest.backupFormatVersion,
                    databaseSchemaVersion = manifest.databaseSchemaVersion,
                    fileSizeBytes = outer.totalArchiveBytes,
                    encrypted = true,
                    counts = manifest.recordCounts,
                    compatibilityStatus = BackupCompatibilityStatus.PASSWORD_REQUIRED,
                    compatibilityMessage = "Encrypted archive verified. Enter the backup password to validate contents and restore."
                )
            )
        }

        val dataEntries = if (manifest.encrypted) {
            when (val decrypted = archiveReader.decryptInnerArchive(outer, password!!)) {
                is BackupResult.Success -> decrypted.data
                is BackupResult.Failure -> return decrypted
            }
        } else {
            outer.dataEntries
        }

        val validatedResult = validator.validateAndParse(manifest, dataEntries)
        if (validatedResult is BackupResult.Failure) return validatedResult
        val validated = (validatedResult as BackupResult.Success).data

        val message = when (validated.compatibilityStatus) {
            BackupCompatibilityStatus.FULLY_COMPATIBLE ->
                "Integrity verified. Ready for Full Restore or Merge Import."
            BackupCompatibilityStatus.MIGRATION_REQUIRED ->
                "Older backup schema (v${manifest.databaseSchemaVersion}) verified. Safe automatic migration will run during restore."
            else -> "Archive cannot be restored."
        }

        return BackupResult.Success(
            BackupPreview(
                sourceLabel = sourceLabel,
                createdAtEpochMs = manifest.createdAtEpochMs,
                appVersionName = manifest.appVersionName,
                backupFormatVersion = manifest.backupFormatVersion,
                databaseSchemaVersion = manifest.databaseSchemaVersion,
                fileSizeBytes = outer.totalArchiveBytes,
                encrypted = manifest.encrypted,
                counts = validated.snapshot.computeCounts(),
                compatibilityStatus = validated.compatibilityStatus,
                compatibilityMessage = message,
                warnings = validated.warnings
            )
        )
    }

    override suspend fun restoreBackupFromUri(
        sourceUri: Uri,
        mode: RestoreMode,
        password: String?
    ): BackupResult<RestoreSummary> = withContext(ioDispatcher) {
        val tempCopy = File(tempDir, "import_staged_${System.currentTimeMillis()}.${BackupConstants.BACKUP_FILE_EXTENSION}")
        try {
            _progress.value = BackupProgress.Running("Reading backup file…", 0.1f)
            val input = context.contentResolver.openInputStream(sourceUri)
                ?: return@withContext BackupResult.Failure(BackupError.InvalidArchive("Could not open selected backup file."))
            var copied = 0L
            input.use { src ->
                BufferedOutputStream(FileOutputStream(tempCopy)).use { out ->
                    val buffer = ByteArray(8192)
                    while (true) {
                        val read = src.read(buffer)
                        if (read < 0) break
                        copied += read
                        if (copied > BackupConstants.MAX_ARCHIVE_BYTES) {
                            return@withContext BackupResult.Failure(
                                BackupError.SecurityViolation("Selected file exceeds the 64 MB safety limit.")
                            )
                        }
                        out.write(buffer, 0, read)
                    }
                }
            }
            restoreBackupFromFile(tempCopy.absolutePath, mode, password)
        } catch (t: Throwable) {
            _progress.value = BackupProgress.Idle
            BackupResult.Failure(BackupError.IoFailure(t.message ?: "Failed to stage imported backup."))
        } finally {
            if (tempCopy.exists()) tempCopy.delete()
        }
    }

    override suspend fun restoreBackupFromFile(
        absolutePath: String,
        mode: RestoreMode,
        password: String?
    ): BackupResult<RestoreSummary> = withContext(ioDispatcher) {
        val file = File(absolutePath)
        if (!file.exists() || !file.isFile) {
            return@withContext BackupResult.Failure(BackupError.InvalidArchive("Selected backup file no longer exists."))
        }
        try {
            // Stage 1: Parse & validate outer archive
            _progress.value = BackupProgress.Running("Validating backup integrity…", 0.25f)
            val outerResult = BufferedInputStream(FileInputStream(file)).use { stream ->
                archiveReader.readOuterArchive(stream, file.length())
            }
            if (outerResult is BackupResult.Failure) {
                _progress.value = BackupProgress.Idle
                return@withContext outerResult
            }
            val outer = (outerResult as BackupResult.Success).data

            // Stage 2: Decrypt if password-protected
            val dataEntries = if (outer.manifest.encrypted) {
                if (password.isNullOrBlank()) {
                    _progress.value = BackupProgress.Idle
                    return@withContext BackupResult.Failure(BackupError.PasswordRequired())
                }
                _progress.value = BackupProgress.Running("Verifying password & decrypting…", 0.4f)
                when (val decrypted = archiveReader.decryptInnerArchive(outer, password)) {
                    is BackupResult.Success -> decrypted.data
                    is BackupResult.Failure -> {
                        _progress.value = BackupProgress.Idle
                        return@withContext decrypted
                    }
                }
            } else {
                outer.dataEntries
            }

            // Stage 3: Full schema, checksum, FK & game-state validation
            val validatedResult = validator.validateAndParse(outer.manifest, dataEntries)
            if (validatedResult is BackupResult.Failure) {
                _progress.value = BackupProgress.Idle
                return@withContext validatedResult
            }
            val validated = (validatedResult as BackupResult.Success).data

            // Stage 4: Create safety backup of current live state before modifying Room
            _progress.value = BackupProgress.Running("Creating safety backup…", 0.58f)
            val safetyName = createSafetyBackup()

            // Stage 5–7: Atomic transactional apply + count verification
            _progress.value = BackupProgress.Running(
                if (mode == RestoreMode.FULL_RESTORE) "Restoring database…" else "Merging records…",
                0.8f
            )
            val result = restoreCoordinator.applyRestore(
                snapshot = validated.snapshot,
                mode = mode,
                safetyBackupFileName = safetyName,
                migrationNotes = validated.warnings
            )

            _progress.value = BackupProgress.Idle
            result
        } catch (t: Throwable) {
            _progress.value = BackupProgress.Idle
            BackupResult.Failure(BackupError.DatabaseFailure(t.message ?: "Restore failed; existing data was preserved."))
        }
    }

    override suspend fun updateReminderSettings(enabled: Boolean, intervalDays: Int) =
        withContext(ioDispatcher) {
            val safeDays = intervalDays.coerceIn(1, 90)
            preferencesDataSource.saveBackupReminderSettings(enabled, safeDays)
            reminderScheduler.syncSchedule(enabled, safeDays)
        }

    private suspend fun createSafetyBackup(): String? {
        return try {
            val now = System.currentTimeMillis()
            val snapshot = backupManager.captureConsistentSnapshot(
                appVersionName = BuildConfig.VERSION_NAME,
                createdAtEpochMs = now
            )
            val fileName = buildBackupFileName("safety_pre_restore", now)
            val target = File(backupsDir, fileName)
            BufferedOutputStream(FileOutputStream(target)).use { out ->
                archiveWriter.write(
                    snapshot = snapshot,
                    outputStream = out,
                    appId = BuildConfig.APPLICATION_ID,
                    appVersionName = BuildConfig.VERSION_NAME,
                    appVersionCode = BuildConfig.VERSION_CODE,
                    password = null
                )
            }
            pruneOldFiles(prefix = "safety_pre_restore_", keep = 3)
            target.name
        } catch (_: Throwable) {
            null
        }
    }

    private fun pruneOldFiles(prefix: String, keep: Int) {
        backupsDir.listFiles { f -> f.isFile && f.name.startsWith(prefix) }
            ?.sortedByDescending { it.lastModified() }
            ?.drop(keep)
            ?.forEach { it.delete() }
    }

    private fun cleanupTempDir() {
        tempDir.listFiles()?.forEach { it.delete() }
    }

    private fun hasMinimumFreeSpace(minBytes: Long): Boolean {
        return try {
            val stat = StatFs(context.filesDir.absolutePath)
            if (stat.totalBytes <= 0L) true else stat.availableBytes >= minBytes
        } catch (_: Exception) {
            true
        }
    }

    private fun queryDocumentSize(uri: Uri): Long {
        return try {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (idx >= 0 && !cursor.isNull(idx)) cursor.getLong(idx) else -1L
                } else -1L
            } ?: -1L
        } catch (_: Exception) {
            -1L
        }
    }

    private fun queryDisplayName(uri: Uri): String? {
        return try {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0 && !cursor.isNull(idx)) cursor.getString(idx) else null
                } else null
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun buildBackupFileName(prefix: String, epochMs: Long): String {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date(epochMs))
        return "${prefix}_$stamp.${BackupConstants.BACKUP_FILE_EXTENSION}"
    }

    private fun formatCountsSummary(counts: BackupRecordCounts): String {
        return "${counts.profiles} profiles • ${counts.totalGameProgressRecords} matches • ${counts.tournaments} tournaments • ${counts.achievements} milestones"
    }

    companion object {
        private const val MIN_REQUIRED_STORAGE_BYTES = 2L * 1024L * 1024L
    }
}
