package com.example.data.backup

import com.example.core.model.GameId
import com.example.domain.backup.BackupAchievementsPayload
import com.example.domain.backup.BackupChallengesPayload
import com.example.domain.backup.BackupCompatibilityStatus
import com.example.domain.backup.BackupCompetitivePayload
import com.example.domain.backup.BackupConstants
import com.example.domain.backup.BackupError
import com.example.domain.backup.BackupGameProgressPayload
import com.example.domain.backup.BackupManifest
import com.example.domain.backup.BackupMatchHistoryPayload
import com.example.domain.backup.BackupMetadata
import com.example.domain.backup.BackupProfilesPayload
import com.example.domain.backup.BackupResult
import com.example.domain.backup.BackupSettingsPayload
import com.example.domain.backup.BackupSnapshot
import com.example.domain.backup.BackupStatisticsPayload
import com.example.domain.backup.BackupTournamentsPayload
import com.example.domain.backup.BackupTutorialsPayload
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import javax.inject.Inject
import javax.inject.Singleton

data class ValidatedBackup(
    val manifest: BackupManifest,
    val snapshot: BackupSnapshot,
    val compatibilityStatus: BackupCompatibilityStatus,
    val warnings: List<String> = emptyList()
)

/**
 * Validates archive manifest, format/schema/game-state versions, SHA-256 checksums,
 * JSON schema validity, duplicate IDs, foreign-key references, and game-state JSON objects
 * across all 8 DesiAata games before allowing any restore operation.
 */
