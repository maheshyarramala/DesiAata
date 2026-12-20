package com.example.domain.game.games.pachisi.ai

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
import com.example.domain.game.games.pachisi.PachisiActionType
import com.example.domain.game.games.pachisi.PachisiBoard
import com.example.domain.game.games.pachisi.PachisiCell
import com.example.domain.game.games.pachisi.PachisiEngine
import com.example.domain.game.games.pachisi.PachisiGameState
import com.example.domain.game.games.pachisi.PachisiMove
import com.example.domain.game.games.pachisi.PachisiRuleset
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.random.Random

@Singleton
class PachisiAI @Inject constructor(
    private val engine: PachisiEngine,
    @param:DefaultDispatcher private val defaultDispatcher: CoroutineDispatcher = Dispatchers.Default
) : GameAI<PachisiGameState, PachisiRuleset, PachisiMove> {

    override val gameId: GameId = GameId.PACHISI

    override suspend fun selectAction(
        state: PachisiGameState,
        ruleset: PachisiRuleset,
        configuration: AIConfiguration
    ): AISearchResult<PachisiMove> = withContext(defaultDispatcher) {
        val startMs = System.currentTimeMillis()
        val rng: RandomSource = configuration.randomSeed?.let(::SeededRandomSource) ?: SystemRandomSource

        if (state.pendingRollValue == null) {
            val throwMove = engine.throwCowries(state, ruleset, rng, state.updatedAtEpochMs + 1L)
            check(engine.validateAction(state, throwMove, ruleset) == null)
            return@withContext AISearchResult(
                selectedAction = throwMove,
                difficulty = configuration.difficulty,
                evaluatedScore = 0,
                nodesEvaluated = 1,
                depthReached = 1,
                elapsedMs = (System.currentTimeMillis() - startMs).coerceAtLeast(0L),
                rationale = "Cast 6 cowries"
            )
        }

        val legalMoves = engine.getLegalActions(state, ruleset)
        check(legalMoves.isNotEmpty()) {
            "No legal Pachisi moves for roll ${state.pendingRollValue}."
        }

        if (legalMoves.size == 1) {
            val only = legalMoves.first()
            return@withContext AISearchResult(
                selectedAction = only,
                difficulty = configuration.difficulty,
                evaluatedScore = scoreMove(state, only, ruleset, configuration.difficulty),
                nodesEvaluated = 1,
                depthReached = 1,
                elapsedMs = (System.currentTimeMillis() - startMs).coerceAtLeast(0L),
                rationale = "Only legal Pachisi move"
            )
        }

        val scored = legalMoves.map { move ->
            currentCoroutineContext().ensureActive()
            move to scoreMove(state, move, ruleset, configuration.difficulty)
        }.sortedByDescending { it.second }

        val chosen = when (configuration.difficulty) {
            AIDifficulty.EASY -> {
                val rand = configuration.randomSeed?.let(::Random) ?: Random.Default
                // Easy rarely uses voluntary PASS_TURN if any token move exists
                val movePool = scored.filter { it.first.actionType == PachisiActionType.MOVE_TOKEN }.ifEmpty { scored }.take(3)
                if (movePool.size > 1 && rand.nextInt(100) < 45) movePool[rand.nextInt(movePool.size)] else movePool.first()
            }
            AIDifficulty.MEDIUM -> {
                val rand = configuration.randomSeed?.let(::Random) ?: Random.Default
                val nearTop = scored.filter { scored.first().second - it.second <= 45 }
                if (nearTop.size > 1 && rand.nextInt(100) < 20) nearTop[rand.nextInt(nearTop.size)] else scored.first()
            }
            AIDifficulty.HARD, AIDifficulty.EXPERT -> scored.first()
        }

        check(engine.validateAction(state, chosen.first, ruleset) == null) {
            "PachisiAI produced invalid move: ${chosen.first}"
        }

        AISearchResult(
            selectedAction = chosen.first,
            difficulty = configuration.difficulty,
            evaluatedScore = chosen.second,
            nodesEvaluated = scored.size,
            depthReached = if (configuration.difficulty >= AIDifficulty.HARD) 2 else 1,
            elapsedMs = (System.currentTimeMillis() - startMs).coerceAtLeast(0L),
            rationale = "Pachisi ${configuration.difficulty.displayName} 6-cowrie evaluation"
        )
    }

    private fun scoreMove(
        state: PachisiGameState,
        move: PachisiMove,
        ruleset: PachisiRuleset,
        difficulty: AIDifficulty
    ): Int {
        val aiSeat = state.activeSeatIndex
        if (move.actionType == PachisiActionType.PASS_TURN) {
            // Baseline for passing: neutral-negative unless all token moves expose high-value pawns!
            return -25
        }

        val outcome = engine.applyAction(state, move, ruleset, state.updatedAtEpochMs + 1L)
        if (outcome !is EngineActionOutcome.Success) return -100_000
        val next = outcome.newState
        if (next.isTerminal && next.winnerSeatIndex != null) {
            val aiTeam = state.players.firstOrNull { it.seatIndex == aiSeat }?.teamIndex
            val winTeam = state.players.firstOrNull { it.seatIndex == next.winnerSeatIndex }?.teamIndex
            val won = next.winnerSeatIndex == aiSeat ||
                (ruleset.teamPartnershipEnabled && aiTeam != null && aiTeam == winTeam)
            if (won) return 100_000
        }

        val totalPlayers = state.players.size
        val fromStep = move.fromStep ?: -1
        val toStep = move.toStep ?: 0
        val destCell = PachisiBoard.getCellAtStep(aiSeat, totalPlayers, toStep)
        var score = 0

        if (toStep == PachisiBoard.FINISH_STEP) score += 2_800
        score += (toStep - fromStep.coerceAtLeast(0)) * 12 + toStep * 4

        if (fromStep < 0 && toStep == 0) {
            score += 360
        }

        // Entering protected home return lane (step 76..82)
        if (fromStep < PachisiBoard.HOME_COLUMN_RETURN_START_STEP &&
            toStep >= PachisiBoard.HOME_COLUMN_RETURN_START_STEP
        ) {
            score += 650
        }

        // Captures
        if (move.capturedTokens.isNotEmpty()) {
            val capturedValue = move.capturedTokens.sumOf { (oppSeat, oppIdx) ->
                (state.tokenSteps[oppSeat]?.getOrNull(oppIdx) ?: 0).coerceAtLeast(4)
            }
            score += 900 + capturedValue * 16
            if (ruleset.bonusThrowOnCapture) score += 280
        }

        val isDestSafe = toStep == PachisiBoard.FINISH_STEP ||
            toStep in PachisiBoard.HOME_COLUMN_RETURN_START_STEP until PachisiBoard.FINISH_STEP ||
            destCell in PachisiBoard.castleSafeCells ||
            destCell in PachisiBoard.charkoniCells

        val wasFromSafe = fromStep >= 0 && (
            fromStep in PachisiBoard.HOME_COLUMN_RETURN_START_STEP until PachisiBoard.FINISH_STEP ||
                PachisiBoard.getCellAtStep(aiSeat, totalPlayers, fromStep) in PachisiBoard.castleSafeCells ||
                PachisiBoard.getCellAtStep(aiSeat, totalPlayers, fromStep) in PachisiBoard.charkoniCells
            )

        if (isDestSafe) score += 320
        if (wasFromSafe && !isDestSafe) score -= 180

        if (difficulty >= AIDifficulty.HARD && !isDestSafe) {
            val destRisk = computeSixCowrieRisk(next, aiSeat, destCell, ruleset)
            val riskPenalty = (destRisk * (450 + toStep * 6)).toInt()
            score -= riskPenalty

            if (fromStep in 0 until PachisiBoard.HOME_COLUMN_RETURN_START_STEP && !wasFromSafe) {
                val origCell = PachisiBoard.getCellAtStep(aiSeat, totalPlayers, fromStep)
                val oldRisk = computeSixCowrieRisk(state, aiSeat, origCell, ruleset)
                score += (oldRisk * (360 + fromStep * 5)).toInt()
            }
        }

        // 2v2 Partnership bonus: if own pawns are already finished, value helping partner progress / avoiding harm
        if (ruleset.teamPartnershipEnabled && state.players.size == 4) {
            val allySeat = (aiSeat + 2) % 4
            val allyAtCell = state.tokenSteps[allySeat].orEmpty().any { step ->
                step in 0 until PachisiBoard.FINISH_STEP &&
                    PachisiBoard.getCellAtStep(allySeat, totalPlayers, step) == destCell
            }
            if (allyAtCell && isDestSafe) score += 70
        }

        return score
    }

    private fun computeSixCowrieRisk(
        state: PachisiGameState,
        aiSeat: Int,
        targetCell: PachisiCell,
        ruleset: PachisiRuleset
    ): Double {
        if (targetCell in PachisiBoard.castleSafeCells || targetCell in PachisiBoard.charkoniCells) {
            return 0.0
        }
        val totalPlayers = state.players.size
        val aiTeam = state.players.firstOrNull { it.seatIndex == aiSeat }?.teamIndex
        var maxRisk = 0.0
        state.tokenSteps.forEach { (oppSeat, oppTokens) ->
            if (oppSeat == aiSeat) return@forEach
            if (ruleset.teamPartnershipEnabled && aiTeam != null) {
                val oppTeam = state.players.firstOrNull { it.seatIndex == oppSeat }?.teamIndex
                if (oppTeam == aiTeam) return@forEach
            }
            val hittingRolls = mutableSetOf<Int>()
            for ((roll, _) in SIX_COWRIE_WEIGHTS) {
                for (step in oppTokens) {
                    if (step < 0 || step >= PachisiBoard.HOME_COLUMN_RETURN_START_STEP) continue
                    val target = step + roll
                    if (target >= PachisiBoard.HOME_COLUMN_RETURN_START_STEP) continue
                    if (PachisiBoard.getCellAtStep(oppSeat, totalPlayers, target) == targetCell) {
                        hittingRolls += roll
                    }
                }
            }
            val risk = hittingRolls.sumOf { SIX_COWRIE_WEIGHTS[it] ?: 0.0 }
            if (risk > maxRisk) maxRisk = risk
        }
        return maxRisk
    }

    companion object {
        // 6 cowries binomial probabilities out of 64
        private val SIX_COWRIE_WEIGHTS = mapOf(
            25 to 1.0 / 64.0,
            10 to 6.0 / 64.0,
            2 to 15.0 / 64.0,
            3 to 20.0 / 64.0,
            4 to 15.0 / 64.0,
            5 to 6.0 / 64.0,
            6 to 1.0 / 64.0
        )
    }
}
