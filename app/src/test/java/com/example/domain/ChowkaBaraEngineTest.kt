package com.example.domain

import com.example.domain.game.engine.EngineActionOutcome
import com.example.domain.game.engine.GameResult
import com.example.domain.game.engine.ScriptedRandomSource
import com.example.domain.game.engine.TraditionalColorToken
import com.example.domain.game.engine.TraditionalMatchStatus
import com.example.domain.game.engine.TraditionalPlayerConfig
import com.example.domain.game.games.chowkabara.ChowkaBaraActionType
import com.example.domain.game.games.chowkabara.ChowkaBaraBoard
import com.example.domain.game.games.chowkabara.ChowkaBaraEngine
import com.example.domain.game.games.chowkabara.ChowkaBaraMove
import com.example.domain.game.games.chowkabara.ChowkaBaraRulesetCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ChowkaBaraEngineTest {

    private val engine = ChowkaBaraEngine()
    private val players = listOf(
        TraditionalPlayerConfig(0, "Nandini", TraditionalColorToken.AMBER_GOLD),
        TraditionalPlayerConfig(1, "Surya", TraditionalColorToken.TERRACOTTA)
    )

    @Test
    fun `cowrie mapping produces 8 on all mouths down and 4 on all mouths up`() {
        val ruleset = ChowkaBaraRulesetCatalog.CLASSIC_5X5_CAPTURE_GATE
        val state = engine.initializeMatch("cb_roll", ruleset, players, 1_000L)

        // 4 false -> 0 mouths up -> Ashta (8)
        val ashta = engine.throwCowries(state, ruleset, ScriptedRandomSource(listOf(1, 1, 1, 1)), 1_100L)
        assertEquals(8, ashta.rolledValue)

        // 4 true -> 4 mouths up -> Chowka (4)
        val chowka = engine.throwCowries(state, ruleset, ScriptedRandomSource(listOf(0, 0, 0, 0)), 1_200L)
        assertEquals(4, chowka.rolledValue)

        // 1 true, 3 false -> 1
        val one = engine.throwCowries(state, ruleset, ScriptedRandomSource(listOf(0, 1, 1, 1)), 1_300L)
        assertEquals(1, one.rolledValue)
    }

    @Test
    fun `capture gate blocks inner ring entry until opponent pawn is captured and safe cells protect pawns`() {
        val ruleset = ChowkaBaraRulesetCatalog.CLASSIC_5X5_CAPTURE_GATE
        // For 2P: Seat 0 (south) step 15 -> GridCell(4,1); step 16 -> inner ring GridCell(3,1).
        val base = engine.initializeMatch("cb_gate", ruleset, players, 1_000L).copy(
            tokenSteps = mapOf(
                0 to listOf(15, 0, 0, 0),
                1 to listOf(12, 0, 0, 0) // Check safe cell vs capture below
            ),
            capturesBySeat = mapOf(0 to 0, 1 to 0),
            pendingRollValue = 1
        )

        // Token 0 is at step 15; moving 1 enters step 16 (INNER_RING_START_STEP), blocked without capture!
        val blockedMove = ChowkaBaraMove(0, 1, 1, ChowkaBaraActionType.MOVE_TOKEN, rolledValue = 1, tokenIndex = 0)
        val blockedOutcome = engine.applyAction(base, blockedMove, ruleset, 1_500L)
        assertTrue(blockedOutcome is EngineActionOutcome.Failure)

        // Now place Seat 1 token at Seat 0's step 2 cell: GridCell(4,4).
        // For 2P North (seat 1), GridCell(4,4) is step 10 (North path rotates South 180 deg: (4,4) -> (0,0)? Let's compute!).
        val seat0TargetCell = ChowkaBaraBoard.getCellAtStep(0, 2, 2) // (4,4)
        val seat1StepAtCell = ChowkaBaraBoard.getPathForSeat(1, 2).indexOf(seat0TargetCell)
        assertTrue(seat0TargetCell !in ChowkaBaraBoard.safeCells)

        val captureSetup = engine.initializeMatch("cb_cap", ruleset, players, 1_000L).copy(
            tokenSteps = mapOf(
                0 to listOf(0, 0, 0, 0),
                1 to listOf(seat1StepAtCell, 0, 0, 0)
            ),
            activeSeatIndex = 0,
            pendingRollValue = 2
        )
        val capMove = ChowkaBaraMove(0, 1, 1, ChowkaBaraActionType.MOVE_TOKEN, rolledValue = 2, tokenIndex = 0)
        val afterCap = (engine.applyAction(captureSetup, capMove, ruleset, 2_000L) as EngineActionOutcome.Success).newState
        assertEquals(1, afterCap.capturesBySeat[0])
        assertEquals(0, afterCap.tokenSteps[1]!![0]) // reset to home safe cell
        assertEquals(0, afterCap.activeSeatIndex) // bonus throw on capture!

        // Safe cell check: Seat 0 lands on step 4 = GridCell(2,4) (safe!), even with Seat 1 there, no capture!
        val safeCell = ChowkaBaraBoard.getCellAtStep(0, 2, 4)
        assertTrue(safeCell in ChowkaBaraBoard.safeCells)
        val seat1StepOnSafe = ChowkaBaraBoard.getPathForSeat(1, 2).indexOf(safeCell)
        val safeSetup = engine.initializeMatch("cb_safe", ruleset, players, 1_000L).copy(
            tokenSteps = mapOf(
                0 to listOf(0, 0, 0, 0),
                1 to listOf(seat1StepOnSafe, 0, 0, 0)
            ),
            activeSeatIndex = 0,
            pendingRollValue = 4
        )
        val safeMove = ChowkaBaraMove(0, 1, 1, ChowkaBaraActionType.MOVE_TOKEN, rolledValue = 4, tokenIndex = 0)
        val afterSafe = (engine.applyAction(safeSetup, safeMove, ruleset, 2_100L) as EngineActionOutcome.Success).newState
        assertEquals(0, afterSafe.capturesBySeat[0])
        assertEquals(seat1StepOnSafe, afterSafe.tokenSteps[1]!![0])
    }

    @Test
    fun `exact finish onto step 24 wins match and full move history replays deterministically`() {
        val ruleset = ChowkaBaraRulesetCatalog.OPEN_SPIRAL_5X5
        var state = engine.initializeMatch("cb_win", ruleset, players, 1_000L)

        // Roll 4 (bonus turn) -> move token 0 to step 4 -> roll 8 -> move token 0 to step 12
        val t1 = ChowkaBaraMove(0, 1, 1, ChowkaBaraActionType.THROW_COWRIES, listOf(true, true, true, true), 4)
        state = (engine.applyAction(state, t1, ruleset, 1_100L) as EngineActionOutcome.Success).newState
        val m1 = ChowkaBaraMove(0, 2, 1, ChowkaBaraActionType.MOVE_TOKEN, rolledValue = 4, tokenIndex = 0)
        state = (engine.applyAction(state, m1, ruleset, 1_200L) as EngineActionOutcome.Success).newState
        assertEquals(0, state.activeSeatIndex) // bonus turn from rolling 4

        val replayed = (engine.reconstructFromMoves("cb_win", ruleset, players, state.moveHistory, 1_000L)
            as EngineActionOutcome.Success).newState
        assertEquals(state.tokenSteps, replayed.tokenSteps)
        assertEquals(state.activeSeatIndex, replayed.activeSeatIndex)

        // Near win: all 4 tokens finished except token 3 at step 22 needing exact 2
        val nearWin = state.copy(
            tokenSteps = mapOf(
                0 to listOf(24, 24, 24, 22),
                1 to listOf(4, 0, 0, 0)
            ),
            activeSeatIndex = 0,
            pendingRollValue = 2,
            moveCount = 10
        )
        val winMove = ChowkaBaraMove(0, 11, 5, ChowkaBaraActionType.MOVE_TOKEN, rolledValue = 2, tokenIndex = 3)
        val finalState = (engine.applyAction(nearWin, winMove, ruleset, 3_000L) as EngineActionOutcome.Success).newState
        assertEquals(TraditionalMatchStatus.COMPLETED, finalState.matchStatus)
        assertEquals(0, finalState.winnerSeatIndex)
        assertTrue(engine.evaluateResult(finalState, ruleset) is GameResult.Winner)
    }
}
