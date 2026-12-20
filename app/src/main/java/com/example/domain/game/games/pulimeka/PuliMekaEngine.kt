package com.example.domain.game.games.pulimeka

import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PuliMekaEngine @Inject constructor(
    private val validator: PuliMekaMoveValidator
) {

    fun initializeGame(
        matchId: String,
        ruleset: PuliMekaRuleset = PuliMekaRulesetCatalog.CLASSIC_3_VS_15,
        topology: PuliMekaBoardTopology = PuliMekaStandardBoard.topology,
        nowEpochMs: Long = System.currentTimeMillis()
    ): PuliMekaGameState {
        require(ruleset.topologyId == topology.topologyId) {
            "Ruleset topology '${ruleset.topologyId}' does not match '${topology.topologyId}'."
        }
        topology.validateStartingPositions(
            tigerPositions = ruleset.startingTigerPositions,
            goatPositions = emptyList()
        )

        val occupancy = ruleset.startingTigerPositions.associateWith { PuliMekaPieceType.TIGER }
        val initialPhase = evaluateGamePhase(remainingGoatsToPlace = ruleset.totalGoats, winner = null)
        val initialKey = buildPositionKey(occupancy, ruleset.startingPlayer, initialPhase)

        return PuliMekaGameState(
            matchId = matchId,
            rulesetId = ruleset.rulesetId,
            rulesetVersion = ruleset.version,
            phase = initialPhase,
            currentPlayer = ruleset.startingPlayer,
            boardOccupancy = occupancy,
            tigerPositions = ruleset.startingTigerPositions.toSet(),
            goatPositions = emptySet(),
            remainingGoatsToPlace = ruleset.totalGoats,
            capturedGoatCount = 0,
            moveCount = 0,
            turnNumber = 1,
            matchStatus = PuliMekaMatchStatus.IN_PROGRESS,
            winner = null,
            moveHistory = emptyList(),
            lastMove = null,
            positionRepetitionCounts = mapOf(initialKey to 1),
            movesSinceProgress = 0,
            createdAtEpochMs = nowEpochMs,
            updatedAtEpochMs = nowEpochMs
        )
    }

    fun getLegalPlacements(
        state: PuliMekaGameState,
        topology: PuliMekaBoardTopology = PuliMekaStandardBoard.topology,
        ruleset: PuliMekaRuleset = PuliMekaRulesetCatalog.getById(state.rulesetId)
    ): List<String> {
        if (state.matchStatus != PuliMekaMatchStatus.IN_PROGRESS) return emptyList()
        if (state.phase != PuliMekaPhase.GOAT_PLACEMENT) return emptyList()
        if (state.currentPlayer != PuliMekaPlayer.GOAT) return emptyList()
        if (state.remainingGoatsToPlace <= 0) return emptyList()

        return topology.nodes
            .map { it.id }
            .filter { !state.boardOccupancy.containsKey(it) }
    }

    fun getLegalCaptures(
        state: PuliMekaGameState,
        tigerNodeId: String,
        topology: PuliMekaBoardTopology = PuliMekaStandardBoard.topology,
        ruleset: PuliMekaRuleset = PuliMekaRulesetCatalog.getById(state.rulesetId)
    ): List<PuliMekaMove> {
        if (state.matchStatus != PuliMekaMatchStatus.IN_PROGRESS) return emptyList()
        if (state.boardOccupancy[tigerNodeId] != PuliMekaPieceType.TIGER) return emptyList()
        if (state.phase == PuliMekaPhase.GOAT_PLACEMENT && !ruleset.tigersCaptureDuringPlacement) {
            return emptyList()
        }

        val nextMoveNum = state.moveCount + 1
        return topology.getJumpsFrom(tigerNodeId).mapNotNull { triple ->
            val middleIsGoat = state.boardOccupancy[triple.intermediateNodeId] == PuliMekaPieceType.GOAT
            val landingIsEmpty = !state.boardOccupancy.containsKey(triple.landingNodeId)
            if (middleIsGoat && landingIsEmpty) {
                PuliMekaMove(
                    moveNumber = nextMoveNum,
                    turnNumber = state.turnNumber,
                    player = PuliMekaPlayer.TIGER,
                    pieceType = PuliMekaPieceType.TIGER,
                    moveType = PuliMekaMoveType.CAPTURE,
                    fromNodeId = triple.startNodeId,
                    toNodeId = triple.landingNodeId,
                    capturedNodeId = triple.intermediateNodeId
                )
            } else {
                null
            }
        }
    }

    fun checkCapture(
        state: PuliMekaGameState,
        fromNodeId: String,
        toNodeId: String,
        topology: PuliMekaBoardTopology = PuliMekaStandardBoard.topology,
        ruleset: PuliMekaRuleset = PuliMekaRulesetCatalog.getById(state.rulesetId)
    ): JumpTriple? {
        if (state.boardOccupancy[fromNodeId] != PuliMekaPieceType.TIGER) return null
        if (state.phase == PuliMekaPhase.GOAT_PLACEMENT && !ruleset.tigersCaptureDuringPlacement) return null
        val triple = topology.findJumpTriple(fromNodeId, toNodeId) ?: return null
        val middleIsGoat = state.boardOccupancy[triple.intermediateNodeId] == PuliMekaPieceType.GOAT
        val landingEmpty = !state.boardOccupancy.containsKey(triple.landingNodeId)
        return if (middleIsGoat && landingEmpty) triple else null
    }

    fun getLegalMoves(
        state: PuliMekaGameState,
        topology: PuliMekaBoardTopology = PuliMekaStandardBoard.topology,
        ruleset: PuliMekaRuleset = PuliMekaRulesetCatalog.getById(state.rulesetId)
    ): List<PuliMekaMove> {
        if (state.matchStatus != PuliMekaMatchStatus.IN_PROGRESS || state.phase == PuliMekaPhase.COMPLETED) {
            return emptyList()
        }

        val nextMoveNum = state.moveCount + 1
        return when (state.currentPlayer) {
            PuliMekaPlayer.GOAT -> {
                if (state.phase == PuliMekaPhase.GOAT_PLACEMENT) {
                    val placements = getLegalPlacements(state, topology, ruleset).map { nodeId ->
                        PuliMekaMove(
                            moveNumber = nextMoveNum,
                            turnNumber = state.turnNumber,
                            player = PuliMekaPlayer.GOAT,
                            pieceType = PuliMekaPieceType.GOAT,
                            moveType = PuliMekaMoveType.PLACE_GOAT,
                            fromNodeId = null,
                            toNodeId = nodeId
                        )
                    }
                    if (ruleset.goatsMoveBeforePlacementComplete) {
                        placements + generateAdjacentMovesFor(state, PuliMekaPlayer.GOAT, topology)
                    } else {
                        placements
                    }
                } else {
                    generateAdjacentMovesFor(state, PuliMekaPlayer.GOAT, topology)
                }
            }
            PuliMekaPlayer.TIGER -> {
                if (state.phase == PuliMekaPhase.GOAT_PLACEMENT && !ruleset.tigersMoveDuringPlacement) {
                    emptyList()
                } else {
                    val stepMoves = generateAdjacentMovesFor(state, PuliMekaPlayer.TIGER, topology)
                    val captures = state.tigerPositions.flatMap { tigerPos ->
                        getLegalCaptures(state, tigerPos, topology, ruleset)
                    }
                    captures + stepMoves
                }
            }
        }
    }

    fun validateMove(
        state: PuliMekaGameState,
        move: PuliMekaMove,
        topology: PuliMekaBoardTopology = PuliMekaStandardBoard.topology,
        ruleset: PuliMekaRuleset = PuliMekaRulesetCatalog.getById(state.rulesetId)
    ): ValidationResult = validator.validateMove(state, topology, ruleset, move)

    fun applyGoatPlacement(
        state: PuliMekaGameState,
        targetNodeId: String,
        player: PuliMekaPlayer = state.currentPlayer,
        topology: PuliMekaBoardTopology = PuliMekaStandardBoard.topology,
        ruleset: PuliMekaRuleset = PuliMekaRulesetCatalog.getById(state.rulesetId),
        nowEpochMs: Long = System.currentTimeMillis(),
        expectedMoveNumber: Int = state.moveCount + 1
    ): PuliMekaActionResult {
        val placementMove = PuliMekaMove(
            moveNumber = expectedMoveNumber,
            turnNumber = state.turnNumber,
            player = player,
            pieceType = PuliMekaPieceType.GOAT,
            moveType = PuliMekaMoveType.PLACE_GOAT,
            fromNodeId = null,
            toNodeId = targetNodeId,
            capturedNodeId = null,
            timestampEpochMs = nowEpochMs
        )
        return applyMove(state, placementMove, topology, ruleset, nowEpochMs)
    }

    fun applyMove(
        state: PuliMekaGameState,
        move: PuliMekaMove,
        topology: PuliMekaBoardTopology = PuliMekaStandardBoard.topology,
        ruleset: PuliMekaRuleset = PuliMekaRulesetCatalog.getById(state.rulesetId),
        nowEpochMs: Long = System.currentTimeMillis()
    ): PuliMekaActionResult {
        val validation = validateMove(state, move, topology, ruleset)
        if (validation is ValidationResult.Invalid) {
            return PuliMekaActionResult.Failure(validation.errorCode, validation.message)
        }

        val resolvedMove = if (validation is ValidationResult.Valid &&
            validation.resolvedCaptureTriple != null &&
            move.capturedNodeId == null
        ) {
            move.copy(
                capturedNodeId = validation.resolvedCaptureTriple.intermediateNodeId,
                timestampEpochMs = if (move.timestampEpochMs == 0L) nowEpochMs else move.timestampEpochMs
            )
        } else {
            move.copy(
                timestampEpochMs = if (move.timestampEpochMs == 0L) nowEpochMs else move.timestampEpochMs
            )
        }

        val newOccupancy = state.boardOccupancy.toMutableMap()
        var newRemainingGoats = state.remainingGoatsToPlace
        var newCapturedCount = state.capturedGoatCount

        when (resolvedMove.moveType) {
            PuliMekaMoveType.PLACE_GOAT -> {
                newOccupancy[resolvedMove.toNodeId] = PuliMekaPieceType.GOAT
                newRemainingGoats -= 1
            }
            PuliMekaMoveType.MOVE -> {
                val from = resolvedMove.fromNodeId!!
                val piece = newOccupancy.remove(from)!!
                newOccupancy[resolvedMove.toNodeId] = piece
            }
            PuliMekaMoveType.CAPTURE -> {
                val from = resolvedMove.fromNodeId!!
                val capturedNode = resolvedMove.capturedNodeId!!
                val piece = newOccupancy.remove(from)!!
                newOccupancy.remove(capturedNode)
                newOccupancy[resolvedMove.toNodeId] = piece
                newCapturedCount += 1
            }
        }

        val newTigers = newOccupancy.filterValues { it == PuliMekaPieceType.TIGER }.keys.toSet()
        val newGoats = newOccupancy.filterValues { it == PuliMekaPieceType.GOAT }.keys.toSet()

        // Keep placement count synchronized with actual board + captured goats
        check(newGoats.size + newCapturedCount + newRemainingGoats == ruleset.totalGoats) {
            "Goat conservation invariant violated: onBoard=${newGoats.size}, captured=$newCapturedCount, remaining=$newRemainingGoats"
        }

        val nextPlayer = switchPlayer(state.currentPlayer)
        val newMoveCount = state.moveCount + 1
        val newTurnNumber = if (nextPlayer == ruleset.startingPlayer) state.turnNumber + 1 else state.turnNumber
        val nextMovesSinceProgress = when (resolvedMove.moveType) {
            PuliMekaMoveType.PLACE_GOAT, PuliMekaMoveType.CAPTURE -> 0
            PuliMekaMoveType.MOVE -> state.movesSinceProgress + 1
        }

        val preWinPhase = evaluateGamePhase(newRemainingGoats, winner = null)
        val nextKey = buildPositionKey(newOccupancy, nextPlayer, preWinPhase)
        val updatedRepetitions = if (preWinPhase == PuliMekaPhase.MOVEMENT) {
            val map = state.positionRepetitionCounts.toMutableMap()
            map[nextKey] = (map[nextKey] ?: 0) + 1
            map.toMap()
        } else {
            state.positionRepetitionCounts
        }

        val candidateState = state.copy(
            phase = preWinPhase,
            currentPlayer = nextPlayer,
            boardOccupancy = newOccupancy.toMap(),
            tigerPositions = newTigers,
            goatPositions = newGoats,
            remainingGoatsToPlace = newRemainingGoats,
            capturedGoatCount = newCapturedCount,
            moveCount = newMoveCount,
            turnNumber = newTurnNumber,
            moveHistory = state.moveHistory + resolvedMove,
            lastMove = resolvedMove,
            positionRepetitionCounts = updatedRepetitions,
            movesSinceProgress = nextMovesSinceProgress,
            updatedAtEpochMs = nowEpochMs
        )

        val winner = checkWinner(candidateState, topology, ruleset)
            ?: checkDraw(candidateState, ruleset)

        val finalPhase = evaluateGamePhase(newRemainingGoats, winner)
        val finalStatus = if (winner != null) PuliMekaMatchStatus.COMPLETED else PuliMekaMatchStatus.IN_PROGRESS

        return PuliMekaActionResult.Success(
            candidateState.copy(
                phase = finalPhase,
                winner = winner,
                matchStatus = finalStatus
            )
        )
    }

    fun evaluateGamePhase(
        remainingGoatsToPlace: Int,
        winner: PuliMekaWinner?
    ): PuliMekaPhase = when {
        winner != null -> PuliMekaPhase.COMPLETED
        remainingGoatsToPlace > 0 -> PuliMekaPhase.GOAT_PLACEMENT
        else -> PuliMekaPhase.MOVEMENT
    }

    fun checkWinner(
        state: PuliMekaGameState,
        topology: PuliMekaBoardTopology = PuliMekaStandardBoard.topology,
        ruleset: PuliMekaRuleset = PuliMekaRulesetCatalog.getById(state.rulesetId)
    ): PuliMekaWinner? {
        if (state.capturedGoatCount >= ruleset.captureThreshold) {
            return PuliMekaWinner.PlayerVictory(
                winner = PuliMekaPlayer.TIGER,
                reason = "Tigers captured ${state.capturedGoatCount} goats (threshold: ${ruleset.captureThreshold})."
            )
        }

        val anyTigerCanMoveOrCapture = state.tigerPositions.any { tigerNodeId ->
            val hasAdjacentEmpty = topology.getNode(tigerNodeId)?.connectedNodeIds?.any { neighbor ->
                !state.boardOccupancy.containsKey(neighbor)
            } == true
            val hasCapture = topology.getJumpsFrom(tigerNodeId).any { triple ->
                state.boardOccupancy[triple.intermediateNodeId] == PuliMekaPieceType.GOAT &&
                    !state.boardOccupancy.containsKey(triple.landingNodeId)
            }
            hasAdjacentEmpty || hasCapture
        }

        if (!anyTigerCanMoveOrCapture) {
            return PuliMekaWinner.PlayerVictory(
                winner = PuliMekaPlayer.GOAT,
                reason = "All three tigers are completely blocked with no legal move or capture."
            )
        }

        return null
    }

    fun checkDraw(
        state: PuliMekaGameState,
        ruleset: PuliMekaRuleset = PuliMekaRulesetCatalog.getById(state.rulesetId)
    ): PuliMekaWinner? {
        if (state.phase != PuliMekaPhase.MOVEMENT) return null

        if (ruleset.repetitionDrawEnabled) {
            val key = buildPositionKey(state.boardOccupancy, state.currentPlayer, state.phase)
            val count = state.positionRepetitionCounts[key] ?: 0
            if (count >= ruleset.repetitionThreshold) {
                return PuliMekaWinner.Draw(
                    reason = "Identical board position repeated $count times."
                )
            }
        }

        val progressLimit = ruleset.maxMovesWithoutProgressLimit
        if (progressLimit != null && state.movesSinceProgress >= progressLimit) {
            return PuliMekaWinner.Draw(
                reason = "Draw by $progressLimit consecutive moves without a capture."
            )
        }

        return null
    }

    fun switchPlayer(currentPlayer: PuliMekaPlayer): PuliMekaPlayer = currentPlayer.opponent()

    fun getGameStatus(state: PuliMekaGameState): PuliMekaMatchStatus = state.matchStatus

    fun reconstructFromMoves(
        matchId: String,
        ruleset: PuliMekaRuleset,
        topology: PuliMekaBoardTopology = PuliMekaStandardBoard.topology,
        moves: List<PuliMekaMove>,
        createdAtEpochMs: Long = 0L
    ): PuliMekaActionResult {
        var current = initializeGame(
            matchId = matchId,
            ruleset = ruleset,
            topology = topology,
            nowEpochMs = createdAtEpochMs
        )
        for (move in moves.sortedBy { it.moveNumber }) {
            when (val result = applyMove(current, move, topology, ruleset, move.timestampEpochMs)) {
                is PuliMekaActionResult.Success -> current = result.newState
                is PuliMekaActionResult.Failure -> return result
            }
        }
        return PuliMekaActionResult.Success(current)
    }

    private fun generateAdjacentMovesFor(
        state: PuliMekaGameState,
        player: PuliMekaPlayer,
        topology: PuliMekaBoardTopology
    ): List<PuliMekaMove> {
        val pieceType = if (player == PuliMekaPlayer.TIGER) {
            PuliMekaPieceType.TIGER
        } else {
            PuliMekaPieceType.GOAT
        }
        val positions = if (player == PuliMekaPlayer.TIGER) state.tigerPositions else state.goatPositions
        val nextMoveNum = state.moveCount + 1

        return positions.flatMap { fromId ->
            topology.getNode(fromId)?.connectedNodeIds.orEmpty().mapNotNull { toId ->
                if (!state.boardOccupancy.containsKey(toId)) {
                    PuliMekaMove(
                        moveNumber = nextMoveNum,
                        turnNumber = state.turnNumber,
                        player = player,
                        pieceType = pieceType,
                        moveType = PuliMekaMoveType.MOVE,
                        fromNodeId = fromId,
                        toNodeId = toId
                    )
                } else {
                    null
                }
            }
        }
    }

    private fun buildPositionKey(
        occupancy: Map<String, PuliMekaPieceType>,
        currentPlayer: PuliMekaPlayer,
        phase: PuliMekaPhase
    ): String {
        val boardSig = occupancy.entries
            .sortedBy { it.key }
            .joinToString(",") { "${it.key}:${it.value.name.first()}" }
        return "${phase.name}|${currentPlayer.name}|$boardSig"
    }
}
