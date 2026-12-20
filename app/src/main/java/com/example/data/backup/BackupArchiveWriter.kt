package com.example.data.backup

import com.example.domain.backup.BackupConstants
import com.example.domain.backup.BackupManifest
import com.example.domain.backup.BackupSnapshot
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.ByteArrayOutputStream
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Deterministic streaming writer for `.desiaata` ZIP archives.
 * Writes `manifest.json` in plaintext plus either the documented JSON entries
 * or a single AES-256-GCM encrypted `encrypted_payload.bin` wrapping an inner ZIP.
 */
@Singleton
class BackupArchiveWriter @Inject constructor(
    private val encryptionManager: BackupEncryptionManager
) {
    private val json = Json {
        encodeDefaults = true
        prettyPrint = false
        explicitNulls = true
    }

    data class WriteResult(
        val manifest: BackupManifest,
        val bytesWritten: Long
    )

    fun write(
        snapshot: BackupSnapshot,
        outputStream: OutputStream,
        appId: String,
        appVersionName: String,
        appVersionCode: Int,
        password: String? = null
    ): WriteResult {
        val rawEntries: Map<String, ByteArray> = linkedMapOf(
            BackupConstants.ENTRY_METADATA to json.encodeToString(snapshot.metadata).toByteArray(Charsets.UTF_8),
            BackupConstants.ENTRY_PROFILES to json.encodeToString(snapshot.profiles).toByteArray(Charsets.UTF_8),
            BackupConstants.ENTRY_SETTINGS to json.encodeToString(snapshot.settings).toByteArray(Charsets.UTF_8),
            BackupConstants.ENTRY_GAME_PROGRESS to json.encodeToString(snapshot.gameProgress).toByteArray(Charsets.UTF_8),
            BackupConstants.ENTRY_MATCH_HISTORY to json.encodeToString(snapshot.matchHistory).toByteArray(Charsets.UTF_8),
            BackupConstants.ENTRY_STATISTICS to json.encodeToString(snapshot.statistics).toByteArray(Charsets.UTF_8),
            BackupConstants.ENTRY_ACHIEVEMENTS to json.encodeToString(snapshot.achievements).toByteArray(Charsets.UTF_8),
            BackupConstants.ENTRY_TOURNAMENTS to json.encodeToString(snapshot.tournaments).toByteArray(Charsets.UTF_8),
            BackupConstants.ENTRY_CHALLENGES to json.encodeToString(snapshot.challenges).toByteArray(Charsets.UTF_8),
            BackupConstants.ENTRY_TUTORIALS to json.encodeToString(snapshot.tutorials).toByteArray(Charsets.UTF_8),
            BackupConstants.ENTRY_COMPETITIVE to json.encodeToString(snapshot.competitive).toByteArray(Charsets.UTF_8)
        )

        val checksums = rawEntries.mapValues { (_, bytes) ->
            encryptionManager.computeSha256Hex(bytes)
        }
        val counts = snapshot.computeCounts()

        val countingOut = CountingOutputStream(outputStream)
        val manifest: BackupManifest

        if (!password.isNullOrBlank()) {
            val innerZipBytes = ByteArrayOutputStream().use { baos ->
                ZipOutputStream(baos).use { innerZip ->
                    rawEntries.forEach { (name, bytes) ->
                        writeDeterministicEntry(innerZip, name, bytes)
                    }
                }
                baos.toByteArray()
            }
            val encryptedBlob = encryptionManager.encrypt(innerZipBytes, password)
            val encryptedSha256 = encryptionManager.computeSha256Hex(encryptedBlob.ciphertext)
            manifest = BackupManifest(
                backupFormatVersion = BackupConstants.BACKUP_FORMAT_VERSION,
                appId = appId,
                appVersionName = appVersionName,
                appVersionCode = appVersionCode,
                databaseSchemaVersion = BackupConstants.DATABASE_SCHEMA_VERSION,
                createdAtEpochMs = snapshot.metadata.createdAtEpochMs,
                encrypted = true,
                encryptionHeader = encryptedBlob.header,
                encryptedPayloadSha256 = encryptedSha256,
                fileChecksumsSha256 = checksums,
                recordCounts = counts,
                gameStateVersions = BackupConstants.SUPPORTED_GAME_STATE_VERSIONS
            )
            val manifestBytes = json.encodeToString(manifest).toByteArray(Charsets.UTF_8)
            ZipOutputStream(countingOut).use { zip ->
                writeDeterministicEntry(zip, BackupConstants.ENTRY_MANIFEST, manifestBytes)
                writeDeterministicEntry(zip, BackupConstants.ENTRY_ENCRYPTED_PAYLOAD, encryptedBlob.ciphertext)
            }
        } else {
            manifest = BackupManifest(
                backupFormatVersion = BackupConstants.BACKUP_FORMAT_VERSION,
                appId = appId,
                appVersionName = appVersionName,
                appVersionCode = appVersionCode,
                databaseSchemaVersion = BackupConstants.DATABASE_SCHEMA_VERSION,
                createdAtEpochMs = snapshot.metadata.createdAtEpochMs,
                encrypted = false,
                fileChecksumsSha256 = checksums,
                recordCounts = counts,
                gameStateVersions = BackupConstants.SUPPORTED_GAME_STATE_VERSIONS
            )
            val manifestBytes = json.encodeToString(manifest).toByteArray(Charsets.UTF_8)
            ZipOutputStream(countingOut).use { zip ->
                writeDeterministicEntry(zip, BackupConstants.ENTRY_MANIFEST, manifestBytes)
                rawEntries.forEach { (name, bytes) ->
                    writeDeterministicEntry(zip, name, bytes)
                }
            }
        }

        countingOut.flush()
        return WriteResult(manifest = manifest, bytesWritten = countingOut.count)
    }

    private fun writeDeterministicEntry(zip: ZipOutputStream, name: String, data: ByteArray) {
        val entry = ZipEntry(name).apply {
            time = DETERMINISTIC_ENTRY_TIMESTAMP_MS
        }
        zip.putNextEntry(entry)
        zip.write(data)
        zip.closeEntry()
    }

    private class CountingOutputStream(private val delegate: OutputStream) : OutputStream() {
        var count: Long = 0L
            private set

        override fun write(b: Int) {
            delegate.write(b)
            count += 1L
        }

        override fun write(b: ByteArray, off: Int, len: Int) {
            delegate.write(b, off, len)
            count += len.toLong()
        }

        override fun flush() {
            delegate.flush()
        }
    }

    companion object {
        // Fixed ZIP timestamp so identical snapshots produce deterministic archives
        private const val DETERMINISTIC_ENTRY_TIMESTAMP_MS = 1_704_067_200_000L // 2024-01-01T00:00:00Z
    }
}
