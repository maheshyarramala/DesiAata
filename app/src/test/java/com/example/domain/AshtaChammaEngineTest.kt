package com.example.domain

import com.example.domain.game.engine.EngineActionOutcome
import com.example.domain.game.engine.GameResult
import com.example.domain.game.engine.TraditionalColorToken
import com.example.domain.game.engine.TraditionalMatchStatus
import com.example.domain.game.engine.TraditionalPlayerConfig
import com.example.domain.game.games.ashtachamma.AshtaChammaActionType
import com.example.domain.game.games.ashtachamma.AshtaChammaBoardCatalog
import com.example.domain.game.games.ashtachamma.AshtaChammaEngine
import com.example.domain.game.games.ashtachamma.AshtaChammaMove
import com.example.domain.game.games.ashtachamma.AshtaChammaRulesetCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AshtaChammaEngineTest {

    private val engine = AshtaChammaEngine()
    private val players = listOf(
        TraditionalPlayerConfig(0, "Lakshmi", TraditionalColorToken.AMBER_GOLD),
        TraditionalPlayerConfig(1, "Madhav", TraditionalColorToken.INDIGO)
    )

    @Test
    fun `special throws queue multiple rolls and 7x7 board has 49 spiral cells and 9 safe squares`() {
        val board7 = AshtaChammaBoardCatalog.forDimension(7)
        assertEquals(48, board7.finishStep)
        assertEquals(9, board7.safeCells.size)
        assertEquals(49, board7.getPathForSeat(0, 4).distinct().size)

        val ruleset = AshtaChammaRulesetCatalog.STANDARD_5X5
        var state = engine.initializeMatch("ac_q", ruleset, players, 1_000L)

        // Throw 4 (Chamma) -> queues [4], keeps awaiting throw
        val t1 = AshtaChammaMove(0, 1, 1, AshtaChammaActionType.THROW_COWRIES, listOf(true, true, true, true), 4)
        state = (engine.applyAction(state, t1, ruleset, 1_100L) as EngineActionOutcome.Success).newState
        assertTrue(state.isAwaitingThrow)
        assertEquals(listOf(4), state.pendingRollQueue)

        // Throw 2 -> queues [4, 2], transitions to MOVE phase
        val t2 = AshtaChammaMove(0, 2, 1, AshtaChammaActionType.THROW_COWRIES, listOf(true, true, false, false), 2)
        state = (engine.applyAction(state, t2, ruleset, 1_200L) as EngineActionOutcome.Success).newState
        assertFalse(state.isAwaitingThrow)
        assertEquals(listOf(4, 2), state.pendingRollQueue)

        // Spend roll index 0 (4) to enter pawn 0 onto step 0
        val m1 = AshtaChammaMove(0, 3, 1, AshtaChammaActionType.MOVE_TOKEN, rolledValue = 4, rollQueueIndex = 0, tokenIndex = 0)
        state = (engine.applyAction(state, m1, ruleset, 1_300L) as EngineActionOutcome.Success).newState
        assertEquals(listOf(2), state.pendingRollQueue)
        assertEquals(0, state.tokenSteps[0]!![0])

        // Spend remaining roll index 0 (2) to advance pawn 0 to step 2
        val m2 = AshtaChammaMove(0, 4, 1, AshtaChammaActionType.MOVE_TOKEN, rolledValue = 2, rollQueueIndex = 0, tokenIndex = 0)
        state = (engine.applyAction(state, m2, ruleset, 1_400L) as EngineActionOutcome.Success).newState
        assertEquals(2, state.tokenSteps[0]!![0])
        assertEquals(1, state.activeSeatIndex)

        val replayed = (engine.reconstructFromMoves("ac_q", ruleset, players, state.moveHistory, 1_000L)
            as EngineActionOutcome.Success).newState
        assertEquals(state.tokenSteps, replayed.tokenSteps)
        assertEquals(state.activeSeatIndex, replayed.activeSeatIndex)
    }

    @Test
    fun `7x7 capture unlocks inner spiral and exact center finish wins`() {
        val royal7 = AshtaChammaRulesetCatalog.ROYAL_7X7
        val board7 = AshtaChammaBoardCatalog.BOARD_7X7
        val nearWin = engine.initializeMatch("ac_7win", royal7, players, 1_000L).copy(
            tokenSteps = mapOf(
                0 to listOf(board7.finishStep, board7.finishStep, board7.finishStep, board7.finishStep - 3),
                1 to listOf(0, -1, -1, -1)
            ),
            capturesBySeat = mapOf(0 to 1, 1 to 0),
            pendingRollQueue = listOf(3),
            isAwaitingThrow = false,
            moveCount = 30
        )

        val winMove = AshtaChammaMove(0, 31, 15, AshtaChammaActionType.MOVE_TOKEN, rolledValue = 3, rollQueueIndex = 0, tokenIndex = 3)
        val afterWin = (engine.applyAction(nearWin, winMove, royal7, 3_000L) as EngineActionOutcome.Success).newState
        assertEquals(TraditionalMatchStatus.COMPLETED, afterWin.matchStatus)
        assertEquals(0, afterWin.winnerSeatIndex)
        assertTrue(engine.evaluateResult(afterWin, royal7) is GameResult.Winner)
    }
}
