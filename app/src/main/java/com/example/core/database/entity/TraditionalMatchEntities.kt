package com.example.core.database.entity

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

@Entity(
    tableName = "traditional_matches",
    indices = [
        Index(value = ["game_id"]),
        Index(value = ["match_status"]),
        Index(value = ["updated_at_epoch_ms"])
    ]
)
data class TraditionalMatchEntity(
    @PrimaryKey
    @ColumnInfo(name = "match_id")
    val matchId: String,
    @ColumnInfo(name = "game_id")
    val gameId: String,
    @ColumnInfo(name = "ruleset_id")
    val rulesetId: String,
    @ColumnInfo(name = "ruleset_version")
    val rulesetVersion: String,
    @ColumnInfo(name = "player_count")
    val playerCount: Int,
    @ColumnInfo(name = "serialized_players_json")
    val serializedPlayersJson: String,
    @ColumnInfo(name = "serialized_ruleset_json")
    val serializedRulesetJson: String,
    @ColumnInfo(name = "serialized_state_json")
    val serializedStateJson: String,
    @ColumnInfo(name = "is_practice_mode")
    val isPracticeMode: Boolean,
    @ColumnInfo(name = "match_mode", defaultValue = "'HUMAN_VS_HUMAN'")
    val matchMode: String = "HUMAN_VS_HUMAN",
    @ColumnInfo(name = "ai_difficulty")
    val aiDifficulty: String? = null,
    @ColumnInfo(name = "current_player_index")
    val currentPlayerIndex: Int,
    @ColumnInfo(name = "current_player_name")
    val currentPlayerName: String,
    @ColumnInfo(name = "current_phase")
    val currentPhase: String,
    @ColumnInfo(name = "last_roll_summary")
    val lastRollSummary: String? = null,
    @ColumnInfo(name = "move_count")
    val moveCount: Int,
    @ColumnInfo(name = "capture_count")
    val captureCount: Int,
    @ColumnInfo(name = "match_status")
    val matchStatus: String,
    @ColumnInfo(name = "winner_seat_index")
    val winnerSeatIndex: Int? = null,
    @ColumnInfo(name = "winner_name")
    val winnerName: String? = null,
    @ColumnInfo(name = "winner_reason")
    val winnerReason: String? = null,
    @ColumnInfo(name = "started_at_epoch_ms")
    val startedAtEpochMs: Long,
    @ColumnInfo(name = "updated_at_epoch_ms")
    val updatedAtEpochMs: Long,
    @ColumnInfo(name = "completed_at_epoch_ms")
    val completedAtEpochMs: Long? = null
)

@Entity(
    tableName = "traditional_moves",
    foreignKeys = [
        ForeignKey(
            entity = TraditionalMatchEntity::class,
            parentColumns = ["match_id"],
            childColumns = ["match_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["match_id"]),
        Index(value = ["match_id", "move_number"], unique = true)
    ]
)
data class TraditionalMoveEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    val id: Long = 0L,
    @ColumnInfo(name = "match_id")
    val matchId: String,
    @ColumnInfo(name = "move_number")
    val moveNumber: Int,
    @ColumnInfo(name = "turn_number")
    val turnNumber: Int,
    @ColumnInfo(name = "seat_index")
    val seatIndex: Int,
    @ColumnInfo(name = "player_name")
    val playerName: String,
    @ColumnInfo(name = "action_type")
    val actionType: String,
    @ColumnInfo(name = "action_summary")
    val actionSummary: String,
    @ColumnInfo(name = "roll_summary")
    val rollSummary: String? = null,
    @ColumnInfo(name = "serialized_move_json")
    val serializedMoveJson: String,
    @ColumnInfo(name = "timestamp_epoch_ms")
    val timestampEpochMs: Long
)

data class TraditionalMatchWithMoves(
    @Embedded val match: TraditionalMatchEntity,
    @Relation(
        parentColumn = "match_id",
        entityColumn = "match_id"
    )
    val moves: List<TraditionalMoveEntity>
)
