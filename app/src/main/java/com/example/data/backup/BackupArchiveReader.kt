package com.example.data.backup

import com.example.domain.backup.BackupConstants
import com.example.domain.backup.BackupError
import com.example.domain.backup.BackupManifest
import com.example.domain.backup.BackupResult
import kotlinx.serialization.json.Json
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.util.zip.ZipInputStream
import javax.inject.Inject
import javax.inject.Singleton

data class RawBackupArchive(
    val manifest: BackupManifest,
    val dataEntries: Map<String, ByteArray>,
    val encryptedPayloadBytes: ByteArray? = null,
    val totalArchiveBytes: Long = 0L
)

/**
 * Security-hardened reader for `.desiaata` ZIP archives.
 * Enforces entry name whitelisting, path traversal rejection, max entry count,
 * max single-entry & total uncompressed bytes, and decompression-ratio bomb limits.
 * Never writes arbitrary archive entry paths to disk.
 */
@Singleton
class BackupArchiveReader @Inject constructor(
    private val encryptionManager: BackupEncryptionManager
) {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = false
    }

    fun readOuterArchive(inputStream: InputStream, knownSizeBytes: Long = -1L): BackupResult<RawBackupArchive> {
        if (knownSizeBytes > BackupConstants.MAX_ARCHIVE_BYTES) {
            return BackupResult.Failure(
                BackupError.SecurityViolation("Backup archive exceeds the maximum allowed size of 64 MB.")
            )
        }

        val entriesResult = readBoundedZipEntries(
            inputStream = inputStream,
            allowedNames = BackupConstants.ALLOWED_OUTER_ENTRIES,
            maxEntries = BackupConstants.MAX_ENTRY_COUNT,
            maxTotalBytes = BackupConstants.MAX_TOTAL_UNCOMPRESSED_BYTES
        )
        if (entriesResult is BackupResult.Failure) return entriesResult
        val entries = (entriesResult as BackupResult.Success).data.entries
        val totalRead = entriesResult.data.totalUncompressedBytes

        val manifestBytes = entries[BackupConstants.ENTRY_MANIFEST]
            ?: return BackupResult.Failure(BackupError.MissingManifest())

        val manifest = try {
            json.decodeFromString<BackupManifest>(manifestBytes.toString(Charsets.UTF_8))
        } catch (_: Exception) {
            return BackupResult.Failure(
                BackupError.InvalidManifest("Could not parse manifest.json. The backup may be corrupted.")
            )
        }

        val effectiveSize = if (knownSizeBytes >= 0L) knownSizeBytes else totalRead

        return if (manifest.encrypted) {
            val payloadBytes = entries[BackupConstants.ENTRY_ENCRYPTED_PAYLOAD]
                ?: return BackupResult.Failure(
                    BackupError.InvalidArchive("Encrypted backup is missing encrypted_payload.bin.")
                )
            val expectedHash = manifest.encryptedPayloadSha256
            if (expectedHash.isNullOrBlank()) {
                return BackupResult.Failure(BackupError.InvalidManifest("Encrypted backup manifest is missing payload checksum."))
            }
            val actualHash = encryptionManager.computeSha256Hex(payloadBytes)
            if (!actualHash.equals(expectedHash, ignoreCase = true)) {
                return BackupResult.Failure(BackupError.ChecksumMismatch())
            }
            BackupResult.Success(
                RawBackupArchive(
                    manifest = manifest,
                    dataEntries = emptyMap(),
                    encryptedPayloadBytes = payloadBytes,
                    totalArchiveBytes = effectiveSize
                )
            )
        } else {
            val dataEntries = entries.filterKeys { it in BackupConstants.DATA_ENTRIES }
            BackupResult.Success(
                RawBackupArchive(
                    manifest = manifest,
                    dataEntries = dataEntries,
                    encryptedPayloadBytes = null,
                    totalArchiveBytes = effectiveSize
                )
            )
        }
    }

    fun decryptInnerArchive(
        archive: RawBackupArchive,
        password: String
    ): BackupResult<Map<String, ByteArray>> {
        val header = archive.manifest.encryptionHeader
            ?: return BackupResult.Failure(BackupError.InvalidManifest("Missing encryption header in manifest."))
        val payload = archive.encryptedPayloadBytes
            ?: return BackupResult.Failure(BackupError.InvalidArchive("Encrypted payload bytes are missing."))

        val decryptedZip = try {
            encryptionManager.decrypt(payload, password, header)
        } catch (_: SecurityException) {
            return BackupResult.Failure(BackupError.WrongPassword())
        }

        return try {
            val innerResult = readBoundedZipEntries(
                inputStream = ByteArrayInputStream(decryptedZip),
                allowedNames = BackupConstants.DATA_ENTRIES,
                maxEntries = BackupConstants.MAX_ENTRY_COUNT,
                maxTotalBytes = BackupConstants.MAX_TOTAL_UNCOMPRESSED_BYTES
            )
            when (innerResult) {
                is BackupResult.Success -> BackupResult.Success(innerResult.data.entries)
                is BackupResult.Failure -> innerResult
            }
        } finally {
            decryptedZip.fill(0)
        }
    }

    private data class ZipReadData(
        val entries: Map<String, ByteArray>,
        val totalUncompressedBytes: Long
    )

    private fun readBoundedZipEntries(
        inputStream: InputStream,
        allowedNames: Set<String>,
        maxEntries: Int,
        maxTotalBytes: Long
    ): BackupResult<ZipReadData> {
        val entries = linkedMapOf<String, ByteArray>()
        var totalBytes = 0L
        var entryCount = 0

        return try {
            ZipInputStream(inputStream).use { zip ->
                val buffer = ByteArray(8192)
                var entry = zip.nextEntry
                while (entry != null) {
                    entryCount++
                    if (entryCount > maxEntries) {
                        return BackupResult.Failure(
                            BackupError.SecurityViolation("Archive contains too many entries ($entryCount). Possible malformed archive.")
                        )
                    }
                    val name = entry.name
                    if (entry.isDirectory || isUnsafeEntryName(name)) {
                        return BackupResult.Failure(
                            BackupError.SecurityViolation("Blocked unsafe archive entry path: '$name'.")
                        )
                    }
                    if (name !in allowedNames) {
                        return BackupResult.Failure(
                            BackupError.SecurityViolation("Unexpected archive entry '$name' rejected.")
                        )
                    }
                    if (entries.containsKey(name)) {
                        return BackupResult.Failure(
                            BackupError.InvalidArchive("Duplicate archive entry '$name' found.")
                        )
                    }

                    val out = ByteArrayOutputStream()
                    var entryBytes = 0L
                    while (true) {
                        val read = zip.read(buffer)
                        if (read < 0) break
                        entryBytes += read
                        totalBytes += read
                        if (entryBytes > BackupConstants.MAX_SINGLE_ENTRY_BYTES) {
                            return BackupResult.Failure(
                                BackupError.SecurityViolation("Archive entry '$name' exceeds maximum allowed uncompressed size.")
                            )
                        }
                        if (totalBytes > maxTotalBytes) {
                            return BackupResult.Failure(
                                BackupError.SecurityViolation("Archive uncompressed size exceeds safety limit (decompression bomb protection).")
                            )
                        }
                        val compressedSize = entry.compressedSize
                        if (compressedSize > 0L && entryBytes > compressedSize * BackupConstants.MAX_COMPRESSION_RATIO && entryBytes > 1024L * 1024L) {
                            return BackupResult.Failure(
                                BackupError.SecurityViolation("Suspicious compression ratio detected in '$name'.")
                            )
                        }
                        out.write(buffer, 0, read)
                    }
                    zip.closeEntry()
                    entries[name] = out.toByteArray()
                    entry = zip.nextEntry
                }
            }

            if (entries.isEmpty()) {
                return BackupResult.Failure(BackupError.InvalidArchive("Selected file is not a valid .desiaata backup archive."))
            }
            BackupResult.Success(ZipReadData(entries = entries, totalUncompressedBytes = totalBytes))
        } catch (_: Exception) {
            BackupResult.Failure(BackupError.InvalidArchive("Failed to read archive. The file may be corrupted or not a .desiaata backup."))
        }
    }

    private fun isUnsafeEntryName(name: String): Boolean {
        if (name.isBlank()) return true
        if (name.contains('\u0000')) return true
        if (name.startsWith("/") || name.startsWith("\\")) return true
        if (name.contains("..")) return true
        if (name.contains('/') || name.contains('\\')) return true
        return false
    }
}
