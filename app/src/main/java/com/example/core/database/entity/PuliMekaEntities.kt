package com.example.core.database.entity

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

@Entity(tableName = "puli_meka_rulesets")
data class PuliMekaRulesetEntity(
    @PrimaryKey
    @ColumnInfo(name = "ruleset_id")
    val rulesetId: String,
    @ColumnInfo(name = "version")
    val version: String,
    @ColumnInfo(name = "display_name")
    val displayName: String,
    @ColumnInfo(name = "description")
    val description: String,
    @ColumnInfo(name = "topology_id")
    val topologyId: String,
    @ColumnInfo(name = "total_goats")
    val totalGoats: Int,
    @ColumnInfo(name = "capture_threshold")
    val captureThreshold: Int,
    @ColumnInfo(name = "serialized_ruleset_json")
    val serializedRulesetJson: String
)

@Entity(
    tableName = "puli_meka_matches",
    foreignKeys = [
        ForeignKey(
            entity = PuliMekaRulesetEntity::class,
            parentColumns = ["ruleset_id"],
            childColumns = ["ruleset_id"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [
        Index(value = ["ruleset_id"]),
        Index(value = ["match_status"]),
        Index(value = ["updated_at_epoch_ms"])
    ]
)
data class PuliMekaMatchEntity(
    @PrimaryKey
    @ColumnInfo(name = "match_id")
    val matchId: String,
    @ColumnInfo(name = "ruleset_id")
    val rulesetId: String,
    @ColumnInfo(name = "serialized_state_json")
    val serializedStateJson: String,
    @ColumnInfo(name = "tiger_player_name")
    val tigerPlayerName: String,
    @ColumnInfo(name = "goat_player_name")
    val goatPlayerName: String,
    @ColumnInfo(name = "is_practice_mode")
    val isPracticeMode: Boolean,
    @ColumnInfo(name = "current_turn")
    val currentTurn: String,
    @ColumnInfo(name = "current_phase")
    val currentPhase: String,
    @ColumnInfo(name = "capture_count")
    val captureCount: Int,
    @ColumnInfo(name = "move_count")
    val moveCount: Int,
    @ColumnInfo(name = "match_status")
    val matchStatus: String,
    @ColumnInfo(name = "winner_role")
    val winnerRole: String?,
    @ColumnInfo(name = "winner_reason")
    val winnerReason: String?,
    @ColumnInfo(name = "started_at_epoch_ms")
    val startedAtEpochMs: Long,
    @ColumnInfo(name = "updated_at_epoch_ms")
    val updatedAtEpochMs: Long,
    @ColumnInfo(name = "match_mode", defaultValue = "'HUMAN_VS_HUMAN'")
    val matchMode: String = "HUMAN_VS_HUMAN",
    @ColumnInfo(name = "human_role")
    val humanRole: String? = null,
    @ColumnInfo(name = "ai_difficulty")
    val aiDifficulty: String? = null
)

@Entity(
    tableName = "puli_meka_moves",
    foreignKeys = [
        ForeignKey(
            entity = PuliMekaMatchEntity::class,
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
data class PuliMekaMoveEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    val id: Long = 0L,
    @ColumnInfo(name = "match_id")
    val matchId: String,
    @ColumnInfo(name = "move_number")
    val moveNumber: Int,
    @ColumnInfo(name = "turn_number")
    val turnNumber: Int,
    @ColumnInfo(name = "player")
    val player: String,
    @ColumnInfo(name = "piece_type")
    val pieceType: String,
    @ColumnInfo(name = "move_type")
    val moveType: String,
    @ColumnInfo(name = "from_node_id")
    val fromNodeId: String?,
    @ColumnInfo(name = "to_node_id")
    val toNodeId: String,
    @ColumnInfo(name = "captured_node_id")
    val capturedNodeId: String?,
    @ColumnInfo(name = "timestamp_epoch_ms")
    val timestampEpochMs: Long
)

data class PuliMekaMatchWithMoves(
    @Embedded val match: PuliMekaMatchEntity,
    @Relation(
        parentColumn = "match_id",
        entityColumn = "match_id"
    )
    val moves: List<PuliMekaMoveEntity>
)
