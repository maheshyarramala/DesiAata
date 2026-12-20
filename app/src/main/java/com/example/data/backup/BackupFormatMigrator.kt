package com.example.data.backup

import com.example.domain.backup.BackupCompatibilityStatus
import com.example.domain.backup.BackupConstants
import com.example.domain.backup.BackupManifest
import javax.inject.Inject
import javax.inject.Singleton

data class BackupMigrationOutcome(
    val manifest: BackupManifest,
    val entries: Map<String, ByteArray>,
    val compatibilityStatus: BackupCompatibilityStatus,
    val migrationNotes: List<String> = emptyList()
)

/**
 * Explicit versioned backup format migration pipeline.
 * Supports safe upgrade paths from older backup format versions and rejects unsupported future versions.
 */
@Singleton
class BackupFormatMigrator @Inject constructor() {

    fun checkCompatibility(manifest: BackupManifest): BackupCompatibilityStatus = when {
        manifest.backupFormatVersion > BackupConstants.BACKUP_FORMAT_VERSION ->
            BackupCompatibilityStatus.UNSUPPORTED_FUTURE_VERSION
        manifest.backupFormatVersion < BackupConstants.SUPPORTED_MIN_BACKUP_FORMAT_VERSION ->
            BackupCompatibilityStatus.CORRUPTED
        manifest.databaseSchemaVersion > BackupConstants.DATABASE_SCHEMA_VERSION ->
            BackupCompatibilityStatus.UNSUPPORTED_FUTURE_VERSION
        manifest.backupFormatVersion < BackupConstants.BACKUP_FORMAT_VERSION ||
            manifest.databaseSchemaVersion < BackupConstants.DATABASE_SCHEMA_VERSION ->
            BackupCompatibilityStatus.MIGRATION_REQUIRED
        else -> BackupCompatibilityStatus.FULLY_COMPATIBLE
    }

    fun migrateIfNeeded(
        manifest: BackupManifest,
        entries: Map<String, ByteArray>
    ): BackupMigrationOutcome {
        val status = checkCompatibility(manifest)
        val notes = mutableListOf<String>()

        if (status == BackupCompatibilityStatus.FULLY_COMPATIBLE) {
            return BackupMigrationOutcome(
                manifest = manifest,
                entries = entries,
                compatibilityStatus = status,
                migrationNotes = notes
            )
        }

        if (status == BackupCompatibilityStatus.MIGRATION_REQUIRED) {
            // Version 1 is the initial format; older Room schema versions (e.g. v6 without tournaments/challenges)
            // are safely upgraded by supplying empty default payloads for newly introduced sections.
            val mutableEntries = entries.toMutableMap()
            val emptyDefaults = mapOf(
                BackupConstants.ENTRY_TOURNAMENTS to """{"tournaments":[],"participants":[],"rounds":[],"matches":[],"standings":[]}""",
                BackupConstants.ENTRY_CHALLENGES to """{"instances":[],"rewards":[]}""",
                BackupConstants.ENTRY_COMPETITIVE to """{"series":[],"seriesMatches":[],"matchLinks":[]}""",
                BackupConstants.ENTRY_TUTORIALS to """{"tutorialProgressByGame":{}}"""
            )
            emptyDefaults.forEach { (name, defaultJson) ->
                if (!mutableEntries.containsKey(name)) {
                    mutableEntries[name] = defaultJson.toByteArray(Charsets.UTF_8)
                    notes += "Added empty section '$name' for older backup schema v${manifest.databaseSchemaVersion}."
                }
            }
            return BackupMigrationOutcome(
                manifest = manifest.copy(
                    backupFormatVersion = BackupConstants.BACKUP_FORMAT_VERSION,
                    databaseSchemaVersion = BackupConstants.DATABASE_SCHEMA_VERSION
                ),
                entries = mutableEntries,
                compatibilityStatus = status,
                migrationNotes = notes
            )
        }

        return BackupMigrationOutcome(
            manifest = manifest,
            entries = entries,
            compatibilityStatus = status,
            migrationNotes = notes
        )
    }
}
