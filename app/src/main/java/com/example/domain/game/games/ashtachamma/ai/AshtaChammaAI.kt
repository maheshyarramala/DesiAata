package com.example.domain.game.games.ashtachamma.ai

import com.example.core.common.DefaultDispatcher
import com.example.core.model.GameId
import com.example.domain.ai.AIConfiguration
import com.example.domain.ai.AIDifficulty
import com.example.domain.ai.AISearchResult
import com.example.domain.ai.GameAI
import com.example.domain.game.engine.EngineActionOutcome
import com.example.domain.game.engine.RandomSource
import com.example.domain.game.engine.SeededRandomSource
import com.example.domain.game.engine.SystemRandomSource
import com.example.domain.game.games.ashtachamma.AshtaCell
import com.example.domain.game.games.ashtachamma.AshtaChammaBoardCatalog
import com.example.domain.game.games.ashtachamma.AshtaChammaBoardLayout
import com.example.domain.game.games.ashtachamma.AshtaChammaEngine
import com.example.domain.game.games.ashtachamma.AshtaChammaGameState
import com.example.domain.game.games.ashtachamma.AshtaChammaMove
import com.example.domain.game.games.ashtachamma.AshtaChammaRuleset
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.random.Random

@Singleton
class AshtaChammaAI @Inject constructor(
    private val engine: AshtaChammaEngine,
    @param:DefaultDispatcher private val defaultDispatcher: CoroutineDispatcher = Dispatchers.Default
) : GameAI<AshtaChammaGameState, AshtaChammaRuleset, AshtaChammaMove> {

    override val gameId: GameId = GameId.ASHTA_CHAMMA

    override suspend fun selectAction(
        state: AshtaChammaGameState,
        ruleset: AshtaChammaRuleset,
        configuration: AIConfiguration
    ): AISearchResult<AshtaChammaMove> = withContext(defaultDispatcher) {
        val startMs = System.currentTimeMillis()
        val rng: RandomSource = configuration.randomSeed?.let(::SeededRandomSource) ?: SystemRandomSource

        if (state.isAwaitingThrow) {
            val throwMove = engine.throwCowries(state, ruleset, rng, state.updatedAtEpochMs + 1L)
            check(engine.validateAction(state, throwMove, ruleset) == null)
            return@withContext AISearchResult(
                selectedAction = throwMove,
                difficulty = configuration.difficulty,
                evaluatedScore = 0,
                nodesEvaluated = 1,
                depthReached = 1,
                elapsedMs = (System.currentTimeMillis() - startMs).coerceAtLeast(0L),
                rationale = "Throw 4 cowrie shells"
            )
        }

        val legalMoves = engine.getLegalActions(state, ruleset)
        check(legalMoves.isNotEmpty()) {
            "No legal Ashta Chamma token moves for queue ${state.pendingRollQueue}."
        }

        if (legalMoves.size == 1) {
            val only = legalMoves.first()
            return@withContext AISearchResult(
                selectedAction = only,
                difficulty = configuration.difficulty,
                evaluatedScore = evaluateCandidate(state, only, ruleset, configuration.difficulty, depthRemaining = 0),
                nodesEvaluated = 1,
                depthReached = 1,
                elapsedMs = (System.currentTimeMillis() - startMs).coerceAtLeast(0L),
                rationale = "Only legal Ashta Chamma move"
            )
        }

        val queueDepth = if (configuration.difficulty >= AIDifficulty.HARD && state.pendingRollQueue.size > 1) 2 else 0
        val scored = legalMoves.map { move ->
            currentCoroutineContext().ensureActive()
            move to evaluateCandidate(state, move, ruleset, configuration.difficulty, depthRemaining = queueDepth)
        }.sortedByDescending { it.second }

        val chosen = when (configuration.difficulty) {
            AIDifficulty.EASY -> {
                val rand = configuration.randomSeed?.let(::Random) ?: Random.Default
                val pool = scored.take(3)
                if (pool.size > 1 && rand.nextInt(100) < 45) pool[rand.nextInt(pool.size)] else scored.first()
            }
            AIDifficulty.MEDIUM -> {
                val rand = configuration.randomSeed?.let(::Random) ?: Random.Default
                val nearTop = scored.filter { scored.first().second - it.second <= 45 }
                if (nearTop.size > 1 && rand.nextInt(100) < 20) nearTop[rand.nextInt(nearTop.size)] else scored.first()
            }
            AIDifficulty.HARD, AIDifficulty.EXPERT -> scored.first()
        }

        check(engine.validateAction(state, chosen.first, ruleset) == null) {
            "AshtaChammaAI produced invalid move: ${chosen.first}"
        }

        AISearchResult(
            selectedAction = chosen.first,
            difficulty = configuration.difficulty,
            evaluatedScore = chosen.second,
            nodesEvaluated = scored.size,
            depthReached = if (queueDepth > 0) 2 else 1,
            elapsedMs = (System.currentTimeMillis() - startMs).coerceAtLeast(0L),
            rationale = "Ashta Chamma ${configuration.difficulty.displayName} roll-queue planner"
        )
    }

    private fun evaluateCandidate(
        state: AshtaChammaGameState,
        move: AshtaChammaMove,
        ruleset: AshtaChammaRuleset,
        difficulty: AIDifficulty,
        depthRemaining: Int
    ): Int {
        val out = engine.applyAction(state, move, ruleset, state.updatedAtEpochMs + 1L)
        if (out !is EngineActionOutcome.Success) return -100_000
        val next = out.newState
        val aiSeat = state.activeSeatIndex
        if (next.isTerminal && next.winnerSeatIndex == aiSeat) {
            return 100_000
        }

        // If same player still has queued rolls left (e.g. from 4/8 queue), look ahead to maximize combined sequence!
        if (depthRemaining > 0 && next.activeSeatIndex == aiSeat && !next.isAwaitingThrow && next.pendingRollQueue.isNotEmpty()) {
            val followUps = engine.getLegalActions(next, ruleset)
            if (followUps.isNotEmpty()) {
                return followUps.maxOf { followMove ->
                    evaluateCandidate(next, followMove, ruleset, difficulty, depthRemaining - 1)
                }
            }
        }

        val board = AshtaChammaBoardCatalog.forDimension(ruleset.boardDimension)
        val totalPlayers = state.players.size
        val toStep = move.toStep ?: 0
        val fromStep = move.fromStep ?: -1
        val destCell = board.getCellAtStep(aiSeat, totalPlayers, toStep)
        var score = 0

        if (toStep >= board.finishStep) score += 2_600
        score += (toStep - fromStep.coerceAtLeast(0)) * 16 + toStep * 9

        // Deploying a pawn from -1 onto entry square
        if (fromStep < 0 && toStep == 0) {
            score += 420
        }

        // Captures & inner gate unlock
        val hadCapBefore = (state.capturesBySeat[aiSeat] ?: 0) > 0
        if (move.capturedTokens.isNotEmpty()) {
            val oppLostSteps = move.capturedTokens.sumOf { (oppSeat, oppIdx) ->
                (state.tokenSteps[oppSeat]?.getOrNull(oppIdx) ?: 0).coerceAtLeast(1)
            }
            score += 980 + oppLostSteps * 25
            if (ruleset.requiresCaptureForInnerRing && !hadCapBefore) {
                score += 1_550
            }
            if (ruleset.bonusThrowOnCapture) score += 320
        }

        val destSafe = destCell in board.safeCells || toStep >= board.finishStep
        if (destSafe) score += 300
        if (fromStep in 0 until board.finishStep &&
            board.getCellAtStep(aiSeat, totalPlayers, fromStep) in board.safeCells &&
            !destSafe
        ) {
            score -= 105
        }

        if (difficulty >= AIDifficulty.HARD && !destSafe) {
            val risk = computeCaptureRisk(next, aiSeat, destCell, board, ruleset)
            score -= (risk * 520).toInt()
        }

        return score
    }

    private fun computeCaptureRisk(
        state: AshtaChammaGameState,
        aiSeat: Int,
        targetCell: AshtaCell,
        board: AshtaChammaBoardLayout,
        ruleset: AshtaChammaRuleset
    ): Double {
        if (targetCell in board.safeCells) return 0.0
        val totalPlayers = state.players.size
        var maxRisk = 0.0
        state.tokenSteps.forEach { (oppSeat, oppTokens) ->
            if (oppSeat == aiSeat) return@forEach
            val oppHasCap = (state.capturesBySeat[oppSeat] ?: 0) > 0
            val hittingRolls = mutableSetOf<Int>()
            for ((roll, _) in FOUR_COWRIE_WEIGHTS) {
                for (step in oppTokens) {
                    if (step < 0 || step >= board.finishStep) continue
                    val target = step + roll
                    if (target >= board.finishStep) continue
                    if (ruleset.requiresCaptureForInnerRing && target >= board.innerRingStartStep && !oppHasCap) continue
                    if (board.getCellAtStep(oppSeat, totalPlayers, target) == targetCell) {
                        hittingRolls += roll
                    }
                }
            }
            val risk = hittingRolls.sumOf { FOUR_COWRIE_WEIGHTS[it] ?: 0.0 }
            if (risk > maxRisk) maxRisk = risk
        }
        return maxRisk
    }

    companion object {
        private val FOUR_COWRIE_WEIGHTS = mapOf(
            1 to 4.0 / 16.0,
            2 to 6.0 / 16.0,
            3 to 4.0 / 16.0,
            4 to 1.0 / 16.0,
            8 to 1.0 / 16.0
        )
    }
}
