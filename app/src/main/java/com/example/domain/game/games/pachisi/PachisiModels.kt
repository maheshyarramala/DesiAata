package com.example.domain.game.games.pachisi

import com.example.core.model.GameId
import com.example.domain.game.engine.GameMove
import com.example.domain.game.engine.GameState
import com.example.domain.game.engine.RulesetSpec
import com.example.domain.game.engine.TraditionalMatchStatus
import com.example.domain.game.engine.TraditionalPlayerConfig
import kotlinx.serialization.Serializable

@Serializable
enum class PachisiActionType {
    THROW_COWRIES,
    MOVE_TOKEN,
    PASS_TURN
}

@Serializable
data class PachisiRuleset(
    override val rulesetId: String,
    override val version: String,
    override val displayName: String,
    override val description: String,
    override val ruleHighlights: List<String>,
    val tokensPerPlayer: Int = 4,
    val cowrieCount: Int = 6,
    val graceThrows: Set<Int> = setOf(6, 10, 25),
    val firstTokenFreeEntry: Boolean = true,
    val bonusThrowOnGrace: Boolean = true,
    val bonusThrowOnCapture: Boolean = true,
    val allowVoluntaryPass: Boolean = true,
    val exactFinishRequired: Boolean = true,
    val teamPartnershipEnabled: Boolean = false,
    val cowrieValueMap: Map<Int, Int> = mapOf(
        0 to 25, // Pachis!
        1 to 10, // Dus!
        2 to 2,
        3 to 3,
        4 to 4,
        5 to 5,
        6 to 6   // Chhakka!
    )
) : RulesetSpec

object PachisiRulesetCatalog {
    val ROYAL_CROSS_SOLO = PachisiRuleset(
        rulesetId = "pachisi_royal_cross",
        version = "1.0.0",
        displayName = "Royal 6-Cowrie Pachisi (Solo 2–4P)",
        description = "Authentic Indian Pachisi on a 4-arm Charkoni cross—NOT Ludo. Uses 6 cowries (yielding 2, 3, 4, 5, 6, 10 Dus, and 25 Pachis), 12 embroidered castle safe squares, Charkoni descent & counter-clockwise circuit, and voluntary Pass.",
        ruleHighlights = listOf(
            "6 cowrie shells score 2–6, 10 (Dus), or 25 (Pachis — 0 mouths up).",
            "Grace throws (6, 10, 25) unlock new pawns after the first free pawn and grant an extra throw.",
            "Pawns descend down their center lane, circle all 4 arms counter-clockwise, then ascend home to the Charkoni.",
            "12 marked Chira castles shield pawns from capture; captures grant an extra throw.",
            "Players may voluntarily Pass a throw in strategic endgame positions."
        ),
        teamPartnershipEnabled = false
    )

    val ROYAL_COURT_PARTNERSHIP = PachisiRuleset(
        rulesetId = "pachisi_royal_teams",
        version = "1.0.0",
        displayName = "Royal Court Partnership (2v2 Teams)",
        description = "Classic 4-player royal court rules where opposite seats (North+South vs East+West) partner together; allies never capture each other and both partners must finish in the Charkoni to win.",
        ruleHighlights = listOf(
            "Best with 4 players: Opposite players form Team A (Seats 1 & 3) vs Team B (Seats 2 & 4).",
            "Teammates cannot capture each other on any square.",
            "A team wins once all 8 combined pawns reach the central Charkoni."
        ),
        teamPartnershipEnabled = true
    )

    val ALL_RULESETS = listOf(ROYAL_CROSS_SOLO, ROYAL_COURT_PARTNERSHIP)

    fun getById(rulesetId: String): PachisiRuleset =
        ALL_RULESETS.firstOrNull { it.rulesetId == rulesetId } ?: ROYAL_CROSS_SOLO
}

@Serializable
data class PachisiMove(
    override val seatIndex: Int,
    override val moveNumber: Int,
    val turnNumber: Int,
    val actionType: PachisiActionType,
    val cowrieShellsUp: List<Boolean> = emptyList(),
    val rolledValue: Int? = null,
    val tokenIndex: Int? = null,
    val fromStep: Int? = null,
    val toStep: Int? = null,
    val capturedTokens: List<Pair<Int, Int>> = emptyList(),
    val timestampEpochMs: Long = 0L
) : GameMove

@Serializable
data class PachisiGameState(
    val matchId: String,
    override val gameId: GameId = GameId.PACHISI,
    override val engineVersion: String = "1.0.0",
    val rulesetId: String,
    val players: List<TraditionalPlayerConfig>,
    /** -1 = in central Charkoni reserve; 0..82 = track; 83 = finished in Charkoni. */
    val tokenSteps: Map<Int, List<Int>>,
    val capturesBySeat: Map<Int, Int>,
    override val activeSeatIndex: Int = 0,
    val pendingRollValue: Int? = null,
    val lastCowrieShells: List<Boolean> = emptyList(),
    val lastRollValue: Int? = null,
    val pendingBonusThrow: Boolean = false,
    val statusMessage: String = "Cast 6 cowries to begin Pachisi.",
    override val moveCount: Int = 0,
    val turnNumber: Int = 1,
    val matchStatus: TraditionalMatchStatus = TraditionalMatchStatus.IN_PROGRESS,
    val winnerSeatIndex: Int? = null,
    val endReason: String? = null,
    val moveHistory: List<PachisiMove> = emptyList(),
    val lastMove: PachisiMove? = null,
    val createdAtEpochMs: Long = 0L,
    val updatedAtEpochMs: Long = 0L
) : GameState {
    override val isTerminal: Boolean
        get() = matchStatus == TraditionalMatchStatus.COMPLETED
}
