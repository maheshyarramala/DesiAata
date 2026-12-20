package com.example.domain.game.games.snakesandladders

import com.example.core.model.GameId
import com.example.domain.game.engine.GameMove
import com.example.domain.game.engine.GameState
import com.example.domain.game.engine.RulesetSpec
import com.example.domain.game.engine.TraditionalMatchStatus
import com.example.domain.game.engine.TraditionalPlayerConfig
import kotlinx.serialization.Serializable

@Serializable
enum class SnakesTransitionType {
    NONE,
    LADDER,
    SNAKE,
    OVERSHOOT_STAY,
    OVERSHOOT_BOUNCE,
    THREE_SIXES_FORFEIT
}

@Serializable
data class SnakesAndLaddersRuleset(
    override val rulesetId: String,
    override val version: String,
    override val displayName: String,
    override val description: String,
    override val ruleHighlights: List<String>,
    val boardConfigId: String,
    val rows: Int = 10,
    val cols: Int = 10,
    val finishSquare: Int = 100,
    val exactFinishRequired: Boolean = true,
    val bounceBackOnOvershoot: Boolean = false,
    val extraTurnOnSix: Boolean = true,
    val maxConsecutiveSixes: Int = 3,
    val rollOneRequiredToEnter: Boolean = false
) : RulesetSpec

object SnakesAndLaddersRulesetCatalog {
    val CLASSIC_PARAMAPADA_100 = SnakesAndLaddersRuleset(
        rulesetId = "paramapada_sopanam_100",
        version = "1.0.0",
        displayName = "Paramapada Sopanam (100 Squares)",
        description = "Traditional 10x10 Indian Paramapada Sopanam board featuring Ladders of Virtue and Serpents of Setback, exact finish on 100, and bonus turns on rolling 6.",
        ruleHighlights = listOf(
            "10x10 alternating boustrophedon numbering (1 at bottom-left, 100 at top-left).",
            "8 Ladders of Virtue elevate pawns; 8 Serpents pull pawns downward.",
            "Rolling a 6 grants an extra roll (3 consecutive sixes forfeit the turn).",
            "Exact roll required to reach square 100 (overshooting stays in place)."
        ),
        boardConfigId = "board_paramapada_100",
        rows = 10,
        cols = 10,
        finishSquare = 100,
        exactFinishRequired = true,
        bounceBackOnOvershoot = false,
        extraTurnOnSix = true,
        maxConsecutiveSixes = 3
    )

    val QUICK_TEMPLE_64_BOUNCE = SnakesAndLaddersRuleset(
        rulesetId = "paramapada_64_bounce",
        version = "1.0.0",
        displayName = "Quick 64-Square Board (Bounce Back)",
        description = "Brisk 8x8 courtyard Paramapada variant where overshooting square 64 bounces backward off the finish line.",
        ruleHighlights = listOf(
            "Compact 8x8 (64-square) boustrophedon board for faster family matches.",
            "Overshooting square 64 bounces backward by the remaining steps.",
            "Extra roll on 6 (capped at 3 consecutive sixes)."
        ),
        boardConfigId = "board_paramapada_64",
        rows = 8,
        cols = 8,
        finishSquare = 64,
        exactFinishRequired = true,
        bounceBackOnOvershoot = true,
        extraTurnOnSix = true,
        maxConsecutiveSixes = 3
    )

    val ALL_RULESETS = listOf(CLASSIC_PARAMAPADA_100, QUICK_TEMPLE_64_BOUNCE)

    fun getById(rulesetId: String): SnakesAndLaddersRuleset =
        ALL_RULESETS.firstOrNull { it.rulesetId == rulesetId } ?: CLASSIC_PARAMAPADA_100
}

@Serializable
data class SnakesAndLaddersMove(
    override val seatIndex: Int,
    override val moveNumber: Int,
    val turnNumber: Int,
    val diceValue: Int,
    val fromSquare: Int,
    val intermediateSquare: Int,
    val toSquare: Int,
    val transitionType: SnakesTransitionType,
    val transitionLabel: String? = null,
    val grantsExtraTurn: Boolean = false,
    val timestampEpochMs: Long = 0L
) : GameMove

@Serializable
data class SnakesAndLaddersGameState(
    val matchId: String,
    override val gameId: GameId = GameId.SNAKES_AND_LADDERS,
    override val engineVersion: String = "1.0.0",
    val rulesetId: String,
    val players: List<TraditionalPlayerConfig>,
    val playerPositions: Map<Int, Int>,
    override val activeSeatIndex: Int = 0,
    val consecutiveSixes: Int = 0,
    val lastDiceValue: Int? = null,
    val lastOutcomeMessage: String? = null,
    override val moveCount: Int = 0,
    val turnNumber: Int = 1,
    val matchStatus: TraditionalMatchStatus = TraditionalMatchStatus.IN_PROGRESS,
    val winnerSeatIndex: Int? = null,
    val endReason: String? = null,
    val moveHistory: List<SnakesAndLaddersMove> = emptyList(),
    val lastMove: SnakesAndLaddersMove? = null,
    val createdAtEpochMs: Long = 0L,
    val updatedAtEpochMs: Long = 0L
) : GameState {
    override val isTerminal: Boolean
        get() = matchStatus == TraditionalMatchStatus.COMPLETED
}
