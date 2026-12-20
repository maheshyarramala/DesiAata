package com.example.domain.game

import com.example.core.model.GameId
import com.example.core.model.MatchMode
import com.example.domain.ai.AIDifficulty
import com.example.domain.game.engine.TraditionalMatchConfig
import com.example.domain.game.engine.TraditionalMatchStatus

data class TraditionalMoveRecord(
    val moveNumber: Int,
    val turnNumber: Int,
    val seatIndex: Int,
    val playerName: String,
    val actionType: String,
    val actionSummary: String,
    val rollSummary: String?,
    val serializedMoveJson: String,
    val timestampEpochMs: Long
)

data class TraditionalSavedMatch(
    val matchId: String,
    val gameId: GameId,
    val rulesetId: String,
    val rulesetVersion: String,
    val serializedRulesetJson: String,
    val serializedStateJson: String,
    val matchConfig: TraditionalMatchConfig,
    val matchMode: MatchMode,
    val aiDifficulty: AIDifficulty? = null,
    val currentPlayerIndex: Int,
    val currentPlayerName: String,
    val currentPhase: String,
    val lastRollSummary: String?,
    val moveCount: Int,
    val captureCount: Int,
    val matchStatus: TraditionalMatchStatus,
    val winnerSeatIndex: Int?,
    val winnerName: String?,
    val winnerReason: String?,
    val startedAtEpochMs: Long,
    val updatedAtEpochMs: Long,
    val completedAtEpochMs: Long?,
    val moves: List<TraditionalMoveRecord>
)

data class TraditionalGameStatsSummary(
    val gameId: GameId,
    val matchesPlayed: Int = 0,
    val humanVsHumanMatches: Int = 0,
    val humanVsAiMatches: Int = 0,
    val draws: Int = 0,
    val totalCaptures: Int = 0,
    val averageDurationMs: Long = 0L,
    val averageMovesPerMatch: Float = 0f,
    val recentCompletedMatches: List<TraditionalSavedMatch> = emptyList()
)
