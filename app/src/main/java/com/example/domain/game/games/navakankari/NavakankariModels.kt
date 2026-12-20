package com.example.domain.game.games.navakankari

import com.example.domain.game.engine.GameMove
import com.example.domain.game.engine.GameState
import com.example.domain.game.engine.RulesetSpec
import com.example.domain.game.engine.TraditionalMatchStatus
import com.example.domain.game.engine.TraditionalPlayerConfig
import com.example.core.model.GameId
import kotlinx.serialization.Serializable

@Serializable
enum class NavakankariPhase {
    PLACEMENT,
    MOVEMENT,
    FLYING,
    COMPLETED
}

@Serializable
enum class NavakankariActionType {
    PLACE,
    MOVE,
    FLY,
    CAPTURE
}

@Serializable
data class NavakankariRuleset(
    override val rulesetId: String,
    override val version: String,
    override val displayName: String,
    override val description: String,
    override val ruleHighlights: List<String>,
    val piecesPerPlayer: Int = 9,
    val allowFlyingAtThree: Boolean = true,
    val canCaptureFromMillIfOtherExists: Boolean = false,
    val winThresholdPieces: Int = 2,
    val repetitionDrawThreshold: Int = 3,
    val noCaptureDrawLimit: Int = 50
) : RulesetSpec

object NavakankariRulesetCatalog {
    val CLASSIC_NINE_STONES = NavakankariRuleset(
        rulesetId = "navakankari_9_stones",
        version = "1.0.0",
        displayName = "Classic Navakankari (9 Stones + Flying)",
        description = "Traditional 24-point three-ring mill game. Place 9 stones, form lines of three (mills) to capture an unguarded opponent stone, slide along edges, and unlock Flying anywhere when reduced to 3 stones.",
        ruleHighlights = listOf(
            "9 stones per player on 24 connected intersections across 3 concentric squares.",
            "Forming a 3-in-a-row mill immediately lets you capture an opponent stone.",
            "Opponent stones inside a mill are protected unless no other stones exist.",
            "When reduced to 3 stones after placement, a player may fly to any empty point.",
            "Win by reducing opponent to 2 stones or blocking all legal moves."
        ),
        piecesPerPlayer = 9,
        allowFlyingAtThree = true,
        canCaptureFromMillIfOtherExists = false
    )

    val STRICT_NO_FLYING = NavakankariRuleset(
        rulesetId = "navakankari_no_flying",
        version = "1.0.0",
        displayName = "Temple Courtyard Variant (No Flying)",
        description = "Classic Navakankari alignment rules without 3-stone flying: every move after placement must follow the carved board edges.",
        ruleHighlights = listOf(
            "9 stones per player with edge-only movement for the entire match.",
            "3-stone Flying is disabled for stricter endgame positional play.",
            "Mills still protect pieces unless all opponent pieces are in mills."
        ),
        piecesPerPlayer = 9,
        allowFlyingAtThree = false,
        canCaptureFromMillIfOtherExists = false
    )

    val ALL_RULESETS = listOf(CLASSIC_NINE_STONES, STRICT_NO_FLYING)

    fun getById(rulesetId: String): NavakankariRuleset =
        ALL_RULESETS.firstOrNull { it.rulesetId == rulesetId } ?: CLASSIC_NINE_STONES
}

@Serializable
data class NavakankariMove(
    override val seatIndex: Int,
    override val moveNumber: Int,
    val turnNumber: Int,
    val actionType: NavakankariActionType,
    val fromNodeId: String? = null,
    val toNodeId: String,
    val formedMillLines: List<String> = emptyList(),
    val timestampEpochMs: Long = 0L
) : GameMove

@Serializable
data class NavakankariGameState(
    val matchId: String,
    override val gameId: GameId = GameId.NAVAKANKARI,
    override val engineVersion: String = "1.0.0",
    val rulesetId: String,
    val players: List<TraditionalPlayerConfig>,
    val boardOccupancy: Map<String, Int>,
    val piecesToPlace: Map<Int, Int>,
    val capturedCounts: Map<Int, Int>,
    val currentPhase: NavakankariPhase,
    override val activeSeatIndex: Int,
    val pendingCaptureBySeat: Int? = null,
    val lastFormedMills: List<List<String>> = emptyList(),
    override val moveCount: Int = 0,
    val turnNumber: Int = 1,
    val movesSinceCapture: Int = 0,
    val repetitionCounts: Map<String, Int> = emptyMap(),
    val matchStatus: TraditionalMatchStatus = TraditionalMatchStatus.IN_PROGRESS,
    val winnerSeatIndex: Int? = null,
    val endReason: String? = null,
    val moveHistory: List<NavakankariMove> = emptyList(),
    val lastMove: NavakankariMove? = null,
    val createdAtEpochMs: Long = 0L,
    val updatedAtEpochMs: Long = 0L
) : GameState {
    override val isTerminal: Boolean
        get() = matchStatus == TraditionalMatchStatus.COMPLETED
}
