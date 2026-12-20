package com.example.domain.ai

import com.example.core.model.GameId
import com.example.domain.game.engine.GameMove
import com.example.domain.game.engine.GameState
import com.example.domain.game.engine.RulesetSpec
import com.example.domain.game.games.pulimeka.ai.PuliMekaDifficulty
import kotlinx.serialization.Serializable

/**
 * Shared 4-tier offline AI difficulty contract used across strategic and race games.
 */
@Serializable
enum class AIDifficulty(
    val displayName: String,
    val description: String,
    val difficultyLevel: Int
) {
    EASY(
        displayName = "Easy",
        description = "Beginner-friendly opponent that plays naturally with occasional mistakes.",
        difficultyLevel = 1
    ),
    MEDIUM(
        displayName = "Medium",
        description = "Balanced tactical opponent suitable for regular offline play.",
        difficultyLevel = 2
    ),
    HARD(
        displayName = "Hard",
        description = "Strong strategic opponent that spots traps, captures, and strong lines.",
        difficultyLevel = 3
    ),
    EXPERT(
        displayName = "Expert",
        description = "Deepest offline tactical lookahead for experienced players.",
        difficultyLevel = 4
    );

    fun toPuliMekaDifficulty(): PuliMekaDifficulty = when (this) {
        EASY -> PuliMekaDifficulty.EASY
        MEDIUM -> PuliMekaDifficulty.MEDIUM
        HARD -> PuliMekaDifficulty.HARD
        EXPERT -> PuliMekaDifficulty.EXPERT
    }

    companion object {
        fun fromPuliMekaDifficulty(difficulty: PuliMekaDifficulty): AIDifficulty = when (difficulty) {
            PuliMekaDifficulty.EASY -> EASY
            PuliMekaDifficulty.MEDIUM -> MEDIUM
            PuliMekaDifficulty.HARD -> HARD
            PuliMekaDifficulty.EXPERT -> EXPERT
        }

        fun fromStorageKey(key: String?): AIDifficulty? =
            entries.firstOrNull { it.name == key }
    }
}

/**
 * Bounded search limits so offline AI remains responsive and battery-safe on mobile devices.
 */
data class AISearchLimits(
    val maxDepth: Int,
    val timeBudgetMs: Long,
    val maxNodes: Int,
    val useTranspositionTable: Boolean = false,
    val mistakeMargin: Int = 0,
    val randomSeed: Long? = null
) {
    init {
        require(maxDepth >= 1) { "maxDepth must be >= 1." }
        require(timeBudgetMs > 0L) { "timeBudgetMs must be > 0." }
        require(maxNodes >= 1) { "maxNodes must be >= 1." }
    }

    companion object {
        fun forDifficulty(
            difficulty: AIDifficulty,
            randomSeed: Long? = null
        ): AISearchLimits = when (difficulty) {
            AIDifficulty.EASY -> AISearchLimits(
                maxDepth = 1,
                timeBudgetMs = 220L,
                maxNodes = 260,
                useTranspositionTable = false,
                mistakeMargin = 140,
                randomSeed = randomSeed
            )
            AIDifficulty.MEDIUM -> AISearchLimits(
                maxDepth = 2,
                timeBudgetMs = 450L,
                maxNodes = 2_400,
                useTranspositionTable = false,
                mistakeMargin = 35,
                randomSeed = randomSeed
            )
            AIDifficulty.HARD -> AISearchLimits(
                maxDepth = 4,
                timeBudgetMs = 950L,
                maxNodes = 14_000,
                useTranspositionTable = true,
                mistakeMargin = 0,
                randomSeed = randomSeed
            )
            AIDifficulty.EXPERT -> AISearchLimits(
                maxDepth = 5,
                timeBudgetMs = 1_500L,
                maxNodes = 36_000,
                useTranspositionTable = true,
                mistakeMargin = 0,
                randomSeed = randomSeed
            )
        }
    }
}

data class AIConfiguration(
    val gameId: GameId,
    val difficulty: AIDifficulty = AIDifficulty.MEDIUM,
    val limits: AISearchLimits = AISearchLimits.forDifficulty(difficulty),
    val seatIndex: Int = 1,
    val isChanceOnly: Boolean = false,
    val randomSeed: Long? = limits.randomSeed
)

data class AIPlayer(
    val seatIndex: Int,
    val displayName: String,
    val difficulty: AIDifficulty,
    val isAutomatedOpponent: Boolean = false
)

data class AIEvaluation(
    val score: Int,
    val breakdown: Map<String, Int> = emptyMap(),
    val isTerminal: Boolean = false
)

data class AISearchResult<out M>(
    val selectedAction: M,
    val difficulty: AIDifficulty,
    val evaluatedScore: Int,
    val nodesEvaluated: Int,
    val depthReached: Int,
    val elapsedMs: Long,
    val timedOut: Boolean = false,
    val rationale: String = ""
)

sealed interface AIThinkingState {
    data object Idle : AIThinkingState
    data class Thinking(
        val seatIndex: Int,
        val playerName: String,
        val difficulty: AIDifficulty,
        val isChanceOnly: Boolean = false
    ) : AIThinkingState
    data class Completed(
        val seatIndex: Int,
        val elapsedMs: Long,
        val depthReached: Int
    ) : AIThinkingState
    data object Cancelled : AIThinkingState
    data class Error(val message: String) : AIThinkingState
}

interface AIMoveSelector<S, R, M> {
    fun orderMoves(
        state: S,
        legalMoves: List<M>,
        ruleset: R,
        preferredKey: String? = null
    ): List<M>

    fun selectSuboptimalOrTop(
        scoredMoves: List<Pair<M, Int>>,
        limits: AISearchLimits
    ): M
}

interface AISearchEngine<S, R, M> {
    suspend fun searchBestMove(
        state: S,
        legalMoves: List<M>,
        ruleset: R,
        configuration: AIConfiguration
    ): AISearchResult<M>
}

interface GameAI<S : GameState, R : RulesetSpec, M : GameMove> {
    val gameId: GameId
    val isChanceBasedOnly: Boolean get() = false

    suspend fun selectAction(
        state: S,
        ruleset: R,
        configuration: AIConfiguration
    ): AISearchResult<M>
}
