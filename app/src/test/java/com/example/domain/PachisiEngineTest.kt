package com.example.domain

import com.example.domain.game.engine.EngineActionOutcome
import com.example.domain.game.engine.GameResult
import com.example.domain.game.engine.ScriptedRandomSource
import com.example.domain.game.engine.TraditionalColorToken
import com.example.domain.game.engine.TraditionalMatchStatus
import com.example.domain.game.engine.TraditionalPlayerConfig
import com.example.domain.game.games.pachisi.PachisiActionType
import com.example.domain.game.games.pachisi.PachisiBoard
import com.example.domain.game.games.pachisi.PachisiEngine
import com.example.domain.game.games.pachisi.PachisiMove
import com.example.domain.game.games.pachisi.PachisiRulesetCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PachisiEngineTest {

    private val engine = PachisiEngine()
    private val fourPlayers = listOf(
        TraditionalPlayerConfig(0, "Nala", TraditionalColorToken.AMBER_GOLD),
        TraditionalPlayerConfig(1, "Damayanti", TraditionalColorToken.TERRACOTTA),
        TraditionalPlayerConfig(2, "Yudhishthira", TraditionalColorToken.EMERALD),
        TraditionalPlayerConfig(3, "Draupadi", TraditionalColorToken.INDIGO)
    )

    @Test
    fun `6 cowries throw produces 25 Pachis and 10 Dus and 12 Chira castles exist`() {
        assertEquals(12, PachisiBoard.castleSafeCells.size)
        val ruleset = PachisiRulesetCatalog.ROYAL_CROSS_SOLO
        val state = engine.initializeMatch("pach_cowrie", ruleset, fourPlayers.take(2), 1_000L)

        // 0 mouths up (all 1s -> false) = 25
        val pachis = engine.throwCowries(state, ruleset, ScriptedRandomSource(listOf(1, 1, 1, 1, 1, 1)), 1_100L)
        assertEquals(25, pachis.rolledValue)

        // 1 mouth up = 10
        val dus = engine.throwCowries(state, ruleset, ScriptedRandomSource(listOf(0, 1, 1, 1, 1, 1)), 1_200L)
        assertEquals(10, dus.rolledValue)
    }

    @Test
    fun `voluntary pass, grace bonus throw, and deterministic replay work cleanly`() {
        val ruleset = PachisiRulesetCatalog.ROYAL_CROSS_SOLO
        var state = engine.initializeMatch("pach_play", ruleset, fourPlayers.take(2), 1_000L)

        // First pawn free entry on any roll (e.g. 3)
        val t1 = PachisiMove(0, 1, 1, PachisiActionType.THROW_COWRIES, listOf(true, true, true, false, false, false), 3)
        state = (engine.applyAction(state, t1, ruleset, 1_100L) as EngineActionOutcome.Success).newState
        val m1 = PachisiMove(0, 2, 1, PachisiActionType.MOVE_TOKEN, rolledValue = 3, tokenIndex = 0)
        state = (engine.applyAction(state, m1, ruleset, 1_200L) as EngineActionOutcome.Success).newState
        assertEquals(0, state.tokenSteps[0]!![0])
        assertEquals(1, state.activeSeatIndex)

        // Seat 1 throws 10 (Dus -> grace bonus), then voluntarily passes turn!
        val t2 = PachisiMove(1, 3, 1, PachisiActionType.THROW_COWRIES, listOf(true, false, false, false, false, false), 10)
        state = (engine.applyAction(state, t2, ruleset, 1_300L) as EngineActionOutcome.Success).newState
        val pass = PachisiMove(1, 4, 1, PachisiActionType.PASS_TURN, rolledValue = 10)
        state = (engine.applyAction(state, pass, ruleset, 1_400L) as EngineActionOutcome.Success).newState
        assertEquals(0, state.activeSeatIndex)

        val replayed = (engine.reconstructFromMoves("pach_play", ruleset, fourPlayers.take(2), state.moveHistory, 1_000L)
            as EngineActionOutcome.Success).newState
        assertEquals(state.tokenSteps, replayed.tokenSteps)
        assertEquals(state.activeSeatIndex, replayed.activeSeatIndex)
    }

    @Test
    fun `2v2 partnership prevents friendly captures and requires both partners to finish`() {
        val teamsRules = PachisiRulesetCatalog.ROYAL_COURT_PARTNERSHIP
        val base = engine.initializeMatch("pach_teams", teamsRules, fourPlayers, 1_000L)

        // Seat 0 and Seat 2 are Team 1
        assertEquals(0, base.players[0].teamIndex)
        assertEquals(0, base.players[2].teamIndex)

        // Find a non-safe shared cell for Seat 0 and Seat 2
        val seat0Step = 10
        val sharedCell = PachisiBoard.getCellAtStep(0, 4, seat0Step)
        assertTrue(sharedCell !in PachisiBoard.castleSafeCells)
        val seat2Step = PachisiBoard.getPathForSeat(2, 4).indexOf(sharedCell)
        assertTrue(seat2Step in 0 until PachisiBoard.HOME_COLUMN_RETURN_START_STEP)

        val alliedState = base.copy(
            tokenSteps = mapOf(
                0 to listOf(seat0Step - 2, -1, -1, -1),
                1 to listOf(-1, -1, -1, -1),
                2 to listOf(seat2Step, -1, -1, -1),
                3 to listOf(-1, -1, -1, -1)
            ),
            activeSeatIndex = 0,
            pendingRollValue = 2
        )
        val allyLanding = PachisiMove(0, 1, 1, PachisiActionType.MOVE_TOKEN, rolledValue = 2, tokenIndex = 0)
        val afterLand = (engine.applyAction(alliedState, allyLanding, teamsRules, 2_000L) as EngineActionOutcome.Success).newState
        assertEquals(0, afterLand.capturesBySeat[0])
        assertEquals(seat2Step, afterLand.tokenSteps[2]!![0]) // Teammate NOT captured

        // Seat 0 finishing alone does not win Team 1 while Seat 2 still has pawns out
        val halfFinished = base.copy(
            tokenSteps = mapOf(
                0 to List(4) { PachisiBoard.FINISH_STEP },
                1 to listOf(-1, -1, -1, -1),
                2 to listOf(10, 12, PachisiBoard.FINISH_STEP, PachisiBoard.FINISH_STEP),
                3 to listOf(-1, -1, -1, -1)
            )
        )
        assertTrue(engine.evaluateResult(halfFinished, teamsRules) is GameResult.InProgress)

        // Seat 2 finishes last pawn -> Team 1 wins
        val teamWinPrep = halfFinished.copy(
            tokenSteps = mapOf(
                0 to List(4) { PachisiBoard.FINISH_STEP },
                1 to listOf(-1, -1, -1, -1),
                2 to listOf(PachisiBoard.FINISH_STEP, PachisiBoard.FINISH_STEP, PachisiBoard.FINISH_STEP, PachisiBoard.FINISH_STEP - 2),
                3 to listOf(-1, -1, -1, -1)
            ),
            activeSeatIndex = 2,
            pendingRollValue = 2
        )
        val finalMove = PachisiMove(2, 1, 1, PachisiActionType.MOVE_TOKEN, rolledValue = 2, tokenIndex = 3)
        val completed = (engine.applyAction(teamWinPrep, finalMove, teamsRules, 3_000L) as EngineActionOutcome.Success).newState
        assertEquals(TraditionalMatchStatus.COMPLETED, completed.matchStatus)
        assertEquals(0, completed.winnerSeatIndex)
    }
}
