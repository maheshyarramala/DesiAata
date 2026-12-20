package com.example.domain.game.games.alquerque.ai

import com.example.core.common.DefaultDispatcher
import com.example.core.model.GameId
import com.example.domain.ai.AIConfiguration
import com.example.domain.ai.AIDifficulty
import com.example.domain.ai.AISearchLimits
import com.example.domain.ai.AISearchResult
import com.example.domain.ai.GameAI
import com.example.domain.game.engine.EngineActionOutcome
import com.example.domain.game.engine.GameResult
import com.example.domain.game.games.alquerque.AlquerqueActionType
import com.example.domain.game.games.alquerque.AlquerqueBoard
import com.example.domain.game.games.alquerque.AlquerqueEngine
import com.example.domain.game.games.alquerque.AlquerqueGameState
import com.example.domain.game.games.alquerque.AlquerqueMove
import com.example.domain.game.games.alquerque.AlquerqueRuleset
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

@Singleton
class AlquerqueAI @Inject constructor(
    private val engine: AlquerqueEngine,
    @param:DefaultDispatcher private val defaultDispatcher: CoroutineDispatcher = Dispatchers.Default
) : GameAI<AlquerqueGameState, AlquerqueRuleset, AlquerqueMove> {

    override val gameId: GameId = GameId.ALQUERQUE

    private class BudgetAborted : RuntimeException(null, null, false, false)

    private enum class Bound { EXACT, LOWER, UPPER }

    private data class TTEntry(
        val depth: Int,
        val score: Int,
        val bound: Bound,
        val bestKey: String?
    )

    private class SearchCtx(
        val aiSeat: Int,
        val ruleset: AlquerqueRuleset,
        val limits: AISearchLimits,
        val startMs: Long,
        val tt: MutableMap<String, TTEntry>?
    ) {
        var nodes: Int = 0
        var timedOut: Boolean = false
    }

    override suspend fun selectAction(
        state: AlquerqueGameState,
        ruleset: AlquerqueRuleset,
        configuration: AIConfiguration
    ): AISearchResult<AlquerqueMove> = withContext(defaultDispatcher) {
        val startMs = System.currentTimeMillis()
        val legal = engine.getLegalActions(state, ruleset)
        check(legal.isNotEmpty()) { "No legal Alquerque moves available at move ${state.moveCount}." }

        val aiSeat = state.activeSeatIndex
        if (legal.size == 1) {
            val only = legal.first()
            return@withContext AISearchResult(
                selectedAction = only,
                difficulty = configuration.difficulty,
                evaluatedScore = evaluateState(state, aiSeat, ruleset),
                nodesEvaluated = 1,
                depthReached = 1,
                elapsedMs = (System.currentTimeMillis() - startMs).coerceAtLeast(0L),
                rationale = "Only legal Alquerque move"
            )
        }

        val limits = configuration.limits
        if (configuration.difficulty == AIDifficulty.EASY) {
            val scored = legal.map { move ->
                currentCoroutineContext().ensureActive()
                val out = engine.applyAction(state, move, ruleset, state.updatedAtEpochMs + 1L)
                val s = if (out is EngineActionOutcome.Success) {
                    evaluateState(out.newState, aiSeat, ruleset)
                } else -INFINITY
                move to s
            }.sortedByDescending { it.second }

            val margin = scored.first().second - limits.mistakeMargin
            val pool = scored.filter { it.second >= margin }.take(4)
            val rng = configuration.randomSeed?.let(::Random) ?: Random.Default
            val chosen = if (pool.size > 1 && rng.nextInt(100) < 40) {
                pool[rng.nextInt(pool.size)]
            } else {
                scored.first()
            }
            check(engine.validateAction(state, chosen.first, ruleset) == null)
            return@withContext AISearchResult(
                selectedAction = chosen.first,
                difficulty = configuration.difficulty,
                evaluatedScore = chosen.second,
                nodesEvaluated = legal.size,
                depthReached = 1,
                elapsedMs = (System.currentTimeMillis() - startMs).coerceAtLeast(0L),
                rationale = "Alquerque Easy selection"
            )
        }

        val tt = if (limits.useTranspositionTable) {
            LinkedHashMap<String, TTEntry>(1024, 0.75f, true)
        } else null
        val ctx = SearchCtx(aiSeat, ruleset, limits, startMs, tt)

        var bestMove = orderMoves(state, legal, null).first()
        var bestScore = -INFINITY
        var reachedDepth = 0

        for (depth in 1..limits.maxDepth) {
            currentCoroutineContext().ensureActive()
            if (depth > 1 && (System.currentTimeMillis() - startMs >= limits.timeBudgetMs || ctx.nodes >= limits.maxNodes)) {
                ctx.timedOut = true
                break
            }
            try {
                val rootKey = boardKey(state)
                val preferred = tt?.get(rootKey)?.bestKey ?: moveKey(bestMove)
                val candidates = orderMoves(state, legal, preferred)
                var alpha = -INFINITY
                val beta = INFINITY
                var localBestMove = candidates.first()
                var localBestScore = -INFINITY
                var anyEval = false

                for (move in candidates) {
                    currentCoroutineContext().ensureActive()
                    val out = engine.applyAction(state, move, ruleset, state.updatedAtEpochMs + 1L)
                    if (out !is EngineActionOutcome.Success) continue
                    val child = out.newState
                    // Preserve maximizing=true when a multi-jump chain keeps activeSeatIndex == aiSeat!
                    val nextMax = child.activeSeatIndex == aiSeat
                    val extraChainExtension = if (child.activeChainNodeId != null) depth else depth - 1
                    val score = if (child.isTerminal) {
                        evaluateState(child, aiSeat, ruleset)
                    } else {
                        alphaBeta(child, extraChainExtension.coerceAtLeast(0), alpha, beta, nextMax, ctx)
                    }
                    anyEval = true
                    if (score > localBestScore) {
                        localBestScore = score
                        localBestMove = move
                    }
                    alpha = max(alpha, localBestScore)
                    if (score >= WIN_SCORE - 500) break
                }

                if (anyEval) {
                    bestMove = localBestMove
                    bestScore = localBestScore
                    reachedDepth = depth
                    storeTT(tt, rootKey, depth, bestScore, Bound.EXACT, bestMove)
                }
                if (bestScore >= WIN_SCORE - 500) break
            } catch (_: BudgetAborted) {
                ctx.timedOut = true
                break
            }
        }

        check(engine.validateAction(state, bestMove, ruleset) == null) {
            "AlquerqueAI produced illegal move: $bestMove"
        }

        AISearchResult(
            selectedAction = bestMove,
            difficulty = configuration.difficulty,
            evaluatedScore = if (bestScore == -INFINITY) 0 else bestScore,
            nodesEvaluated = ctx.nodes.coerceAtLeast(1),
            depthReached = reachedDepth.coerceAtLeast(1),
            elapsedMs = (System.currentTimeMillis() - startMs).coerceAtLeast(0L),
            timedOut = ctx.timedOut,
            rationale = "Alquerque ${configuration.difficulty.displayName} alpha-beta"
        )
    }

    private suspend fun alphaBeta(
        state: AlquerqueGameState,
        depth: Int,
        alphaInit: Int,
        betaInit: Int,
        maximizing: Boolean,
        ctx: SearchCtx
    ): Int {
        currentCoroutineContext().ensureActive()
        ctx.nodes++
        if (ctx.nodes > ctx.limits.maxNodes) {
            ctx.timedOut = true
            throw BudgetAborted()
        }
        if ((ctx.nodes and 63) == 0 && System.currentTimeMillis() - ctx.startMs >= ctx.limits.timeBudgetMs) {
            ctx.timedOut = true
            throw BudgetAborted()
        }
        if (depth <= 0 || state.isTerminal) {
            return evaluateState(state, ctx.aiSeat, ctx.ruleset)
        }

        var alpha = alphaInit
        var beta = betaInit
        val key = if (ctx.tt != null) boardKey(state) else null
        var preferredKey: String? = null

        if (key != null && ctx.tt != null) {
            val cached = ctx.tt[key]
            if (cached != null) {
                preferredKey = cached.bestKey
                if (cached.depth >= depth) {
                    when (cached.bound) {
                        Bound.EXACT -> return cached.score
                        Bound.LOWER -> alpha = max(alpha, cached.score)
                        Bound.UPPER -> beta = min(beta, cached.score)
                    }
                    if (alpha >= beta) return cached.score
                }
            }
        }

        val legal = engine.getLegalActions(state, ctx.ruleset)
        if (legal.isEmpty()) {
            return evaluateState(state, ctx.aiSeat, ctx.ruleset)
        }
        val ordered = orderMoves(state, legal, preferredKey)

        var bestScore = if (maximizing) -INFINITY else INFINITY
        var bestMove: AlquerqueMove? = null

        for (move in ordered) {
            val out = engine.applyAction(state, move, ctx.ruleset, state.updatedAtEpochMs + 1L)
            if (out !is EngineActionOutcome.Success) continue
            val child = out.newState
            val nextMax = child.activeSeatIndex == ctx.aiSeat
            val nextDepth = if (child.activeChainNodeId != null) depth else depth - 1
            val score = alphaBeta(child, nextDepth, alpha, beta, nextMax, ctx)
            if (maximizing) {
                if (score > bestScore) {
                    bestScore = score
                    bestMove = move
                }
                alpha = max(alpha, bestScore)
            } else {
                if (score < bestScore) {
                    bestScore = score
                    bestMove = move
                }
                beta = min(beta, bestScore)
            }
            if (alpha >= beta) break
        }

        if (key != null && ctx.tt != null) {
            val bound = when {
                bestScore <= alphaInit -> Bound.UPPER
                bestScore >= betaInit -> Bound.LOWER
                else -> Bound.EXACT
            }
            storeTT(ctx.tt, key, depth, bestScore, bound, bestMove)
        }
        return bestScore
    }

    private fun orderMoves(
        state: AlquerqueGameState,
        legal: List<AlquerqueMove>,
        preferredKey: String?
    ): List<AlquerqueMove> {
        val opp = 1 - state.activeSeatIndex
        return legal.sortedByDescending { move ->
            if (preferredKey != null && moveKey(move) == preferredKey) {
                return@sortedByDescending 1_000_000
            }
            var priority = 0
            if (move.actionType == AlquerqueActionType.JUMP_CAPTURE) {
                priority += 600
                // Bonus if landing offers another immediate jump!
                val chainFollowUps = AlquerqueBoard.getJumpsFrom(move.toNodeId).count { triple ->
                    triple.overNodeId != move.capturedNodeId &&
                        state.boardOccupancy[triple.overNodeId] == opp &&
                        (!state.boardOccupancy.containsKey(triple.landingNodeId) || triple.landingNodeId == move.fromNodeId)
                }
                priority += chainFollowUps * 250
            }
            if (move.toNodeId == AlquerqueBoard.CENTER_NODE_ID) {
                priority += 90
            }
            val deg = AlquerqueBoard.nodesById[move.toNodeId]?.connectedNodeIds?.size ?: 3
            priority += deg * 10
            priority
        }
    }

    internal fun evaluateState(
        state: AlquerqueGameState,
        aiSeat: Int,
        ruleset: AlquerqueRuleset
    ): Int {
        if (state.isTerminal) {
            return when (val res = engine.evaluateResult(state, ruleset)) {
                is GameResult.Winner -> if (res.winningSeatIndex == aiSeat) WIN_SCORE - state.moveCount else -WIN_SCORE + state.moveCount
                is GameResult.Draw -> 0
                GameResult.InProgress -> 0
            }
        }
        val oppSeat = 1 - aiSeat
        val occ = state.boardOccupancy
        var aiCount = 0
        var oppCount = 0
        var aiPos = 0
        var oppPos = 0
        var aiVulnerable = 0
        var oppVulnerable = 0

        for ((nodeId, owner) in occ) {
            val node = AlquerqueBoard.nodesById[nodeId] ?: continue
            val isEvenDiag = (node.row + node.col) % 2 == 0
            val centerDist = kotlin.math.abs(node.row - 2) + kotlin.math.abs(node.col - 2)
            val posScore = (4 - centerDist) * 8 + (if (isEvenDiag) 14 else 0)
            val other = 1 - owner
            val exposed = AlquerqueBoard.jumpTriples.any { triple ->
                triple.overNodeId == nodeId && occ[triple.fromNodeId] == other && !occ.containsKey(triple.landingNodeId)
            }
            if (owner == aiSeat) {
                aiCount++
                aiPos += posScore
                if (exposed) aiVulnerable++
            } else {
                oppCount++
                oppPos += posScore
                if (exposed) oppVulnerable++
            }
        }

        val chainBonus = if (state.activeChainNodeId != null) {
            if (state.activeSeatIndex == aiSeat) 240 else -240
        } else 0

        return (aiCount - oppCount) * 320 +
            (aiPos - oppPos) +
            (oppVulnerable - aiVulnerable) * 75 +
            chainBonus
    }

    private fun storeTT(
        tt: MutableMap<String, TTEntry>?,
        key: String,
        depth: Int,
        score: Int,
        bound: Bound,
        move: AlquerqueMove?
    ) {
        if (tt == null) return
        if (tt.size >= 16_000 && !tt.containsKey(key)) {
            tt.keys.firstOrNull()?.let { tt.remove(it) }
        }
        val prev = tt[key]
        if (prev == null || depth >= prev.depth) {
            tt[key] = TTEntry(depth, score, bound, move?.let(::moveKey))
        }
    }

    private fun boardKey(state: AlquerqueGameState): String {
        val board = state.boardOccupancy.entries.sortedBy { it.key }.joinToString(",") { "${it.key}:${it.value}" }
        return "${state.activeSeatIndex}|${state.activeChainNodeId ?: ""}|$board"
    }

    private fun moveKey(move: AlquerqueMove): String =
        "${move.actionType.name}:${move.fromNodeId ?: ""}:${move.toNodeId}"

    companion object {
        private const val WIN_SCORE = 50_000
        private const val INFINITY = 1_000_000
    }
}
