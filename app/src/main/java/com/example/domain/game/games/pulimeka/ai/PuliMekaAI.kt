package com.example.domain.game.games.pulimeka.ai

import com.example.core.common.DefaultDispatcher
import com.example.domain.game.games.pulimeka.PuliMekaBoardTopology
import com.example.domain.game.games.pulimeka.PuliMekaEngine
import com.example.domain.game.games.pulimeka.PuliMekaGameState
import com.example.domain.game.games.pulimeka.PuliMekaMatchStatus
import com.example.domain.game.games.pulimeka.PuliMekaPhase
import com.example.domain.game.games.pulimeka.PuliMekaRuleset
import com.example.domain.game.games.pulimeka.PuliMekaRulesetCatalog
import com.example.domain.game.games.pulimeka.PuliMekaStandardBoard
import com.example.domain.game.games.pulimeka.ValidationResult
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Primary entry point for the offline Puli Meka AI opponent.
 * Strictly respects [PuliMekaEngine] rulesets, move validation, and legal moves.
 */
interface PuliMekaAI {
    suspend fun selectMove(
        state: PuliMekaGameState,
        difficulty: PuliMekaDifficulty,
        topology: PuliMekaBoardTopology = PuliMekaStandardBoard.topology,
        ruleset: PuliMekaRuleset = PuliMekaRulesetCatalog.getById(state.rulesetId),
        configOverride: PuliMekaAIConfig? = null
    ): PuliMekaAIResult
}

@Singleton
class PuliMekaAIEngine @Inject constructor(
    private val engine: PuliMekaEngine,
    private val evaluator: PuliMekaPositionEvaluator,
    private val moveSelector: PuliMekaMoveSelector,
    private val searchEngine: PuliMekaSearchEngine,
    @param:DefaultDispatcher private val defaultDispatcher: CoroutineDispatcher = Dispatchers.Default
) : PuliMekaAI {

    override suspend fun selectMove(
        state: PuliMekaGameState,
        difficulty: PuliMekaDifficulty,
        topology: PuliMekaBoardTopology,
        ruleset: PuliMekaRuleset,
        configOverride: PuliMekaAIConfig?
    ): PuliMekaAIResult = withContext(defaultDispatcher) {
        check(state.matchStatus == PuliMekaMatchStatus.IN_PROGRESS && state.phase != PuliMekaPhase.COMPLETED) {
            "Cannot compute AI move for non-active match status ${state.matchStatus} in phase ${state.phase}."
        }

        val legalMoves = engine.getLegalMoves(state, topology, ruleset)
        check(legalMoves.isNotEmpty()) {
            "No legal moves available for ${state.currentPlayer} at moveCount=${state.moveCount}."
        }

        val config = configOverride ?: PuliMekaAIConfig.forDifficulty(difficulty)

        val result = when (difficulty) {
            PuliMekaDifficulty.EASY -> {
                val startMs = System.currentTimeMillis()
                val chosen = moveSelector.selectEasyMove(
                    state = state,
                    legalMoves = legalMoves,
                    topology = topology,
                    ruleset = ruleset,
                    randomSeed = config.randomSeed
                )
                val eval = evaluator.evaluate(state, state.currentPlayer, topology, ruleset)
                PuliMekaAIResult(
                    selectedMove = chosen,
                    difficulty = difficulty,
                    evaluatedScore = eval,
                    nodesEvaluated = legalMoves.size.coerceAtLeast(1),
                    depthReached = 1,
                    elapsedMs = (System.currentTimeMillis() - startMs).coerceAtLeast(0L),
                    timedOut = false
                )
            }
            PuliMekaDifficulty.MEDIUM,
            PuliMekaDifficulty.HARD,
            PuliMekaDifficulty.EXPERT -> {
                searchEngine.searchBestMove(
                    state = state,
                    legalMoves = legalMoves,
                    config = config,
                    topology = topology,
                    ruleset = ruleset
                )
            }
        }

        // Defensive verification against the authoritative rule engine
        val validation = engine.validateMove(state, result.selectedMove, topology, ruleset)
        check(validation is ValidationResult.Valid) {
            "AI produced an invalid move (${result.selectedMove}): $validation"
        }

        result
    }
}
