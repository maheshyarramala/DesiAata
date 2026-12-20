package com.example.domain.backup

import kotlinx.serialization.Serializable

object BackupConstants {
    const val BACKUP_FORMAT_VERSION = 1
    const val SUPPORTED_MIN_BACKUP_FORMAT_VERSION = 1
    const val DATABASE_SCHEMA_VERSION = 7
    const val BACKUP_FILE_EXTENSION = "desiaata"
    const val BACKUP_MIME_TYPE = "application/octet-stream"

    const val ENTRY_MANIFEST = "manifest.json"
    const val ENTRY_ENCRYPTED_PAYLOAD = "encrypted_payload.bin"
    const val ENTRY_METADATA = "metadata.json"
    const val ENTRY_PROFILES = "profiles.json"
    const val ENTRY_SETTINGS = "settings.json"
    const val ENTRY_GAME_PROGRESS = "game_progress.json"
    const val ENTRY_MATCH_HISTORY = "match_history.json"
    const val ENTRY_STATISTICS = "statistics.json"
    const val ENTRY_ACHIEVEMENTS = "achievements.json"
    const val ENTRY_TOURNAMENTS = "tournaments.json"
    const val ENTRY_CHALLENGES = "challenges.json"
    const val ENTRY_TUTORIALS = "tutorials.json"
    const val ENTRY_COMPETITIVE = "competitive.json"

    val DATA_ENTRIES: Set<String> = setOf(
        ENTRY_METADATA,
        ENTRY_PROFILES,
        ENTRY_SETTINGS,
        ENTRY_GAME_PROGRESS,
        ENTRY_MATCH_HISTORY,
        ENTRY_STATISTICS,
        ENTRY_ACHIEVEMENTS,
        ENTRY_TOURNAMENTS,
        ENTRY_CHALLENGES,
        ENTRY_TUTORIALS,
        ENTRY_COMPETITIVE
    )

    val ALLOWED_OUTER_ENTRIES: Set<String> = DATA_ENTRIES + setOf(ENTRY_MANIFEST, ENTRY_ENCRYPTED_PAYLOAD)

    const val MAX_ARCHIVE_BYTES: Long = 64L * 1024L * 1024L
    const val MAX_SINGLE_ENTRY_BYTES: Long = 32L * 1024L * 1024L
    const val MAX_TOTAL_UNCOMPRESSED_BYTES: Long = 64L * 1024L * 1024L
    const val MAX_ENTRY_COUNT: Int = 32
    const val MAX_COMPRESSION_RATIO: Long = 200L

    val SUPPORTED_GAME_STATE_VERSIONS: Map<String, Int> = mapOf(
        "PULI_MEKA" to 1,
        "CHOWKA_BARA" to 1,
        "ASHTA_CHAMMA" to 1,
        "NAVAKANKARI" to 1,
        "PACHISI" to 1,
        "SNAKES_AND_LADDERS" to 1,
        "PAGADE" to 1,
        "ALQUERQUE" to 1
    )
}

@Serializable
data class BackupEncryptionHeader(
    val algorithm: String,
    val kdfAlgorithm: String,
    val kdfIterations: Int,
    val saltBase64: String,
    val ivBase64: String,
    val tagLengthBits: Int = 128
)

@Serializable
data class BackupRecordCounts(
    val profiles: Int = 0,
    val userSettings: Int = 0,
    val puliMekaRulesets: Int = 0,
    val puliMekaMatches: Int = 0,
    val puliMekaMoves: Int = 0,
    val traditionalMatches: Int = 0,
    val traditionalMoves: Int = 0,
    val activeMatches: Int = 0,
    val completedMatches: Int = 0,
    val matchHistory: Int = 0,
    val matchParticipants: Int = 0,
    val playerStatistics: Int = 0,
    val playerGameStatistics: Int = 0,
    val achievements: Int = 0,
    val tournaments: Int = 0,
    val tournamentParticipants: Int = 0,
    val tournamentRounds: Int = 0,
    val tournamentMatches: Int = 0,
    val tournamentStandings: Int = 0,
    val challenges: Int = 0,
    val challengeRewards: Int = 0,
    val series: Int = 0,
    val seriesMatches: Int = 0,
    val competitiveLinks: Int = 0,
    val tutorialEntries: Int = 0
) {
    val totalGameProgressRecords: Int
        get() = puliMekaMatches + traditionalMatches
}

