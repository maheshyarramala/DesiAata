package com.example.core.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "tournaments",
    foreignKeys = [
        ForeignKey(
            entity = GameEntity::class,
            parentColumns = ["game_id"],
            childColumns = ["game_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["game_id"]),
        Index(value = ["status"]),
        Index(value = ["created_at_epoch_ms"])
    ]
)
data class TournamentEntity(
    @PrimaryKey
    @ColumnInfo(name = "tournament_id")
    val tournamentId: String,
    @ColumnInfo(name = "name")
    val name: String,
    @ColumnInfo(name = "game_id")
    val gameId: String,
    @ColumnInfo(name = "format")
    val format: String,
    @ColumnInfo(name = "status")
    val status: String,
    @ColumnInfo(name = "ruleset_id")
    val rulesetId: String,
    @ColumnInfo(name = "ai_difficulty")
    val aiDifficulty: String?,
    @ColumnInfo(name = "participant_count")
    val participantCount: Int,
    @ColumnInfo(name = "win_points")
    val winPoints: Int = 3,
    @ColumnInfo(name = "draw_points")
    val drawPoints: Int = 1,
    @ColumnInfo(name = "loss_points")
    val lossPoints: Int = 0,
    @ColumnInfo(name = "league_legs")
    val leagueLegs: Int = 1,
    @ColumnInfo(name = "grand_final_reset_enabled")
    val grandFinalResetEnabled: Boolean = true,
    @ColumnInfo(name = "current_round")
    val currentRound: Int = 1,
    @ColumnInfo(name = "champion_participant_id")
    val championParticipantId: String? = null,
    @ColumnInfo(name = "runner_up_participant_id")
    val runnerUpParticipantId: String? = null,
    @ColumnInfo(name = "scheduled_start_epoch_ms")
    val scheduledStartEpochMs: Long,
    @ColumnInfo(name = "duration_label")
    val durationLabel: String? = null,
    @ColumnInfo(name = "created_at_epoch_ms")
    val createdAtEpochMs: Long,
    @ColumnInfo(name = "updated_at_epoch_ms")
    val updatedAtEpochMs: Long,
    @ColumnInfo(name = "completed_at_epoch_ms")
    val completedAtEpochMs: Long? = null
)

@Entity(
    tableName = "tournament_participants",
    primaryKeys = ["tournament_id", "participant_id"],
    foreignKeys = [
        ForeignKey(
            entity = TournamentEntity::class,
            parentColumns = ["tournament_id"],
            childColumns = ["tournament_id"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = PlayerEntity::class,
            parentColumns = ["player_id"],
            childColumns = ["player_id"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(value = ["tournament_id"]),
        Index(value = ["player_id"]),
        Index(value = ["tournament_id", "seed_number"], unique = true)
    ]
)
data class TournamentParticipantEntity(
    @ColumnInfo(name = "tournament_id")
    val tournamentId: String,
    @ColumnInfo(name = "participant_id")
    val participantId: String,
    @ColumnInfo(name = "display_name")
    val displayName: String,
    @ColumnInfo(name = "participant_type")
    val participantType: String,
    @ColumnInfo(name = "player_id")
    val playerId: String?,
    @ColumnInfo(name = "avatar_id")
    val avatarId: String,
    @ColumnInfo(name = "color_token")
    val colorToken: String,
    @ColumnInfo(name = "ai_difficulty")
    val aiDifficulty: String?,
    @ColumnInfo(name = "seed_number")
    val seedNumber: Int,
    @ColumnInfo(name = "is_eliminated")
    val isEliminated: Boolean = false,
    @ColumnInfo(name = "losses_count")
    val lossesCount: Int = 0
)

@Entity(
    tableName = "tournament_rounds",
    primaryKeys = ["tournament_id", "bracket_type", "round_number"],
    foreignKeys = [
        ForeignKey(
            entity = TournamentEntity::class,
            parentColumns = ["tournament_id"],
            childColumns = ["tournament_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["tournament_id"])
    ]
)
data class TournamentRoundEntity(
    @ColumnInfo(name = "tournament_id")
    val tournamentId: String,
    @ColumnInfo(name = "bracket_type")
    val bracketType: String,
    @ColumnInfo(name = "round_number")
    val roundNumber: Int,
    @ColumnInfo(name = "name")
    val name: String,
    @ColumnInfo(name = "is_completed")
    val isCompleted: Boolean = false
)

@Entity(
    tableName = "tournament_matches",
    foreignKeys = [
        ForeignKey(
            entity = TournamentEntity::class,
            parentColumns = ["tournament_id"],
            childColumns = ["tournament_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["tournament_id"]),
        Index(value = ["tournament_id", "match_key"], unique = true),
        Index(value = ["linked_game_match_id"]),
        Index(value = ["status"])
    ]
)
data class TournamentMatchEntity(
    @PrimaryKey
    @ColumnInfo(name = "tournament_match_id")
    val tournamentMatchId: String,
    @ColumnInfo(name = "tournament_id")
    val tournamentId: String,
    @ColumnInfo(name = "match_key")
    val matchKey: String,
    @ColumnInfo(name = "bracket_type")
    val bracketType: String,
    @ColumnInfo(name = "round_number")
    val roundNumber: Int,
    @ColumnInfo(name = "match_order")
    val matchOrder: Int,
    @ColumnInfo(name = "participant_a_id")
    val participantAId: String?,
    @ColumnInfo(name = "participant_b_id")
    val participantBId: String?,
    @ColumnInfo(name = "status")
    val status: String,
    @ColumnInfo(name = "is_bye")
    val isBye: Boolean = false,
    @ColumnInfo(name = "winner_participant_id")
    val winnerParticipantId: String? = null,
    @ColumnInfo(name = "loser_participant_id")
    val loserParticipantId: String? = null,
    @ColumnInfo(name = "is_draw")
    val isDraw: Boolean = false,
    @ColumnInfo(name = "result_applied")
    val resultApplied: Boolean = false,
    @ColumnInfo(name = "linked_game_match_id")
    val linkedGameMatchId: String? = null,
    @ColumnInfo(name = "next_winner_match_key")
    val nextWinnerMatchKey: String? = null,
    @ColumnInfo(name = "next_winner_slot")
    val nextWinnerSlot: String? = null,
    @ColumnInfo(name = "next_loser_match_key")
    val nextLoserMatchKey: String? = null,
    @ColumnInfo(name = "next_loser_slot")
    val nextLoserSlot: String? = null,
    @ColumnInfo(name = "move_count")
    val moveCount: Int = 0,
    @ColumnInfo(name = "duration_ms")
    val durationMs: Long = 0L,
    @ColumnInfo(name = "summary_note")
    val summaryNote: String? = null,
    @ColumnInfo(name = "completed_at_epoch_ms")
    val completedAtEpochMs: Long? = null
)

@Entity(
    tableName = "tournament_standings",
    primaryKeys = ["tournament_id", "participant_id"],
    foreignKeys = [
        ForeignKey(
            entity = TournamentEntity::class,
            parentColumns = ["tournament_id"],
            childColumns = ["tournament_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["tournament_id"])
    ]
)
data class TournamentStandingEntity(
    @ColumnInfo(name = "tournament_id")
    val tournamentId: String,
    @ColumnInfo(name = "participant_id")
    val participantId: String,
    @ColumnInfo(name = "rank")
    val rank: Int,
    @ColumnInfo(name = "matches_played")
    val matchesPlayed: Int,
    @ColumnInfo(name = "wins")
    val wins: Int,
    @ColumnInfo(name = "draws")
    val draws: Int,
    @ColumnInfo(name = "losses")
    val losses: Int,
    @ColumnInfo(name = "points")
    val points: Int,
    @ColumnInfo(name = "win_percentage")
    val winPercentage: Float,
    @ColumnInfo(name = "tie_breaker_score")
    val tieBreakerScore: Int
)
