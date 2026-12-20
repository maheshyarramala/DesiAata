package com.example.domain

import com.example.domain.game.engine.EngineActionOutcome
import com.example.domain.game.engine.GameResult
import com.example.domain.game.engine.ScriptedRandomSource
import com.example.domain.game.engine.TraditionalColorToken
import com.example.domain.game.engine.TraditionalMatchStatus
import com.example.domain.game.engine.TraditionalPlayerConfig
import com.example.domain.game.games.snakesandladders.SnakesAndLaddersBoardCatalog
import com.example.domain.game.games.snakesandladders.SnakesAndLaddersEngine
import com.example.domain.game.games.snakesandladders.SnakesAndLaddersRulesetCatalog
import com.example.domain.game.games.snakesandladders.SnakesTransitionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SnakesAndLaddersEngineTest {

    private val engine = SnakesAndLaddersEngine()
    private val players = listOf(
        TraditionalPlayerConfig(0, "Meera", TraditionalColorToken.AMBER_GOLD),
        TraditionalPlayerConfig(1, "Kaveri", TraditionalColorToken.EMERALD)
    )

    @Test
    fun `boustrophedon layout maps square 1 to bottom-left and 100 to top-left`() {
        val board = SnakesAndLaddersBoardCatalog.TRADITIONAL_100
        assertEquals(1, board.squareAtGrid(9, 0))
        assertEquals(10, board.squareAtGrid(9, 9))
        assertEquals(11, board.squareAtGrid(8, 9))
        assertEquals(20, board.squareAtGrid(8, 0))
        assertEquals(100, board.squareAtGrid(0, 0))
    }

    @Test
    fun `ladders ascend snakes descend and rolling 6 grants bonus turn up to 3 sixes forfeit`() {
        val ruleset = SnakesAndLaddersRulesetCatalog.CLASSIC_PARAMAPADA_100
        var state = engine.initializeMatch("sl_1", ruleset, players, 1_000L)

        // Seat 0 rolls 4 -> lands on ladder at 4 -> climbs to 25
        val roll1 = engine.rollDice(ScriptedRandomSource(listOf(3))) // 3 + 1 = 4
        assertEquals(4, roll1)
        val move1 = engine.buildMoveForDice(state, roll1, ruleset, 1_100L)
        state = (engine.applyAction(state, move1, ruleset, 1_100L) as EngineActionOutcome.Success).newState
        assertEquals(25, state.playerPositions[0])
        assertEquals(SnakesTransitionType.LADDER, state.lastMove?.transitionType)
        assertEquals(1, state.activeSeatIndex)

        // Seat 1 rolls 6 (extra turn), 6 (extra turn), 6 (forfeits turn!)
        repeat(2) { idx ->
            val m = engine.buildMoveForDice(state, 6, ruleset, 1_200L + idx)
            state = (engine.applyAction(state, m, ruleset, 1_200L + idx) as EngineActionOutcome.Success).newState
            assertEquals(1, state.activeSeatIndex)
        }
        val posBeforeThirdSix = state.playerPositions[1]
        val forfeitMove = engine.buildMoveForDice(state, 6, ruleset, 1_300L)
        state = (engine.applyAction(state, forfeitMove, ruleset, 1_300L) as EngineActionOutcome.Success).newState
        assertEquals(SnakesTransitionType.THREE_SIXES_FORFEIT, state.lastMove?.transitionType)
        assertEquals(posBeforeThirdSix, state.playerPositions[1])
        assertEquals(0, state.activeSeatIndex)

        // Seat 0 is at 25, rolls 2 -> hits snake 27 -> slides down to 5
        val snakeMove = engine.buildMoveForDice(state, 2, ruleset, 1_400L)
        state = (engine.applyAction(state, snakeMove, ruleset, 1_400L) as EngineActionOutcome.Success).newState
        assertEquals(SnakesTransitionType.SNAKE, state.lastMove?.transitionType)
        assertEquals(5, state.playerPositions[0])

        val replayed = (engine.reconstructFromMoves("sl_1", ruleset, players, state.moveHistory, 1_000L)
            as EngineActionOutcome.Success).newState
        assertEquals(state.playerPositions, replayed.playerPositions)
        assertEquals(state.activeSeatIndex, replayed.activeSeatIndex)
    }

    @Test
    fun `exact finish stay on 100-board vs overshoot bounce on 64-board and win completion`() {
        val classic = SnakesAndLaddersRulesetCatalog.CLASSIC_PARAMAPADA_100
        val near100 = engine.initializeMatch("sl_100", classic, players, 1_000L).copy(
            playerPositions = mapOf(0 to 97, 1 to 50)
        )
        val stayMove = engine.buildMoveForDice(near100, 5, classic, 2_000L)
        val afterStay = (engine.applyAction(near100, stayMove, classic, 2_000L) as EngineActionOutcome.Success).newState
        assertEquals(SnakesTransitionType.OVERSHOOT_STAY, afterStay.lastMove?.transitionType)
        assertEquals(97, afterStay.playerPositions[0])

        val bounce64 = SnakesAndLaddersRulesetCatalog.QUICK_TEMPLE_64_BOUNCE
        val near64 = engine.initializeMatch("sl_64", bounce64, players, 1_000L).copy(
            playerPositions = mapOf(0 to 61, 1 to 20)
        )
        // 61 + 5 = 66 -> overshoot by 2 -> 64 - 2 = 62 -> lands on snake at 62 -> slides to 37!
        val bounceMove = engine.buildMoveForDice(near64, 5, bounce64, 2_000L)
        val afterBounce = (engine.applyAction(near64, bounceMove, bounce64, 2_000L) as EngineActionOutcome.Success).newState
        assertEquals(62, afterBounce.lastMove?.intermediateSquare)
        assertEquals(37, afterBounce.playerPositions[0])

        // Exact finish on 64 wins
        val readyToWin = engine.initializeMatch("sl_win", bounce64, players, 1_000L).copy(
            playerPositions = mapOf(0 to 60, 1 to 20)
        )
        val winMove = engine.buildMoveForDice(readyToWin, 4, bounce64, 3_000L)
        val afterWin = (engine.applyAction(readyToWin, winMove, bounce64, 3_000L) as EngineActionOutcome.Success).newState
        assertEquals(TraditionalMatchStatus.COMPLETED, afterWin.matchStatus)
        assertEquals(0, afterWin.winnerSeatIndex)
        assertTrue(engine.evaluateResult(afterWin, bounce64) is GameResult.Winner)
    }
}
