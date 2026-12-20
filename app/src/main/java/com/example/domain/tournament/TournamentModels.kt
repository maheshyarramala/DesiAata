package com.example.domain.tournament

import com.example.core.model.GameId
import com.example.core.model.PlayerAvatar
import com.example.domain.ai.AIDifficulty

enum class TournamentFormat(
    val displayName: String,
    val shortLabel: String,
    val description: String,
    val minParticipants: Int,
    val maxParticipants: Int
) {
    SINGLE_ELIMINATION(
        displayName = "Single Elimination",
        shortLabel = "Knockout",
        description = "Winners advance, one loss eliminates. Odd player counts receive automatic first-round BYEs.",
        minParticipants = 2,
        maxParticipants = 16
    ),
    DOUBLE_ELIMINATION(
        displayName = "Double Elimination",
        shortLabel = "Double Elim",
        description = "Every player gets two lives across Winners & Losers brackets, culminating in a Grand Final (with optional reset).",
        minParticipants = 2,
        maxParticipants = 8
    ),
    ROUND_RABIN(
        displayName = "Round Robin",
        shortLabel = "Round Robin",
        description = "Every participant plays every other participant once. Ranked by points, wins, head-to-head, and win rate.",
        minParticipants = 2,
        maxParticipants = 12
    ),
    LEAGUE(
        displayName = "League",
        shortLabel = "League",
        description = "Multi-leg scheduled fixtures with points-based standings (Win 3, Draw 1, Loss 0 by default).",
        minParticipants = 2,
        maxParticipants = 10
    );

    companion object {
        fun fromKey(key: String?): TournamentFormat =
            entries.firstOrNull { it.name == key } ?: SINGLE_ELIMINATION
    }
}

enum class BracketType(val displayName: String) {
    WINNERS("Winners Bracket"),
    LOSERS("Losers Bracket"),
    GRAND_FINAL("Grand Final"),
    ROUND_ROBIN("Round Robin"),
    LEAGUE("League Fixtures");

    companion object {
        fun fromKey(key: String?): BracketType =
            entries.firstOrNull { it.name == key } ?: WINNERS
    }
}

enum class TournamentStatus(val displayName: String) {
    UPCOMING("Ready"),
    IN_PROGRESS("In Progress"),
    COMPLETED("Completed");

    companion object {
        fun fromKey(key: String?): TournamentStatus =
            entries.firstOrNull { it.name == key } ?: UPCOMING
    }
}

enum class TournamentMatchStatus(val displayName: String) {
    PENDING("Waiting"),
    READY("Upcoming"),
    IN_PROGRESS("In Progress"),
    COMPLETED("Completed"),
    BYE("BYE");

    companion object {
        fun fromKey(key: String?): TournamentMatchStatus =
            entries.firstOrNull { it.name == key } ?: PENDING
    }
}

enum class ParticipantType(val displayName: String) {
    LOCAL_PROFILE("Profile"),
    GUEST("Guest"),
    VERIFIED_AI("Offline AI");

    companion object {
        fun fromKey(key: String?): ParticipantType =
            entries.firstOrNull { it.name == key } ?: GUEST
    }
}

data class TournamentParticipantInput(
    val participantId: String,
    val displayName: String,
    val type: ParticipantType,
    val playerId: String? = null,
    val avatar: PlayerAvatar = PlayerAvatar.TIGER_CREST,
    val colorToken: String = "AMBER_GOLD",
    val aiDifficulty: AIDifficulty? = null
)

data class TournamentConfiguration(
    val tournamentId: String,
    val name: String,
    val gameId: GameId,
    val format: TournamentFormat,
    val rulesetId: String,
    val aiDifficulty: AIDifficulty? = null,
    val participants: List<TournamentParticipantInput>,
    val winPoints: Int = 3,
    val drawPoints: Int = 1,
    val lossPoints: Int = 0,
    val leagueLegs: Int = 2,
    val grandFinalResetEnabled: Boolean = true,
    val scheduledStartEpochMs: Long = System.currentTimeMillis(),
    val durationLabel: String? = null
)

