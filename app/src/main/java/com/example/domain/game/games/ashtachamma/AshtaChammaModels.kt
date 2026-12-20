package com.example.domain.game.games.ashtachamma

import com.example.core.model.GameId
import com.example.domain.game.engine.GameMove
import com.example.domain.game.engine.GameState
import com.example.domain.game.engine.RulesetSpec
import com.example.domain.game.engine.TraditionalMatchStatus
import com.example.domain.game.engine.TraditionalPlayerConfig
import kotlinx.serialization.Serializable

@Serializable
enum class AshtaChammaActionType {
    THROW_COWRIES,
    MOVE_TOKEN
}

@Serializable
data class AshtaChammaRuleset(
    override val rulesetId: String,
    override val version: String,
    override val displayName: String,
    override val description: String,
    override val ruleHighlights: List<String>,
    val boardDimension: Int = 5,
    val tokensPerPlayer: Int = 4,
    val requireEntryRoll: Boolean = true,
    val entryRolls: Set<Int> = setOf(1, 4, 8),
    val specialRepeatRolls: Set<Int> = setOf(4, 8),
    val maxConsecutiveSpecialThrows: Int = 3,
    val requiresCaptureForInnerRing: Boolean = true,
    val bonusThrowOnCapture: Boolean = true,
    val allowFriendlyStacking: Boolean = true,
    val exactFinishRequired: Boolean = true,
    val cowrieMapping: Map<Int, Int> = mapOf(0 to 8, 1 to 1, 2 to 2, 3 to 3, 4 to 4)
) : RulesetSpec

object AshtaChammaRulesetCatalog {
    val STANDARD_5X5 = AshtaChammaRuleset(
        rulesetId = "ashta_chamma_5x5_standard",
        version = "1.0.0",
        displayName = "Andhra 5x5 Standard (Entry + Capture Gate)",
        description = "Traditional Telugu Ashta Chamma with 4 cowries (4 = Chamma, 8 = Ashta). Pawns enter from reserve on 1, 4, or 8; special throws (4, 8) queue bonus rolls; and at least 1 capture unlocks the inner spiral.",
        ruleHighlights = listOf(
            "4 cowries yield 1, 2, 3, 4 (Chamma), or 8 (Ashta).",
            "Pawns enter onto your home sanctuary on rolling 1, 4, or 8.",
            "Rolling 4 or 8 lets you keep throwing immediately (up to 3 special throws) and spend queued rolls in any order.",
            "Capture at least 1 opponent pawn before advancing into the inner spiral.",
            "Safe crossed Chamma zones protect all tokens; captures outside safe zones grant a bonus throw."
        ),
        boardDimension = 5,
        requireEntryRoll = true,
        requiresCaptureForInnerRing = true
    )

    val ROYAL_7X7 = AshtaChammaRuleset(
        rulesetId = "ashta_chamma_7x7_royal",
        version = "1.0.0",
        displayName = "Royal 7x7 Three-Ring Courtyard",
        description = "Expanded 7x7 traditional Ashta Chamma board (49 squares) with 8 safe sanctuaries, multi-throw cowrie queues, and faster open-entry pawns.",
        ruleHighlights = listOf(
            "49-square 3-ring concentric spiral ending at center (3,3).",
            "8 marked safe sanctuaries across outer and middle rings.",
            "Pawns enter on 1, 4, or 8; 4/8 throws queue bonus cowrie casts.",
            "Requires 1 capture before entering the innermost 8-square ring."
        ),
        boardDimension = 7,
        requireEntryRoll = true,
        requiresCaptureForInnerRing = true
    )

    val ALL_RULESETS = listOf(STANDARD_5X5, ROYAL_7X7)

    fun getById(rulesetId: String): AshtaChammaRuleset =
        ALL_RULESETS.firstOrNull { it.rulesetId == rulesetId } ?: STANDARD_5X5
}

@Serializable
data class AshtaChammaMove(
    override val seatIndex: Int,
    override val moveNumber: Int,
    val turnNumber: Int,
    val actionType: AshtaChammaActionType,
    val cowrieShellsUp: List<Boolean> = emptyList(),
    val rolledValue: Int? = null,
    val rollQueueIndex: Int = 0,
    val tokenIndex: Int? = null,
    val fromStep: Int? = null,
    val toStep: Int? = null,
    val capturedTokens: List<Pair<Int, Int>> = emptyList(),
    val timestampEpochMs: Long = 0L
) : GameMove

@Serializable
data class AshtaChammaGameState(
    val matchId: String,
    override val gameId: GameId = GameId.ASHTA_CHAMMA,
    override val engineVersion: String = "1.0.0",
    val rulesetId: String,
    val boardDimension: Int,
    val players: List<TraditionalPlayerConfig>,
    /** -1 = off-board waiting for entry roll; 0..finishStep = track position. */
    val tokenSteps: Map<Int, List<Int>>,
    val capturesBySeat: Map<Int, Int>,
    override val activeSeatIndex: Int = 0,
    val pendingRollQueue: List<Int> = emptyList(),
    val selectedRollIndex: Int = 0,
    val isAwaitingThrow: Boolean = true,
    val consecutiveSpecialThrows: Int = 0,
    val lastCowrieShells: List<Boolean> = emptyList(),
    val lastRollValue: Int? = null,
    val statusMessage: String = "Throw cowries to begin.",
    override val moveCount: Int = 0,
    val turnNumber: Int = 1,
    val matchStatus: TraditionalMatchStatus = TraditionalMatchStatus.IN_PROGRESS,
    val winnerSeatIndex: Int? = null,
    val endReason: String? = null,
    val moveHistory: List<AshtaChammaMove> = emptyList(),
    val lastMove: AshtaChammaMove? = null,
    val createdAtEpochMs: Long = 0L,
    val updatedAtEpochMs: Long = 0L
) : GameState {
    override val isTerminal: Boolean
        get() = matchStatus == TraditionalMatchStatus.COMPLETED
}
