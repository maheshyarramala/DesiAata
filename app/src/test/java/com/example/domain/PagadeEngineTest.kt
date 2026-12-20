package com.example.domain

import com.example.domain.game.engine.EngineActionOutcome
import com.example.domain.game.engine.GameResult
import com.example.domain.game.engine.ScriptedRandomSource
import com.example.domain.game.engine.TraditionalColorToken
import com.example.domain.game.engine.TraditionalMatchStatus
import com.example.domain.game.engine.TraditionalPlayerConfig
import com.example.domain.game.games.pagade.PagadeActionType
import com.example.domain.game.games.pagade.PagadeBoard
import com.example.domain.game.games.pagade.PagadeEngine
import com.example.domain.game.games.pagade.PagadeMove
import com.example.domain.game.games.pagade.PagadeRulesetCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PagadeEngineTest {

    private val engine = PagadeEngine()
    private val players = listOf(
        TraditionalPlayerConfig(0, "Shiva", TraditionalColorToken.AMBER_GOLD),
        TraditionalPlayerConfig(1, "Gauri", TraditionalColorToken.EMERALD)
    )

    @Test
    fun `two stick dice roll faces 1 to 4 and support split or combined moves`() {
        assertEquals(8, PagadeBoard.flowerSafeCells.size)
        val ruleset = PagadeRulesetCatalog.KARNATAKA_CLASSIC
        var state = engine.initializeMatch("pag_split", ruleset, players, 1_000L)

        // ScriptedRandomSource(listOf(0, 3)) -> faces[0]=1, faces[3]=4
        val rollMove = engine.rollStickDice(state, ruleset, ScriptedRandomSource(listOf(0, 3)), 1_100L)
        assertEquals(listOf(1, 4), rollMove.stickDicePair)
        state = (engine.applyAction(state, rollMove, ruleset, 1_100L) as EngineActionOutcome.Success).newState

        // Split die 0 (1) to enter pawn 0 at step 0, then remaining die 0 (4) to advance pawn 0 to step 4
        val m1 = PagadeMove(0, 2, 1, PagadeActionType.MOVE_SINGLE_DIE, diceIndexUsed = 0, tokenIndex = 0)
        state = (engine.applyAction(state, m1, ruleset, 1_200L) as EngineActionOutcome.Success).newState
        assertEquals(0, state.tokenSteps[0]!![0])
        assertEquals(listOf(4), state.pendingDice)

        val m2 = PagadeMove(0, 3, 1, PagadeActionType.MOVE_SINGLE_DIE, diceIndexUsed = 0, tokenIndex = 0)
        state = (engine.applyAction(state, m2, ruleset, 1_300L) as EngineActionOutcome.Success).newState
        assertEquals(4, state.tokenSteps[0]!![0])
        assertEquals(1, state.activeSeatIndex)

        // Seat 1 enters free pawn, then on later turn uses COMBINED dice (2+3=5)
        val combPrep = state.copy(
            tokenSteps = mapOf(
                0 to listOf(4, -1, -1, -1),
                1 to listOf(0, -1, -1, -1)
            ),
            activeSeatIndex = 1,
            pendingDice = listOf(2, 3),
            lastDicePair = listOf(2, 3)
        )
        val combMove = PagadeMove(1, combPrep.moveCount + 1, combPrep.turnNumber, PagadeActionType.MOVE_COMBINED_DICE, tokenIndex = 0)
        val afterComb = (engine.applyAction(combPrep, combMove, ruleset, 2_000L) as EngineActionOutcome.Success).newState
        assertEquals(5, afterComb.tokenSteps[1]!![0])
        assertTrue(afterComb.pendingDice.isEmpty())

        val replayed = (engine.reconstructFromMoves("pag_split", ruleset, players, state.moveHistory, 1_000L)
            as EngineActionOutcome.Success).newState
        assertEquals(state.tokenSteps, replayed.tokenSteps)
    }

    @Test
    fun `jodi shield blocks opponent landing on stacked pawns on non-safe squares`() {
        val ruleset = PagadeRulesetCatalog.KARNATAKA_CLASSIC
        // Find a non-safe cell on Seat 1 track at step 3, and find Seat 0's step for that same cell
        val seat1Step = 3
        val jodiCell = PagadeBoard.getCellAtStep(1, 2, seat1Step)
        assertTrue(jodiCell !in PagadeBoard.flowerSafeCells)
        val seat0TargetStep = PagadeBoard.getPathForSeat(0, 2).indexOf(jodiCell)
        assertTrue(seat0TargetStep in 2 until PagadeBoard.HOME_COLUMN_START_STEP)

        val jodiState = engine.initializeMatch("pag_jodi", ruleset, players, 1_000L).copy(
            tokenSteps = mapOf(
                0 to listOf(seat0TargetStep - 2, -1, -1, -1),
                1 to listOf(seat1Step, seat1Step, -1, -1) // Jodi shield!
            ),
            activeSeatIndex = 0,
            pendingDice = listOf(2, 3),
            lastDicePair = listOf(2, 3)
        )

        // Single die index 0 (step 2) would land on Seat 1's Jodi -> blocked!
        val legalForDie0 = engine.getLegalMovesForDie(jodiState, 0, ruleset)
        assertTrue(legalForDie0.none { it.tokenIndex == 0 })

        val blockedAttempt = PagadeMove(0, 1, 1, PagadeActionType.MOVE_SINGLE_DIE, diceIndexUsed = 0, tokenIndex = 0)
        assertTrue(engine.applyAction(jodiState, blockedAttempt, ruleset) is EngineActionOutcome.Failure)
    }

    @Test
    fun `exact finish at step 75 completes match and declares winner`() {
        val ruleset = PagadeRulesetCatalog.MYSORE_OPEN_ENTRY
        val nearWin = engine.initializeMatch("pag_win", ruleset, players, 1_000L).copy(
            tokenSteps = mapOf(
                0 to listOf(75, 75, 75, 72),
                1 to listOf(10, 15, -1, -1)
            ),
            activeSeatIndex = 0,
            pendingDice = listOf(3, 4),
            lastDicePair = listOf(3, 4),
            moveCount = 40
        )

        val winMove = PagadeMove(0, 41, 20, PagadeActionType.MOVE_SINGLE_DIE, diceIndexUsed = 0, tokenIndex = 3)
        val afterWin = (engine.applyAction(nearWin, winMove, ruleset, 4_000L) as EngineActionOutcome.Success).newState
        assertEquals(TraditionalMatchStatus.COMPLETED, afterWin.matchStatus)
        assertEquals(0, afterWin.winnerSeatIndex)
        assertTrue(engine.evaluateResult(afterWin, ruleset) is GameResult.Winner)
    }
}
