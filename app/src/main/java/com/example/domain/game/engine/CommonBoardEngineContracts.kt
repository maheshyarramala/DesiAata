package com.example.domain.game.engine

import com.example.core.model.GameId
import com.example.core.model.MatchMode
import kotlinx.serialization.Serializable
import kotlin.random.Random

/**
 * Deterministic-capable random number source for game engines and unit tests.
 * Never call kotlin.random.Random.Default directly inside an engine; inject RandomSource instead.
 */
interface RandomSource {
    fun nextInt(bound: Int): Int
    fun nextBoolean(): Boolean = nextInt(2) == 0
}

object SystemRandomSource : RandomSource {
    override fun nextInt(bound: Int): Int = Random.nextInt(bound)
}

class SeededRandomSource(seed: Long) : RandomSource {
    private val rng = Random(seed)
    override fun nextInt(bound: Int): Int = rng.nextInt(bound)
}

class ScriptedRandomSource(private val values: List<Int>) : RandomSource {
    private var cursor = 0
    override fun nextInt(bound: Int): Int {
        require(bound > 0) { "Bound must be positive" }
        if (values.isEmpty()) return 0
        val v = values[cursor % values.size]
        cursor++
        return Math.floorMod(v, bound)
    }
}

/**
 * Common metadata contract implemented by every regional game ruleset.
 */
interface RulesetSpec {
    val rulesetId: String
    val version: String
    val displayName: String
    val description: String
    val ruleHighlights: List<String>
}

@Serializable
enum class TraditionalMatchStatus {
    NOT_STARTED,
    IN_PROGRESS,
    PAUSED,
    COMPLETED
}

@Serializable
enum class TraditionalColorToken(
    val displayName: String,
    val primaryHex: Long,
    val darkHex: Long
) {
    AMBER_GOLD("Antique Gold", 0xFFD6A84B, 0xFF7D5A14),
    TERRACOTTA("Terracotta", 0xFFC47C42, 0xFF6B280D),
    IVORY("Royal Ivory", 0xFFF6F0E4, 0xFF9C8862),
    EMERALD("Temple Jade", 0xFF4CAF84, 0xFF19583D),
    INDIGO("Deep Indigo", 0xFF4D7EC9, 0xFF1C3866)
}

@Serializable
data class TraditionalPlayerConfig(
    val seatIndex: Int,
    val displayName: String,
    val colorToken: TraditionalColorToken,
    val teamIndex: Int? = null,
    val isAi: Boolean = false,
    val playerId: String? = null
)

@Serializable
data class TraditionalMatchConfig(
    val isPracticeMode: Boolean = false,
    val players: List<TraditionalPlayerConfig>,
    val matchMode: MatchMode = MatchMode.HUMAN_VS_HUMAN,
    val aiDifficulty: String? = null
)

sealed interface EngineActionOutcome<out S> {
    data class Success<S>(val newState: S) : EngineActionOutcome<S>
    data class Failure(
        val errorCode: String,
        val message: String
    ) : EngineActionOutcome<Nothing>
}

/**
 * Shared contract implemented independently by each traditional game engine
 * (Navakankari, Alquerque, Snakes & Ladders, Chowka Bara, Ashta Chamma, Pachisi, Pagade).
 */
interface TraditionalGameEngine<R : RulesetSpec, S : GameState, M : GameMove> {
    val gameId: GameId
    val engineVersion: String
    val defaultRuleset: R
    val availableRulesets: List<R>

    fun getRuleset(rulesetId: String): R =
        availableRulesets.firstOrNull { it.rulesetId == rulesetId } ?: defaultRuleset

    fun initializeMatch(
        matchId: String,
        ruleset: R = defaultRuleset,
        players: List<TraditionalPlayerConfig>,
        nowEpochMs: Long = System.currentTimeMillis()
    ): S

    fun getLegalActions(state: S, ruleset: R): List<M>

    fun validateAction(state: S, action: M, ruleset: R): String?

    fun applyAction(
        state: S,
        action: M,
        ruleset: R,
        nowEpochMs: Long = System.currentTimeMillis()
    ): EngineActionOutcome<S>

    fun evaluateResult(state: S, ruleset: R): GameResult

    fun reconstructFromMoves(
        matchId: String,
        ruleset: R,
        players: List<TraditionalPlayerConfig>,
        moves: List<M>,
        createdAtEpochMs: Long = 0L
    ): EngineActionOutcome<S>
}

/**
 * Helper for casting cowrie shells cleanly with a deterministic RandomSource.
 */
object CowrieShellThrower {
    fun throwShells(shellCount: Int, randomSource: RandomSource): List<Boolean> {
        require(shellCount > 0) { "Shell count must be positive." }
        return List(shellCount) { randomSource.nextBoolean() }
    }
}
