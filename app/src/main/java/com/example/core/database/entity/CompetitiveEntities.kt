package com.example.core.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "challenge_instances",
    foreignKeys = [
        ForeignKey(
            entity = PlayerEntity::class,
            parentColumns = ["player_id"],
            childColumns = ["player_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["player_id"]),
        Index(value = ["period_key"]),
        Index(value = ["player_id", "period_key", "definition_id"], unique = true)
    ]
)
data class ChallengeInstanceEntity(
    @PrimaryKey
    @ColumnInfo(name = "challenge_id")
    val challengeId: String,
    @ColumnInfo(name = "definition_id")
    val definitionId: String,
    @ColumnInfo(name = "player_id")
    val playerId: String,
    @ColumnInfo(name = "period")
    val period: String,
    @ColumnInfo(name = "period_key")
    val periodKey: String,
    @ColumnInfo(name = "game_id")
    val gameId: String?,
    @ColumnInfo(name = "title")
    val title: String,
    @ColumnInfo(name = "description")
    val description: String,
    @ColumnInfo(name = "objective_type")
    val objectiveType: String,
    @ColumnInfo(name = "difficulty")
    val difficulty: String,
    @ColumnInfo(name = "ai_difficulty")
    val aiDifficulty: String?,
    @ColumnInfo(name = "played_role_tag")
    val playedRoleTag: String?,
    @ColumnInfo(name = "target_count")
    val targetCount: Int,
    @ColumnInfo(name = "current_progress")
    val currentProgress: Int,
    @ColumnInfo(name = "points_value")
    val pointsValue: Int,
    @ColumnInfo(name = "status")
    val status: String,
    @ColumnInfo(name = "reward_type")
    val rewardType: String,
    @ColumnInfo(name = "reward_key")
    val rewardKey: String,
    @ColumnInfo(name = "reward_label")
    val rewardLabel: String,
    @ColumnInfo(name = "reward_claimed")
    val rewardClaimed: Boolean = false,
    @ColumnInfo(name = "starts_at_epoch_ms")
    val startsAtEpochMs: Long,
    @ColumnInfo(name = "expires_at_epoch_ms")
    val expiresAtEpochMs: Long,
    @ColumnInfo(name = "completed_at_epoch_ms")
    val completedAtEpochMs: Long? = null,
    @ColumnInfo(name = "created_at_epoch_ms")
    val createdAtEpochMs: Long
)

@Entity(
    tableName = "challenge_rewards",
    foreignKeys = [
        ForeignKey(
            entity = PlayerEntity::class,
            parentColumns = ["player_id"],
            childColumns = ["player_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["player_id"]),
        Index(value = ["player_id", "challenge_id"], unique = true),
        Index(value = ["player_id", "reward_type", "reward_key"])
    ]
)
data class ChallengeRewardEntity(
    @PrimaryKey
    @ColumnInfo(name = "reward_id")
    val rewardId: String,
    @ColumnInfo(name = "player_id")
    val playerId: String,
    @ColumnInfo(name = "challenge_id")
    val challengeId: String,
    @ColumnInfo(name = "reward_type")
    val rewardType: String,
    @ColumnInfo(name = "reward_key")
    val rewardKey: String,
    @ColumnInfo(name = "reward_label")
    val rewardLabel: String,
    @ColumnInfo(name = "points_awarded")
    val pointsAwarded: Int,
    @ColumnInfo(name = "claimed_at_epoch_ms")
    val claimedAtEpochMs: Long
)

@Entity(
    tableName = "series",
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
        Index(value = ["updated_at_epoch_ms"])
    ]
)
data class SeriesEntity(
    @PrimaryKey
    @ColumnInfo(name = "series_id")
    val seriesId: String,
    @ColumnInfo(name = "title")
    val title: String,
    @ColumnInfo(name = "game_id")
    val gameId: String,
    @ColumnInfo(name = "ruleset_id")
    val rulesetId: String,
    @ColumnInfo(name = "best_of")
    val bestOf: Int,
    @ColumnInfo(name = "match_mode")
    val matchMode: String,
    @ColumnInfo(name = "ai_difficulty")
    val aiDifficulty: String?,
    @ColumnInfo(name = "player_a_id")
    val playerAId: String?,
    @ColumnInfo(name = "player_a_name")
    val playerAName: String,
    @ColumnInfo(name = "player_b_id")
    val playerBId: String?,
    @ColumnInfo(name = "player_b_name")
    val playerBName: String,
    @ColumnInfo(name = "player_b_is_ai")
    val playerBIsAi: Boolean,
    @ColumnInfo(name = "player_a_wins")
    val playerAWins: Int = 0,
    @ColumnInfo(name = "player_b_wins")
    val playerBWins: Int = 0,
    @ColumnInfo(name = "draws")
    val draws: Int = 0,
    @ColumnInfo(name = "status")
    val status: String,
    @ColumnInfo(name = "winner_slot")
    val winnerSlot: String? = null,
    @ColumnInfo(name = "winner_name")
    val winnerName: String? = null,
    @ColumnInfo(name = "created_at_epoch_ms")
    val createdAtEpochMs: Long,
    @ColumnInfo(name = "updated_at_epoch_ms")
    val updatedAtEpochMs: Long,
    @ColumnInfo(name = "completed_at_epoch_ms")
    val completedAtEpochMs: Long? = null
)

@Entity(
    tableName = "series_matches",
    foreignKeys = [
        ForeignKey(
            entity = SeriesEntity::class,
            parentColumns = ["series_id"],
            childColumns = ["series_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["series_id"]),
        Index(value = ["series_id", "linked_game_match_id"], unique = true)
    ]
)
data class SeriesMatchEntity(
    @PrimaryKey
    @ColumnInfo(name = "series_match_id")
    val seriesMatchId: String,
    @ColumnInfo(name = "series_id")
    val seriesId: String,
    @ColumnInfo(name = "game_number")
    val gameNumber: Int,
    @ColumnInfo(name = "linked_game_match_id")
    val linkedGameMatchId: String,
    @ColumnInfo(name = "winner_slot")
    val winnerSlot: String?,
    @ColumnInfo(name = "is_draw")
    val isDraw: Boolean,
    @ColumnInfo(name = "move_count")
    val moveCount: Int,
    @ColumnInfo(name = "completed_at_epoch_ms")
    val completedAtEpochMs: Long
)

@Entity(
    tableName = "competitive_match_links",
    indices = [
        Index(value = ["tournament_match_id"]),
        Index(value = ["series_id"]),
        Index(value = ["challenge_id"])
    ]
)
data class CompetitiveMatchLinkEntity(
    @PrimaryKey
    @ColumnInfo(name = "game_match_id")
    val gameMatchId: String,
    @ColumnInfo(name = "game_id")
    val gameId: String,
    @ColumnInfo(name = "link_type")
    val linkType: String,
    @ColumnInfo(name = "tournament_id")
    val tournamentId: String? = null,
    @ColumnInfo(name = "tournament_match_id")
    val tournamentMatchId: String? = null,
    @ColumnInfo(name = "participant_a_slot_name")
    val participantASlotName: String? = null,
    @ColumnInfo(name = "participant_b_slot_name")
    val participantBSlotName: String? = null,
    @ColumnInfo(name = "series_id")
    val seriesId: String? = null,
    @ColumnInfo(name = "challenge_id")
    val challengeId: String? = null,
    @ColumnInfo(name = "result_processed")
    val resultProcessed: Boolean = false,
    @ColumnInfo(name = "created_at_epoch_ms")
    val createdAtEpochMs: Long
)
