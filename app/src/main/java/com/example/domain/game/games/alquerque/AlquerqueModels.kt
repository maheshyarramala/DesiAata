package com.example.domain.game.games.alquerque

import com.example.core.model.GameId
import com.example.domain.game.engine.EngineActionOutcome
import com.example.domain.game.engine.GameMove
import com.example.domain.game.engine.GameState
import com.example.domain.game.engine.RulesetSpec
import com.example.domain.game.engine.TraditionalMatchStatus
import com.example.domain.game.engine.TraditionalPlayerConfig
import kotlinx.serialization.Serializable

@Serializable
enum class AlquerqueActionType {
    STEP,
    JUMP_CAPTURE,
    END_CHAIN
}

@Serializable
data class AlquerqueRuleset(
    override val rulesetId: String,
    override val version: String,
    override val displayName: String,
    override val description: String,
    override val ruleHighlights: List<String>,
    val mandatoryCapture: Boolean = true,
    val multiCaptureEnabled: Boolean = true,
    val repetitionDrawThreshold: Int = 3,
    val noCaptureDrawLimit: Int = 50
) : RulesetSpec

object AlquerqueRulesetCatalog {
    val CLASSIC_MANDATORY_MULTI = AlquerqueRuleset(
        rulesetId = "alquerque_5x5_12v12",
        version = "1.0.0",
        displayName = "Classic Alquerque (Mandatory Multi-Capture)",
        description = "Traditional 5x5 diagonal-grid capture duel. 12 stones per side face across the center point with mandatory captures and chained multi-jumps.",
        ruleHighlights = listOf(
            "12 stones per player start opposite each other; center intersection R2C2 starts empty.",
            "Move 1 step along any marked orthogonal or diagonal line.",
            "Captures are mandatory whenever any stone can leap over an adjacent rival onto an empty landing.",
            "Multi-capture chains continue immediately with the jumping stone until no further jumps exist."
        ),
        mandatoryCapture = true,
        multiCaptureEnabled = true
    )

    val CASUAL_SINGLE_JUMP = AlquerqueRuleset(
        rulesetId = "alquerque_casual_single_jump",
        version = "1.0.0",
        displayName = "Casual Single-Jump Variant",
        description = "Relaxed Alquerque variant where captures are optional (not forced) and each turn performs at most a single jump.",
        ruleHighlights = listOf(
            "Same 25-node Alquerque diagonal graph and 12 vs 12 starting layout.",
            "Captures are optional—choose between advancing safely or leaping an opponent.",
            "Turns end after a single jump without forced multi-capture chains."
        ),
        mandatoryCapture = false,
        multiCaptureEnabled = false
    )

    val ALL_RULESETS = listOf(CLASSIC_MANDATORY_MULTI, CASUAL_SINGLE_JUMP)

    fun getById(rulesetId: String): AlquerqueRuleset =
        ALL_RULESETS.firstOrNull { it.rulesetId == rulesetId } ?: CLASSIC_MANDATORY_MULTI
}

@Serializable
data class AlquerqueMove(
    override val seatIndex: Int,
    override val moveNumber: Int,
    val turnNumber: Int,
    val actionType: AlquerqueActionType,
    val fromNodeId: String? = null,
    val toNodeId: String,
    val capturedNodeId: String? = null,
    val timestampEpochMs: Long = 0L
) : GameMove

@Serializable
data class AlquerqueGameState(
    val matchId: String,
    override val gameId: GameId = GameId.ALQUERQUE,
    override val engineVersion: String = "1.0.0",
    val rulesetId: String,
    val players: List<TraditionalPlayerConfig>,
    val boardOccupancy: Map<String, Int>,
    val capturedCounts: Map<Int, Int>,
    override val activeSeatIndex: Int,
    val activeChainNodeId: String? = null,
    override val moveCount: Int = 0,
    val turnNumber: Int = 1,
    val movesSinceCapture: Int = 0,
    val repetitionCounts: Map<String, Int> = emptyMap(),
    val matchStatus: TraditionalMatchStatus = TraditionalMatchStatus.IN_PROGRESS,
    val winnerSeatIndex: Int? = null,
    val endReason: String? = null,
    val moveHistory: List<AlquerqueMove> = emptyList(),
    val lastMove: AlquerqueMove? = null,
    val createdAtEpochMs: Long = 0L,
    val updatedAtEpochMs: Long = 0L
) : GameState {
    override val isTerminal: Boolean
        get() = matchStatus == TraditionalMatchStatus.COMPLETED
}