@Serializable
data class BackupManifest(
    val backupFormatVersion: Int,
    val appId: String,
    val appVersionName: String,
    val appVersionCode: Int,
    val databaseSchemaVersion: Int,
    val createdAtEpochMs: Long,
    val encrypted: Boolean = false,
    val encryptionHeader: BackupEncryptionHeader? = null,
    val encryptedPayloadSha256: String? = null,
    val fileChecksumsSha256: Map<String, String> = emptyMap(),
    val recordCounts: BackupRecordCounts = BackupRecordCounts(),
    val gameStateVersions: Map<String, Int> = BackupConstants.SUPPORTED_GAME_STATE_VERSIONS
)

@Serializable
data class BackupMetadata(
    val createdAtEpochMs: Long,
    val appVersionName: String,
    val databaseSchemaVersion: Int,
    val backupFormatVersion: Int,
    val gamesIncluded: List<GameBackupDto> = emptyList(),
    val notes: String = "DesiAata 100% offline backup archive"
)

@Serializable
data class GameBackupDto(
    val gameId: String,
    val displayName: String,
    val traditionalOrigin: String,
    val shortDescription: String,
    val detailedDescription: String,
    val minPlayers: Int,
    val maxPlayers: Int,
    val playerCountLabel: String,
    val category: String,
    val artworkId: String,
    val rulesetId: String,
    val availabilityStatus: String,
    val offlineSupported: Boolean,
    val aiSupportStatus: String,
    val version: String,
    val implementationOrder: Int,
    val isFeatured: Boolean
)

@Serializable
data class PlayerBackupDto(
    val playerId: String,
    val nickname: String,
    val avatarId: String,
    val preferredColorToken: String = "AMBER_GOLD",
    val isGuest: Boolean = false,
    val isDeleted: Boolean = false,
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long
)

@Serializable
data class UserSettingsBackupDto(
    val playerId: String,
    val themePreference: String,
    val soundEnabled: Boolean,
    val hapticsEnabled: Boolean,
    val languageCode: String,
    val animationsEnabled: Boolean = true,
    val confirmExitEnabled: Boolean = true,
    val confirmRestartEnabled: Boolean = true,
    val updatedAtEpochMs: Long
)

@Serializable
data class GlobalPreferencesBackupDto(
    val activePlayerId: String,
    val themePreference: String,
    val soundEnabled: Boolean,
    val sfxVolume: Float,
    val musicEnabled: Boolean,
    val musicVolume: Float,
    val hapticsEnabled: Boolean,
    val languageCode: String,
    val animationsEnabled: Boolean,
    val confirmExitEnabled: Boolean,
    val confirmRestartEnabled: Boolean,
    val hasCompletedOnboarding: Boolean,
    val favoriteGameIds: List<String> = emptyList(),
    val quickMatchGameId: String = "PULI_MEKA",
    val quickMatchMode: String = "HUMAN_VS_AI",
    val quickMatchDifficulty: String = "MEDIUM",
    val quickMatchRulesetId: String? = null
)

@Serializable
data class PuliMekaRulesetBackupDto(
    val rulesetId: String,
    val version: String,
    val displayName: String,
    val description: String,
    val topologyId: String,
    val totalGoats: Int,
    val captureThreshold: Int,
    val serializedRulesetJson: String
)

@Serializable
data class PuliMekaMatchBackupDto(
    val matchId: String,
    val rulesetId: String,
    val serializedStateJson: String,
    val tigerPlayerName: String,
    val goatPlayerName: String,
    val isPracticeMode: Boolean,
    val currentTurn: String,
    val currentPhase: String,
    val captureCount: Int,
    val moveCount: Int,
    val matchStatus: String,
    val winnerRole: String? = null,
    val winnerReason: String? = null,
    val startedAtEpochMs: Long,
    val updatedAtEpochMs: Long,
    val matchMode: String = "HUMAN_VS_HUMAN",
    val humanRole: String? = null,
    val aiDifficulty: String? = null
)

@Serializable
data class PuliMekaMoveBackupDto(
    val id: Long = 0L,
    val matchId: String,
    val moveNumber: Int,
    val turnNumber: Int,
    val player: String,
    val pieceType: String,
    val moveType: String,
    val fromNodeId: String? = null,
    val toNodeId: String,
    val capturedNodeId: String? = null,
    val timestampEpochMs: Long
)

