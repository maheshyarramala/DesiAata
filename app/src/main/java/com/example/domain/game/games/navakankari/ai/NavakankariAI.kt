package com.example.domain.game.games.navakankari.ai

import com.example.core.common.DefaultDispatcher
import com.example.core.model.GameId
import com.example.domain.ai.AIConfiguration
import com.example.domain.ai.AIDifficulty
import com.example.domain.ai.AISearchLimits
import com.example.domain.ai.AISearchResult
import com.example.domain.ai.GameAI
import com.example.domain.game.engine.EngineActionOutcome
import com.example.domain.game.engine.GameResult
import com.example.domain.game.games.navakankari.NavakankariActionType
import com.example.domain.game.games.navakankari.NavakankariBoard
import com.example.domain.game.games.navakankari.NavakankariEngine
import com.example.domain.game.games.navakankari.NavakankariGameState
import com.example.domain.game.games.navakankari.NavakankariMove
import com.example.domain.game.games.navakankari.NavakankariRuleset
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
class NavakankariAI @Inject constructor(
    private val engine: NavakankariEngine,
    @param:DefaultDispatcher private val defaultDispatcher: CoroutineDispatcher = Dispatchers.Default
) : GameAI<NavakankariGameState, NavakankariRuleset, NavakankariMove> {

    override val gameId: GameId = GameId.NAVAKANKARI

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
        val ruleset: NavakankariRuleset,
        val limits: AISearchLimits,
        val startMs: Long,
        val tt: MutableMap<String, TTEntry>?
    ) {
        var nodes: Int = 0
        var timedOut: Boolean = false
    }

    override suspend fun selectAction(
        state: NavakankariGameState,
        ruleset: NavakankariRuleset,
        configuration: AIConfiguration
    ): AISearchResult<NavakankariMove> = withContext(defaultDispatcher) {
        val startMs = System.currentTimeMillis()
        val legal = engine.getLegalActions(state, ruleset)
        check(legal.isNotEmpty()) { "No legal Navakankari moves available at move ${state.moveCount}." }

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
                rationale = "Only legal Navakankari move"
            )
        }

        val limits = configuration.limits
        if (configuration.difficulty == AIDifficulty.EASY) {
            val scored = legal.map { move ->
                currentCoroutineContext().ensureActive()
                val outcome = engine.applyAction(state, move, ruleset, state.updatedAtEpochMs + 1L)
                val score = if (outcome is EngineActionOutcome.Success) {
                    evaluateState(outcome.newState, aiSeat, ruleset)
                } else -INFINITY
                move to score
            }.sortedByDescending { it.second }

            val topMargin = scored.first().second - limits.mistakeMargin
            val pool = scored.filter { it.second >= topMargin }.take(4)
            val rng = configuration.randomSeed?.let(::Random) ?: Random.Default
            // Prefer top moves 65% of the time, occasional natural mistake 35% of the time
            val chosenPair = if (pool.size > 1 && rng.nextInt(100) < 40) {
                pool[rng.nextInt(pool.size)]
            } else {
                scored.first()
            }
            check(engine.validateAction(state, chosenPair.first, ruleset) == null)
            return@withContext AISearchResult(
                selectedAction = chosenPair.first,
                difficulty = configuration.difficulty,
                evaluatedScore = chosenPair.second,
                nodesEvaluated = legal.size,
                depthReached = 1,
                elapsedMs = (System.currentTimeMillis() - startMs).coerceAtLeast(0L),
                rationale = "Navakankari Easy 1-ply selection"
            )
        }

        val tt = if (limits.useTranspositionTable) {
            LinkedHashMap<String, TTEntry>(1024, 0.75f, true)
        } else null
        val ctx = SearchCtx(aiSeat, ruleset, limits, startMs, tt)

        var bestMove = orderMoves(state, legal, ruleset, null).first()
        var bestScore = -INFINITY
        var completedDepth = 0

        for (depth in 1..limits.maxDepth) {
            currentCoroutineContext().ensureActive()
            if (depth > 1 && (System.currentTimeMillis() - startMs >= limits.timeBudgetMs || ctx.nodes >= limits.maxNodes)) {
                ctx.timedOut = true
                break
            }
            try {
                val rootKey = boardKey(state)
                val preferred = tt?.get(rootKey)?.bestKey ?: moveKey(bestMove)
                val candidates = orderMoves(state, legal, ruleset, preferred)
                var alpha = -INFINITY
                val beta = INFINITY
                var localBestMove = candidates.first()
                var localBestScore = -INFINITY
                var evaluatedAny = false

                for (move in candidates) {
                    currentCoroutineContext().ensureActive()
                    val outcome = engine.applyAction(state, move, ruleset, state.updatedAtEpochMs + 1L)
                    if (outcome !is EngineActionOutcome.Success) continue
                    val child = outcome.newState
                    val childMax = child.activeSeatIndex == aiSeat
                    val score = if (child.isTerminal) {
                        evaluateState(child, aiSeat, ruleset)
                    } else {
                        alphaBeta(child, depth - 1, alpha, beta, childMax, ctx)
                    }
                    evaluatedAny = true
                    if (score > localBestScore) {
                        localBestScore = score
                        localBestMove = move
                    }
                    alpha = max(alpha, localBestScore)
                    if (score >= WIN_SCORE - 500) break
                }

                if (evaluatedAny) {
                    bestMove = localBestMove
                    bestScore = localBestScore
                    completedDepth = depth
                    storeTT(tt, rootKey, depth, bestScore, Bound.EXACT, bestMove)
                }
                if (bestScore >= WIN_SCORE - 500) break
            } catch (_: BudgetAborted) {
                ctx.timedOut = true
                break
            }
        }

        // Medium keeps occasional human-like tie randomness on nearly equal root moves
        if (configuration.difficulty == AIDifficulty.MEDIUM && limits.mistakeMargin > 0 && bestScore < WIN_SCORE - 500) {
            val rng = configuration.randomSeed?.let(::Random) ?: Random.Default
            if (rng.nextInt(100) < 20) {
                val candidates = orderMoves(state, legal, ruleset, moveKey(bestMove)).take(3)
                val nearTop = candidates.mapNotNull { m ->
                    val out = engine.applyAction(state, m, ruleset, state.updatedAtEpochMs + 1L)
                    if (out is EngineActionOutcome.Success) {
                        val s = evaluateState(out.newState, aiSeat, ruleset)
                        if (bestScore - s <= limits.mistakeMargin) m else null
                    } else null
                }
                if (nearTop.size > 1) {
                    bestMove = nearTop[rng.nextInt(nearTop.size)]
                }
            }
        }

        check(engine.validateAction(state, bestMove, ruleset) == null) {
            "NavakankariAI produced illegal move: $bestMove"
        }

        AISearchResult(
            selectedAction = bestMove,
            difficulty = configuration.difficulty,
            evaluatedScore = if (bestScore == -INFINITY) 0 else bestScore,
            nodesEvaluated = ctx.nodes.coerceAtLeast(1),
            depthReached = completedDepth.coerceAtLeast(1),
            elapsedMs = (System.currentTimeMillis() - startMs).coerceAtLeast(0L),
            timedOut = ctx.timedOut,
            rationale = "Navakankari ${configuration.difficulty.displayName} alpha-beta"
        )
    }

    private suspend fun alphaBeta(
        state: NavakankariGameState,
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
        val ordered = orderMoves(state, legal, ctx.ruleset, preferredKey)

        var bestScore = if (maximizing) -INFINITY else INFINITY
        var bestMove: NavakankariMove? = null

        for (move in ordered) {
            val out = engine.applyAction(state, move, ctx.ruleset, state.updatedAtEpochMs + 1L)
            if (out !is EngineActionOutcome.Success) continue
            val child = out.newState
            val nextMax = child.activeSeatIndex == ctx.aiSeat
            val score = alphaBeta(child, depth - 1, alpha, beta, nextMax, ctx)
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
        state: NavakankariGameState,
        legal: List<NavakankariMove>,
        ruleset: NavakankariRuleset,
        preferredKey: String?
    ): List<NavakankariMove> {
        val seat = state.activeSeatIndex
        val opp = 1 - seat
        return legal.sortedByDescending { move ->
            if (preferredKey != null && moveKey(move) == preferredKey) {
                return@sortedByDescending 1_000_000
            }
            var priority = 0
            if (move.actionType == NavakankariActionType.CAPTURE) {
                // Prioritize capturing opponent pieces that threaten mills or sit on high-degree nodes
                val oppThreats = countMillPotentialsAt(state.boardOccupancy, move.toNodeId, opp)
                val deg = NavakankariBoard.nodesById[move.toNodeId]?.adjacentNodeIds?.size ?: 2
                priority += 500 + oppThreats * 120 + deg * 15
            } else {
                val simOcc = state.boardOccupancy.toMutableMap()
                move.fromNodeId?.let { simOcc.remove(it) }
                simOcc[move.toNodeId] = seat
                val formsMill = NavakankariBoard.getMillsContaining(move.toNodeId).any { mill ->
                    mill.nodeSet.all { simOcc[it] == seat }
                }
                if (formsMill) priority += 900
                // Blocking an opponent 2-in-a-row threat during placement/movement
                val blockedThreats = NavakankariBoard.getMillsContaining(move.toNodeId).count { mill ->
                    mill.nodeSet.count { it != move.toNodeId && state.boardOccupancy[it] == opp } == 2
                }
                priority += blockedThreats * 320
                val createdTwoInRow = NavakankariBoard.getMillsContaining(move.toNodeId).count { mill ->
                    mill.nodeSet.count { simOcc[it] == seat } == 2 &&
                        mill.nodeSet.any { simOcc[it] == null }
                }
                priority += createdTwoInRow * 85
                val deg = NavakankariBoard.nodesById[move.toNodeId]?.adjacentNodeIds?.size ?: 2
                priority += deg * 18
            }
            priority
        }
    }

    internal fun evaluateState(
        state: NavakankariGameState,
        aiSeat: Int,
        ruleset: NavakankariRuleset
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
        val aiTotal = occ.count { it.value == aiSeat } + (state.piecesToPlace[aiSeat] ?: 0)
        val oppTotal = occ.count { it.value == oppSeat } + (state.piecesToPlace[oppSeat] ?: 0)

        var aiMills = 0
        var oppMills = 0
        var aiTwoInRow = 0
        var oppTwoInRow = 0
        for (mill in NavakankariBoard.mills) {
            var a = 0
            var o = 0
            for (n in mill.nodeSet) {
                when (occ[n]) {
                    aiSeat -> a++
                    oppSeat -> o++
                }
            }
            if (a == 3) aiMills++
            else if (o == 3) oppMills++
            else if (a == 2 && o == 0) aiTwoInRow++
            else if (o == 2 && a == 0) oppTwoInRow++
        }

        // Mobility & double-mill fork detection
        var aiMobility = 0
        var oppMobility = 0
        var aiCenterControl = 0
        var oppCenterControl = 0
        for ((nodeId, owner) in occ) {
            val adj = NavakankariBoard.nodesById[nodeId]?.adjacentNodeIds.orEmpty()
            val freeAdj = adj.count { !occ.containsKey(it) }
            val degreeBonus = if (adj.size >= 4) 2 else if (adj.size == 3) 1 else 0
            if (owner == aiSeat) {
                aiMobility += freeAdj
                aiCenterControl += degreeBonus
            } else {
                oppMobility += freeAdj
                oppCenterControl += degreeBonus
            }
        }

        val pendingBonus = when (state.pendingCaptureBySeat) {
            aiSeat -> 240
            oppSeat -> -240
            else -> 0
        }

        return (aiTotal - oppTotal) * 260 +
            (aiMills - oppMills) * 110 +
            (aiTwoInRow - oppTwoInRow) * 55 +
            (aiMobility - oppMobility) * 18 +
            (aiCenterControl - oppCenterControl) * 16 +
            pendingBonus
    }

    private fun countMillPotentialsAt(occ: Map<String, Int>, nodeId: String, seat: Int): Int =
        NavakankariBoard.getMillsContaining(nodeId).count { mill ->
            mill.nodeSet.count { occ[it] == seat } >= 2 && mill.nodeSet.none { occ[it] == 1 - seat }
        }

    private fun storeTT(
        tt: MutableMap<String, TTEntry>?,
        key: String,
        depth: Int,
        score: Int,
        bound: Bound,
        move: NavakankariMove?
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

    private fun boardKey(state: NavakankariGameState): String {
        val board = state.boardOccupancy.entries.sortedBy { it.key }.joinToString(",") { "${it.key}:${it.value}" }
        return "${state.activeSeatIndex}|${state.pendingCaptureBySeat}|${state.piecesToPlace[0]}:${state.piecesToPlace[1]}|$board"
    }

    private fun moveKey(move: NavakankariMove): String =
        "${move.actionType.name}:${move.fromNodeId ?: ""}:${move.toNodeId}"

    companion object {
        private const val WIN_SCORE = 50_000
        private const val INFINITY = 1_000_000
    }
}
