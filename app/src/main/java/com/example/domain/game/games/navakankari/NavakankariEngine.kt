package com.example.domain.game.games.navakankari

import com.example.core.model.GameId
import com.example.domain.game.engine.EngineActionOutcome
import com.example.domain.game.engine.GameResult
import com.example.domain.game.engine.TraditionalGameEngine
import com.example.domain.game.engine.TraditionalMatchStatus
import com.example.domain.game.engine.TraditionalPlayerConfig
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NavakankariEngine @Inject constructor() :
    TraditionalGameEngine<NavakankariRuleset, NavakankariGameState, NavakankariMove> {

    override val gameId: GameId = GameId.NAVAKANKARI
    override val engineVersion: String = "1.0.0"
    override val defaultRuleset: NavakankariRuleset = NavakankariRulesetCatalog.CLASSIC_NINE_STONES
    override val availableRulesets: List<NavakankariRuleset> = NavakankariRulesetCatalog.ALL_RULESETS

    override fun initializeMatch(
        matchId: String,
        ruleset: NavakankariRuleset,
        players: List<TraditionalPlayerConfig>,
        nowEpochMs: Long
    ): NavakankariGameState {
        require(players.size == 2) { "Navakankari requires exactly 2 players." }
        return NavakankariGameState(
            matchId = matchId,
            rulesetId = ruleset.rulesetId,
            engineVersion = ruleset.version,
            players = players,
            boardOccupancy = emptyMap(),
            piecesToPlace = mapOf(0 to ruleset.piecesPerPlayer, 1 to ruleset.piecesPerPlayer),
            capturedCounts = mapOf(0 to 0, 1 to 0),
            currentPhase = NavakankariPhase.PLACEMENT,
            activeSeatIndex = 0,
            pendingCaptureBySeat = null,
            moveCount = 0,
            turnNumber = 1,
            movesSinceCapture = 0,
            repetitionCounts = emptyMap(),
            matchStatus = TraditionalMatchStatus.IN_PROGRESS,
            createdAtEpochMs = nowEpochMs,
            updatedAtEpochMs = nowEpochMs
        )
    }

    fun isNodeInMill(boardOccupancy: Map<String, Int>, nodeId: String, seatIndex: Int): Boolean {
        if (boardOccupancy[nodeId] != seatIndex) return false
        return NavakankariBoard.getMillsContaining(nodeId).any { mill ->
            mill.nodeSet.all { boardOccupancy[it] == seatIndex }
        }
    }

    fun getCapturableOpponentNodes(
        state: NavakankariGameState,
        capturingSeat: Int,
        ruleset: NavakankariRuleset
    ): List<String> {
        val opponentSeat = 1 - capturingSeat
        val opponentNodes = state.boardOccupancy.filterValues { it == opponentSeat }.keys.sorted()
        if (opponentNodes.isEmpty()) return emptyList()
        if (ruleset.canCaptureFromMillIfOtherExists) return opponentNodes
        val outsideMills = opponentNodes.filter { !isNodeInMill(state.boardOccupancy, it, opponentSeat) }
        return outsideMills.ifEmpty { opponentNodes }
    }

    override fun getLegalActions(
        state: NavakankariGameState,
        ruleset: NavakankariRuleset
    ): List<NavakankariMove> {
        if (state.matchStatus != TraditionalMatchStatus.IN_PROGRESS || state.currentPhase == NavakankariPhase.COMPLETED) {
            return emptyList()
        }
        val nextMoveNum = state.moveCount + 1
        val seat = state.activeSeatIndex

        if (state.pendingCaptureBySeat != null) {
            if (state.pendingCaptureBySeat != seat) return emptyList()
            return getCapturableOpponentNodes(state, seat, ruleset).map { target ->
                NavakankariMove(
                    seatIndex = seat,
                    moveNumber = nextMoveNum,
                    turnNumber = state.turnNumber,
                    actionType = NavakankariActionType.CAPTURE,
                    toNodeId = target
                )
            }
        }

        val toPlace = state.piecesToPlace[seat] ?: 0
        if (toPlace > 0) {
            return NavakankariBoard.nodes
                .filter { !state.boardOccupancy.containsKey(it.id) }
                .map { node ->
                    NavakankariMove(
                        seatIndex = seat,
                        moveNumber = nextMoveNum,
                        turnNumber = state.turnNumber,
                        actionType = NavakankariActionType.PLACE,
                        toNodeId = node.id
                    )
                }
        }

        val playerNodes = state.boardOccupancy.filterValues { it == seat }.keys.sorted()
        val canFly = ruleset.allowFlyingAtThree && playerNodes.size == 3
        val emptyNodes = NavakankariBoard.nodes.map { it.id }.filter { !state.boardOccupancy.containsKey(it) }

        return if (canFly) {
            playerNodes.flatMap { fromId ->
                emptyNodes.map { toId ->
                    NavakankariMove(
                        seatIndex = seat,
                        moveNumber = nextMoveNum,
                        turnNumber = state.turnNumber,
                        actionType = NavakankariActionType.FLY,
                        fromNodeId = fromId,
                        toNodeId = toId
                    )
                }
            }
        } else {
            playerNodes.flatMap { fromId ->
                val neighbors = NavakankariBoard.nodesById[fromId]?.adjacentNodeIds.orEmpty()
                neighbors.filter { !state.boardOccupancy.containsKey(it) }.sorted().map { toId ->
                    NavakankariMove(
                        seatIndex = seat,
                        moveNumber = nextMoveNum,
                        turnNumber = state.turnNumber,
                        actionType = NavakankariActionType.MOVE,
                        fromNodeId = fromId,
                        toNodeId = toId
                    )
                }
            }
        }
    }

    override fun validateAction(
        state: NavakankariGameState,
        action: NavakankariMove,
        ruleset: NavakankariRuleset
    ): String? {
        if (state.matchStatus != TraditionalMatchStatus.IN_PROGRESS || state.currentPhase == NavakankariPhase.COMPLETED) {
            return "Match is not active."
        }
        if (action.moveNumber != state.moveCount + 1) {
            return "Stale or out-of-order move number."
        }
        if (action.seatIndex != state.activeSeatIndex) {
            return "Not this player's turn."
        }
        if (!NavakankariBoard.nodesById.containsKey(action.toNodeId)) {
            return "Invalid destination node."
        }
        val pendingCap = state.pendingCaptureBySeat
        if (pendingCap != null) {
            if (action.actionType != NavakankariActionType.CAPTURE) {
                return "You formed a mill—select an opponent stone to capture first."
            }
            val capturable = getCapturableOpponentNodes(state, action.seatIndex, ruleset)
            if (action.toNodeId !in capturable) {
                return if (state.boardOccupancy[action.toNodeId] == 1 - action.seatIndex) {
                    "Stones inside a mill cannot be captured while unguarded stones remain."
                } else {
                    "Select an opponent's stone to capture."
                }
            }
            return null
        }

        if (action.actionType == NavakankariActionType.CAPTURE) {
            return "No capture is currently pending."
        }

        val toPlace = state.piecesToPlace[action.seatIndex] ?: 0
        return when (action.actionType) {
            NavakankariActionType.PLACE -> {
                if (toPlace <= 0) return "All stones have already been placed."
                if (state.boardOccupancy.containsKey(action.toNodeId)) return "Intersection is already occupied."
                null
            }
            NavakankariActionType.MOVE, NavakankariActionType.FLY -> {
                if (toPlace > 0) return "Place all stones before moving."
                val fromId = action.fromNodeId ?: return "Select a stone to move."
                if (state.boardOccupancy[fromId] != action.seatIndex) return "Selected stone does not belong to you."
                if (state.boardOccupancy.containsKey(action.toNodeId)) return "Destination intersection is occupied."
                val ownCount = state.boardOccupancy.count { it.value == action.seatIndex }
                val flyingAllowed = ruleset.allowFlyingAtThree && ownCount == 3
                if (action.actionType == NavakankariActionType.FLY && !flyingAllowed) {
                    return "Flying is only permitted when reduced to 3 stones."
                }
                if (!flyingAllowed) {
                    val adjacent = NavakankariBoard.nodesById[fromId]?.adjacentNodeIds.orEmpty()
                    if (action.toNodeId !in adjacent) {
                        return "Stones may only slide along connected lines."
                    }
                }
                null
            }
            NavakankariActionType.CAPTURE -> "No capture pending."
        }
    }

    override fun applyAction(
        state: NavakankariGameState,
        action: NavakankariMove,
        ruleset: NavakankariRuleset,
        nowEpochMs: Long
    ): EngineActionOutcome<NavakankariGameState> {
        val error = validateAction(state, action, ruleset)
        if (error != null) {
            return EngineActionOutcome.Failure("INVALID_NAVAKANKARI_ACTION", error)
        }

        val occupancy = state.boardOccupancy.toMutableMap()
        val toPlaceMap = state.piecesToPlace.toMutableMap()
        val capturedMap = state.capturedCounts.toMutableMap()
        var formedMills: List<NavakankariMillLine> = emptyList()
        var nextMovesSinceCapture = state.movesSinceCapture

        when (action.actionType) {
            NavakankariActionType.PLACE -> {
                occupancy[action.toNodeId] = action.seatIndex
                toPlaceMap[action.seatIndex] = (toPlaceMap[action.seatIndex] ?: 0) - 1
                formedMills = NavakankariBoard.getMillsContaining(action.toNodeId).filter { mill ->
                    mill.nodeSet.all { occupancy[it] == action.seatIndex }
                }
                nextMovesSinceCapture = 0
            }
            NavakankariActionType.MOVE, NavakankariActionType.FLY -> {
                occupancy.remove(action.fromNodeId!!)
                occupancy[action.toNodeId] = action.seatIndex
                formedMills = NavakankariBoard.getMillsContaining(action.toNodeId).filter { mill ->
                    mill.nodeSet.all { occupancy[it] == action.seatIndex }
                }
                nextMovesSinceCapture += 1
            }
            NavakankariActionType.CAPTURE -> {
                occupancy.remove(action.toNodeId)
                capturedMap[action.seatIndex] = (capturedMap[action.seatIndex] ?: 0) + 1
                nextMovesSinceCapture = 0
            }
        }

        val stampedMove = action.copy(
            formedMillLines = formedMills.map { it.id },
            timestampEpochMs = if (action.timestampEpochMs == 0L) nowEpochMs else action.timestampEpochMs
        )

        val enterCapturePrompt = action.actionType != NavakankariActionType.CAPTURE &&
            formedMills.isNotEmpty() &&
            occupancy.any { it.value == 1 - action.seatIndex }

        val nextSeat = if (enterCapturePrompt) action.seatIndex else 1 - action.seatIndex
        val nextTurn = if (!enterCapturePrompt && nextSeat == 0) state.turnNumber + 1 else state.turnNumber

        val nextPhasePreWin = computePhaseForSeat(occupancy, toPlaceMap, nextSeat, ruleset)
        val repMap = state.repetitionCounts.toMutableMap()
        if (!enterCapturePrompt && toPlaceMap.values.all { it == 0 }) {
            val sig = buildSignature(occupancy, nextSeat)
            repMap[sig] = (repMap[sig] ?: 0) + 1
        }

        val candidate = state.copy(
            boardOccupancy = occupancy.toMap(),
            piecesToPlace = toPlaceMap.toMap(),
            capturedCounts = capturedMap.toMap(),
            currentPhase = nextPhasePreWin,
            activeSeatIndex = nextSeat,
            pendingCaptureBySeat = if (enterCapturePrompt) action.seatIndex else null,
            lastFormedMills = if (formedMills.isNotEmpty()) {
                formedMills.map { listOf(it.nodeIds.first, it.nodeIds.second, it.nodeIds.third) }
            } else {
                emptyList()
            },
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
                    currentPhase = NavakankariPhase.COMPLETED,
                    matchStatus = TraditionalMatchStatus.COMPLETED,
                    winnerSeatIndex = result.winningSeatIndex,
                    endReason = result.reason
                )
                is GameResult.Draw -> candidate.copy(
                    currentPhase = NavakankariPhase.COMPLETED,
                    matchStatus = TraditionalMatchStatus.COMPLETED,
                    winnerSeatIndex = null,
                    endReason = result.reason
                )
                GameResult.InProgress -> candidate
            }
        )
    }

    override fun evaluateResult(
        state: NavakankariGameState,
        ruleset: NavakankariRuleset
    ): GameResult {
        if (state.pendingCaptureBySeat != null) return GameResult.InProgress

        val allPlaced = state.piecesToPlace.values.all { it == 0 }
        if (allPlaced) {
            val seat0Count = state.boardOccupancy.count { it.value == 0 }
            val seat1Count = state.boardOccupancy.count { it.value == 1 }
            if (seat0Count <= ruleset.winThresholdPieces) {
                return GameResult.Winner(
                    winningSeatIndex = 1,
                    winningPlayerId = state.players[1].displayName,
                    reason = "${state.players[0].displayName} reduced to $seat0Count stones."
                )
            }
            if (seat1Count <= ruleset.winThresholdPieces) {
                return GameResult.Winner(
                    winningSeatIndex = 0,
                    winningPlayerId = state.players[0].displayName,
                    reason = "${state.players[1].displayName} reduced to $seat1Count stones."
                )
            }

            if (getLegalActions(state, ruleset).isEmpty()) {
                val winnerSeat = 1 - state.activeSeatIndex
                return GameResult.Winner(
                    winningSeatIndex = winnerSeat,
                    winningPlayerId = state.players[winnerSeat].displayName,
                    reason = "${state.players[state.activeSeatIndex].displayName} has no legal moves remaining."
                )
            }

            val sig = buildSignature(state.boardOccupancy, state.activeSeatIndex)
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
        ruleset: NavakankariRuleset,
        players: List<TraditionalPlayerConfig>,
        moves: List<NavakankariMove>,
        createdAtEpochMs: Long
    ): EngineActionOutcome<NavakankariGameState> {
        var current = initializeMatch(matchId, ruleset, players, createdAtEpochMs)
        for (move in moves.sortedBy { it.moveNumber }) {
            when (val outcome = applyAction(current, move, ruleset, move.timestampEpochMs)) {
                is EngineActionOutcome.Success -> current = outcome.newState
                is EngineActionOutcome.Failure -> return outcome
            }
        }
        return EngineActionOutcome.Success(current)
    }

    private fun computePhaseForSeat(
        occupancy: Map<String, Int>,
        toPlace: Map<Int, Int>,
        seat: Int,
        ruleset: NavakankariRuleset
    ): NavakankariPhase {
        if ((toPlace[0] ?: 0) > 0 || (toPlace[1] ?: 0) > 0) {
            return NavakankariPhase.PLACEMENT
        }
        val count = occupancy.count { it.value == seat }
        return if (ruleset.allowFlyingAtThree && count == 3) {
            NavakankariPhase.FLYING
        } else {
            NavakankariPhase.MOVEMENT
        }
    }

    private fun buildSignature(occupancy: Map<String, Int>, activeSeat: Int): String {
        val board = occupancy.entries.sortedBy { it.key }.joinToString(",") { "${it.key}:${it.value}" }
        return "$activeSeat|$board"
    }
}