data class TournamentParticipant(
    val tournamentId: String,
    val participantId: String,
    val displayName: String,
    val type: ParticipantType,
    val playerId: String?,
    val avatar: PlayerAvatar,
    val colorToken: String,
    val aiDifficulty: AIDifficulty?,
    val seedNumber: Int,
    val isEliminated: Boolean = false,
    val lossesCount: Int = 0
)

data class TournamentRound(
    val tournamentId: String,
    val bracketType: BracketType,
    val roundNumber: Int,
    val name: String,
    val isCompleted: Boolean
)

data class TournamentMatch(
    val tournamentMatchId: String,
    val tournamentId: String,
    val matchKey: String,
    val bracketType: BracketType,
    val roundNumber: Int,
    val matchOrder: Int,
    val participantAId: String?,
    val participantBId: String?,
    val status: TournamentMatchStatus,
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

data class TournamentStanding(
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

data class TournamentMetadata(
    val tournamentId: String,
    val name: String,
    val gameId: GameId,
    val format: TournamentFormat,
    val status: TournamentStatus,
    val rulesetId: String,
    val aiDifficulty: AIDifficulty?,
    val participantCount: Int,
    val winPoints: Int,
    val drawPoints: Int,
    val lossPoints: Int,
    val leagueLegs: Int,
    val grandFinalResetEnabled: Boolean,
    val currentRound: Int,
    val championParticipantId: String?,
    val runnerUpParticipantId: String?,
    val scheduledStartEpochMs: Long,
    val durationLabel: String?,
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long,
    val completedAtEpochMs: Long?
)

data class TournamentSnapshot(
    val metadata: TournamentMetadata,
    val participants: List<TournamentParticipant>,
    val rounds: List<TournamentRound>,
    val matches: List<TournamentMatch>,
    val standings: List<TournamentStanding>
) {
    val participantById: Map<String, TournamentParticipant>
        get() = participants.associateBy { it.participantId }

    val champion: TournamentParticipant?
        get() = metadata.championParticipantId?.let { participantById[it] }

    val runnerUp: TournamentParticipant?
        get() = metadata.runnerUpParticipantId?.let { participantById[it] }

    val completedRealMatchCount: Int
        get() = matches.count { !it.isBye && it.status == TournamentMatchStatus.COMPLETED }

    val totalRealMatchCount: Int
        get() = matches.count { !it.isBye && !(it.matchKey == "GF2_M0" && metadata.status == TournamentStatus.COMPLETED && it.status != TournamentMatchStatus.COMPLETED) }

    val totalDurationMs: Long
        get() = matches.sumOf { it.durationMs }

    val nextReadyMatch: TournamentMatch?
        get() = matches.firstOrNull {
            !it.isBye &&
                (it.status == TournamentMatchStatus.READY || it.status == TournamentMatchStatus.IN_PROGRESS) &&
                it.participantAId != null &&
                it.participantBId != null
        }
}

data class TournamentMatchResultInput(
    val tournamentMatchId: String,
    val winnerParticipantId: String?,
    val isDraw: Boolean = false,
    val moveCount: Int = 0,
    val durationMs: Long = 0L,
    val summaryNote: String? = null,
    val linkedGameMatchId: String? = null,
    val completedAtEpochMs: Long = System.currentTimeMillis()
)

sealed interface TournamentValidationResult {
    data object Valid : TournamentValidationResult
    data class Invalid(val errors: List<String>) : TournamentValidationResult
}

data class TournamentResult(
    val snapshot: TournamentSnapshot,
    val winnerAdvanced: Boolean,
    val roundAdvanced: Boolean,
    val tournamentCompleted: Boolean,
    val drawRequiresRematch: Boolean = false
)
