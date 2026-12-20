package com.example.domain.game.games.pulimeka.ai

import com.example.core.model.GameId
import com.example.domain.ai.AIConfiguration
import com.example.domain.ai.AISearchResult
import com.example.domain.ai.AIDifficulty
import com.example.domain.game.games.pulimeka.PuliMekaBoardTopology
import com.example.domain.game.games.pulimeka.PuliMekaGameState
import com.example.domain.game.games.pulimeka.PuliMekaMove
import com.example.domain.game.games.pulimeka.PuliMekaRuleset
import com.example.domain.game.games.pulimeka.PuliMekaStandardBoard
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Adapts the battle-tested Bundle 3 [PuliMekaAIEngine] to the shared [AIConfiguration]/[AISearchResult]
 * contract without breaking existing Bundle 2/3 types or tests.
 */
@Singleton
class PuliMekaAIAdapter @Inject constructor(
    private val puliMekaAIEngine: PuliMekaAIEngine
) {

    val gameId: GameId = GameId.PULI_MEKA

    suspend fun selectAction(
        state: PuliMekaGameState,
        ruleset: PuliMekaRuleset,
        configuration: AIConfiguration
    ): AISearchResult<PuliMekaMove> {
        return selectAction(
            state = state,
            ruleset = ruleset,
            configuration = configuration,
            topology = PuliMekaStandardBoard.topology
        )
    }

    suspend fun selectAction(
        state: PuliMekaGameState,
        ruleset: PuliMekaRuleset,
        configuration: AIConfiguration,
        topology: PuliMekaBoardTopology
    ): AISearchResult<PuliMekaMove> {
        val pmDifficulty = configuration.difficulty.toPuliMekaDifficulty()
        val pmConfig = PuliMekaAIConfig(
            difficulty = pmDifficulty,
            maxDepth = configuration.limits.maxDepth,
            timeBudgetMs = configuration.limits.timeBudgetMs,
            maxNodes = configuration.limits.maxNodes,
            useTranspositionTable = configuration.limits.useTranspositionTable,
            randomSeed = configuration.randomSeed
        )
        val result = puliMekaAIEngine.selectMove(
            state = state,
            difficulty = pmDifficulty,
            topology = topology,
            ruleset = ruleset,
            configOverride = pmConfig
        )
        return AISearchResult(
            selectedAction = result.selectedMove,
            difficulty = AIDifficulty.fromPuliMekaDifficulty(result.difficulty),
            evaluatedScore = result.evaluatedScore,
            nodesEvaluated = result.nodesEvaluated,
            depthReached = result.depthReached,
            elapsedMs = result.elapsedMs,
            timedOut = result.timedOut,
            rationale = "Puli Meka ${result.difficulty.displayName} search"
        )
    }
}
