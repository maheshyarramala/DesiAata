package com.example.domain.game.games.pulimeka.ai

import com.example.domain.game.games.pulimeka.PuliMekaBoardTopology
import com.example.domain.game.games.pulimeka.PuliMekaEngine
import com.example.domain.game.games.pulimeka.PuliMekaGameState
import com.example.domain.game.games.pulimeka.PuliMekaPhase
import com.example.domain.game.games.pulimeka.PuliMekaPieceType
import com.example.domain.game.games.pulimeka.PuliMekaPlayer
import com.example.domain.game.games.pulimeka.PuliMekaRuleset
import com.example.domain.game.games.pulimeka.PuliMekaStandardBoard
import com.example.domain.game.games.pulimeka.PuliMekaWinner
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.abs

/**
 * Pure, deterministic, role-aware & ruleset-aware heuristic evaluator for Puli Meka.
 * Positive scores always favor [aiRole]; negative scores favor [aiRole.opponent()].
 */
@Singleton
class PuliMekaPositionEvaluator @Inject constructor(
    private val engine: PuliMekaEngine
) {

    fun evaluate(
        state: PuliMekaGameState,
        aiRole: PuliMekaPlayer,
        topology: PuliMekaBoardTopology = PuliMekaStandardBoard.topology,
        ruleset: PuliMekaRuleset
    ): Int {
        // 1. Terminal states first (favor faster wins and delay losses)
        when (val winner = state.winner) {
            is PuliMekaWinner.PlayerVictory -> {
                val winMagnitude = WIN_SCORE - (state.moveCount * 10)
                return if (winner.winner == aiRole) winMagnitude else -winMagnitude
            }
            is PuliMekaWinner.Draw -> return 0
            null -> Unit
        }

        // Check implicit terminal positions in case state didn't mark winner yet
        val detectedWinner = engine.checkWinner(state, topology, ruleset)
        if (detectedWinner is PuliMekaWinner.PlayerVictory) {
            val winMagnitude = WIN_SCORE - (state.moveCount * 10)
            return if (detectedWinner.winner == aiRole) winMagnitude else -winMagnitude
        }

        // 2. Compute Tiger-perspective score, then mirror for Goat perspective.
        var tigerScore = 0

        // Capture progress relative to ruleset.captureThreshold
        val captures = state.capturedGoatCount
        val remainingToWin = (ruleset.captureThreshold - captures).coerceAtLeast(0)
        tigerScore += captures * CAPTURE_VALUE
        if (remainingToWin == 1) {
            tigerScore += ONE_CAPTURE_FROM_WIN_BONUS
        } else if (remainingToWin == 2) {
            tigerScore += TWO_CAPTURES_FROM_WIN_BONUS
        }

        // Evaluate each Tiger's mobility, capture threats, and centrality
        var totalTigerStepMoves = 0
        var totalTigerCaptures = 0
        var restrictedTigers = 0
        var trappedTigers = 0
        val threatenedGoatNodes = mutableSetOf<String>()

        state.tigerPositions.forEach { tigerNodeId ->
            val node = topology.getNode(tigerNodeId)
            val adjEmptyCount = node?.connectedNodeIds?.count { neighbor ->
                !state.boardOccupancy.containsKey(neighbor)
            } ?: 0
            val capturesFromHere = engine.getLegalCaptures(state, tigerNodeId, topology, ruleset)
            capturesFromHere.forEach { cap ->
                cap.capturedNodeId?.let { threatenedGoatNodes.add(it) }
            }

            val localMoves = adjEmptyCount + capturesFromHere.size
            totalTigerStepMoves += adjEmptyCount
            totalTigerCaptures += capturesFromHere.size

            when (localMoves) {
                0 -> trappedTigers++
                1 -> restrictedTigers++
            }

            // Central intersections with higher degree give tigers stronger reach
            val degree = node?.connectedNodeIds?.size ?: 0
            tigerScore += degree * TIGER_DEGREE_WEIGHT
            if (node != null) {
                val distFromCenter = abs(node.normalizedX - 0.5f) + abs(node.normalizedY - 0.58f)
                tigerScore += ((1.0f - distFromCenter).coerceAtLeast(0f) * TIGER_CENTRALITY_WEIGHT).toInt()
            }
        }

        tigerScore += totalTigerStepMoves * TIGER_MOBILITY_WEIGHT
        tigerScore -= trappedTigers * TRAPPED_TIGER_PENALTY
        tigerScore -= restrictedTigers * RESTRICTED_TIGER_PENALTY

        // Immediate capture threats are worth much more on Tiger's turn than Goat's turn
        val captureMultiplier = if (state.currentPlayer == PuliMekaPlayer.TIGER) {
            TIGER_TURN_CAPTURE_THREAT_WEIGHT
        } else {
            OPPONENT_TURN_CAPTURE_THREAT_WEIGHT
        }
        tigerScore += totalTigerCaptures * captureMultiplier
        if (threatenedGoatNodes.size >= 2 && state.currentPlayer == PuliMekaPlayer.TIGER) {
            tigerScore += DOUBLE_CAPTURE_FORK_BONUS
        }

        // Evaluate Goat structural cohesion vs vulnerability along jump triples
        var exposedJumpTriples = 0
        var defendedJumpTriples = 0
        topology.jumpTriples.forEach { triple ->
            if (state.boardOccupancy[triple.intermediateNodeId] == PuliMekaPieceType.GOAT) {
                val startOcc = state.boardOccupancy[triple.startNodeId]
                val landOcc = state.boardOccupancy[triple.landingNodeId]
                val oneSideEmpty = landOcc == null || startOcc == null
                val oneSideTiger = startOcc == PuliMekaPieceType.TIGER || landOcc == PuliMekaPieceType.TIGER
                if (oneSideTiger && oneSideEmpty) {
                    // Already counted above as active capture, slight extra weight for structural weakness
                    exposedJumpTriples++
                } else if (landOcc == PuliMekaPieceType.GOAT || startOcc == PuliMekaPieceType.GOAT) {
                    defendedJumpTriples++
                }
            }
        }

        tigerScore += exposedJumpTriples * EXPOSED_GOAT_WEIGHT
        tigerScore -= defendedJumpTriples * DEFENDED_GOAT_WEIGHT

        // Movement-phase Goat mobility: more goat mobility weakens encirclement pressure? Actually for Goats,
        // having flexible goat moves avoids stalemates while squeezing Tiger moves.
        if (state.phase == PuliMekaPhase.MOVEMENT) {
            var goatMobility = 0
            state.goatPositions.forEach { goatNodeId ->
                goatMobility += topology.getNode(goatNodeId)?.connectedNodeIds?.count {
                    !state.boardOccupancy.containsKey(it)
                } ?: 0
            }
            tigerScore -= goatMobility.coerceAtMost(24) * GOAT_MOBILITY_WEIGHT
        } else {
            // During placement, reward goats placed near upper ridges / tigers while remaining safe
            var anchoredGoats = 0
            state.goatPositions.forEach { goatNodeId ->
                val node = topology.getNode(goatNodeId)
                val degree = node?.connectedNodeIds?.size ?: 0
                if (degree >= 4) anchoredGoats++
            }
            tigerScore -= anchoredGoats * GOAT_ANCHOR_WEIGHT
        }

        return if (aiRole == PuliMekaPlayer.TIGER) tigerScore else -tigerScore
    }

    companion object {
        const val WIN_SCORE = 100_000
        private const val CAPTURE_VALUE = 2_200
        private const val ONE_CAPTURE_FROM_WIN_BONUS = 3_400
        private const val TWO_CAPTURES_FROM_WIN_BONUS = 1_300
        private const val TIGER_MOBILITY_WEIGHT = 95
        private const val TRAPPED_TIGER_PENALTY = 1_900
        private const val RESTRICTED_TIGER_PENALTY = 420
        private const val TIGER_DEGREE_WEIGHT = 45
        private const val TIGER_CENTRALITY_WEIGHT = 120
        private const val TIGER_TURN_CAPTURE_THREAT_WEIGHT = 1_150
        private const val OPPONENT_TURN_CAPTURE_THREAT_WEIGHT = 310
        private const val DOUBLE_CAPTURE_FORK_BONUS = 900
        private const val EXPOSED_GOAT_WEIGHT = 85
        private const val DEFENDED_GOAT_WEIGHT = 70
        private const val GOAT_MOBILITY_WEIGHT = 18
        private const val GOAT_ANCHOR_WEIGHT = 35
    }
}
