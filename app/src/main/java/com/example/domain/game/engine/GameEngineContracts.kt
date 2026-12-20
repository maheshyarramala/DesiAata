package com.example.domain.game.engine

import com.example.core.model.GameId
import kotlinx.serialization.Serializable

/**
 * Abstracted player seat identity usable across offline AI, pass-and-play,
 * and future online multiplayer sessions.
 */
@Serializable
data class PlayerSeat(
    val seatIndex: Int,
    val playerId: String,
    val displayName: String,
    val isAi: Boolean = false
)

/**
 * Immutable, serializable configuration for initializing a game engine instance.
 */
@Serializable
data class GameConfiguration(
    val gameId: GameId,
    val rulesetId: String,
    val engineVersion: String,
    val seats: List<PlayerSeat>,
    val randomSeed: Long = 0L
)

/**
 * Marker contract for serializable, immutable game states.
 */
interface GameState {
    val gameId: GameId
    val engineVersion: String
    val moveCount: Int
    val activeSeatIndex: Int
    val isTerminal: Boolean
}

/**
 * Marker contract for UI-independent, serializable player moves.
 */
interface GameMove {
    val seatIndex: Int
    val moveNumber: Int
}

@Serializable
sealed interface GameResult {
    @Serializable
    data class Winner(
        val winningSeatIndex: Int,
        val winningPlayerId: String,
        val reason: String
    ) : GameResult

    @Serializable
    data class Draw(val reason: String) : GameResult

    @Serializable
    data object InProgress : GameResult
}

interface GameRules<S : GameState, M : GameMove> {
    val rulesetId: String
    fun validateMove(state: S, move: M): Boolean
    fun legalMoves(state: S): List<M>
    fun evaluateResult(state: S): GameResult
}

/**
 * Deterministic, UI-independent engine interface that future game bundles implement.
 */
interface GameEngine<S : GameState, M : GameMove> {
    val gameId: GameId
    val engineVersion: String
    val rules: GameRules<S, M>

    fun createInitialState(configuration: GameConfiguration): S
    fun applyMove(state: S, move: M): S
}
