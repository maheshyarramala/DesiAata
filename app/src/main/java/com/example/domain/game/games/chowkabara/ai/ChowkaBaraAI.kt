package com.example.domain.game.games.chowkabara.ai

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
import com.example.domain.game.games.chowkabara.ChowkaBaraActionType
import com.example.domain.game.games.chowkabara.ChowkaBaraBoard
import com.example.domain.game.games.chowkabara.ChowkaBaraEngine
import com.example.domain.game.games.chowkabara.ChowkaBaraGameState
import com.example.domain.game.games.chowkabara.ChowkaBaraMove
import com.example.domain.game.games.chowkabara.ChowkaBaraRuleset
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.random.Random

@Singleton
class ChowkaBaraAI @Inject constructor(
    private val engine: ChowkaBaraEngine,
    @param:DefaultDispatcher private val defaultDispatcher: CoroutineDispatcher = Dispatchers.Default
) : GameAI<ChowkaBaraGameState, ChowkaBaraRuleset, ChowkaBaraMove> {

    override val gameId: GameId = GameId.CHOWKA_BARA

    override suspend fun selectAction(
        state: ChowkaBaraGameState,
        ruleset: ChowkaBaraRuleset,
        configuration: AIConfiguration
    ): AISearchResult<ChowkaBaraMove> = withContext(defaultDispatcher) {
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
                rationale = "Cast 4 cowrie shells"
            )
        }

        val legalMoves = engine.getLegalTokenMoves(state, state.pendingRollValue, ruleset)
        check(legalMoves.isNotEmpty()) { "No legal Chowka Bara token moves for roll ${state.pendingRollValue}." }

        if (legalMoves.size == 1) {
            val only = legalMoves.first()
            return@withContext AISearchResult(
                selectedAction = only,
                difficulty = configuration.difficulty,
                evaluatedScore = scoreMove(state, only, ruleset, configuration.difficulty),
                nodesEvaluated = 1,
                depthReached = 1,
                elapsedMs = (System.currentTimeMillis() - startMs).coerceAtLeast(0L),
                rationale = "Only legal Chowka Bara token move"
            )
        }

        val scored = legalMoves.map { move ->
            currentCoroutineContext().ensureActive()
            move to scoreMove(state, move, ruleset, configuration.difficulty)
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
            "ChowkaBaraAI produced invalid move: ${chosen.first}"
        }

        AISearchResult(
            selectedAction = chosen.first,
            difficulty = configuration.difficulty,
            evaluatedScore = chosen.second,
            nodesEvaluated = scored.size,
            depthReached = if (configuration.difficulty >= AIDifficulty.HARD) 2 else 1,
            elapsedMs = (System.currentTimeMillis() - startMs).coerceAtLeast(0L),
            rationale = "Chowka Bara ${configuration.difficulty.displayName} tactical race eval"
        )
    }

    private fun scoreMove(
        state: ChowkaBaraGameState,
        move: ChowkaBaraMove,
        ruleset: ChowkaBaraRuleset,
        difficulty: AIDifficulty
    ): Int {
        val outcome = engine.applyAction(state, move, ruleset, state.updatedAtEpochMs + 1L)
        if (outcome !is EngineActionOutcome.Success) return -100_000
        val nextState = outcome.newState
        val aiSeat = state.activeSeatIndex
        if (nextState.isTerminal && nextState.winnerSeatIndex == aiSeat) {
            return 100_000
        }

        val totalPlayers = state.players.size
        val toStep = move.toStep ?: 0
        val fromStep = move.fromStep ?: -1
        val destCell = ChowkaBaraBoard.getCellAtStep(aiSeat, totalPlayers, toStep)

        var score = 0
        // Exact finish to Center Mane is high priority
        if (toStep == ChowkaBaraBoard.FINISH_STEP) score += 2_400

        // Progress value
        score += (toStep - fromStep) * 18 + toStep * 9

        // Unlocking the inner ring capture gate is critical in classic Chowka Bara
        val hadCaptureBefore = (state.capturesBySeat[aiSeat] ?: 0) > 0
        if (move.capturedTokens.isNotEmpty()) {
            val capturedProgress = move.capturedTokens.sumOf { (oppSeat, oppIdx) ->
                (state.tokenSteps[oppSeat]?.getOrNull(oppIdx) ?: 0).coerceAtLeast(1)
            }
            score += 950 + capturedProgress * 30
            if (ruleset.requireCaptureForInnerRing && !hadCaptureBefore) {
                score += 1_500 // Huge strategic unlock
            }
            if (ruleset.bonusTurnOnCapture) score += 260
        }

        // Safe sanctuary landing vs leaving safe sanctuary
        val destSafe = destCell in ChowkaBaraBoard.safeCells || toStep == ChowkaBaraBoard.FINISH_STEP
        val fromSafe = fromStep in 0 until ChowkaBaraBoard.FINISH_STEP &&
            ChowkaBaraBoard.getCellAtStep(aiSeat, totalPlayers, fromStep) in ChowkaBaraBoard.safeCells
        if (destSafe) score += 310
        if (fromSafe && !destSafe) score -= 110

        // Entering inner spiral after unlock
        if (fromStep < ChowkaBaraBoard.INNER_RING_START_STEP && toStep >= ChowkaBaraBoard.INNER_RING_START_STEP) {
            score += 280
        }

        // Expectimax opponent threat analysis (Hard / Expert)
        if (difficulty >= AIDifficulty.HARD && toStep < ChowkaBaraBoard.FINISH_STEP) {
            val destThreat = computeCaptureProbabilityScore(nextState, aiSeat, destCell, ruleset)
            score -= (destThreat * 520).toInt()
            if (fromStep in 0 until ChowkaBaraBoard.FINISH_STEP && !fromSafe) {
                val origCell = ChowkaBaraBoard.getCellAtStep(aiSeat, totalPlayers, fromStep)
                val escapedThreat = computeCaptureProbabilityScore(state, aiSeat, origCell, ruleset)
                score += (escapedThreat * 380).toInt()
            }
        }

        // Expert tie-breaker: prefer advancing furthest non-stuck token or bringing reserve token onto board
        if (difficulty == AIDifficulty.EXPERT && fromStep <= 0) {
            score += 90
        }

        return score
    }

    /**
     * Probability that any opponent can hit [targetCell] on their next 4-cowrie throw.
     * Binomial probabilities for 4 cowries: 1 -> 4/16, 2 -> 6/16, 3 -> 4/16, 4 -> 1/16, 8 -> 1/16.
     */
    private fun computeCaptureProbabilityScore(
        state: ChowkaBaraGameState,
        aiSeat: Int,
        targetCell: com.example.domain.game.games.chowkabara.GridCell,
        ruleset: ChowkaBaraRuleset
    ): Double {
        if (targetCell in ChowkaBaraBoard.safeCells) return 0.0
        val totalPlayers = state.players.size
        var maxRisk = 0.0
        state.tokenSteps.forEach { (oppSeat, oppTokens) ->
            if (oppSeat == aiSeat) return@forEach
            val oppHasCapture = (state.capturesBySeat[oppSeat] ?: 0) > 0
            val hittingRolls = mutableSetOf<Int>()
            for ((roll, _) in FOUR_COWRIE_WEIGHTS) {
                for (step in oppTokens) {
                    if (step < 0 || step >= ChowkaBaraBoard.FINISH_STEP) continue
                    val target = step + roll
                    if (target >= ChowkaBaraBoard.FINISH_STEP) continue
                    if (ruleset.requireCaptureForInnerRing &&
                        target >= ChowkaBaraBoard.INNER_RING_START_STEP &&
                        !oppHasCapture
                    ) continue
                    if (ChowkaBaraBoard.getCellAtStep(oppSeat, totalPlayers, target) == targetCell) {
                        hittingRolls += roll
                    }
                }
            }
            val seatRisk = hittingRolls.sumOf { FOUR_COWRIE_WEIGHTS[it] ?: 0.0 }
            if (seatRisk > maxRisk) maxRisk = seatRisk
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
