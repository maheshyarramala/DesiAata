package com.example.domain

import com.example.domain.game.games.pulimeka.PuliMekaEngine
import com.example.domain.game.games.pulimeka.PuliMekaMoveValidator
import com.example.domain.game.games.pulimeka.PuliMekaRulesetCatalog
import com.example.domain.game.games.pulimeka.PuliMekaStandardBoard
import com.example.domain.game.games.pulimeka.ValidationResult
import com.example.domain.game.games.pulimeka.ai.PuliMekaAIConfig
import com.example.domain.game.games.pulimeka.ai.PuliMekaAIEngine
import com.example.domain.game.games.pulimeka.ai.PuliMekaDifficulty
import com.example.domain.game.games.pulimeka.ai.PuliMekaMoveSelector
import com.example.domain.game.games.pulimeka.ai.PuliMekaPositionEvaluator
import com.example.domain.game.games.pulimeka.ai.PuliMekaSearchEngine
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.yield
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PuliMekaSearchAndPerfTest {

    private val topology = PuliMekaStandardBoard.topology
    private val ruleset = PuliMekaRulesetCatalog.CLASSIC_3_VS_15
    private val engine = PuliMekaEngine(PuliMekaMoveValidator())
    private val evaluator = PuliMekaPositionEvaluator(engine)
    private val moveSelector = PuliMekaMoveSelector(engine)
    private val searchEngine = PuliMekaSearchEngine(engine, evaluator, moveSelector)

    @Test
    fun `search engine strictly honors maxNodes budget and always returns a legal move`() = runTest {
        val ai = PuliMekaAIEngine(
            engine = engine,
            evaluator = evaluator,
            moveSelector = moveSelector,
            searchEngine = searchEngine,
            defaultDispatcher = UnconfinedTestDispatcher()
        )
        val initialState = engine.initializeGame("perf_budget_1", ruleset, topology)
        val tightConfig = PuliMekaAIConfig(
            difficulty = PuliMekaDifficulty.EXPERT,
            maxDepth = 6,
            timeBudgetMs = 2_000L,
            maxNodes = 40,
            useTranspositionTable = true
        )

        val result = ai.selectMove(initialState, PuliMekaDifficulty.EXPERT, topology, ruleset, tightConfig)
        assertTrue(result.nodesEvaluated <= tightConfig.maxNodes + 5)
        assertTrue(result.timedOut)
        assertTrue(engine.validateMove(initialState, result.selectedMove, topology, ruleset) is ValidationResult.Valid)
    }

    @Test
    fun `search engine supports cooperative coroutine cancellation and never mutates input state`() = runBlocking {
        val ai = PuliMekaAIEngine(
            engine = engine,
            evaluator = evaluator,
            moveSelector = moveSelector,
            searchEngine = searchEngine,
            defaultDispatcher = Dispatchers.Default
        )
        val initialState = engine.initializeGame("perf_cancel_1", ruleset, topology)
        val snapshotCopy = initialState.copy()
        val deepConfig = PuliMekaAIConfig(
            difficulty = PuliMekaDifficulty.EXPERT,
            maxDepth = 8,
            timeBudgetMs = 10_000L,
            maxNodes = 500_000,
            useTranspositionTable = true
        )

        val deferred = async {
            ai.selectMove(initialState, PuliMekaDifficulty.EXPERT, topology, ruleset, deepConfig)
        }
        yield()
        deferred.cancel(CancellationException("Match restarted"))

        val outcome = runCatching { deferred.await() }
        assertTrue(outcome.isFailure)
        assertTrue(outcome.exceptionOrNull() is CancellationException)
        assertEquals(snapshotCopy, initialState)
    }

    @Test
    fun `expert search with transposition table completes within budget on opening position`() = runBlocking {
        val ai = PuliMekaAIEngine(
            engine = engine,
            evaluator = evaluator,
            moveSelector = moveSelector,
            searchEngine = searchEngine,
            defaultDispatcher = Dispatchers.Default
        )
        val state = engine.initializeGame("perf_expert_1", ruleset, topology)
        val config = PuliMekaAIConfig.forDifficulty(PuliMekaDifficulty.EXPERT)

        val result = ai.selectMove(state, PuliMekaDifficulty.EXPERT, topology, ruleset, config)
        assertTrue(result.elapsedMs <= config.timeBudgetMs + 1_000L)
        assertTrue(result.depthReached >= 1)
        assertTrue(engine.validateMove(state, result.selectedMove, topology, ruleset) is ValidationResult.Valid)
    }
}
