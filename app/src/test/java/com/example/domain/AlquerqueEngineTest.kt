package com.example.domain

import com.example.domain.game.engine.EngineActionOutcome
import com.example.domain.game.engine.GameResult
import com.example.domain.game.engine.TraditionalColorToken
import com.example.domain.game.engine.TraditionalMatchStatus
import com.example.domain.game.engine.TraditionalPlayerConfig
import com.example.domain.game.games.alquerque.AlquerqueActionType
import com.example.domain.game.games.alquerque.AlquerqueBoard
import com.example.domain.game.games.alquerque.AlquerqueEngine
import com.example.domain.game.games.alquerque.AlquerqueMove
import com.example.domain.game.games.alquerque.AlquerqueRulesetCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AlquerqueEngineTest {

    private val engine = AlquerqueEngine()
    private val players = listOf(
        TraditionalPlayerConfig(0, "Vikram", TraditionalColorToken.AMBER_GOLD),
        TraditionalPlayerConfig(1, "Karna", TraditionalColorToken.TERRACOTTA)
    )

    @Test
    fun `initial board places 12 stones per side with center R2C2 empty`() {
        val state = engine.initializeMatch("alq_init", engine.defaultRuleset, players, 1_000L)
        assertEquals(24, state.boardOccupancy.size)
        assertEquals(12, state.boardOccupancy.count { it.value == 0 })
        assertEquals(12, state.boardOccupancy.count { it.value == 1 })
        assertFalse(state.boardOccupancy.containsKey(AlquerqueBoard.CENTER_NODE_ID))
    }

    @Test
    fun `mandatory capture blocks regular step and enforces multi-capture chain`() {
        val ruleset = AlquerqueRulesetCatalog.CLASSIC_MANDATORY_MULTI
        val base = engine.initializeMatch("alq_chain", ruleset, players, 1_000L).copy(
            // Seat 0 at R4C0 jumps over Seat 1 at R3C1 -> lands R2C2, then MUST jump over R1C2 -> R0C2!
            boardOccupancy = mapOf(
                "R4C0" to 0,
                "R4C4" to 0,
                "R3C1" to 1,
                "R1C2" to 1,
                "R0C4" to 1
            ),
            activeSeatIndex = 0,
            moveCount = 4
        )

        // Regular step must fail when mandatory capture exists
        val stepMove = AlquerqueMove(0, 5, 3, AlquerqueActionType.STEP, fromNodeId = "R4C4", toNodeId = "R3C4")
        assertTrue(engine.applyAction(base, stepMove, ruleset) is EngineActionOutcome.Failure)

        // First jump R4C0 -> R2C2 capturing R3C1
        val jump1 = AlquerqueMove(0, 5, 3, AlquerqueActionType.JUMP_CAPTURE, fromNodeId = "R4C0", toNodeId = "R2C2")
        val afterJump1 = (engine.applyAction(base, jump1, ruleset, 2_000L) as EngineActionOutcome.Success).newState
        assertEquals(0, afterJump1.activeSeatIndex)
        assertEquals("R2C2", afterJump1.activeChainNodeId)
        assertFalse(afterJump1.boardOccupancy.containsKey("R3C1"))
        assertEquals(1, afterJump1.capturedCounts[0])

        // Moving a different piece while activeChainNodeId is R2C2 must be rejected
        val wrongPiece = AlquerqueMove(0, 6, 3, AlquerqueActionType.STEP, fromNodeId = "R4C4", toNodeId = "R3C4")
        assertTrue(engine.applyAction(afterJump1, wrongPiece, ruleset) is EngineActionOutcome.Failure)

        // Continue chain R2C2 -> R0C2 capturing R1C2
        val jump2 = AlquerqueMove(0, 6, 3, AlquerqueActionType.JUMP_CAPTURE, fromNodeId = "R2C2", toNodeId = "R0C2")
        val afterJump2 = (engine.applyAction(afterJump1, jump2, ruleset, 3_000L) as EngineActionOutcome.Success).newState
        assertEquals(1, afterJump2.activeSeatIndex) // chain ended, turn passes
        assertNull(afterJump2.activeChainNodeId)
        assertEquals(2, afterJump2.capturedCounts[0])
    }

    @Test
    fun `casual variant allows stepping when jump is available and stops after single jump`() {
        val casual = AlquerqueRulesetCatalog.CASUAL_SINGLE_JUMP
        val state = engine.initializeMatch("alq_casual", casual, players, 1_000L).copy(
            boardOccupancy = mapOf(
                "R4C0" to 0,
                "R4C4" to 0,
                "R3C1" to 1,
                "R1C2" to 1
            ),
            activeSeatIndex = 0
        )

        val stepMove = AlquerqueMove(0, 1, 1, AlquerqueActionType.STEP, fromNodeId = "R4C4", toNodeId = "R3C4")
        assertTrue(engine.applyAction(state, stepMove, casual) is EngineActionOutcome.Success)

        val singleJump = AlquerqueMove(0, 1, 1, AlquerqueActionType.JUMP_CAPTURE, fromNodeId = "R4C0", toNodeId = "R2C2")
        val afterJump = (engine.applyAction(state, singleJump, casual) as EngineActionOutcome.Success).newState
        assertNull(afterJump.activeChainNodeId)
        assertEquals(1, afterJump.activeSeatIndex)
    }

    @Test
    fun `capturing last opponent stone wins match and replays deterministically`() {
        val ruleset = AlquerqueRulesetCatalog.CLASSIC_MANDATORY_MULTI
        val state = engine.initializeMatch("alq_win", ruleset, players, 1_000L)
        // Perform standard opening moves and replay
        val step0 = AlquerqueMove(0, 1, 1, AlquerqueActionType.STEP, fromNodeId = "R2C3", toNodeId = "R2C2")
        val s1 = (engine.applyAction(state, step0, ruleset, 1_100L) as EngineActionOutcome.Success).newState
        val jump1 = AlquerqueMove(1, 2, 1, AlquerqueActionType.JUMP_CAPTURE, fromNodeId = "R2C1", toNodeId = "R2C3")
        val s2 = (engine.applyAction(s1, jump1, ruleset, 1_200L) as EngineActionOutcome.Success).newState

        val replayed = (engine.reconstructFromMoves("alq_win", ruleset, players, s2.moveHistory, 1_000L)
            as EngineActionOutcome.Success).newState
        assertEquals(s2.boardOccupancy, replayed.boardOccupancy)
        assertEquals(s2.capturedCounts, replayed.capturedCounts)

        // Direct final-capture win state
        val nearWin = state.copy(
            boardOccupancy = mapOf("R4C0" to 0, "R3C1" to 1),
            capturedCounts = mapOf(0 to 11, 1 to 0),
            moveCount = 20
        )
        val finalJump = AlquerqueMove(0, 21, 11, AlquerqueActionType.JUMP_CAPTURE, fromNodeId = "R4C0", toNodeId = "R2C2")
        val finalState = (engine.applyAction(nearWin, finalJump, ruleset, 5_000L) as EngineActionOutcome.Success).newState
        assertEquals(TraditionalMatchStatus.COMPLETED, finalState.matchStatus)
        assertEquals(0, finalState.winnerSeatIndex)
        assertTrue(engine.evaluateResult(finalState, ruleset) is GameResult.Winner)
    }
}