@Serializable
data class TraditionalMatchBackupDto(
    val matchId: String,
    val gameId: String,
    val rulesetId: String,
    val rulesetVersion: String,
    val playerCount: Int,
    val serializedPlayersJson: String,
    val serializedRulesetJson: String,
    val serializedStateJson: String,
    val isPracticeMode: Boolean,
    val matchMode: String = "HUMAN_VS_HUMAN",
    val aiDifficulty: String? = null,
    val currentPlayerIndex: Int,
    val currentPlayerName: String,
    val currentPhase: String,
    val lastRollSummary: String? = null,
    val moveCount: Int,
    val captureCount: Int,
    val matchStatus: String,
    val winnerSeatIndex: Int? = null,
    val winnerName: String? = null,
    val winnerReason: String? = null,
    val startedAtEpochMs: Long,
    val updatedAtEpochMs: Long,
    val completedAtEpochMs: Long? = null
)

@Serializable
data class TraditionalMoveBackupDto(
    val id: Long = 0L,
    val matchId: String,
    val moveNumber: Int,
    val turnNumber: Int,
    val seatIndex: Int,
    val playerName: String,
    val actionType: String,
    val actionSummary: String,
    val rollSummary: String? = null,
    val serializedMoveJson: String,
    val timestampEpochMs: Long
)

@Serializable
data class MatchHistoryBackupDto(
    val matchId: String,
    val gameId: String,
    val playerId: String,
    val startTimeEpochMs: Long,
    val endTimeEpochMs: Long,
    val durationMs: Long,
    val playerCount: Int,
    val outcome: String,
    val winnerId: String? = null,
    val moveCount: Int,
    val gameEngineVersion: String,
    val matchMode: String = "HUMAN_VS_HUMAN",
    val aiDifficulty: String? = null
)

@Serializable
data class MatchParticipantBackupDto(
    val matchId: String,
    val seatIndex: Int,
    val playerId: String? = null,
    val displayName: String,
    val gameId: String,
    val isAi: Boolean,
    val outcome: String,
    val matchMode: String,
    val aiDifficulty: String? = null,
    val sourceType: String,
    val moveCount: Int,
    val captureCount: Int,
    val durationMs: Long,
    val rulesetId: String,
    val rulesetVersion: String,
    val startedAtEpochMs: Long,
    val completedAtEpochMs: Long
)

@Serializable
data class PlayerStatisticsBackupDto(
    val playerId: String,
    val totalMatches: Int,
    val wins: Int,
    val losses: Int,
    val draws: Int,
    val winPercentage: Float,
    val mostPlayedGameId: String? = null,
    val bestWinStreak: Int,
    val currentWinStreak: Int,
    val updatedAtEpochMs: Long
)

@Serializable
data class PlayerGameStatisticsBackupDto(
    val playerId: String,
    val gameId: String,
    val totalMatches: Int = 0,
    val wins: Int = 0,
    val losses: Int = 0,
    val draws: Int = 0,
    val hvhMatches: Int = 0,
    val hvhWins: Int = 0,
    val hvaiMatches: Int = 0,
    val hvaiWins: Int = 0,
    val easyMatches: Int = 0,
    val easyWins: Int = 0,
    val mediumMatches: Int = 0,
    val mediumWins: Int = 0,
    val hardMatches: Int = 0,
    val hardWins: Int = 0,
    val expertMatches: Int = 0,
    val expertWins: Int = 0,
    val totalCaptures: Int = 0,
    val totalMoves: Int = 0,
    val totalDurationMs: Long = 0L,
    val bestWinStreak: Int = 0,
    val currentWinStreak: Int = 0,
    val updatedAtEpochMs: Long = 0L
)

@Serializable
data class AchievementBackupDto(
    val achievementId: String,
    val playerId: String,
    val gameId: String? = null,
    val code: String,
    val title: String,
    val description: String,
    val category: String = "GENERAL",
    val iconKey: String = "trophy",
    val targetProgress: Int = 1,
    val currentProgress: Int = 0,
    val isUnlocked: Boolean,
    val unlockedAtEpochMs: Long? = null
)

@Serializable
data class TournamentBackupDto(
    val tournamentId: String,
    val name: String,
    val gameId: String,
    val format: String,
    val status: String,
    val rulesetId: String,
    val aiDifficulty: String? = null,
    val participantCount: Int,
    val winPoints: Int = 3,
    val drawPoints: Int = 1,
    val lossPoints: Int = 0,
    val leagueLegs: Int = 1,
    val grandFinalResetEnabled: Boolean = true,
    val currentRound: Int = 1,
    val championParticipantId: String? = null,
    val runnerUpParticipantId: String? = null,
    val scheduledStartEpochMs: Long,
    val durationLabel: String? = null,
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long,
    val completedAtEpochMs: Long? = null
)

