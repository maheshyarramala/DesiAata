package com.example.domain.game.games.pulimeka

import com.example.domain.game.games.pulimeka.ai.PuliMekaDifficulty
import kotlinx.serialization.Serializable

@Serializable
enum class PuliMekaPlayer(val displayName: String) {
    TIGER("Tigers"),
    GOAT("Goats");

    fun opponent(): PuliMekaPlayer = if (this == TIGER) GOAT else TIGER
}

@Serializable
enum class PuliMekaPieceType {
    TIGER,
    GOAT
}

@Serializable
enum class PuliMekaPhase {
    INITIALIZATION,
    GOAT_PLACEMENT,
    MOVEMENT,
    COMPLETED
}

@Serializable
enum class PuliMekaMatchStatus {
    NOT_STARTED,
    IN_PROGRESS,
    PAUSED,
    COMPLETED
}

@Serializable
enum class PuliMekaMoveType {
    PLACE_GOAT,
    MOVE,
    CAPTURE
}

@Serializable
data class PuliMekaRuleset(
    val rulesetId: String,
    val version: String,
    val displayName: String,
    val description: String,
    val topologyId: String,
    val startingTigerPositions: List<String>,
    val totalGoats: Int,
    val captureThreshold: Int,
    val tigersMoveDuringPlacement: Boolean,
    val tigersCaptureDuringPlacement: Boolean,
    val goatsMoveBeforePlacementComplete: Boolean,
    val goatsCanJump: Boolean,
    val startingPlayer: PuliMekaPlayer,
    val repetitionDrawEnabled: Boolean,
    val repetitionThreshold: Int,
    val maxMovesWithoutProgressLimit: Int?
) {
    init {
        require(rulesetId.isNotBlank()) { "Ruleset ID cannot be blank." }
        require(startingTigerPositions.size == 3) { "Standard Puli Meka requires 3 tigers." }
        require(totalGoats > 0) { "Total goats must be positive." }
        require(captureThreshold in 1..totalGoats) {
            "Capture threshold ($captureThreshold) must be between 1 and $totalGoats."
        }
        require(!repetitionDrawEnabled || repetitionThreshold >= 2) {
            "Repetition threshold must be >= 2 when repetition draw is enabled."
        }
    }
}

object PuliMekaRulesetCatalog {

    val CLASSIC_3_VS_15 = PuliMekaRuleset(
        rulesetId = "puli_meka_standard_3v15",
        version = "1.0.0",
        displayName = "Classic South Indian (3 vs 15)",
        description = "Official DesiAata ruleset: 3 Tigers start on Apex (N0) and upper ridge (R1_2, R1_3). Goats place first one per turn; Tigers may move or capture during placement. Tigers win at 5 captures; Goats win by blocking all Tigers.",
        topologyId = PuliMekaStandardBoard.TOPOLOGY_ID,
        startingTigerPositions = listOf("N0", "R1_2", "R1_3"),
        totalGoats = 15,
        captureThreshold = 5,
        tigersMoveDuringPlacement = true,
        tigersCaptureDuringPlacement = true,
        goatsMoveBeforePlacementComplete = false,
        goatsCanJump = false,
        startingPlayer = PuliMekaPlayer.GOAT,
        repetitionDrawEnabled = true,
        repetitionThreshold = 3,
        maxMovesWithoutProgressLimit = 60
    )

    val MARATHON_10_CAPTURE = PuliMekaRuleset(
        rulesetId = "puli_meka_marathon_10_capture",
        version = "1.0.0",
        displayName = "Deep Hunt Variant (10 Captures)",
        description = "Extended tactical variant where Tigers must capture 10 of 15 Goats to prevail, creating intense late-game encirclements.",
        topologyId = PuliMekaStandardBoard.TOPOLOGY_ID,
        startingTigerPositions = listOf("N0", "R1_2", "R1_3"),
        totalGoats = 15,
        captureThreshold = 10,
        tigersMoveDuringPlacement = true,
        tigersCaptureDuringPlacement = true,
        goatsMoveBeforePlacementComplete = false,
        goatsCanJump = false,
        startingPlayer = PuliMekaPlayer.GOAT,
        repetitionDrawEnabled = true,
        repetitionThreshold = 3,
        maxMovesWithoutProgressLimit = 80
    )

