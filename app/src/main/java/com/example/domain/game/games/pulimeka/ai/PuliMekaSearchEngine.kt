package com.example.domain.game.games.pulimeka.ai

import com.example.domain.game.games.pulimeka.PuliMekaActionResult
import com.example.domain.game.games.pulimeka.PuliMekaBoardTopology
import com.example.domain.game.games.pulimeka.PuliMekaEngine
import com.example.domain.game.games.pulimeka.PuliMekaGameState
import com.example.domain.game.games.pulimeka.PuliMekaMatchStatus
import com.example.domain.game.games.pulimeka.PuliMekaMove
import com.example.domain.game.games.pulimeka.PuliMekaPlayer
import com.example.domain.game.games.pulimeka.PuliMekaRuleset
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.max
import kotlin.math.min

/**
 * Minimax + Alpha-Beta search engine with iterative deepening, cooperative coroutine
 * cancellation, strict node & time budgets, move ordering, and bounded transposition table.
 */
@Singleton
class PuliMekaSearchEngine @Inject constructor(
    private val engine: PuliMekaEngine,
    private val evaluator: PuliMekaPositionEvaluator,
    private val moveSelector: PuliMekaMoveSelector
) {

    private enum class BoundFlag {
        EXACT,
        LOWER_BOUND,
        UPPER_BOUND
    }

    private data class TranspositionEntry(
        val depth: Int,
        val score: Int,
        val flag: BoundFlag,
        val bestMoveKey: String?
    )

    private class BudgetAbortedException : RuntimeException(null, null, false, false)

    private class SearchContext(
        val aiRole: PuliMekaPlayer,
        val topology: PuliMekaBoardTopology,
        val ruleset: PuliMekaRuleset,
        val config: PuliMekaAIConfig,
        val startTimeMs: Long,
        val transpositionTable: MutableMap<String, TranspositionEntry>?
    ) {
        var nodesVisited: Int = 0
        var budgetExceeded: Boolean = false
    }

    suspend fun searchBestMove(
        state: PuliMekaGameState,
        legalMoves: List<PuliMekaMove>,
        config: PuliMekaAIConfig,
        topology: PuliMekaBoardTopology,
        ruleset: PuliMekaRuleset
    ): PuliMekaAIResult {
        val startMs = System.currentTimeMillis()
        val aiRole = state.currentPlayer
        val orderedRootMoves = moveSelector.orderMoves(state, legalMoves, topology, ruleset)

        // Single legal move needs zero deep search
        if (orderedRootMoves.size == 1) {
            return PuliMekaAIResult(
                selectedMove = orderedRootMoves.first(),
                difficulty = config.difficulty,
                evaluatedScore = evaluator.evaluate(state, aiRole, topology, ruleset),
                nodesEvaluated = 1,
                depthReached = 1,
                elapsedMs = (System.currentTimeMillis() - startMs).coerceAtLeast(0L),
                timedOut = false
            )
        }

        val tt = if (config.useTranspositionTable) {
            LinkedHashMap<String, TranspositionEntry>(1024, 0.75f, true)
        } else {
            null
        }
        val searchCtx = SearchContext(
            aiRole = aiRole,
            topology = topology,
            ruleset = ruleset,
            config = config,
            startTimeMs = startMs,
            transpositionTable = tt
        )

        var bestMoveOverall: PuliMekaMove = orderedRootMoves.first()
        var bestScoreOverall: Int = Int.MIN_VALUE / 2
        var deepestCompletedDepth = 0

        // Iterative deepening from depth 1 up to config.maxDepth
        for (targetDepth in 1..config.maxDepth) {
            currentCoroutineContext().ensureActive()

            val elapsed = System.currentTimeMillis() - startMs
            if (targetDepth > 1 && (elapsed >= config.timeBudgetMs || searchCtx.nodesVisited >= config.maxNodes)) {
                searchCtx.budgetExceeded = true
                break
            }

            try {
                val rootKey = buildBoardKey(state)
                val ttPreferredMove = tt?.get(rootKey)?.bestMoveKey
                    ?: PuliMekaMoveSelector.moveSignature(bestMoveOverall)
                val rootCandidates = moveSelector.orderMoves(
                    state = state,
                    legalMoves = legalMoves,
                    topology = topology,
                    ruleset = ruleset,
                    preferredMoveKey = ttPreferredMove
                )

                var alpha = -INFINITY
                val beta = INFINITY
                var bestMoveThisDepth = rootCandidates.first()
                var bestScoreThisDepth = -INFINITY
                var completedAtLeastOneMoveThisDepth = false

                for (move in rootCandidates) {
                    currentCoroutineContext().ensureActive()
                    val result = engine.applyMove(
                        state = state,
                        move = move,
                        topology = topology,
                        ruleset = ruleset,
                        nowEpochMs = state.updatedAtEpochMs + 1L
                    )
                    if (result !is PuliMekaActionResult.Success) continue

                    val score = if (result.newState.matchStatus == PuliMekaMatchStatus.COMPLETED) {
                        evaluator.evaluate(result.newState, aiRole, topology, ruleset)
                    } else {
                        alphaBeta(
                            state = result.newState,
                            depth = targetDepth - 1,
                            alphaInitial = alpha,
                            betaInitial = beta,
                            maximizing = false,
                            ctx = searchCtx
                        )
                    }

                    completedAtLeastOneMoveThisDepth = true
                    if (score > bestScoreThisDepth) {
                        bestScoreThisDepth = score
                        bestMoveThisDepth = move
                    }
                    alpha = max(alpha, bestScoreThisDepth)
                    if (score >= IMMEDIATE_WIN_CUTOFF) {
                        break
                    }
                }

                if (completedAtLeastOneMoveThisDepth) {
                    bestMoveOverall = bestMoveThisDepth
                    bestScoreOverall = bestScoreThisDepth
                    deepestCompletedDepth = targetDepth
                    storeTransposition(
                        tt = tt,
                        key = rootKey,
                        depth = targetDepth,
                        score = bestScoreThisDepth,
                        flag = BoundFlag.EXACT,
                        bestMove = bestMoveThisDepth
                    )
                }

                // Stop early if a forced win is already proven
                if (bestScoreOverall >= IMMEDIATE_WIN_CUTOFF) {
                    break
                }
            } catch (_: BudgetAbortedException) {
                searchCtx.budgetExceeded = true
                break
            }
        }

        // For Medium difficulty, introduce tiny deterministic tie noise only when top scores are essentially identical
        // so it plays predictably yet naturally without blundering tactical wins/captures.
        val totalElapsed = (System.currentTimeMillis() - startMs).coerceAtLeast(0L)
        return PuliMekaAIResult(
            selectedMove = bestMoveOverall,
            difficulty = config.difficulty,
            evaluatedScore = if (bestScoreOverall == Int.MIN_VALUE / 2) 0 else bestScoreOverall,
            nodesEvaluated = searchCtx.nodesVisited.coerceAtLeast(1),
            depthReached = deepestCompletedDepth.coerceAtLeast(1),
            elapsedMs = totalElapsed,
            timedOut = searchCtx.budgetExceeded
        )
    }

    private suspend fun alphaBeta(
        state: PuliMekaGameState,
        depth: Int,
        alphaInitial: Int,
        betaInitial: Int,
        maximizing: Boolean,
        ctx: SearchContext
    ): Int {
        currentCoroutineContext().ensureActive()

        ctx.nodesVisited++
        if (ctx.nodesVisited > ctx.config.maxNodes) {
            ctx.budgetExceeded = true
            throw BudgetAbortedException()
        }
        // Check clock periodically to minimize System.currentTimeMillis() overhead
        if ((ctx.nodesVisited and 63) == 0) {
            if (System.currentTimeMillis() - ctx.startTimeMs >= ctx.config.timeBudgetMs) {
                ctx.budgetExceeded = true
                throw BudgetAbortedException()
            }
        }

        if (state.matchStatus == PuliMekaMatchStatus.COMPLETED) {
            return evaluator.evaluate(state, ctx.aiRole, ctx.topology, ctx.ruleset)
        }
        if (depth <= 0) {
            return evaluator.evaluate(state, ctx.aiRole, ctx.topology, ctx.ruleset)
        }

        var alpha = alphaInitial
        var beta = betaInitial
        val boardKey = if (ctx.transpositionTable != null) buildBoardKey(state) else null
        var ttMoveKey: String? = null

        if (boardKey != null && ctx.transpositionTable != null) {
            val cached = ctx.transpositionTable[boardKey]
            if (cached != null) {
                ttMoveKey = cached.bestMoveKey
                if (cached.depth >= depth) {
                    when (cached.flag) {
                        BoundFlag.EXACT -> return cached.score
                        BoundFlag.LOWER_BOUND -> alpha = max(alpha, cached.score)
                        BoundFlag.UPPER_BOUND -> beta = min(beta, cached.score)
                    }
                    if (alpha >= beta) {
                        return cached.score
                    }
                }
            }
        }

        val legalMoves = engine.getLegalMoves(state, ctx.topology, ctx.ruleset)
        if (legalMoves.isEmpty()) {
            return evaluator.evaluate(state, ctx.aiRole, ctx.topology, ctx.ruleset)
        }

        val orderedMoves = moveSelector.orderMoves(
            state = state,
            legalMoves = legalMoves,
            topology = ctx.topology,
            ruleset = ctx.ruleset,
            preferredMoveKey = ttMoveKey
        )

        var bestScore = if (maximizing) -INFINITY else INFINITY
        var bestMove: PuliMekaMove? = null

        for (move in orderedMoves) {
            val transition = engine.applyMove(
                state = state,
                move = move,
                topology = ctx.topology,
                ruleset = ctx.ruleset,
                nowEpochMs = state.updatedAtEpochMs + 1L
            )
            if (transition !is PuliMekaActionResult.Success) continue

            val childScore = alphaBeta(
                state = transition.newState,
                depth = depth - 1,
                alphaInitial = alpha,
                betaInitial = beta,
                maximizing = !maximizing,
                ctx = ctx
            )

            if (maximizing) {
                if (childScore > bestScore) {
                    bestScore = childScore
                    bestMove = move
                }
                alpha = max(alpha, bestScore)
            } else {
                if (childScore < bestScore) {
                    bestScore = childScore
                    bestMove = move
                }
                beta = min(beta, bestScore)
            }

            if (alpha >= beta) {
                break
            }
        }

        if (boardKey != null && ctx.transpositionTable != null) {
            val flag = when {
                bestScore <= alphaInitial -> BoundFlag.UPPER_BOUND
                bestScore >= betaInitial -> BoundFlag.LOWER_BOUND
                else -> BoundFlag.EXACT
            }
            storeTransposition(ctx.transpositionTable, boardKey, depth, bestScore, flag, bestMove)
        }

        return bestScore
    }

    private fun storeTransposition(
        tt: MutableMap<String, TranspositionEntry>?,
        key: String,
        depth: Int,
        score: Int,
        flag: BoundFlag,
        bestMove: PuliMekaMove?
    ) {
        if (tt == null) return
        if (tt.size >= MAX_TT_ENTRIES && !tt.containsKey(key)) {
            val firstKey = tt.keys.firstOrNull()
            if (firstKey != null) tt.remove(firstKey)
        }
        val existing = tt[key]
        if (existing == null || depth >= existing.depth) {
            tt[key] = TranspositionEntry(
                depth = depth,
                score = score,
                flag = flag,
                bestMoveKey = bestMove?.let { PuliMekaMoveSelector.moveSignature(it) }
            )
        }
    }

    private fun buildBoardKey(state: PuliMekaGameState): String {
        val boardSig = state.boardOccupancy.entries
            .sortedBy { it.key }
            .joinToString(",") { "${it.key}:${it.value.name.first()}" }
        return "${state.phase.name}|${state.currentPlayer.name}|${state.remainingGoatsToPlace}|${state.capturedGoatCount}|$boardSig"
    }

    companion object {
        private const val INFINITY = 1_000_000
        private const val IMMEDIATE_WIN_CUTOFF = PuliMekaPositionEvaluator.WIN_SCORE - 5_000
        private const val MAX_TT_ENTRIES = 24_000
    }
}