@Serializable
data class TournamentParticipantBackupDto(
    val tournamentId: String,
    val participantId: String,
    val displayName: String,
    val participantType: String,
    val playerId: String? = null,
    val avatarId: String,
    val colorToken: String,
    val aiDifficulty: String? = null,
    val seedNumber: Int,
    val isEliminated: Boolean = false,
    val lossesCount: Int = 0
)

@Serializable
data class TournamentRoundBackupDto(
    val tournamentId: String,
    val bracketType: String,
    val roundNumber: Int,
    val name: String,
    val isCompleted: Boolean = false
)

@Serializable
data class TournamentMatchBackupDto(
    val tournamentMatchId: String,
    val tournamentId: String,
    val matchKey: String,
    val bracketType: String,
    val roundNumber: Int,
    val matchOrder: Int,
    val participantAId: String? = null,
    val participantBId: String? = null,
    val status: String,
    val isBye: Boolean = false,
    val winnerParticipantId: String? = null,
    val loserParticipantId: String? = null,
    val isDraw: Boolean = false,
    val resultApplied: Boolean = false,
    val linkedGameMatchId: String? = null,
    val nextWinnerMatchKey: String? = null,
    val nextWinnerSlot: String? = null,
    val nextLoserMatchKey: String? = null,
    val nextLoserSlot: String? = null,
    val moveCount: Int = 0,
    val durationMs: Long = 0L,
    val summaryNote: String? = null,
    val completedAtEpochMs: Long? = null
)

@Serializable
data class TournamentStandingBackupDto(
    val tournamentId: String,
    val participantId: String,
    val rank: Int,
    val matchesPlayed: Int,
    val wins: Int,
    val draws: Int,
    val losses: Int,
    val points: Int,
    val winPercentage: Float,
    val tieBreakerScore: Int
)

@Serializable
data class ChallengeInstanceBackupDto(
    val challengeId: String,
    val definitionId: String,
    val playerId: String,
    val period: String,
    val periodKey: String,
    val gameId: String? = null,
    val title: String,
    val description: String,
    val objectiveType: String,
    val difficulty: String,
    val aiDifficulty: String? = null,
    val playedRoleTag: String? = null,
    val targetCount: Int,
    val currentProgress: Int,
    val pointsValue: Int,
    val status: String,
    val rewardType: String,
    val rewardKey: String,
    val rewardLabel: String,
    val rewardClaimed: Boolean = false,
    val startsAtEpochMs: Long,
    val expiresAtEpochMs: Long,
    val completedAtEpochMs: Long? = null,
    val createdAtEpochMs: Long
)

@Serializable
data class ChallengeRewardBackupDto(
    val rewardId: String,
    val playerId: String,
    val challengeId: String,
    val rewardType: String,
    val rewardKey: String,
    val rewardLabel: String,
    val pointsAwarded: Int,
    val claimedAtEpochMs: Long
)

@Serializable
data class SeriesBackupDto(
    val seriesId: String,
    val title: String,
    val gameId: String,
    val rulesetId: String,
    val bestOf: Int,
    val matchMode: String,
    val aiDifficulty: String? = null,
    val playerAId: String? = null,
    val playerAName: String,
    val playerBId: String? = null,
    val playerBName: String,
    val playerBIsAi: Boolean,
    val playerAWins: Int = 0,
    val playerBWins: Int = 0,
    val draws: Int = 0,
    val status: String,
    val winnerSlot: String? = null,
    val winnerName: String? = null,
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long,
    val completedAtEpochMs: Long? = null
)

@Serializable
data class SeriesMatchBackupDto(
    val seriesMatchId: String,
    val seriesId: String,
    val gameNumber: Int,
    val linkedGameMatchId: String,
    val winnerSlot: String? = null,
    val isDraw: Boolean,
    val moveCount: Int,
    val completedAtEpochMs: Long
)

@Serializable
data class CompetitiveMatchLinkBackupDto(
    val gameMatchId: String,
    val gameId: String,
    val linkType: String,
    val tournamentId: String? = null,
    val tournamentMatchId: String? = null,
    val participantASlotName: String? = null,
    val participantBSlotName: String? = null,
    val seriesId: String? = null,
    val challengeId: String? = null,
    val resultProcessed: Boolean = false,
    val createdAtEpochMs: Long
)

