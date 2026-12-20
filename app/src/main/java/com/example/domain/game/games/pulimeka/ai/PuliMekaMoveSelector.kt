package com.example.domain.game.games.pulimeka.ai

import com.example.domain.game.games.pulimeka.PuliMekaActionResult
import com.example.domain.game.games.pulimeka.PuliMekaBoardTopology
import com.example.domain.game.games.pulimeka.PuliMekaEngine
import com.example.domain.game.games.pulimeka.PuliMekaGameState
import com.example.domain.game.games.pulimeka.PuliMekaMatchStatus
import com.example.domain.game.games.pulimeka.PuliMekaMove
import com.example.domain.game.games.pulimeka.PuliMekaMoveType
import com.example.domain.game.games.pulimeka.PuliMekaPieceType
import com.example.domain.game.games.pulimeka.PuliMekaPlayer
import com.example.domain.game.games.pulimeka.PuliMekaRuleset
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.random.Random

/**
 * Handles legal move ordering for alpha-beta search pruning efficiency and
 * difficulty-specific move selection (e.g., seeded Easy beginner behavior).
 */
@Singleton
class PuliMekaMoveSelector @Inject constructor(
    private val engine: PuliMekaEngine
) {

    fun orderMoves(
        state: PuliMekaGameState,
        legalMoves: List<PuliMekaMove>,
        topology: PuliMekaBoardTopology,
        ruleset: PuliMekaRuleset,
        preferredMoveKey: String? = null
    ): List<PuliMekaMove> {
        if (legalMoves.size <= 1) return legalMoves

        // Precompute landing nodes that currently face an immediate tiger capture threat
        val urgentBlockNodes: Set<String> = if (state.currentPlayer == PuliMekaPlayer.GOAT) {
            state.tigerPositions.flatMap { tigerNode ->
                engine.getLegalCaptures(state, tigerNode, topology, ruleset).map { it.toNodeId }
            }.toSet()
        } else {
            emptySet()
        }

        // Nodes adjacent to any Tiger (useful for containment / active engagement)
        val nodesNearTigers: Set<String> = if (state.currentPlayer == PuliMekaPlayer.GOAT) {
            state.tigerPositions.flatMap { tigerNode ->
                topology.getNode(tigerNode)?.connectedNodeIds.orEmpty()
            }.toSet()
        } else {
            emptySet()
        }

        return legalMoves.sortedByDescending { move ->
            var priority = 0
            val sig = moveSignature(move)
            if (preferredMoveKey != null && sig == preferredMoveKey) {
                priority += 50_000
            }

            when (move.moveType) {
                PuliMekaMoveType.CAPTURE -> {
                    priority += 10_000
                    // Immediate winning capture gets top priority
                    if (state.capturedGoatCount + 1 >= ruleset.captureThreshold) {
                        priority += 30_000
                    }
                }
                PuliMekaMoveType.PLACE_GOAT -> {
                    if (move.toNodeId in urgentBlockNodes) priority += 4_500
                    if (move.toNodeId in nodesNearTigers) priority += 900
                    val degree = topology.getNode(move.toNodeId)?.connectedNodeIds?.size ?: 0
                    priority += degree * 80
                    if (wouldBeImmediatelyCapturable(state, move.toNodeId, topology, ruleset)) {
                        priority -= 1_200
                    }
                }
                PuliMekaMoveType.MOVE -> {
                    if (state.currentPlayer == PuliMekaPlayer.GOAT) {
                        if (move.toNodeId in urgentBlockNodes) priority += 4_000
                        if (move.toNodeId in nodesNearTigers) priority += 700
                        if (wouldBeImmediatelyCapturable(state, move.toNodeId, topology, ruleset)) {
                            priority -= 1_000
                        }
                    } else {
                        // Tiger mobility move: favor central hubs and moves that line up captures
                        val degree = topology.getNode(move.toNodeId)?.connectedNodeIds?.size ?: 0
                        priority += degree * 100
                        val targetAdjacentGoats = topology.getNode(move.toNodeId)?.connectedNodeIds?.count {
                            state.boardOccupancy[it] == PuliMekaPieceType.GOAT
                        } ?: 0
                        priority += targetAdjacentGoats * 120
                    }
                }
            }
            priority
        }
    }

    fun selectEasyMove(
        state: PuliMekaGameState,
        legalMoves: List<PuliMekaMove>,
        topology: PuliMekaBoardTopology,
        ruleset: PuliMekaRuleset,
        randomSeed: Long?
    ): PuliMekaMove {
        require(legalMoves.isNotEmpty()) { "No legal moves available for Easy AI." }
        val rng = if (randomSeed != null) {
            Random(randomSeed xor (state.moveCount.toLong() * 31_337L + 17L))
        } else {
            Random.Default
        }

        // Check for immediate winning move; Easy notices an instant win ~70% of the time
        val winningMove = legalMoves.firstOrNull { move ->
            val result = engine.applyMove(state, move, topology, ruleset, state.updatedAtEpochMs + 1L)
            result is PuliMekaActionResult.Success &&
                result.newState.matchStatus == PuliMekaMatchStatus.COMPLETED
        }
        if (winningMove != null && rng.nextFloat() < 0.70f) {
            return winningMove
        }

        // Notice an immediate capture ~55% of the time, otherwise play a softer legal move
        val captures = legalMoves.filter { it.moveType == PuliMekaMoveType.CAPTURE }
        if (captures.isNotEmpty() && rng.nextFloat() < 0.55f) {
            return captures[rng.nextInt(captures.size)]
        }

        // Pick among shuffled legal moves with mild preference for connected nodes
        return if (legalMoves.size <= 3 || rng.nextFloat() < 0.45f) {
            legalMoves[rng.nextInt(legalMoves.size)]
        } else {
            val topHalf = orderMoves(state, legalMoves, topology, ruleset)
                .take((legalMoves.size / 2).coerceAtLeast(2))
            topHalf[rng.nextInt(topHalf.size)]
        }
    }

    private fun wouldBeImmediatelyCapturable(
        state: PuliMekaGameState,
        candidateGoatNode: String,
        topology: PuliMekaBoardTopology,
        ruleset: PuliMekaRuleset
    ): Boolean {
        if (state.phase == com.example.domain.game.games.pulimeka.PuliMekaPhase.GOAT_PLACEMENT &&
            !ruleset.tigersCaptureDuringPlacement
        ) {
            return false
        }
        return topology.jumpTriples.any { triple ->
            triple.intermediateNodeId == candidateGoatNode &&
                state.boardOccupancy[triple.startNodeId] == PuliMekaPieceType.TIGER &&
                !state.boardOccupancy.containsKey(triple.landingNodeId)
        }
    }

    companion object {
        fun moveSignature(move: PuliMekaMove): String =
            "${move.moveType.name}|${move.fromNodeId.orEmpty()}|${move.toNodeId}"
    }
}
