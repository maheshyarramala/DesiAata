package com.example.domain.game.games.chowkabara

import com.example.core.model.GameId
import com.example.domain.game.engine.GameMove
import com.example.domain.game.engine.GameState
import com.example.domain.game.engine.RulesetSpec
import com.example.domain.game.engine.TraditionalMatchStatus
import com.example.domain.game.engine.TraditionalPlayerConfig
import kotlinx.serialization.Serializable

@Serializable
enum class ChowkaBaraActionType {
    THROW_COWRIES,
    MOVE_TOKEN
}

@Serializable
data class ChowkaBaraRuleset(
    override val rulesetId: String,
    override val version: String,
    override val displayName: String,
    override val description: String,
    override val ruleHighlights: List<String>,
    val tokensPerPlayer: Int = 4,
    val startOnHomeSafeCell: Boolean = true,
    val entryRolls: Set<Int> = setOf(1, 2, 3, 4, 8),
    val bonusTurnRolls: Set<Int> = setOf(4, 8),
    val bonusTurnOnCapture: Boolean = true,
    val requireCaptureForInnerRing: Boolean = true,
    val allowOwnTokensSharing: Boolean = true,
    val exactFinishRequired: Boolean = true,
    val cowrieValueMap: Map<Int, Int> = mapOf(
        0 to 8,
        1 to 1,
        2 to 2,
        3 to 3,
        4 to 4
    )
) : RulesetSpec

object ChowkaBaraRulesetCatalog {
    val CLASSIC_5X5_CAPTURE_GATE = ChowkaBaraRuleset(
        rulesetId = "chowka_bara_5x5_classic",
        version = "1.0.0",
        displayName = "Mysore 5x5 Classic (Capture Gate)",
        description = "Traditional Karnataka 5x5 Chowka Bara with 4 cowries (0 up = Ashta 8, 4 up = Chowka 4). Pawns start in their home safe square, travel anti-clockwise outside, require 1 capture to unlock the clockwise inner ring, and finish exactly in the center.",
        ruleHighlights = listOf(
            "4 cowrie shells yield 1, 2, 3, 4 (Chowka), or 8 (Ashta — all mouths down).",
            "Throws of 4 (Chowka), 8 (Ashta), or capturing a rival grant a bonus throw.",
            "Outer 4 crossed mid-edge squares and central Mane are safe sanctuaries.",
            "Each player must capture at least 1 opponent pawn before entering the inner ring.",
            "Exact roll required to enter the central finishing square (step 24)."
        ),
        requireCaptureForInnerRing = true
    )

    val OPEN_SPIRAL_5X5 = ChowkaBaraRuleset(
        rulesetId = "chowka_bara_5x5_open",
        version = "1.0.0",
        displayName = "Open Spiral Variant (No Capture Gate)",
        description = "Accessible 5x5 Chowka Bara family rules where pawns may enter the inner spiral freely without needing a prior capture.",
        ruleHighlights = listOf(
            "Same 5x5 spiral path and 4-cowrie scoring (1, 2, 3, 4, 8).",
            "Inner spiral ring is open immediately without requiring a capture first.",
            "Safe sanctuaries protect all pawns; captures outside safe cells send rivals home."
        ),
        requireCaptureForInnerRing = false
    )

    val ALL_RULESETS = listOf(CLASSIC_5X5_CAPTURE_GATE, OPEN_SPIRAL_5X5)

    fun getById(rulesetId: String): ChowkaBaraRuleset =
        ALL_RULESETS.firstOrNull { it.rulesetId == rulesetId } ?: CLASSIC_5X5_CAPTURE_GATE
}

@Serializable
data class ChowkaBaraMove(
    override val seatIndex: Int,
    override val moveNumber: Int,
    val turnNumber: Int,
    val actionType: ChowkaBaraActionType,
    val cowrieShellsUp: List<Boolean> = emptyList(),
    val rolledValue: Int? = null,
    val tokenIndex: Int? = null,
    val fromStep: Int? = null,
    val toStep: Int? = null,
    val capturedTokens: List<Pair<Int, Int>> = emptyList(),
    val timestampEpochMs: Long = 0L
) : GameMove

@Serializable
data class ChowkaBaraGameState(
    val matchId: String,
    override val gameId: GameId = GameId.CHOWKA_BARA,
    override val engineVersion: String = "1.0.0",
    val rulesetId: String,
    val players: List<TraditionalPlayerConfig>,
    /** Map<SeatIndex, List<StepIndex>> where 0 = Home Safe Cell, 1..23 = track, 24 = Center Finish. */
    val tokenSteps: Map<Int, List<Int>>,
    val capturesBySeat: Map<Int, Int>,
    override val activeSeatIndex: Int = 0,
    val pendingRollValue: Int? = null,
    val lastCowrieShells: List<Boolean> = emptyList(),
    val lastRollValue: Int? = null,
    val pendingBonusThrow: Boolean = false,
    val statusMessage: String = "Cast the cowrie shells to begin.",
    override val moveCount: Int = 0,
    val turnNumber: Int = 1,
    val matchStatus: TraditionalMatchStatus = TraditionalMatchStatus.IN_PROGRESS,
    val winnerSeatIndex: Int? = null,
    val endReason: String? = null,
    val moveHistory: List<ChowkaBaraMove> = emptyList(),
    val lastMove: ChowkaBaraMove? = null,
    val createdAtEpochMs: Long = 0L,
    val updatedAtEpochMs: Long = 0L
) : GameState {
    override val isTerminal: Boolean
        get() = matchStatus == TraditionalMatchStatus.COMPLETED
}
