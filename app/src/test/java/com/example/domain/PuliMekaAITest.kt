package com.example.domain

import com.example.domain.game.games.pulimeka.PuliMekaActionResult
import com.example.domain.game.games.pulimeka.PuliMekaEngine
import com.example.domain.game.games.pulimeka.PuliMekaGameState
import com.example.domain.game.games.pulimeka.PuliMekaMatchStatus
import com.example.domain.game.games.pulimeka.PuliMekaMoveType
import com.example.domain.game.games.pulimeka.PuliMekaMoveValidator
import com.example.domain.game.games.pulimeka.PuliMekaPhase
import com.example.domain.game.games.pulimeka.PuliMekaPieceType
import com.example.domain.game.games.pulimeka.PuliMekaPlayer
import com.example.domain.game.games.pulimeka.PuliMekaRulesetCatalog
import com.example.domain.game.games.pulimeka.PuliMekaStandardBoard
import com.example.domain.game.games.pulimeka.PuliMekaWinner
import com.example.domain.game.games.pulimeka.ValidationResult
import com.example.domain.game.games.pulimeka.ai.PuliMekaAIConfig
import com.example.domain.game.games.pulimeka.ai.PuliMekaAIEngine
import com.example.domain.game.games.pulimeka.ai.PuliMekaDifficulty
import com.example.domain.game.games.pulimeka.ai.PuliMekaMoveSelector
import com.example.domain.game.games.pulimeka.ai.PuliMekaPositionEvaluator
import com.example.domain.game.games.pulimeka.ai.PuliMekaSearchEngine
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PuliMekaAITest {

    private val topology = PuliMekaStandardBoard.topology
    private val classicRuleset = PuliMekaRulesetCatalog.CLASSIC_3_VS_15
    private val marathonRuleset = PuliMekaRulesetCatalog.MARATHON_10_CAPTURE
    private val engine = PuliMekaEngine(PuliMekaMoveValidator())
    private val evaluator = PuliMekaPositionEvaluator(engine)
    private val moveSelector = PuliMekaMoveSelector(engine)
    private val searchEngine = PuliMekaSearchEngine(engine, evaluator, moveSelector)
    private val aiEngine = PuliMekaAIEngine(
        engine = engine,
        evaluator = evaluator,
        moveSelector = moveSelector,
        searchEngine = searchEngine,
        defaultDispatcher = UnconfinedTestDispatcher()
    )

    @Test
    fun `all four difficulty levels return valid legal moves for Goat placement and Tiger response`() = runTest {
        val goatStartState = engine.initializeGame("ai_test_1", classicRuleset, topology)
        val afterOneGoat = (engine.applyGoatPlacement(goatStartState, "R1_1", topology = topology, ruleset = classicRuleset) as PuliMekaActionResult.Success).newState

        for (difficulty in PuliMekaDifficulty.entries) {
            val goatAi = aiEngine.selectMove(
                state = goatStartState,
                difficulty = difficulty,
                topology = topology,
                ruleset = classicRuleset,
                configOverride = PuliMekaAIConfig.forDifficulty(difficulty, randomSeed = 42L).copy(
                    maxDepth = PuliMekaAIConfig.forDifficulty(difficulty).maxDepth.coerceAtMost(4)
                )
            )
            assertEquals(PuliMekaPlayer.GOAT, goatAi.selectedMove.player)
            assertTrue(engine.validateMove(goatStartState, goatAi.selectedMove, topology, classicRuleset) is ValidationResult.Valid)

            val tigerAi = aiEngine.selectMove(
                state = afterOneGoat,
                difficulty = difficulty,
                topology = topology,
                ruleset = classicRuleset,
                configOverride = PuliMekaAIConfig.forDifficulty(difficulty, randomSeed = 42L).copy(
                    maxDepth = PuliMekaAIConfig.forDifficulty(difficulty).maxDepth.coerceAtMost(4)
                )
            )
            assertEquals(PuliMekaPlayer.TIGER, tigerAi.selectedMove.player)
            assertTrue(engine.validateMove(afterOneGoat, tigerAi.selectedMove, topology, classicRuleset) is ValidationResult.Valid)
        }
    }

    @Test
    fun `easy difficulty is deterministic when given a fixed random seed`() = runTest {
        val startState = engine.initializeGame("ai_seed_test", classicRuleset, topology)
        val config = PuliMekaAIConfig.forDifficulty(PuliMekaDifficulty.EASY, randomSeed = 12345L)

        val run1 = aiEngine.selectMove(startState, PuliMekaDifficulty.EASY, topology, classicRuleset, config)
        val run2 = aiEngine.selectMove(startState, PuliMekaDifficulty.EASY, topology, classicRuleset, config)
        assertEquals(run1.selectedMove, run2.selectedMove)
    }

    @Test
    fun `medium hard and expert tigers immediately execute winning fifth capture`() = runTest {
        // 4 goats already captured, 1 goat at R2_1 with Tiger at R1_1 and empty R3_1
        val occupancy = mapOf(
            "N0" to PuliMekaPieceType.TIGER,
            "R1_1" to PuliMekaPieceType.TIGER,
            "R1_3" to PuliMekaPieceType.TIGER,
            "R2_1" to PuliMekaPieceType.GOAT,
            "R4_4" to PuliMekaPieceType.GOAT
        )
        val state = PuliMekaGameState(
            matchId = "ai_win_cap",
            rulesetId = classicRuleset.rulesetId,
            rulesetVersion = classicRuleset.version,
            phase = PuliMekaPhase.GOAT_PLACEMENT,
            currentPlayer = PuliMekaPlayer.TIGER,
            boardOccupancy = occupancy,
            tigerPositions = setOf("N0", "R1_1", "R1_3"),
            goatPositions = setOf("R2_1", "R4_4"),
            remainingGoatsToPlace = 9,
            capturedGoatCount = 4,
            moveCount = 12,
            turnNumber = 7,
            matchStatus = PuliMekaMatchStatus.IN_PROGRESS,
            winner = null,
            moveHistory = emptyList(),
            lastMove = null,
            createdAtEpochMs = 1L,
            updatedAtEpochMs = 2L
        )

        for (difficulty in listOf(PuliMekaDifficulty.MEDIUM, PuliMekaDifficulty.HARD, PuliMekaDifficulty.EXPERT)) {
            val result = aiEngine.selectMove(state, difficulty, topology, classicRuleset)
            assertEquals(PuliMekaMoveType.CAPTURE, result.selectedMove.moveType)
            assertEquals("R1_1", result.selectedMove.fromNodeId)
            assertEquals("R3_1", result.selectedMove.toNodeId)
            assertEquals("R2_1", result.selectedMove.capturedNodeId)
        }
    }

    @Test
    fun `hard and expert goats block an immediate lethal tiger jump threat`() = runTest {
        // 4 goats already captured; Tiger at N0 can jump R1_1 -> R2_1 to win unless Goat places at R2_1
        val occupancy = mapOf(
            "N0" to PuliMekaPieceType.TIGER,
            "R1_2" to PuliMekaPieceType.TIGER,
            "R1_3" to PuliMekaPieceType.TIGER,
            "R1_1" to PuliMekaPieceType.GOAT,
            "R4_4" to PuliMekaPieceType.GOAT
        )
        val state = PuliMekaGameState(
            matchId = "ai_block_threat",
            rulesetId = classicRuleset.rulesetId,
            rulesetVersion = classicRuleset.version,
            phase = PuliMekaPhase.GOAT_PLACEMENT,
            currentPlayer = PuliMekaPlayer.GOAT,
            boardOccupancy = occupancy,
            tigerPositions = setOf("N0", "R1_2", "R1_3"),
            goatPositions = setOf("R1_1", "R4_4"),
            remainingGoatsToPlace = 9,
            capturedGoatCount = 4,
            moveCount = 11,
            turnNumber = 6,
            matchStatus = PuliMekaMatchStatus.IN_PROGRESS,
            winner = null,
            moveHistory = emptyList(),
            lastMove = null,
            createdAtEpochMs = 1L,
            updatedAtEpochMs = 2L
        )

        for (difficulty in listOf(PuliMekaDifficulty.HARD, PuliMekaDifficulty.EXPERT)) {
            val result = aiEngine.selectMove(
                state = state,
                difficulty = difficulty,
                topology = topology,
                ruleset = classicRuleset,
                configOverride = PuliMekaAIConfig.forDifficulty(difficulty).copy(maxDepth = 3, maxNodes = 4_000)
            )
            assertEquals(PuliMekaMoveType.PLACE_GOAT, result.selectedMove.moveType)
            assertEquals("R2_1", result.selectedMove.toNodeId)
        }
    }

    @Test
    fun `position evaluator is role-symmetric and respects custom capture threshold`() {
        val occupancy = mapOf(
            "N0" to PuliMekaPieceType.TIGER,
            "R1_2" to PuliMekaPieceType.TIGER,
            "R1_3" to PuliMekaPieceType.TIGER,
            "R2_2" to PuliMekaPieceType.GOAT
        )
        val nearClassicWin = PuliMekaGameState(
            matchId = "eval_1",
            rulesetId = classicRuleset.rulesetId,
            rulesetVersion = classicRuleset.version,
            phase = PuliMekaPhase.GOAT_PLACEMENT,
            currentPlayer = PuliMekaPlayer.TIGER,
            boardOccupancy = occupancy,
            tigerPositions = setOf("N0", "R1_2", "R1_3"),
            goatPositions = setOf("R2_2"),
            remainingGoatsToPlace = 10,
            capturedGoatCount = 4,
            moveCount = 10,
            turnNumber = 6,
            matchStatus = PuliMekaMatchStatus.IN_PROGRESS,
            winner = null,
            moveHistory = emptyList(),
            lastMove = null,
            createdAtEpochMs = 1L,
            updatedAtEpochMs = 2L
        )

        val tigerScoreClassic = evaluator.evaluate(nearClassicWin, PuliMekaPlayer.TIGER, topology, classicRuleset)
        val goatScoreClassic = evaluator.evaluate(nearClassicWin, PuliMekaPlayer.GOAT, topology, classicRuleset)
        assertTrue(tigerScoreClassic > 0)
        assertEquals(-tigerScoreClassic, goatScoreClassic)

        val nearMarathon = nearClassicWin.copy(rulesetId = marathonRuleset.rulesetId)
        val tigerScoreMarathon = evaluator.evaluate(nearMarathon, PuliMekaPlayer.TIGER, topology, marathonRuleset)
        // Being at 4/5 captures is significantly more urgent than 4/10 captures
        assertTrue(tigerScoreClassic > tigerScoreMarathon)
    }

    @Test
    fun `ai throws cleanly when called on completed match or state with zero legal moves`() = runTest {
        val completed = engine.initializeGame("done_1", classicRuleset, topology).copy(
            phase = PuliMekaPhase.COMPLETED,
            matchStatus = PuliMekaMatchStatus.COMPLETED,
            winner = PuliMekaWinner.Draw("Test done")
        )
        val caught = runCatching {
            aiEngine.selectMove(completed, PuliMekaDifficulty.MEDIUM, topology, classicRuleset)
        }.exceptionOrNull()
        assertNotNull(caught)
        assertTrue(caught is IllegalStateException)
    }
}
