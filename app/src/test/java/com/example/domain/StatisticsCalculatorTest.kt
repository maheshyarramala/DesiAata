package com.example.domain

import com.example.core.model.GameId
import com.example.core.model.MatchOutcome
import com.example.core.model.MatchRecord
import com.example.domain.statistics.StatisticsCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class StatisticsCalculatorTest {

    private val calculator = StatisticsCalculator()

    @Test
    fun `empty match history returns zeroed statistics`() {
        val stats = calculator.calculate(emptyList())
        assertEquals(0, stats.totalMatches)
        assertEquals(0, stats.wins)
        assertEquals(0, stats.losses)
        assertEquals(0, stats.draws)
        assertEquals(0f, stats.winPercentage, 0.001f)
        assertEquals(0, stats.bestWinStreak)
        assertEquals(0, stats.currentWinStreak)
        assertNull(stats.mostPlayedGameId)
    }

    @Test
    fun `calculates real win rate streaks and most played game accurately`() {
        val matches = listOf(
            match("m1", GameId.PULI_MEKA, 1_000L, MatchOutcome.WIN),
            match("m2", GameId.PULI_MEKA, 2_000L, MatchOutcome.WIN),
            match("m3", GameId.NAVAKANKARI, 3_000L, MatchOutcome.LOSS),
            match("m4", GameId.PULI_MEKA, 4_000L, MatchOutcome.WIN),
            match("m5", GameId.CHOWKA_BARA, 5_000L, MatchOutcome.DRAW)
        )

        val stats = calculator.calculate(matches)
        assertEquals(5, stats.totalMatches)
        assertEquals(3, stats.wins)
        assertEquals(1, stats.losses)
        assertEquals(1, stats.draws)
        assertEquals(60f, stats.winPercentage, 0.01f)
        assertEquals(GameId.PULI_MEKA, stats.mostPlayedGameId)
        assertEquals(2, stats.bestWinStreak)
        assertEquals(0, stats.currentWinStreak)
        assertEquals(listOf("m5", "m4", "m3", "m2", "m1"), stats.recentMatches.map { it.matchId })
    }

    private fun match(
        id: String,
        gameId: GameId,
        startMs: Long,
        outcome: MatchOutcome
    ): MatchRecord = MatchRecord(
        matchId = id,
        gameId = gameId,
        playerId = "local_player_primary",
        startTimeEpochMs = startMs,
        endTimeEpochMs = startMs + 60_000L,
        durationMs = 60_000L,
        playerCount = 2,
        outcome = outcome,
        winnerId = if (outcome == MatchOutcome.WIN) "local_player_primary" else null,
        moveCount = 18,
        gameEngineVersion = "0.1.0-foundation"
    )
}
