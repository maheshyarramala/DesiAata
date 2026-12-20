package com.example.domain.game.games.snakesandladders.ai

import com.example.core.common.DefaultDispatcher
import com.example.core.model.GameId
import com.example.domain.ai.AIConfiguration
import com.example.domain.ai.AISearchResult
import com.example.domain.ai.GameAI
import com.example.domain.game.engine.RandomSource
import com.example.domain.game.engine.SeededRandomSource
import com.example.domain.game.engine.SystemRandomSource
import com.example.domain.game.games.snakesandladders.SnakesAndLaddersEngine
import com.example.domain.game.games.snakesandladders.SnakesAndLaddersGameState
import com.example.domain.game.games.snakesandladders.SnakesAndLaddersMove
import com.example.domain.game.games.snakesandladders.SnakesAndLaddersRuleset
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Strictly fair automated opponent for Paramapada Sopanam (Snakes & Ladders).
 * Always rolls an unbiased 1..6 die using [SnakesAndLaddersEngine.rollDice] and never biases rolls.
 */
@Singleton
class SnakesAndLaddersAI @Inject constructor(
    private val engine: SnakesAndLaddersEngine,
    @param:DefaultDispatcher private val defaultDispatcher: CoroutineDispatcher = Dispatchers.Default
) : GameAI<SnakesAndLaddersGameState, SnakesAndLaddersRuleset, SnakesAndLaddersMove> {

    override val gameId: GameId = GameId.SNAKES_AND_LADDERS
    override val isChanceBasedOnly: Boolean = true

    override suspend fun selectAction(
        state: SnakesAndLaddersGameState,
        ruleset: SnakesAndLaddersRuleset,
        configuration: AIConfiguration
    ): AISearchResult<SnakesAndLaddersMove> = withContext(defaultDispatcher) {
        val startMs = System.currentTimeMillis()
        val rng: RandomSource = configuration.randomSeed?.let(::SeededRandomSource) ?: SystemRandomSource
        val diceValue = engine.rollDice(rng)
        val move = engine.buildMoveForDice(
            state = state,
            diceValue = diceValue,
            ruleset = ruleset,
            nowEpochMs = state.updatedAtEpochMs + 1L
        )
        check(engine.validateAction(state, move, ruleset) == null) {
            "SnakesAndLaddersAI produced illegal move: $move"
        }
        AISearchResult(
            selectedAction = move,
            difficulty = configuration.difficulty,
            evaluatedScore = move.toSquare,
            nodesEvaluated = 1,
            depthReached = 1,
            elapsedMs = (System.currentTimeMillis() - startMs).coerceAtLeast(0L),
            rationale = "Fair 1–6 automated dice roll ($diceValue)"
        )
    }
}