@Singleton
class BackupValidator @Inject constructor(
    private val encryptionManager: BackupEncryptionManager,
    private val migrator: BackupFormatMigrator
) {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = false
    }

    fun validateAndParse(
        manifest: BackupManifest,
        rawEntries: Map<String, ByteArray>
    ): BackupResult<ValidatedBackup> {
        val compat = migrator.checkCompatibility(manifest)
        when (compat) {
            BackupCompatibilityStatus.UNSUPPORTED_FUTURE_VERSION -> {
                return BackupResult.Failure(
                    BackupError.UnsupportedFutureVersion(
                        foundVersion = maxOf(manifest.backupFormatVersion, manifest.databaseSchemaVersion),
                        message = "This backup (format v${manifest.backupFormatVersion}, schema v${manifest.databaseSchemaVersion}) was created by a newer version of DesiAata."
                    )
                )
            }
            BackupCompatibilityStatus.CORRUPTED -> {
                return BackupResult.Failure(
                    BackupError.InvalidManifest("Backup format version ${manifest.backupFormatVersion} is invalid or unsupported.")
                )
            }
            else -> Unit
        }

        if (manifest.appId.isNotBlank() && !manifest.appId.contains("desiaata", ignoreCase = true) && manifest.appId != "com.example") {
            return BackupResult.Failure(
                BackupError.InvalidManifest("Archive belongs to a different application ('${manifest.appId}').")
            )
        }

        // Reject unsupported future game-state versions
        for ((gameKey, version) in manifest.gameStateVersions) {
            val supportedMax = BackupConstants.SUPPORTED_GAME_STATE_VERSIONS[gameKey]
            if (supportedMax != null && version > supportedMax) {
                return BackupResult.Failure(
                    BackupError.UnsupportedFutureVersion(
                        foundVersion = version,
                        message = "Game state format v$version for $gameKey is newer than this app supports (v$supportedMax)."
                    )
                )
            }
        }

        // Verify SHA-256 checksums for every present file listed in manifest
        for ((entryName, expectedHex) in manifest.fileChecksumsSha256) {
            val bytes = rawEntries[entryName]
                ?: return BackupResult.Failure(
                    BackupError.ValidationFailed("Required backup section '$entryName' is missing.")
                )
            val actualHex = encryptionManager.computeSha256Hex(bytes)
            if (!actualHex.equals(expectedHex, ignoreCase = true)) {
                return BackupResult.Failure(
                    BackupError.ChecksumMismatch("Integrity check failed for '$entryName'. The backup may be corrupted.")
                )
            }
        }

        val migrated = migrator.migrateIfNeeded(manifest, rawEntries)
        val entries = migrated.entries

        // Parse required JSON sections strictly
        val metadata = parseSection<BackupMetadata>(entries, BackupConstants.ENTRY_METADATA)
            ?: return BackupResult.Failure(BackupError.ValidationFailed("Missing or malformed metadata.json."))
        val profiles = parseSection<BackupProfilesPayload>(entries, BackupConstants.ENTRY_PROFILES)
            ?: return BackupResult.Failure(BackupError.ValidationFailed("Missing or malformed profiles.json."))
        val settings = parseSection<BackupSettingsPayload>(entries, BackupConstants.ENTRY_SETTINGS)
            ?: return BackupResult.Failure(BackupError.ValidationFailed("Missing or malformed settings.json."))
        val gameProgress = parseSection<BackupGameProgressPayload>(entries, BackupConstants.ENTRY_GAME_PROGRESS)
            ?: return BackupResult.Failure(BackupError.ValidationFailed("Missing or malformed game_progress.json."))
        val matchHistory = parseSection<BackupMatchHistoryPayload>(entries, BackupConstants.ENTRY_MATCH_HISTORY)
            ?: return BackupResult.Failure(BackupError.ValidationFailed("Missing or malformed match_history.json."))
        val statistics = parseSection<BackupStatisticsPayload>(entries, BackupConstants.ENTRY_STATISTICS)
            ?: return BackupResult.Failure(BackupError.ValidationFailed("Missing or malformed statistics.json."))
        val achievements = parseSection<BackupAchievementsPayload>(entries, BackupConstants.ENTRY_ACHIEVEMENTS)
            ?: return BackupResult.Failure(BackupError.ValidationFailed("Missing or malformed achievements.json."))
        val tournaments = parseSection<BackupTournamentsPayload>(entries, BackupConstants.ENTRY_TOURNAMENTS)
            ?: return BackupResult.Failure(BackupError.ValidationFailed("Missing or malformed tournaments.json."))
        val challenges = parseSection<BackupChallengesPayload>(entries, BackupConstants.ENTRY_CHALLENGES)
            ?: return BackupResult.Failure(BackupError.ValidationFailed("Missing or malformed challenges.json."))
        val tutorials = parseSection<BackupTutorialsPayload>(entries, BackupConstants.ENTRY_TUTORIALS)
            ?: return BackupResult.Failure(BackupError.ValidationFailed("Missing or malformed tutorials.json."))
        val competitive = parseSection<BackupCompetitivePayload>(entries, BackupConstants.ENTRY_COMPETITIVE)
            ?: return BackupResult.Failure(BackupError.ValidationFailed("Missing or malformed competitive.json."))

        val snapshot = BackupSnapshot(
            metadata = metadata,
            profiles = profiles,
            settings = settings,
            gameProgress = gameProgress,
            matchHistory = matchHistory,
            statistics = statistics,
            achievements = achievements,
            tournaments = tournaments,
            challenges = challenges,
            tutorials = tutorials,
            competitive = competitive
        )

        val structuralErrors = validateRelationshipsAndGameStates(snapshot)
        if (structuralErrors.isNotEmpty()) {
            return BackupResult.Failure(
                BackupError.ValidationFailed(
                    message = structuralErrors.first(),
                    details = structuralErrors
                )
            )
        }

        return BackupResult.Success(
            ValidatedBackup(
                manifest = migrated.manifest,
                snapshot = snapshot,
                compatibilityStatus = migrated.compatibilityStatus,
                warnings = migrated.migrationNotes
            )
        )
    }

    private fun validateRelationshipsAndGameStates(snapshot: BackupSnapshot): List<String> {
        val errors = mutableListOf<String>()

        // Duplicate primary key checks
        checkUnique(snapshot.profiles.players.map { it.playerId }, "player ID", errors)
        checkUnique(snapshot.gameProgress.puliMekaRulesets.map { it.rulesetId }, "Puli Meka ruleset ID", errors)
        checkUnique(snapshot.gameProgress.puliMekaMatches.map { it.matchId }, "Puli Meka match ID", errors)
        checkUnique(snapshot.gameProgress.traditionalMatches.map { it.matchId }, "traditional match ID", errors)
        checkUnique(snapshot.matchHistory.matchHistory.map { it.matchId }, "match history ID", errors)
        checkUnique(snapshot.achievements.achievements.map { it.achievementId }, "achievement ID", errors)
        checkUnique(snapshot.tournaments.tournaments.map { it.tournamentId }, "tournament ID", errors)
        checkUnique(snapshot.tournaments.matches.map { it.tournamentMatchId }, "tournament match ID", errors)
        checkUnique(snapshot.challenges.instances.map { it.challengeId }, "challenge ID", errors)
        checkUnique(snapshot.challenges.rewards.map { it.rewardId }, "challenge reward ID", errors)
        checkUnique(snapshot.competitive.series.map { it.seriesId }, "series ID", errors)
        checkUnique(snapshot.competitive.seriesMatches.map { it.seriesMatchId }, "series match ID", errors)

        val playerIds = snapshot.profiles.players.map { it.playerId }.toSet()
        val puliRulesetIds = snapshot.gameProgress.puliMekaRulesets.map { it.rulesetId }.toSet()
        val puliMatchIds = snapshot.gameProgress.puliMekaMatches.map { it.matchId }.toSet()
        val tradMatchIds = snapshot.gameProgress.traditionalMatches.map { it.matchId }.toSet()
        val tournamentIds = snapshot.tournaments.tournaments.map { it.tournamentId }.toSet()
        val seriesIds = snapshot.competitive.series.map { it.seriesId }.toSet()

        // Foreign-key reference checks
        snapshot.settings.userSettings.forEach {
            if (it.playerId !in playerIds) errors += "Settings reference unknown player '${it.playerId}'."
        }
        snapshot.matchHistory.matchHistory.forEach {
            if (it.playerId !in playerIds) errors += "Match history '${it.matchId}' references unknown player '${it.playerId}'."
        }
        snapshot.statistics.playerStatistics.forEach {
            if (it.playerId !in playerIds) errors += "Statistics reference unknown player '${it.playerId}'."
        }
        snapshot.statistics.playerGameStatistics.forEach {
            if (it.playerId !in playerIds) errors += "Game statistics reference unknown player '${it.playerId}'."
        }
        snapshot.achievements.achievements.forEach {
            if (it.playerId !in playerIds) errors += "Achievement '${it.achievementId}' references unknown player '${it.playerId}'."
        }
        snapshot.challenges.instances.forEach {
            if (it.playerId !in playerIds) errors += "Challenge '${it.challengeId}' references unknown player '${it.playerId}'."
        }
        snapshot.challenges.rewards.forEach {
            if (it.playerId !in playerIds) errors += "Challenge reward '${it.rewardId}' references unknown player '${it.playerId}'."
        }
        snapshot.gameProgress.puliMekaMatches.forEach { match ->
            if (puliRulesetIds.isNotEmpty() && match.rulesetId !in puliRulesetIds) {
                errors += "Puli Meka match '${match.matchId}' references missing ruleset '${match.rulesetId}'."
            }
            if (!isValidJsonObject(match.serializedStateJson)) {
                errors += "Puli Meka match '${match.matchId}' contains malformed serialized game state."
            }
        }
        snapshot.gameProgress.puliMekaMoves.forEach {
            if (it.matchId !in puliMatchIds) errors += "Puli Meka move references unknown match '${it.matchId}'."
        }
        snapshot.gameProgress.traditionalMatches.forEach { match ->
            val gameId = GameId.fromKey(match.gameId)
            if (gameId == null || gameId == GameId.PULI_MEKA) {
                errors += "Traditional match '${match.matchId}' has unsupported game ID '${match.gameId}'."
            }
            if (!isValidJsonObject(match.serializedStateJson)) {
                errors += "Match '${match.matchId}' (${match.gameId}) contains malformed serialized game state."
            }
            if (!isValidJsonElement(match.serializedPlayersJson)) {
                errors += "Match '${match.matchId}' (${match.gameId}) contains malformed players JSON."
            }
            if (!isValidJsonObject(match.serializedRulesetJson)) {
                errors += "Match '${match.matchId}' (${match.gameId}) contains malformed ruleset JSON."
            }
        }
        snapshot.gameProgress.traditionalMoves.forEach {
            if (it.matchId !in tradMatchIds) errors += "Move record references unknown traditional match '${it.matchId}'."
            if (!isValidJsonObject(it.serializedMoveJson)) errors += "Move record for '${it.matchId}' has malformed move JSON."
        }
        snapshot.tournaments.participants.forEach {
            if (it.tournamentId !in tournamentIds) errors += "Tournament participant references missing tournament '${it.tournamentId}'."
        }
        snapshot.tournaments.rounds.forEach {
            if (it.tournamentId !in tournamentIds) errors += "Tournament round references missing tournament '${it.tournamentId}'."
        }
        snapshot.tournaments.matches.forEach {
            if (it.tournamentId !in tournamentIds) errors += "Tournament match references missing tournament '${it.tournamentId}'."
        }
        snapshot.tournaments.standings.forEach {
            if (it.tournamentId !in tournamentIds) errors += "Tournament standing references missing tournament '${it.tournamentId}'."
        }
        snapshot.competitive.seriesMatches.forEach {
            if (it.seriesId !in seriesIds) errors += "Series match references missing series '${it.seriesId}'."
        }

        // Prevent oversized error spam
        return errors.distinct().take(12)
    }

    private fun checkUnique(ids: List<String>, label: String, errors: MutableList<String>) {
        val seen = HashSet<String>(ids.size)
        for (id in ids) {
            if (!seen.add(id)) {
                errors += "Duplicate $label detected: '$id'."
                return
            }
        }
    }

    private inline fun <reified T> parseSection(entries: Map<String, ByteArray>, name: String): T? {
        val bytes = entries[name] ?: return null
        return try {
            json.decodeFromString<T>(bytes.toString(Charsets.UTF_8))
        } catch (_: Exception) {
            null
        }
    }

    private fun isValidJsonObject(raw: String): Boolean {
        if (raw.isBlank()) return false
        return try {
            val element = json.parseToJsonElement(raw)
            element is JsonObject && element.jsonObject.isNotEmpty()
        } catch (_: Exception) {
            false
        }
    }

    private fun isValidJsonElement(raw: String): Boolean {
        if (raw.isBlank()) return false
        return try {
            json.parseToJsonElement(raw)
            true
        } catch (_: Exception) {
            false
        }
    }
}