// Section JSON files matching documented .desiaata archive format
@Serializable
data class BackupProfilesPayload(
    val players: List<PlayerBackupDto> = emptyList()
)

@Serializable
data class BackupSettingsPayload(
    val userSettings: List<UserSettingsBackupDto> = emptyList(),
    val globalPreferences: GlobalPreferencesBackupDto? = null
)

@Serializable
data class BackupGameProgressPayload(
    val puliMekaRulesets: List<PuliMekaRulesetBackupDto> = emptyList(),
    val puliMekaMatches: List<PuliMekaMatchBackupDto> = emptyList(),
    val puliMekaMoves: List<PuliMekaMoveBackupDto> = emptyList(),
    val traditionalMatches: List<TraditionalMatchBackupDto> = emptyList(),
    val traditionalMoves: List<TraditionalMoveBackupDto> = emptyList()
)

@Serializable
data class BackupMatchHistoryPayload(
    val matchHistory: List<MatchHistoryBackupDto> = emptyList(),
    val matchParticipants: List<MatchParticipantBackupDto> = emptyList()
)

@Serializable
data class BackupStatisticsPayload(
    val playerStatistics: List<PlayerStatisticsBackupDto> = emptyList(),
    val playerGameStatistics: List<PlayerGameStatisticsBackupDto> = emptyList()
)

@Serializable
data class BackupAchievementsPayload(
    val achievements: List<AchievementBackupDto> = emptyList()
)

@Serializable
data class BackupTournamentsPayload(
    val tournaments: List<TournamentBackupDto> = emptyList(),
    val participants: List<TournamentParticipantBackupDto> = emptyList(),
    val rounds: List<TournamentRoundBackupDto> = emptyList(),
    val matches: List<TournamentMatchBackupDto> = emptyList(),
    val standings: List<TournamentStandingBackupDto> = emptyList()
)

@Serializable
data class BackupChallengesPayload(
    val instances: List<ChallengeInstanceBackupDto> = emptyList(),
    val rewards: List<ChallengeRewardBackupDto> = emptyList()
)

@Serializable
data class BackupTutorialsPayload(
    val tutorialProgressByGame: Map<String, String> = emptyMap()
)

@Serializable
data class BackupCompetitivePayload(
    val series: List<SeriesBackupDto> = emptyList(),
    val seriesMatches: List<SeriesMatchBackupDto> = emptyList(),
    val matchLinks: List<CompetitiveMatchLinkBackupDto> = emptyList()
)

data class BackupSnapshot(
    val metadata: BackupMetadata,
    val profiles: BackupProfilesPayload,
    val settings: BackupSettingsPayload,
    val gameProgress: BackupGameProgressPayload,
    val matchHistory: BackupMatchHistoryPayload,
    val statistics: BackupStatisticsPayload,
    val achievements: BackupAchievementsPayload,
    val tournaments: BackupTournamentsPayload,
    val challenges: BackupChallengesPayload,
    val tutorials: BackupTutorialsPayload,
    val competitive: BackupCompetitivePayload
) {
    fun computeCounts(): BackupRecordCounts {
        val activePuli = gameProgress.puliMekaMatches.count { it.matchStatus == "IN_PROGRESS" || it.matchStatus == "PAUSED" }
        val completedPuli = gameProgress.puliMekaMatches.count { it.matchStatus == "COMPLETED" }
        val activeTrad = gameProgress.traditionalMatches.count { it.matchStatus == "IN_PROGRESS" || it.matchStatus == "PAUSED" }
        val completedTrad = gameProgress.traditionalMatches.count { it.matchStatus == "COMPLETED" }
        return BackupRecordCounts(
            profiles = profiles.players.size,
            userSettings = settings.userSettings.size,
            puliMekaRulesets = gameProgress.puliMekaRulesets.size,
            puliMekaMatches = gameProgress.puliMekaMatches.size,
            puliMekaMoves = gameProgress.puliMekaMoves.size,
            traditionalMatches = gameProgress.traditionalMatches.size,
            traditionalMoves = gameProgress.traditionalMoves.size,
            activeMatches = activePuli + activeTrad,
            completedMatches = maxOf(matchHistory.matchHistory.size, completedPuli + completedTrad),
            matchHistory = matchHistory.matchHistory.size,
            matchParticipants = matchHistory.matchParticipants.size,
            playerStatistics = statistics.playerStatistics.size,
            playerGameStatistics = statistics.playerGameStatistics.size,
            achievements = achievements.achievements.size,
            tournaments = tournaments.tournaments.size,
            tournamentParticipants = tournaments.participants.size,
            tournamentRounds = tournaments.rounds.size,
            tournamentMatches = tournaments.matches.size,
            tournamentStandings = tournaments.standings.size,
            challenges = challenges.instances.size,
            challengeRewards = challenges.rewards.size,
            series = competitive.series.size,
            seriesMatches = competitive.seriesMatches.size,
            competitiveLinks = competitive.matchLinks.size,
            tutorialEntries = tutorials.tutorialProgressByGame.size
        )
    }
}

