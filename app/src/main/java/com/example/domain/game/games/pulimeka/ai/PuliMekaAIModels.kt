package com.example.domain.game.games.pulimeka.ai

import com.example.domain.game.games.pulimeka.PuliMekaMove
import kotlinx.serialization.Serializable

@Serializable
enum class PuliMekaDifficulty(
    val displayName: String,
    val description: String,
    val difficultyLevel: Int
) {
    EASY(
        displayName = "Easy",
        description = "Beginner-friendly opponent that makes occasional mistakes.",
        difficultyLevel = 1
    ),
    MEDIUM(
        displayName = "Medium",
        description = "Balanced tactical opponent suitable for casual play.",
        difficultyLevel = 2
    ),
    HARD(
        displayName = "Hard",
        description = "Strong strategic opponent that avoids traps and looks ahead.",
        difficultyLevel = 3
    ),
    EXPERT(
        displayName = "Expert",
        description = "Deep-search AI opponent designed for experienced players.",
        difficultyLevel = 4
    )
}

data class PuliMekaAIConfig(
    val difficulty: PuliMekaDifficulty,
    val maxDepth: Int,
    val timeBudgetMs: Long,
    val maxNodes: Int,
    val useTranspositionTable: Boolean = false,
    val randomSeed: Long? = null
) {
    init {
        require(maxDepth >= 1) { "maxDepth must be >= 1." }
        require(timeBudgetMs > 0L) { "timeBudgetMs must be > 0." }
        require(maxNodes >= 1) { "maxNodes must be >= 1." }
    }

    companion object {
        fun forDifficulty(
            difficulty: PuliMekaDifficulty,
            randomSeed: Long? = null
        ): PuliMekaAIConfig = when (difficulty) {
            PuliMekaDifficulty.EASY -> PuliMekaAIConfig(
                difficulty = difficulty,
                maxDepth = 1,
                timeBudgetMs = 250L,
                maxNodes = 250,
                useTranspositionTable = false,
                randomSeed = randomSeed
            )
            PuliMekaDifficulty.MEDIUM -> PuliMekaAIConfig(
                difficulty = difficulty,
                maxDepth = 2,
                timeBudgetMs = 500L,
                maxNodes = 3_000,
                useTranspositionTable = false,
                randomSeed = randomSeed
            )
            PuliMekaDifficulty.HARD -> PuliMekaAIConfig(
                difficulty = difficulty,
                maxDepth = 4,
                timeBudgetMs = 1_000L,
                maxNodes = 18_000,
                useTranspositionTable = false,
                randomSeed = randomSeed
            )
            PuliMekaDifficulty.EXPERT -> PuliMekaAIConfig(
                difficulty = difficulty,
                maxDepth = 6,
                timeBudgetMs = 1_800L,
                maxNodes = 55_000,
                useTranspositionTable = true,
                randomSeed = randomSeed
            )
        }
    }
}

data class PuliMekaAIResult(
    val selectedMove: PuliMekaMove,
    val difficulty: PuliMekaDifficulty,
    val evaluatedScore: Int,
    val nodesEvaluated: Int,
    val depthReached: Int,
    val elapsedMs: Long,
    val timedOut: Boolean = false
)
