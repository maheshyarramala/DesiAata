package com.example.domain.game.games.pagade.ai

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
import com.example.domain.game.games.pagade.PagadeActionType
import com.example.domain.game.games.pagade.PagadeBoard
import com.example.domain.game.games.pagade.PagadeCell
import com.example.domain.game.games.pagade.PagadeEngine
import com.example.domain.game.games.pagade.PagadeGameState
import com.example.domain.game.games.pagade.PagadeMove
import com.example.domain.game.games.pagade.PagadeRuleset
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.random.Random

@Singleton
class PagadeAI @Inject constructor(
    private val engine: PagadeEngine,
    @param:DefaultDispatcher private val defaultDispatcher: CoroutineDispatcher = Dispatchers.Default
) : GameAI<PagadeGameState, PagadeRuleset, PagadeMove> {

    override val gameId: GameId = GameId.PAGADE

    override suspend fun selectAction(
        state: PagadeGameState,
        ruleset: PagadeRuleset,
        configuration: AIConfiguration
    ): AISearchResult<PagadeMove> = withContext(defaultDispatcher) {
        val startMs = System.currentTimeMillis()
        val rng: RandomSource = configuration.randomSeed?.let(::SeededRandomSource) ?: SystemRandomSource

        if (state.pendingDice.isEmpty()) {
            val rollMove = engine.rollStickDice(state, ruleset, rng, state.updatedAtEpochMs + 1L)
            check(engine.validateAction(state, rollMove, ruleset) == null)
            return@withContext AISearchResult(
                selectedAction = rollMove,
                difficulty = configuration.difficulty,
                evaluatedScore = 0,
                nodesEvaluated = 1,
                depthReached = 1,
                elapsedMs = (System.currentTimeMillis() - startMs).coerceAtLeast(0L),
                rationale = "Roll two 4-sided stick dice"
            )
        }

        val legalMoves = engine.getLegalActions(state, ruleset)
        check(legalMoves.isNotEmpty()) {
            "No legal Pagade moves available for dice ${state.pendingDice}."
        }

        if (legalMoves.size == 1) {
            val only = legalMoves.first()
            return@withContext AISearchResult(
                selectedAction = only,
                difficulty = configuration.difficulty,
                evaluatedScore = evaluateMovePlan(state, only, ruleset, configuration.difficulty, lookahead = 0),
                nodesEvaluated = 1,
                depthReached = 1,
                elapsedMs = (System.currentTimeMillis() - startMs).coerceAtLeast(0L),
                rationale = "Only legal Pagade stick-dice move"
            )
        }

        val lookahead = if (configuration.difficulty >= AIDifficulty.MEDIUM && state.pendingDice.size == 2) 1 else 0
        val scored = legalMoves.map { move ->
            currentCoroutineContext().ensureActive()
            move to evaluateMovePlan(state, move, ruleset, configuration.difficulty, lookahead = lookahead)
        }.sortedByDescending { it.second }

        val chosen = when (configuration.difficulty) {
            AIDifficulty.EASY -> {
                val rand = configuration.randomSeed?.let(::Random) ?: Random.Default
                val pool = scored.take(3)
                if (pool.size > 1 && rand.nextInt(100) < 45) pool[rand.nextInt(pool.size)] else scored.first()
            }
            AIDifficulty.MEDIUM -> {
                val rand = configuration.randomSeed?.let(::Random) ?: Random.Default
                val nearTop = scored.filter { scored.first().second - it.second <= 40 }
                if (nearTop.size > 1 && rand.nextInt(100) < 20) nearTop[rand.nextInt(nearTop.size)] else scored.first()
            }
            AIDifficulty.HARD, AIDifficulty.EXPERT -> scored.first()
        }

        check(engine.validateAction(state, chosen.first, ruleset) == null) {
            "PagadeAI produced invalid move: ${chosen.first}"
        }

        AISearchResult(
            selectedAction = chosen.first,
            difficulty = configuration.difficulty,
            evaluatedScore = chosen.second,
            nodesEvaluated = scored.size,
            depthReached = if (lookahead > 0) 2 else 1,
            elapsedMs = (System.currentTimeMillis() - startMs).coerceAtLeast(0L),
            rationale = "Pagade ${configuration.difficulty.displayName} stick-dice & Jodi planner"
        )
    }

    private fun evaluateMovePlan(
        state: PagadeGameState,
        move: PagadeMove,
        ruleset: PagadeRuleset,
        difficulty: AIDifficulty,
        lookahead: Int
    ): Int {
        val out = engine.applyAction(state, move, ruleset, state.updatedAtEpochMs + 1L)
        if (out !is EngineActionOutcome.Success) return -100_000
        val next = out.newState
        val aiSeat = state.activeSeatIndex
        if (next.isTerminal && next.winnerSeatIndex == aiSeat) {
            return 100_000
        }

        // If splitting dice leaves a 2nd die to spend on the same turn, evaluate best follow-up die!
        if (lookahead > 0 &&
            move.actionType == PagadeActionType.MOVE_SINGLE_DIE &&
            next.activeSeatIndex == aiSeat &&
            next.pendingDice.isNotEmpty()
        ) {
            val secondDieMoves = engine.getLegalMovesForDie(next, 0, ruleset)
            if (secondDieMoves.isNotEmpty()) {
                return secondDieMoves.maxOf { follow ->
                    evaluateMovePlan(next, follow, ruleset, difficulty, lookahead = 0)
                } + if (move.capturedTokens.isNotEmpty()) 500 else 0
            }
        }

        val totalPlayers = state.players.size
        val toStep = move.toStep ?: 0
        val fromStep = move.fromStep ?: -1
        val destCell = PagadeBoard.getCellAtStep(aiSeat, totalPlayers, toStep)
        var score = 0

        if (toStep == PagadeBoard.FINISH_STEP) score += 2_700
        score += (toStep - fromStep.coerceAtLeast(0)) * 13 + toStep * 4

        if (fromStep < 0 && toStep == 0) {
            score += 340
        }
        if (fromStep < PagadeBoard.HOME_COLUMN_START_STEP && toStep >= PagadeBoard.HOME_COLUMN_START_STEP) {
            score += 620
        }

        if (move.capturedTokens.isNotEmpty()) {
            val capSteps = move.capturedTokens.sumOf { (oppSeat, oppIdx) ->
                (state.tokenSteps[oppSeat]?.getOrNull(oppIdx) ?: 0).coerceAtLeast(3)
            }
            score += 920 + capSteps * 16
            if (ruleset.bonusRollOnCapture) score += 280
        }

        val destSafe = toStep >= PagadeBoard.HOME_COLUMN_START_STEP || destCell in PagadeBoard.flowerSafeCells
        if (destSafe) score += 300

        // Jodi shield strategic evaluation!
        if (ruleset.jodiShieldEnabled && !destSafe) {
            val newFriendlyCountAtDest = next.tokenSteps[aiSeat].orEmpty().count { step ->
                step in 0 until PagadeBoard.HOME_COLUMN_START_STEP &&
                    PagadeBoard.getCellAtStep(aiSeat, totalPlayers, step) == destCell
            }
            if (newFriendlyCountAtDest >= 2) {
                score += 480 // Formed/joined a Jodi shield!
            }
        }
        // Penalize breaking an existing 2-pawn Jodi on an exposed square
        if (ruleset.jodiShieldEnabled && fromStep in 0 until PagadeBoard.HOME_COLUMN_START_STEP) {
            val origCell = PagadeBoard.getCellAtStep(aiSeat, totalPlayers, fromStep)
            if (origCell !in PagadeBoard.flowerSafeCells) {
                val origFriendlyCount = state.tokenSteps[aiSeat].orEmpty().count { step ->
                    step in 0 until PagadeBoard.HOME_COLUMN_START_STEP &&
                        PagadeBoard.getCellAtStep(aiSeat, totalPlayers, step) == origCell
                }
                if (origFriendlyCount == 2) {
                    score -= 360 // Left partner unshielded on an exposed cell
                }
            }
        }

        // Threat check for single unshielded pawns on non-safe squares
        if (difficulty >= AIDifficulty.HARD && !destSafe) {
            val shielded = ruleset.jodiShieldEnabled && next.tokenSteps[aiSeat].orEmpty().count { step ->
                step in 0 until PagadeBoard.HOME_COLUMN_START_STEP &&
                    PagadeBoard.getCellAtStep(aiSeat, totalPlayers, step) == destCell
            } >= 2
            if (!shielded) {
                val risk = computeStickDiceThreat(next, aiSeat, destCell, ruleset)
                score -= (risk * (420 + toStep * 5)).toInt()
            }
        }

        return score
    }

    private fun computeStickDiceThreat(
        state: PagadeGameState,
        aiSeat: Int,
        targetCell: PagadeCell,
        ruleset: PagadeRuleset
    ): Double {
        if (targetCell in PagadeBoard.flowerSafeCells) return 0.0
        val totalPlayers = state.players.size
        var maxRisk = 0.0
        state.tokenSteps.forEach { (oppSeat, oppTokens) ->
            if (oppSeat == aiSeat) return@forEach
            var seatRisk = 0.0
            for (d1 in ruleset.stickDieFaces) {
                for (d2 in ruleset.stickDieFaces) {
                    val possibleSteps = if (ruleset.allowCombinedDiceMove) listOf(d1, d2, d1 + d2) else listOf(d1, d2)
                    val canHit = oppTokens.any { step ->
                        step in 0 until PagadeBoard.HOME_COLUMN_START_STEP &&
                            possibleSteps.any { delta ->
                                val t = step + delta
                                t < PagadeBoard.HOME_COLUMN_START_STEP &&
                                    PagadeBoard.getCellAtStep(oppSeat, totalPlayers, t) == targetCell
                            }
                    }
                    if (canHit) seatRisk += 1.0 / 16.0
                }
            }
            if (seatRisk > maxRisk) maxRisk = seatRisk
        }
        return maxRisk
    }
}
