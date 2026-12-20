package com.example.domain.game.games.pagade

import com.example.core.model.GameId
import com.example.domain.game.engine.GameMove
import com.example.domain.game.engine.GameState
import com.example.domain.game.engine.RulesetSpec
import com.example.domain.game.engine.TraditionalMatchStatus
import com.example.domain.game.engine.TraditionalPlayerConfig
import kotlinx.serialization.Serializable

@Serializable
enum class PagadeActionType {
    ROLL_STICK_DICE,
    MOVE_SINGLE_DIE,
    MOVE_COMBINED_DICE
}

@Serializable
data class PagadeRuleset(
    override val rulesetId: String,
    override val version: String,
    override val displayName: String,
    override val description: String,
    override val ruleHighlights: List<String>,
    val tokensPerPlayer: Int = 4,
    val stickDieFaces: List<Int> = listOf(1, 2, 3, 4),
    val entryDieValues: Set<Int> = setOf(1, 4),
    val firstPawnFreeEntry: Boolean = true,
    val allowCombinedDiceMove: Boolean = true,
    val jodiShieldEnabled: Boolean = true,
    val bonusRollOnDoubles: Boolean = true,
    val bonusRollOnCapture: Boolean = true,
    val exactFinishRequired: Boolean = true
) : RulesetSpec

object PagadeRulesetCatalog {
    val KARNATAKA_CLASSIC = PagadeRuleset(
        rulesetId = "pagade_stick_dice_classic",
        version = "1.0.0",
        displayName = "Karnataka Stick-Dice Pagade (Classic)",
        description = "Documented DesiAata Karnataka Pagade ruleset: roll two 4-sided stick dice (1–4) per turn, split dice across two pawns or combine them onto one, guard non-safe cells with a Jodi (2-pawn shield), and race clockwise around 8 Katte flower castles to the central Mane.",
        ruleHighlights = listOf(
            "Two 4-sided long stick dice (Paga) each roll 1, 2, 3, or 4.",
            "Split your two stick dice across two pawns OR combine them into a single sum move.",
            "First pawn enters freely; additional pawns require rolling a 1, a 4, or doubles.",
            "Pairing 2 friendly pawns on a non-safe cell forms a Jodi shield immune to single-pawn capture.",
            "Rolling doubles or capturing an enemy awards an extra stick-dice roll."
        ),
        firstPawnFreeEntry = true,
        jodiShieldEnabled = true
    )

    val MYSORE_OPEN_ENTRY = PagadeRuleset(
        rulesetId = "pagade_mysore_open",
        version = "1.0.0",
        displayName = "Mysore Courtyard Variant (Open Entry)",
        description = "Lively Mysore household variant where any stick-die value can deploy pawns from home while keeping Jodi shields and split-dice tactics.",
        ruleHighlights = listOf(
            "Any stick-die roll (1–4) can deploy a reserve pawn onto your starting square.",
            "Split or combine the two stick dice freely across pawns.",
            "Jodi shield protection and clockwise Katte castles remain active."
        ),
        entryDieValues = setOf(1, 2, 3, 4),
        firstPawnFreeEntry = true,
        jodiShieldEnabled = true
    )

    val ALL_RULESETS = listOf(KARNATAKA_CLASSIC, MYSORE_OPEN_ENTRY)

    fun getById(rulesetId: String): PagadeRuleset =
        ALL_RULESETS.firstOrNull { it.rulesetId == rulesetId } ?: KARNATAKA_CLASSIC
}

@Serializable
data class PagadeMove(
    override val seatIndex: Int,
    override val moveNumber: Int,
    val turnNumber: Int,
    val actionType: PagadeActionType,
    val stickDicePair: List<Int> = emptyList(),
    val stepValueUsed: Int? = null,
    val diceIndexUsed: Int? = null,
    val tokenIndex: Int? = null,
    val fromStep: Int? = null,
    val toStep: Int? = null,
    val capturedTokens: List<Pair<Int, Int>> = emptyList(),
    val timestampEpochMs: Long = 0L
) : GameMove

@Serializable
data class PagadeGameState(
    val matchId: String,
    override val gameId: GameId = GameId.PAGADE,
    override val engineVersion: String = "1.0.0",
    val rulesetId: String,
    val players: List<TraditionalPlayerConfig>,
    /** -1 = reserve; 0..74 = track; 75 = central Mane finish. */
    val tokenSteps: Map<Int, List<Int>>,
    val capturesBySeat: Map<Int, Int>,
    override val activeSeatIndex: Int = 0,
    val pendingDice: List<Int> = emptyList(),
    val selectedDieIndex: Int = 0,
    val useCombinedDice: Boolean = false,
    val lastDicePair: List<Int> = emptyList(),
    val pendingBonusRoll: Boolean = false,
    val statusMessage: String = "Roll the two stick dice (Paga) to begin.",
    override val moveCount: Int = 0,
    val turnNumber: Int = 1,
    val matchStatus: TraditionalMatchStatus = TraditionalMatchStatus.IN_PROGRESS,
    val winnerSeatIndex: Int? = null,
    val endReason: String? = null,
    val moveHistory: List<PagadeMove> = emptyList(),
    val lastMove: PagadeMove? = null,
    val createdAtEpochMs: Long = 0L,
    val updatedAtEpochMs: Long = 0L
) : GameState {
    override val isTerminal: Boolean
        get() = matchStatus == TraditionalMatchStatus.COMPLETED
}
