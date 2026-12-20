package com.example.domain

import com.example.domain.game.engine.EngineActionOutcome
import com.example.domain.game.engine.GameResult
import com.example.domain.game.engine.TraditionalColorToken
import com.example.domain.game.engine.TraditionalMatchStatus
import com.example.domain.game.engine.TraditionalPlayerConfig
import com.example.domain.game.games.navakankari.NavakankariActionType
import com.example.domain.game.games.navakankari.NavakankariBoard
import com.example.domain.game.games.navakankari.NavakankariEngine
import com.example.domain.game.games.navakankari.NavakankariMove
import com.example.domain.game.games.navakankari.NavakankariPhase
import com.example.domain.game.games.navakankari.NavakankariRulesetCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NavakankariEngineTest {

    private val engine = NavakankariEngine()
    private val players = listOf(
        TraditionalPlayerConfig(0, "Arjuna", TraditionalColorToken.AMBER_GOLD),
        TraditionalPlayerConfig(1, "Bhima", TraditionalColorToken.TERRACOTTA)
    )

    @Test
    fun `board topology has 24 nodes 32 edges and 16 valid mills`() {
        assertEquals(24, NavakankariBoard.nodes.size)
        assertEquals(32, NavakankariBoard.edges.size)
        assertEquals(16, NavakankariBoard.mills.size)
    }

    @Test
    fun `forming a mill protects opponent mill pieces unless all are in mills and triggers capture`() {
        val ruleset = NavakankariRulesetCatalog.CLASSIC_NINE_STONES
        var state = engine.initializeMatch("nava_1", ruleset, players, 1_000L)

        // Seat 1 has a mill M0-M1-M2 plus an unguarded piece I4; Seat 0 builds O0-O1-O2.
        val moves = listOf(
            NavakankariMove(0, 1, 1, NavakankariActionType.PLACE, toNodeId = "O0"),
            NavakankariMove(1, 2, 1, NavakankariActionType.PLACE, toNodeId = "M0"),
            NavakankariMove(0, 3, 2, NavakankariActionType.PLACE, toNodeId = "O1"),
            NavakankariMove(1, 4, 2, NavakankariActionType.PLACE, toNodeId = "M1"),
            NavakankariMove(0, 5, 3, NavakankariActionType.PLACE, toNodeId = "O4"),
            NavakankariMove(1, 6, 3, NavakankariActionType.PLACE, toNodeId = "M2"), // forms M_TOP mill
            NavakankariMove(1, 7, 3, NavakankariActionType.CAPTURE, toNodeId = "O4"), // captures O4
            NavakankariMove(0, 8, 4, NavakankariActionType.PLACE, toNodeId = "I4"),
            NavakankariMove(1, 9, 4, NavakankariActionType.PLACE, toNodeId = "I6"),
            NavakankariMove(0, 10, 5, NavakankariActionType.PLACE, toNodeId = "O2") // completes O_TOP mill!
        )

        moves.forEach { move ->
            val outcome = engine.applyAction(state, move, ruleset, 2_000L)
            assertTrue("Expected success on move ${move.moveNumber}: $outcome", outcome is EngineActionOutcome.Success)
            state = (outcome as EngineActionOutcome.Success).newState
        }

        assertEquals(0, state.pendingCaptureBySeat)
        assertEquals(listOf("O_TOP"), state.lastMove?.formedMillLines)

        // M0 is inside seat 1's mill while I6 is unguarded -> M0 capture must be rejected
        val protectedCapture = NavakankariMove(0, state.moveCount + 1, state.turnNumber, NavakankariActionType.CAPTURE, toNodeId = "M0")
        val failOutcome = engine.applyAction(state, protectedCapture, ruleset)
        assertTrue(failOutcome is EngineActionOutcome.Failure)

        // Capturing unguarded I6 succeeds
        val legalCapture = NavakankariMove(0, state.moveCount + 1, state.turnNumber, NavakankariActionType.CAPTURE, toNodeId = "I6")
        val capOutcome = engine.applyAction(state, legalCapture, ruleset, 3_000L)
        assertTrue(capOutcome is EngineActionOutcome.Success)
        val afterCap = (capOutcome as EngineActionOutcome.Success).newState
        assertFalse(afterCap.boardOccupancy.containsKey("I6"))
        assertEquals(1, afterCap.capturedCounts[0])

        // Deterministic replay produces identical board & counts
        val replayed = engine.reconstructFromMoves("nava_1", ruleset, players, afterCap.moveHistory, 1_000L)
        assertTrue(replayed is EngineActionOutcome.Success)
        val replayedState = (replayed as EngineActionOutcome.Success).newState
        assertEquals(afterCap.boardOccupancy, replayedState.boardOccupancy)
        assertEquals(afterCap.capturedCounts, replayedState.capturedCounts)
        assertEquals(afterCap.activeSeatIndex, replayedState.activeSeatIndex)
    }

    @Test
    fun `flying unlocks at 3 stones in classic ruleset and is blocked in no-flying ruleset`() {
        val state = engine.initializeMatch("nava_fly", NavakankariRulesetCatalog.CLASSIC_NINE_STONES, players, 1_000L)
            .copy(
                piecesToPlace = mapOf(0 to 0, 1 to 0),
                boardOccupancy = mapOf(
                    "O0" to 0, "O3" to 0, "I6" to 0,
                    "M0" to 1, "M1" to 1, "M4" to 1, "I0" to 1
                ),
                currentPhase = NavakankariPhase.FLYING,
                activeSeatIndex = 0,
                moveCount = 18
            )

        val classicFly = NavakankariMove(
            seatIndex = 0,
            moveNumber = 19,
            turnNumber = 10,
            actionType = NavakankariActionType.FLY,
            fromNodeId = "O0",
            toNodeId = "I2" // non-adjacent!
        )
        assertTrue(engine.applyAction(state, classicFly, NavakankariRulesetCatalog.CLASSIC_NINE_STONES) is EngineActionOutcome.Success)

        val strictOutcome = engine.applyAction(state, classicFly, NavakankariRulesetCatalog.STRICT_NO_FLYING)
        assertTrue(strictOutcome is EngineActionOutcome.Failure)
    }

    @Test
    fun `reducing opponent to 2 stones after placement wins immediately`() {
        val ruleset = NavakankariRulesetCatalog.CLASSIC_NINE_STONES
        val nearWin = engine.initializeMatch("nava_win", ruleset, players, 1_000L).copy(
            piecesToPlace = mapOf(0 to 0, 1 to 0),
            boardOccupancy = mapOf(
                "O0" to 0, "O1" to 0, "O2" to 0, "I4" to 0,
                "M0" to 1, "M2" to 1, "M4" to 1
            ),
            currentPhase = NavakankariPhase.MOVEMENT,
            activeSeatIndex = 0,
            pendingCaptureBySeat = 0,
            moveCount = 20
        )

        val winningCapture = NavakankariMove(0, 21, 11, NavakankariActionType.CAPTURE, toNodeId = "M4")
        val outcome = engine.applyAction(nearWin, winningCapture, ruleset, 5_000L)
        assertTrue(outcome is EngineActionOutcome.Success)
        val finalState = (outcome as EngineActionOutcome.Success).newState
        assertEquals(TraditionalMatchStatus.COMPLETED, finalState.matchStatus)
        assertEquals(0, finalState.winnerSeatIndex)
        assertTrue(engine.evaluateResult(finalState, ruleset) is GameResult.Winner)
    }
}
