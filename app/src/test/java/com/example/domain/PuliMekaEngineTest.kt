package com.example.domain

import com.example.domain.game.games.pulimeka.PuliMekaActionResult
import com.example.domain.game.games.pulimeka.PuliMekaEngine
import com.example.domain.game.games.pulimeka.PuliMekaGameState
import com.example.domain.game.games.pulimeka.PuliMekaMatchStatus
import com.example.domain.game.games.pulimeka.PuliMekaMove
import com.example.domain.game.games.pulimeka.PuliMekaMoveType
import com.example.domain.game.games.pulimeka.PuliMekaMoveValidator
import com.example.domain.game.games.pulimeka.PuliMekaPhase
import com.example.domain.game.games.pulimeka.PuliMekaPieceType
import com.example.domain.game.games.pulimeka.PuliMekaPlayer
import com.example.domain.game.games.pulimeka.PuliMekaRulesetCatalog
import com.example.domain.game.games.pulimeka.PuliMekaStandardBoard
import com.example.domain.game.games.pulimeka.PuliMekaWinner
import com.example.domain.game.games.pulimeka.ValidationErrorCode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PuliMekaEngineTest {

    private val topology = PuliMekaStandardBoard.topology
    private val engine = PuliMekaEngine(PuliMekaMoveValidator())
    private val ruleset = PuliMekaRulesetCatalog.CLASSIC_3_VS_15

    @Test
    fun `initializeGame creates valid 3 tigers 15 remaining goats and GOAT_PLACEMENT phase`() {
        val state = engine.initializeGame(matchId = "m1", ruleset = ruleset, topology = topology, nowEpochMs = 100L)

        assertEquals(PuliMekaPhase.GOAT_PLACEMENT, state.phase)
        assertEquals(PuliMekaMatchStatus.IN_PROGRESS, state.matchStatus)
        assertEquals(PuliMekaPlayer.GOAT, state.currentPlayer)
        assertEquals(setOf("N0", "R1_2", "R1_3"), state.tigerPositions)
        assertTrue(state.goatPositions.isEmpty())
        assertEquals(15, state.remainingGoatsToPlace)
        assertEquals(0, state.capturedGoatCount)
        assertEquals(0, state.moveCount)
        assertEquals(20, engine.getLegalPlacements(state, topology, ruleset).size)
    }

    @Test
    fun `goat placement validates empty node rejects occupied and transitions to MOVEMENT after 15 goats`() {
        var state = engine.initializeGame(matchId = "m2", ruleset = ruleset, topology = topology, nowEpochMs = 100L)

        // Reject placing goat on tiger node N0
        val occupiedRes = engine.applyGoatPlacement(state, "N0")
        assertTrue(occupiedRes is PuliMekaActionResult.Failure)
        assertEquals(
            ValidationErrorCode.DESTINATION_OCCUPIED,
            (occupiedRes as PuliMekaActionResult.Failure).errorCode
        )

        // Place all 15 goats while oscillating a Tiger safely along R4 or wing nodes without capturing
        val goatNodes = listOf(
            "R4_1", "R4_2", "R4_3", "R4_4",
            "R3_0", "R3_1", "R3_2", "R3_3", "R3_4", "R3_5",
            "R2_0", "R2_5", "R1_0", "R1_5", "R1_1"
        )
        // Tiger oscillates N0 <-> R1_4 safely (R1_4 is vacant, R2_4 is vacant so no jump either)
        var tigerAtApex = true
        goatNodes.forEachIndexed { idx, goatNode ->
            val placeResult = engine.applyGoatPlacement(state, goatNode, nowEpochMs = 200L + idx * 10L)
            assertTrue("Placement $idx on $goatNode failed: $placeResult", placeResult is PuliMekaActionResult.Success)
            state = (placeResult as PuliMekaActionResult.Success).newState

            if (idx < goatNodes.lastIndex) {
                val from = if (tigerAtApex) "N0" else "R1_4"
                val to = if (tigerAtApex) "R1_4" else "N0"
                val tigerMove = PuliMekaMove(
                    moveNumber = state.moveCount + 1,
                    turnNumber = state.turnNumber,
                    player = PuliMekaPlayer.TIGER,
                    pieceType = PuliMekaPieceType.TIGER,
                    moveType = PuliMekaMoveType.MOVE,
                    fromNodeId = from,
                    toNodeId = to
                )
                val moveRes = engine.applyMove(state, tigerMove, topology, ruleset, nowEpochMs = 205L + idx * 10L)
                assertTrue("Tiger move $from -> $to failed: $moveRes", moveRes is PuliMekaActionResult.Success)
                state = (moveRes as PuliMekaActionResult.Success).newState
                tigerAtApex = !tigerAtApex
            }
        }

        assertEquals(0, state.remainingGoatsToPlace)
        assertEquals(15, state.goatPositions.size)
        assertEquals(PuliMekaPhase.MOVEMENT, state.phase)
        assertEquals(PuliMekaPlayer.TIGER, state.currentPlayer)
    }

    @Test
    fun `movement rejects non adjacent move moving opponent piece and stale move numbers`() {
        var state = engine.initializeGame(matchId = "m3", ruleset = ruleset, topology = topology, nowEpochMs = 100L)
        state = (engine.applyGoatPlacement(state, "R4_1") as PuliMekaActionResult.Success).newState

        // Now Tiger turn: try non-adjacent jump without goat in middle
        val badStep = PuliMekaMove(
            moveNumber = state.moveCount + 1,
            turnNumber = state.turnNumber,
            player = PuliMekaPlayer.TIGER,
            pieceType = PuliMekaPieceType.TIGER,
            moveType = PuliMekaMoveType.MOVE,
            fromNodeId = "N0",
            toNodeId = "R2_1"
        )
        val nonAdjRes = engine.applyMove(state, badStep, topology, ruleset)
        assertEquals(
            ValidationErrorCode.NODES_NOT_CONNECTED,
            (nonAdjRes as PuliMekaActionResult.Failure).errorCode
        )

        // Try moving Goat piece on Tiger turn
        val wrongOwner = PuliMekaMove(
            moveNumber = state.moveCount + 1,
            turnNumber = state.turnNumber,
            player = PuliMekaPlayer.TIGER,
            pieceType = PuliMekaPieceType.GOAT,
            moveType = PuliMekaMoveType.MOVE,
            fromNodeId = "R4_1",
            toNodeId = "R4_2"
        )
        val ownerRes = engine.applyMove(state, wrongOwner, topology, ruleset)
        assertEquals(
            ValidationErrorCode.WRONG_PIECE_OWNERSHIP,
            (ownerRes as PuliMekaActionResult.Failure).errorCode
        )

        // Stale move number rejected
        val staleMove = PuliMekaMove(
            moveNumber = 99,
            turnNumber = state.turnNumber,
            player = PuliMekaPlayer.TIGER,
            pieceType = PuliMekaPieceType.TIGER,
            moveType = PuliMekaMoveType.MOVE,
            fromNodeId = "N0",
            toNodeId = "R1_1"
        )
        val staleRes = engine.applyMove(state, staleMove, topology, ruleset)
        assertEquals(
            ValidationErrorCode.STALE_MOVE_NUMBER,
            (staleRes as PuliMekaActionResult.Failure).errorCode
        )
    }

    @Test
    fun `tiger jump capture removes intermediate goat increments capture count and triggers tiger victory at threshold`() {
        var state = engine.initializeGame(matchId = "m4", ruleset = ruleset, topology = topology, nowEpochMs = 100L)

        // Construct clean 5-capture scenario along legal rays/rows:
        // Move 1: Goat at R1_1 -> Tiger N0 captures R1_1 landing on R2_1 (capture #1)
        state = (engine.applyGoatPlacement(state, "R1_1") as PuliMekaActionResult.Success).newState
        val cap1 = engine.checkCapture(state, "N0", "R2_1", topology, ruleset)
        assertEquals("R1_1", cap1?.intermediateNodeId)
        state = applySuccess(state, PuliMekaPlayer.TIGER, PuliMekaMoveType.CAPTURE, "N0", "R2_1", "R1_1")
        assertEquals(1, state.capturedGoatCount)
        assertNull(state.boardOccupancy["R1_1"])

        // Capture #2: Goat at R3_1 -> Tiger R2_1 captures R3_1 -> R4_1
        state = (engine.applyGoatPlacement(state, "R3_1") as PuliMekaActionResult.Success).newState
        state = applySuccess(state, PuliMekaPlayer.TIGER, PuliMekaMoveType.CAPTURE, "R2_1", "R4_1", "R3_1")
        assertEquals(2, state.capturedGoatCount)

        // Capture #3: Goat at R2_2 -> Tiger R1_2 captures R2_2 -> R3_2
        state = (engine.applyGoatPlacement(state, "R2_2") as PuliMekaActionResult.Success).newState
        state = applySuccess(state, PuliMekaPlayer.TIGER, PuliMekaMoveType.CAPTURE, "R1_2", "R3_2", "R2_2")
        assertEquals(3, state.capturedGoatCount)

        // Capture #4: Goat at R2_3 -> Tiger R1_3 captures R2_3 -> R3_3
        state = (engine.applyGoatPlacement(state, "R2_3") as PuliMekaActionResult.Success).newState
        state = applySuccess(state, PuliMekaPlayer.TIGER, PuliMekaMoveType.CAPTURE, "R1_3", "R3_3", "R2_3")
        assertEquals(4, state.capturedGoatCount)

        // Capture #5: Goat at R4_2 -> Tiger R4_1 captures R4_2 -> R4_3 -> Wins!
        state = (engine.applyGoatPlacement(state, "R4_2") as PuliMekaActionResult.Success).newState
        state = applySuccess(state, PuliMekaPlayer.TIGER, PuliMekaMoveType.CAPTURE, "R4_1", "R4_3", "R4_2")

        assertEquals(5, state.capturedGoatCount)
        assertEquals(PuliMekaPhase.COMPLETED, state.phase)
        assertEquals(PuliMekaMatchStatus.COMPLETED, state.matchStatus)
        assertTrue(state.winner is PuliMekaWinner.PlayerVictory)
        assertEquals(PuliMekaPlayer.TIGER, (state.winner as PuliMekaWinner.PlayerVictory).winner)

        // Disallow further moves after completion
        val postWin = engine.applyGoatPlacement(state, "R1_0")
        assertEquals(
            ValidationErrorCode.MATCH_ALREADY_COMPLETED,
            (postWin as PuliMekaActionResult.Failure).errorCode
        )
    }

    @Test
    fun `capture fails when intermediate node is empty or has friendly tiger or landing is occupied`() {
        var state = engine.initializeGame(matchId = "m5", ruleset = ruleset, topology = topology, nowEpochMs = 100L)
        // Place goat far away at R4_4 so R1_1 and R2_1 are both empty
        state = (engine.applyGoatPlacement(state, "R4_4") as PuliMekaActionResult.Success).newState

        // N0 -> R2_1 with empty R1_1 fails NO_OPPONENT_TO_CAPTURE
        val noVictim = PuliMekaMove(
            moveNumber = state.moveCount + 1,
            turnNumber = state.turnNumber,
            player = PuliMekaPlayer.TIGER,
            pieceType = PuliMekaPieceType.TIGER,
            moveType = PuliMekaMoveType.CAPTURE,
            fromNodeId = "N0",
            toNodeId = "R2_1"
        )
        assertEquals(
            ValidationErrorCode.NO_OPPONENT_TO_CAPTURE,
            (engine.applyMove(state, noVictim, topology, ruleset) as PuliMekaActionResult.Failure).errorCode
        )

        // R1_2 -> R1_4 jumps over friendly tiger R1_3 -> fails NO_OPPONENT_TO_CAPTURE
        val jumpFriend = PuliMekaMove(
            moveNumber = state.moveCount + 1,
            turnNumber = state.turnNumber,
            player = PuliMekaPlayer.TIGER,
            pieceType = PuliMekaPieceType.TIGER,
            moveType = PuliMekaMoveType.CAPTURE,
            fromNodeId = "R1_2",
            toNodeId = "R1_4"
        )
        assertEquals(
            ValidationErrorCode.NO_OPPONENT_TO_CAPTURE,
            (engine.applyMove(state, jumpFriend, topology, ruleset) as PuliMekaActionResult.Failure).errorCode
        )

        // Tiger moves N0 -> R1_1, then Goat places at R2_1, then Tiger R1_2 tries to capture over R1_3?
        // Instead test occupied landing: place Goat at R4_3 (wait: R1_1->R2_1->R3_1->R4_1).
        // Let's step Tiger R1_3 -> R2_3, Goat places R2_4, step Tiger R2_3 -> R1_3, Goat places R3_4:
        state = applySuccess(state, PuliMekaPlayer.TIGER, PuliMekaMoveType.MOVE, "R1_3", "R2_3")
        state = (engine.applyGoatPlacement(state, "R2_4") as PuliMekaActionResult.Success).newState
        state = applySuccess(state, PuliMekaPlayer.TIGER, PuliMekaMoveType.MOVE, "R2_3", "R1_3")
        state = (engine.applyGoatPlacement(state, "R3_4") as PuliMekaActionResult.Success).newState
        // Now R2_4 has Goat, R3_4 has Goat, R4_4 has Goat -> N0.. wait R1_4 empty, so R1_4->R3_4?
        // Tiger at R1_3? N0 -> R1_4 -> R2_4 -> R3_4: move N0 -> R1_4 then goat places elsewhere?
        // Simpler: Tiger at R1_3 tries N0 -> R2_4? No, R1_2 jumps R2_2? Let's test R1_4->R3_4 when R3_4 is occupied!
        state = applySuccess(state, PuliMekaPlayer.TIGER, PuliMekaMoveType.MOVE, "N0", "R1_4")
        state = (engine.applyGoatPlacement(state, "R1_0") as PuliMekaActionResult.Success).newState
        val occupiedLanding = PuliMekaMove(
            moveNumber = state.moveCount + 1,
            turnNumber = state.turnNumber,
            player = PuliMekaPlayer.TIGER,
            pieceType = PuliMekaPieceType.TIGER,
            moveType = PuliMekaMoveType.CAPTURE,
            fromNodeId = "R1_4",
            toNodeId = "R3_4",
            capturedNodeId = "R2_4"
        )
        assertEquals(
            ValidationErrorCode.DESTINATION_OCCUPIED,
            (engine.applyMove(state, occupiedLanding, topology, ruleset) as PuliMekaActionResult.Failure).errorCode
        )
    }

    @Test
    fun `checkWinner declares goat victory when all three tigers are immobilized`() {
        // Place 3 tigers at corner/base pockets and surround all adjacent + jump landings with goats
        val tigers = setOf("N0", "R1_2", "R1_3")
        val blockingGoats = setOf(
            // Adjacent to N0 and jump landings from N0
            "R1_1", "R1_4", "R2_1", "R2_2", "R2_3", "R2_4",
            // Adjacent to R1_2 & R1_3 plus horizontal jump landings R1_0, R1_4, R1_5
            "R1_0", "R1_5",
            // Extras
            "R3_2", "R3_3"
        )
        val occupancy = buildMap {
            tigers.forEach { put(it, PuliMekaPieceType.TIGER) }
            blockingGoats.forEach { put(it, PuliMekaPieceType.GOAT) }
        }
        val trappedState = PuliMekaGameState(
            matchId = "trap_test",
            rulesetId = ruleset.rulesetId,
            rulesetVersion = ruleset.version,
            phase = PuliMekaPhase.MOVEMENT,
            currentPlayer = PuliMekaPlayer.TIGER,
            boardOccupancy = occupancy,
            tigerPositions = tigers,
            goatPositions = blockingGoats,
            remainingGoatsToPlace = 0,
            capturedGoatCount = 0,
            moveCount = 30,
            turnNumber = 16,
            matchStatus = PuliMekaMatchStatus.IN_PROGRESS,
            winner = null,
            moveHistory = emptyList(),
            lastMove = null,
            createdAtEpochMs = 1L,
            updatedAtEpochMs = 2L
        )

        val winner = engine.checkWinner(trappedState, topology, ruleset)
        assertTrue(winner is PuliMekaWinner.PlayerVictory)
        assertEquals(PuliMekaPlayer.GOAT, (winner as PuliMekaWinner.PlayerVictory).winner)
    }

    @Test
    fun `reconstructFromMoves restores exact previous state for practice mode undo`() {
        var s0 = engine.initializeGame("undo_m", ruleset, topology, nowEpochMs = 500L)
        val s1 = (engine.applyGoatPlacement(s0, "R1_1", nowEpochMs = 510L) as PuliMekaActionResult.Success).newState
        val s2 = applySuccess(s1, PuliMekaPlayer.TIGER, PuliMekaMoveType.CAPTURE, "N0", "R2_1", "R1_1", 520L)
        val s3 = (engine.applyGoatPlacement(s2, "R3_4", nowEpochMs = 530L) as PuliMekaActionResult.Success).newState

        // Undo last move from s3 -> reconstruct with s3.moveHistory.dropLast(1)
        val undoToS2 = engine.reconstructFromMoves(
            matchId = s3.matchId,
            ruleset = ruleset,
            topology = topology,
            moves = s3.moveHistory.dropLast(1),
            createdAtEpochMs = s3.createdAtEpochMs
        )
        assertTrue(undoToS2 is PuliMekaActionResult.Success)
        val restored = (undoToS2 as PuliMekaActionResult.Success).newState
        assertEquals(s2.boardOccupancy, restored.boardOccupancy)
        assertEquals(s2.currentPlayer, restored.currentPlayer)
        assertEquals(s2.remainingGoatsToPlace, restored.remainingGoatsToPlace)
        assertEquals(s2.capturedGoatCount, restored.capturedGoatCount)
        assertEquals(s2.phase, restored.phase)
        assertEquals(s2.moveCount, restored.moveCount)
        assertEquals(s2.moveHistory, restored.moveHistory)
    }

    @Test
    fun `checkDraw triggers on threefold repetition during MOVEMENT phase`() {
        val tigers = setOf("N0", "R1_2", "R1_3")
        // 11 goats on board + 4 captured = 15 total goats (respects goat conservation invariant)
        val goats = setOf(
            "R4_1", "R4_2", "R4_3", "R4_4",
            "R3_0", "R3_5", "R2_0", "R2_5",
            "R1_0", "R1_5", "R2_2"
        )
        val occupancy = buildMap {
            tigers.forEach { put(it, PuliMekaPieceType.TIGER) }
            goats.forEach { put(it, PuliMekaPieceType.GOAT) }
        }
        var state = PuliMekaGameState(
            matchId = "rep_test",
            rulesetId = ruleset.rulesetId,
            rulesetVersion = ruleset.version,
            phase = PuliMekaPhase.MOVEMENT,
            currentPlayer = PuliMekaPlayer.GOAT,
            boardOccupancy = occupancy,
            tigerPositions = tigers,
            goatPositions = goats,
            remainingGoatsToPlace = 0,
            capturedGoatCount = 4,
            moveCount = 0,
            turnNumber = 1,
            matchStatus = PuliMekaMatchStatus.IN_PROGRESS,
            winner = null,
            moveHistory = emptyList(),
            lastMove = null,
            positionRepetitionCounts = emptyMap(),
            movesSinceProgress = 0,
            createdAtEpochMs = 1L,
            updatedAtEpochMs = 1L
        )

        // Repeat a 4-move cycle (G: R4_1->R3_1, T: N0->R1_1, G: R3_1->R4_1, T: R1_1->N0) twice,
        // then play R4_1->R3_1 a 3rd time so that position repeats 3 times
        repeat(2) {
            state = applySuccess(state, PuliMekaPlayer.GOAT, PuliMekaMoveType.MOVE, "R4_1", "R3_1")
            state = applySuccess(state, PuliMekaPlayer.TIGER, PuliMekaMoveType.MOVE, "N0", "R1_1")
            state = applySuccess(state, PuliMekaPlayer.GOAT, PuliMekaMoveType.MOVE, "R3_1", "R4_1")
            state = applySuccess(state, PuliMekaPlayer.TIGER, PuliMekaMoveType.MOVE, "R1_1", "N0")
            assertEquals(PuliMekaMatchStatus.IN_PROGRESS, state.matchStatus)
        }

        state = applySuccess(state, PuliMekaPlayer.GOAT, PuliMekaMoveType.MOVE, "R4_1", "R3_1")

        assertEquals(PuliMekaMatchStatus.COMPLETED, state.matchStatus)
        assertTrue(state.winner is PuliMekaWinner.Draw)
    }

    private fun applySuccess(
        state: PuliMekaGameState,
        player: PuliMekaPlayer,
        moveType: PuliMekaMoveType,
        from: String,
        to: String,
        captured: String? = null,
        nowMs: Long = 1_000L
    ): PuliMekaGameState {
        val move = PuliMekaMove(
            moveNumber = state.moveCount + 1,
            turnNumber = state.turnNumber,
            player = player,
            pieceType = if (player == PuliMekaPlayer.TIGER) PuliMekaPieceType.TIGER else PuliMekaPieceType.GOAT,
            moveType = moveType,
            fromNodeId = from,
            toNodeId = to,
            capturedNodeId = captured,
            timestampEpochMs = nowMs
        )
        val res = engine.applyMove(state, move, topology, ruleset, nowMs)
        assertTrue("Expected success for $from -> $to, got $res", res is PuliMekaActionResult.Success)
        return (res as PuliMekaActionResult.Success).newState
    }
}
