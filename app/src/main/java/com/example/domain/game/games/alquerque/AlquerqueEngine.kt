package com.example.domain.game.games.alquerque

import com.example.core.model.GameId
import com.example.domain.game.engine.EngineActionOutcome
import com.example.domain.game.engine.GameResult
import com.example.domain.game.engine.TraditionalGameEngine
import com.example.domain.game.engine.TraditionalMatchStatus
import com.example.domain.game.engine.TraditionalPlayerConfig
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AlquerqueEngine @Inject constructor() :
    TraditionalGameEngine<AlquerqueRuleset, AlquerqueGameState, AlquerqueMove> {

    override val gameId: GameId = GameId.ALQUERQUE
    override val engineVersion: String = "1.0.0"
    override val defaultRuleset: AlquerqueRuleset = AlquerqueRulesetCatalog.CLASSIC_MANDATORY_MULTI
    override val availableRulesets: List<AlquerqueRuleset> = AlquerqueRulesetCatalog.ALL_RULESETS

    override fun initializeMatch(
        matchId: String,
        ruleset: AlquerqueRuleset,
        players: List<TraditionalPlayerConfig>,
        nowEpochMs: Long
    ): AlquerqueGameState {
        require(players.size == 2) { "Alquerque requires 2 players." }
        val occupancy = buildMap {
            AlquerqueBoard.initialSeat0Nodes.forEach { put(it, 0) }
            AlquerqueBoard.initialSeat1Nodes.forEach { put(it, 1) }
        }
        val sig = buildSignature(occupancy, 0, null)
        return AlquerqueGameState(
            matchId = matchId,
            rulesetId = ruleset.rulesetId,
            engineVersion = ruleset.version,
            players = players,
            boardOccupancy = occupancy,
            capturedCounts = mapOf(0 to 0, 1 to 0),
            activeSeatIndex = 0,
            activeChainNodeId = null,
            moveCount = 0,
            turnNumber = 1,
            movesSinceCapture = 0,
            repetitionCounts = mapOf(sig to 1),
            matchStatus = TraditionalMatchStatus.IN_PROGRESS,
            createdAtEpochMs = nowEpochMs,
            updatedAtEpochMs = nowEpochMs
        )
    }

    fun getLegalJumpsForPiece(state: AlquerqueGameState, fromNodeId: String): List<AlquerqueJumpTriple> {
        val owner = state.boardOccupancy[fromNodeId] ?: return emptyList()
        if (owner != state.activeSeatIndex) return emptyList()
        val opponent = 1 - owner
        return AlquerqueBoard.getJumpsFrom(fromNodeId).filter { triple ->
            state.boardOccupancy[triple.overNodeId] == opponent &&
                !state.boardOccupancy.containsKey(triple.landingNodeId)
        }
    }

    fun hasAnyCaptureAvailable(state: AlquerqueGameState): Boolean {
        val chainNode = state.activeChainNodeId
        if (chainNode != null) {
            return getLegalJumpsForPiece(state, chainNode).isNotEmpty()
        }
        return state.boardOccupancy
            .filterValues { it == state.activeSeatIndex }
            .keys
            .any { getLegalJumpsForPiece(state, it).isNotEmpty() }
    }

    override fun getLegalActions(
        state: AlquerqueGameState,
        ruleset: AlquerqueRuleset
    ): List<AlquerqueMove> {
        if (state.matchStatus != TraditionalMatchStatus.IN_PROGRESS) return emptyList()
        val seat = state.activeSeatIndex
        val nextMoveNum = state.moveCount + 1

        val chainNode = state.activeChainNodeId
        if (chainNode != null) {
            return getLegalJumpsForPiece(state, chainNode).map { triple ->
                AlquerqueMove(
                    seatIndex = seat,
                    moveNumber = nextMoveNum,
                    turnNumber = state.turnNumber,
                    actionType = AlquerqueActionType.JUMP_CAPTURE,
                    fromNodeId = triple.fromNodeId,
                    toNodeId = triple.landingNodeId,
                    capturedNodeId = triple.overNodeId
                )
            }
        }

        val ownNodes = state.boardOccupancy.filterValues { it == seat }.keys.sorted()
        val jumps = ownNodes.flatMap { fromId ->
            getLegalJumpsForPiece(state, fromId).map { triple ->
                AlquerqueMove(
                    seatIndex = seat,
                    moveNumber = nextMoveNum,
                    turnNumber = state.turnNumber,
                    actionType = AlquerqueActionType.JUMP_CAPTURE,
                    fromNodeId = triple.fromNodeId,
                    toNodeId = triple.landingNodeId,
                    capturedNodeId = triple.overNodeId
                )
            }
        }
        if (ruleset.mandatoryCapture && jumps.isNotEmpty()) {
            return jumps
        }

        val steps = ownNodes.flatMap { fromId ->
            AlquerqueBoard.nodesById[fromId]?.connectedNodeIds.orEmpty()
                .filter { !state.boardOccupancy.containsKey(it) }
                .sorted()
                .map { toId ->
                    AlquerqueMove(
                        seatIndex = seat,
                        moveNumber = nextMoveNum,
                        turnNumber = state.turnNumber,
                        actionType = AlquerqueActionType.STEP,
                        fromNodeId = fromId,
                        toNodeId = toId
                    )
                }
        }
        return jumps + steps
    }

    override fun validateAction(
        state: AlquerqueGameState,
        action: AlquerqueMove,
        ruleset: AlquerqueRuleset
    ): String? {
        if (state.matchStatus != TraditionalMatchStatus.IN_PROGRESS) {
            return "Match is already completed."
        }
        if (action.moveNumber != state.moveCount + 1) {
            return "Stale or out-of-order move number."
        }
        if (action.seatIndex != state.activeSeatIndex) {
            return "Not this player's turn."
        }
        val fromId = action.fromNodeId ?: return "Select a piece first."
        if (state.boardOccupancy[fromId] != action.seatIndex) {
            return "Selected piece does not belong to the active player."
        }
        if (state.activeChainNodeId != null && fromId != state.activeChainNodeId) {
            return "Must continue multi-capture chain with the same piece at ${state.activeChainNodeId}."
        }
        if (!AlquerqueBoard.nodesById.containsKey(action.toNodeId)) {
            return "Invalid destination position."
        }
        if (state.boardOccupancy.containsKey(action.toNodeId)) {
            return "Destination intersection is already occupied."
        }

        return when (action.actionType) {
            AlquerqueActionType.STEP -> {
                if (state.activeChainNodeId != null) {
                    return "Cannot step during an active multi-capture sequence."
                }
                if (ruleset.mandatoryCapture && hasAnyCaptureAvailable(state)) {
                    return "Capture is mandatory—you must leap over an opponent stone."
                }
                val connected = AlquerqueBoard.nodesById[fromId]?.connectedNodeIds.orEmpty()
                if (action.toNodeId !in connected) {
                    return "Destination must be connected along a board line."
                }
                null
            }
            AlquerqueActionType.JUMP_CAPTURE -> {
                val triple = AlquerqueBoard.findJump(fromId, action.toNodeId)
                    ?: return "No legal straight-line jump between those intersections."
                if (state.boardOccupancy[triple.overNodeId] != 1 - action.seatIndex) {
                    return "No opponent stone at intermediate intersection to capture."
                }
                null
            }
            AlquerqueActionType.END_CHAIN -> "End chain is not applicable."
        }
    }

    override fun applyAction(
        state: AlquerqueGameState,
        action: AlquerqueMove,
        ruleset: AlquerqueRuleset,
        nowEpochMs: Long
    ): EngineActionOutcome<AlquerqueGameState> {
        val error = validateAction(state, action, ruleset)
        if (error != null) {
            return EngineActionOutcome.Failure("INVALID_ALQUERQUE_MOVE", error)
        }

        val occupancy = state.boardOccupancy.toMutableMap()
        val capturedMap = state.capturedCounts.toMutableMap()
        val fromId = action.fromNodeId!!
        var resolvedCapturedId: String? = null
        var nextMovesSinceCapture = state.movesSinceCapture

        occupancy.remove(fromId)
        occupancy[action.toNodeId] = action.seatIndex

        if (action.actionType == AlquerqueActionType.JUMP_CAPTURE) {
            val triple = AlquerqueBoard.findJump(fromId, action.toNodeId)!!
            occupancy.remove(triple.overNodeId)
            resolvedCapturedId = triple.overNodeId
            capturedMap[action.seatIndex] = (capturedMap[action.seatIndex] ?: 0) + 1
            nextMovesSinceCapture = 0
        } else {
            nextMovesSinceCapture += 1
        }

        val opponent = 1 - action.seatIndex
        val opponentRemaining = occupancy.count { it.value == opponent }
        val furtherJumps = if (
            action.actionType == AlquerqueActionType.JUMP_CAPTURE &&
            ruleset.multiCaptureEnabled &&
            opponentRemaining > 0
        ) {
            AlquerqueBoard.getJumpsFrom(action.toNodeId).filter { triple ->
                occupancy[triple.overNodeId] == opponent && !occupancy.containsKey(triple.landingNodeId)
            }
        } else {
            emptyList()
        }

        val continuesChain = furtherJumps.isNotEmpty()
        val nextSeat = if (continuesChain) action.seatIndex else opponent
        val nextChainNode = if (continuesChain) action.toNodeId else null
        val nextTurn = if (!continuesChain && nextSeat == 0) state.turnNumber + 1 else state.turnNumber

        val stampedMove = action.copy(
            capturedNodeId = resolvedCapturedId,
            timestampEpochMs = if (action.timestampEpochMs == 0L) nowEpochMs else action.timestampEpochMs
        )

        val repMap = state.repetitionCounts.toMutableMap()
        if (!continuesChain) {
            val sig = buildSignature(occupancy, nextSeat, null)
            repMap[sig] = (repMap[sig] ?: 0) + 1
        }

        val candidate = state.copy(
            boardOccupancy = occupancy.toMap(),
            capturedCounts = capturedMap.toMap(),
            activeSeatIndex = nextSeat,
            activeChainNodeId = nextChainNode,
            moveCount = state.moveCount + 1,
            turnNumber = nextTurn,
            movesSinceCapture = nextMovesSinceCapture,
            repetitionCounts = repMap.toMap(),
            moveHistory = state.moveHistory + stampedMove,
            lastMove = stampedMove,
            updatedAtEpochMs = nowEpochMs
        )

        val result = evaluateResult(candidate, ruleset)
        return EngineActionOutcome.Success(
            when (result) {
                is GameResult.Winner -> candidate.copy(
                    matchStatus = TraditionalMatchStatus.COMPLETED,
                    winnerSeatIndex = result.winningSeatIndex,
                    endReason = result.reason
                )
                is GameResult.Draw -> candidate.copy(
                    matchStatus = TraditionalMatchStatus.COMPLETED,
                    winnerSeatIndex = null,
                    endReason = result.reason
                )
                GameResult.InProgress -> candidate
            }
        )
    }

    override fun evaluateResult(
        state: AlquerqueGameState,
        ruleset: AlquerqueRuleset
    ): GameResult {
        val seat0Count = state.boardOccupancy.count { it.value == 0 }
        val seat1Count = state.boardOccupancy.count { it.value == 1 }

        if (seat0Count == 0) {
            return GameResult.Winner(1, state.players[1].displayName, "${state.players[0].displayName} lost all 12 stones.")
        }
        if (seat1Count == 0) {
            return GameResult.Winner(0, state.players[0].displayName, "${state.players[1].displayName} lost all 12 stones.")
        }

        if (getLegalActions(state, ruleset).isEmpty()) {
            val winnerSeat = 1 - state.activeSeatIndex
            return GameResult.Winner(
                winningSeatIndex = winnerSeat,
                winningPlayerId = state.players[winnerSeat].displayName,
                reason = "${state.players[state.activeSeatIndex].displayName} has no legal moves remaining."
            )
        }

        if (state.activeChainNodeId == null) {
            val sig = buildSignature(state.boardOccupancy, state.activeSeatIndex, null)
            if ((state.repetitionCounts[sig] ?: 0) >= ruleset.repetitionDrawThreshold) {
                return GameResult.Draw("Draw by ${ruleset.repetitionDrawThreshold}-fold board repetition.")
            }
            if (state.movesSinceCapture >= ruleset.noCaptureDrawLimit) {
                return GameResult.Draw("Draw after ${ruleset.noCaptureDrawLimit} moves without a capture.")
            }
        }
        return GameResult.InProgress
    }

    override fun reconstructFromMoves(
        matchId: String,
        ruleset: AlquerqueRuleset,
        players: List<TraditionalPlayerConfig>,
        moves: List<AlquerqueMove>,
        createdAtEpochMs: Long
    ): EngineActionOutcome<AlquerqueGameState> {
        var current = initializeMatch(matchId, ruleset, players, createdAtEpochMs)
        for (move in moves.sortedBy { it.moveNumber }) {
            when (val outcome = applyAction(current, move, ruleset, move.timestampEpochMs)) {
                is EngineActionOutcome.Success -> current = outcome.newState
                is EngineActionOutcome.Failure -> return outcome
            }
        }
        return EngineActionOutcome.Success(current)
    }

    private fun buildSignature(occupancy: Map<String, Int>, activeSeat: Int, chainNode: String?): String {
        val board = occupancy.entries.sortedBy { it.key }.joinToString(",") { "${it.key}:${it.value}" }
        return "$activeSeat|$chainNode|$board"
    }
}