enum class BackupCompatibilityStatus(val displayName: String) {
    FULLY_COMPATIBLE("Fully Compatible"),
    MIGRATION_REQUIRED("Compatible (Migration Required)"),
    UNSUPPORTED_FUTURE_VERSION("Unsupported Future Version"),
    PASSWORD_REQUIRED("Password Required"),
    CORRUPTED("Invalid or Corrupted")
}

enum class RestoreMode(val displayName: String, val description: String) {
    FULL_RESTORE(
        "Full Restore",
        "Creates a safety backup first, then replaces current local data with this backup."
    ),
    MERGE_IMPORT(
        "Merge Import",
        "Adds missing profiles, matches, achievements, tournaments, and challenges without overwriting existing records. Global app preferences stay unchanged."
    )
}

data class BackupPreview(
    val sourceLabel: String,
    val createdAtEpochMs: Long,
    val appVersionName: String,
    val backupFormatVersion: Int,
    val databaseSchemaVersion: Int,
    val fileSizeBytes: Long,
    val encrypted: Boolean,
    val counts: BackupRecordCounts,
    val compatibilityStatus: BackupCompatibilityStatus,
    val compatibilityMessage: String,
    val warnings: List<String> = emptyList()
)

data class BackupMetaPreferences(
    val lastBackupEpochMs: Long? = null,
    val lastBackupSizeBytes: Long = 0L,
    val lastBackupSummary: String? = null,
    val lastBackupFileName: String? = null,
    val lastBackupInternalPath: String? = null,
    val reminderEnabled: Boolean = false,
    val reminderIntervalDays: Int = 7
)

data class SafetyBackupInfo(
    val fileName: String,
    val absolutePath: String,
    val createdAtEpochMs: Long,
    val sizeBytes: Long
)

data class RestoreSummary(
    val mode: RestoreMode,
    val safetyBackupFileName: String?,
    val profilesRestored: Int,
    val matchesRestored: Int,
    val achievementsRestored: Int,
    val tournamentsRestored: Int,
    val challengesRestored: Int,
    val skippedDuplicates: Int = 0,
    val notes: List<String> = emptyList()
)

sealed interface BackupProgress {
    data object Idle : BackupProgress
    data class Running(val stage: String, val fraction: Float) : BackupProgress
}

sealed interface BackupError {
    val message: String

    data class InvalidArchive(override val message: String) : BackupError
    data class MissingManifest(override val message: String = "Backup manifest is missing.") : BackupError
    data class InvalidManifest(override val message: String) : BackupError
    data class ChecksumMismatch(override val message: String = "Backup integrity check failed. The file may be corrupted or modified.") : BackupError
    data class UnsupportedFutureVersion(val foundVersion: Int, override val message: String = "Backup format v$foundVersion is newer than this app supports.") : BackupError
    data class PasswordRequired(override val message: String = "This backup is password-protected. Enter the backup password to preview or restore it.") : BackupError
    data class WrongPassword(override val message: String = "Incorrect backup password or damaged encrypted archive.") : BackupError
    data class SecurityViolation(override val message: String) : BackupError
    data class ValidationFailed(override val message: String, val details: List<String> = emptyList()) : BackupError
    data class InsufficientStorage(override val message: String = "Not enough free device storage to complete this backup operation.") : BackupError
    data class Cancelled(override val message: String = "Operation cancelled.") : BackupError
    data class IoFailure(override val message: String) : BackupError
    data class DatabaseFailure(override val message: String) : BackupError
}

sealed interface BackupResult<out T> {
    data class Success<T>(val data: T) : BackupResult<T>
    data class Failure(val error: BackupError) : BackupResult<Nothing>
}

data class CreatedBackupInfo(
    val fileName: String,
    val internalPath: String,
    val sizeBytes: Long,
    val createdAtEpochMs: Long,
    val encrypted: Boolean,
    val counts: BackupRecordCounts,
    val summary: String
)