    val ALL_RULESETS: List<PuliMekaRuleset> = listOf(
        CLASSIC_3_VS_15,
        MARATHON_10_CAPTURE
    )

    fun getById(rulesetId: String): PuliMekaRuleset =
        ALL_RULESETS.firstOrNull { it.rulesetId == rulesetId } ?: CLASSIC_3_VS_15
}

@Serializable
data class PuliMekaMove(
    val moveNumber: Int,
    val turnNumber: Int,
    val player: PuliMekaPlayer,
    val pieceType: PuliMekaPieceType,
    val moveType: PuliMekaMoveType,
    val fromNodeId: String?,
    val toNodeId: String,
    val capturedNodeId: String? = null,
    val timestampEpochMs: Long = 0L
)

@Serializable
sealed interface PuliMekaWinner {
    @Serializable
    data class PlayerVictory(
        val winner: PuliMekaPlayer,
        val reason: String
    ) : PuliMekaWinner

    @Serializable
    data class Draw(val reason: String) : PuliMekaWinner
}

@Serializable
enum class PuliMekaMatchMode {
    HUMAN_VS_HUMAN,
    HUMAN_VS_AI
}

@Serializable
data class PuliMekaPlayerAssignment(
    val tigerPlayerName: String = "Player 1",
    val goatPlayerName: String = "Player 2",
    val tigerPlayerId: String? = null,
    val goatPlayerId: String? = null,
    val isPracticeMode: Boolean = false,
    val matchMode: PuliMekaMatchMode = PuliMekaMatchMode.HUMAN_VS_HUMAN,
    val humanRole: PuliMekaPlayer = PuliMekaPlayer.GOAT,
    val aiDifficulty: PuliMekaDifficulty? = null
) {
    val isAiMatch: Boolean
        get() = matchMode == PuliMekaMatchMode.HUMAN_VS_AI

    val aiRole: PuliMekaPlayer?
        get() = if (isAiMatch) humanRole.opponent() else null

    fun isAiTurn(player: PuliMekaPlayer): Boolean =
        isAiMatch && player == aiRole

    fun nameFor(role: PuliMekaPlayer): String =
        if (role == PuliMekaPlayer.TIGER) tigerPlayerName else goatPlayerName

    fun playerIdFor(role: PuliMekaPlayer): String? =
        if (role == PuliMekaPlayer.TIGER) tigerPlayerId else goatPlayerId
}

@Serializable
data class PuliMekaGameState(
    val matchId: String,
    val rulesetId: String,
    val rulesetVersion: String,
    val phase: PuliMekaPhase,
    val currentPlayer: PuliMekaPlayer,
    val boardOccupancy: Map<String, PuliMekaPieceType>,
    val tigerPositions: Set<String>,
    val goatPositions: Set<String>,
    val remainingGoatsToPlace: Int,
    val capturedGoatCount: Int,
    val moveCount: Int,
    val turnNumber: Int,
    val matchStatus: PuliMekaMatchStatus,
    val winner: PuliMekaWinner?,
    val moveHistory: List<PuliMekaMove>,
    val lastMove: PuliMekaMove?,
    val positionRepetitionCounts: Map<String, Int> = emptyMap(),
    val movesSinceProgress: Int = 0,
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long
)

@Serializable
enum class ValidationErrorCode {
    MATCH_NOT_ACTIVE,
    MATCH_ALREADY_COMPLETED,
    WRONG_PLAYER_TURN,
    INVALID_PHASE_FOR_ACTION,
    INVALID_NODE,
    DESTINATION_OCCUPIED,
    NO_PIECE_AT_SOURCE,
    WRONG_PIECE_OWNERSHIP,
    NODES_NOT_CONNECTED,
    NO_GOATS_REMAINING_TO_PLACE,
    INVALID_CAPTURE_TRIPLE,
    CAPTURE_NOT_ALLOWED_IN_PHASE,
    NO_OPPONENT_TO_CAPTURE,
    STALE_MOVE_NUMBER,
    DUPLICATE_MOVE
}

sealed interface PuliMekaActionResult {
    data class Success(val newState: PuliMekaGameState) : PuliMekaActionResult
    data class Failure(
        val errorCode: ValidationErrorCode,
        val message: String
    ) : PuliMekaActionResult
}
