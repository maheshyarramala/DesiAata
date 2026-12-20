package com.example.domain.statistics

import com.example.core.model.GameId
import com.example.core.model.MatchMode
import com.example.core.model.MatchOutcome
import com.example.domain.ai.AIDifficulty
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AnalyticsCalculator @Inject constructor() {

    fun filterHistory(
        items: List<EnrichedMatchHistoryItem>,
        gameFilter: GameId? = null,
        dateRangeFilter: DateRangeFilter = DateRangeFilter.ALL_TIME,
        opponentTypeFilter: OpponentTypeFilter = OpponentTypeFilter.ALL,
        outcomeFilter: OutcomeFilter = OutcomeFilter.ALL,
        nowEpochMs: Long = System.currentTimeMillis(),
        timeZone: TimeZone = TimeZone.getDefault()
    ): List<EnrichedMatchHistoryItem> {
        val minEpochMs = startOfRangeEpochMs(dateRangeFilter, nowEpochMs, timeZone)
        return items.filter { item ->
            val matchesGame = gameFilter == null || item.gameId == gameFilter
            val matchesDate = item.completedAtEpochMs >= minEpochMs
            val matchesOpponent = when (opponentTypeFilter) {
                OpponentTypeFilter.ALL -> true
                OpponentTypeFilter.HUMAN_VS_AI -> item.matchMode == MatchMode.HUMAN_VS_AI
                OpponentTypeFilter.HUMAN_VS_HUMAN -> item.matchMode == MatchMode.HUMAN_VS_HUMAN
            }
            val matchesOutcome = when (outcomeFilter) {
                OutcomeFilter.ALL -> true
                OutcomeFilter.WIN -> item.outcome == MatchOutcome.WIN
                OutcomeFilter.LOSS -> item.outcome == MatchOutcome.LOSS
                OutcomeFilter.DRAW -> item.outcome == MatchOutcome.DRAW
            }
            matchesGame && matchesDate && matchesOpponent && matchesOutcome
        }.sortedByDescending { it.completedAtEpochMs }
    }

    fun calculateDashboard(
        items: List<EnrichedMatchHistoryItem>,
        timeZone: TimeZone = TimeZone.getDefault()
    ): StatisticsDashboardData {
        if (items.isEmpty()) {
            return StatisticsDashboardData()
        }

        val total = items.size
        val wins = items.count { it.outcome == MatchOutcome.WIN }
        val losses = items.count { it.outcome == MatchOutcome.LOSS }
        val draws = items.count { it.outcome == MatchOutcome.DRAW }
        val winPercentage = (wins.toFloat() / total.toFloat()) * 100f

        val (bestStreak, currentStreak) = computeStreaks(items)
        val favoriteGameId = items
            .groupBy { it.gameId }
            .maxWithOrNull(
                compareBy<Map.Entry<GameId, List<EnrichedMatchHistoryItem>>> { it.value.size }
                    .thenBy { entry -> entry.value.maxOf { it.completedAtEpochMs } }
            )?.key

        val gameBreakdowns = items
            .groupBy { it.gameId }
            .map { (gameId, gameMatches) ->
                val gTotal = gameMatches.size
                val gWins = gameMatches.count { it.outcome == MatchOutcome.WIN }
                val gLosses = gameMatches.count { it.outcome == MatchOutcome.LOSS }
                val gDraws = gameMatches.count { it.outcome == MatchOutcome.DRAW }
                val hvh = gameMatches.filter { it.matchMode == MatchMode.HUMAN_VS_HUMAN }
                val hvai = gameMatches.filter { it.matchMode == MatchMode.HUMAN_VS_AI }
                val (gBestStreak, _) = computeStreaks(gameMatches)

                GamePerformanceBreakdown(
                    gameId = gameId,
                    totalMatches = gTotal,
                    wins = gWins,
                    losses = gLosses,
                    draws = gDraws,
                    winPercentage = if (gTotal > 0) (gWins.toFloat() / gTotal.toFloat()) * 100f else 0f,
                    hvhMatches = hvh.size,
                    hvhWins = hvh.count { it.outcome == MatchOutcome.WIN },
                    hvaiMatches = hvai.size,
                    hvaiWins = hvai.count { it.outcome == MatchOutcome.WIN },
                    totalMoves = gameMatches.sumOf { it.moveCount },
                    totalCaptures = gameMatches.sumOf { it.captureCount },
                    averageDurationMs = gameMatches.map { it.durationMs }.average().toLong(),
                    bestWinStreak = gBestStreak
                )
            }
            .sortedWith(
                compareByDescending<GamePerformanceBreakdown> { it.totalMatches }
                    .thenBy { it.gameId.ordinal }
            )

        val difficultyBreakdown = AIDifficulty.entries.map { difficulty ->
            val diffMatches = items.filter {
                it.matchMode == MatchMode.HUMAN_VS_AI && it.aiDifficulty == difficulty
            }
            val diffWins = diffMatches.count { it.outcome == MatchOutcome.WIN }
            DifficultyWinRatePoint(
                difficulty = difficulty,
                matches = diffMatches.size,
                wins = diffWins,
                winPercentage = if (diffMatches.isNotEmpty()) {
                    (diffWins.toFloat() / diffMatches.size.toFloat()) * 100f
                } else {
                    0f
                }
            )
        }

        val trendPoints = buildTrendPoints(items, timeZone)

        return StatisticsDashboardData(
            totalMatches = total,
            wins = wins,
            losses = losses,
            draws = draws,
            winPercentage = winPercentage,
            bestWinStreak = bestStreak,
            currentWinStreak = currentStreak,
            favoriteGameId = favoriteGameId,
            totalMoves = items.sumOf { it.moveCount },
            totalCaptures = items.sumOf { it.captureCount },
            totalDurationMs = items.sumOf { it.durationMs },
            gameBreakdowns = gameBreakdowns,
            difficultyBreakdown = difficultyBreakdown,
            trendPoints = trendPoints
        )
    }

    fun startOfRangeEpochMs(
        range: DateRangeFilter,
        nowEpochMs: Long = System.currentTimeMillis(),
        timeZone: TimeZone = TimeZone.getDefault()
    ): Long {
        if (range == DateRangeFilter.ALL_TIME) return 0L
        val cal = Calendar.getInstance(timeZone).apply {
            timeInMillis = nowEpochMs
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        when (range) {
            DateRangeFilter.TODAY -> Unit
            DateRangeFilter.LAST_7_DAYS -> cal.add(Calendar.DAY_OF_YEAR, -6)
            DateRangeFilter.LAST_30_DAYS -> cal.add(Calendar.DAY_OF_YEAR, -29)
            DateRangeFilter.ALL_TIME -> return 0L
        }
        return cal.timeInMillis
    }

    private fun computeStreaks(items: List<EnrichedMatchHistoryItem>): Pair<Int, Int> {
        val chronological = items.sortedBy { it.completedAtEpochMs }
        var best = 0
        var running = 0
        chronological.forEach { item ->
            when (item.outcome) {
                MatchOutcome.WIN -> {
                    running += 1
                    if (running > best) best = running
                }
                MatchOutcome.LOSS, MatchOutcome.DRAW, MatchOutcome.ABANDONED -> {
                    running = 0
                }
            }
        }
        return best to running
    }

    private fun buildTrendPoints(
        items: List<EnrichedMatchHistoryItem>,
        timeZone: TimeZone
    ): List<TrendPoint> {
        val dayKeyFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { this.timeZone = timeZone }
        val labelFormat = SimpleDateFormat("MMM d", Locale.US).apply { this.timeZone = timeZone }

        val grouped = items
            .sortedBy { it.completedAtEpochMs }
            .groupBy { item -> dayKeyFormat.format(Date(item.completedAtEpochMs)) }

        return grouped.entries.toList()
            .takeLast(8)
            .map { (_, dayItems) ->
                val sampleTime = dayItems.first().completedAtEpochMs
                val total = dayItems.size
                val wins = dayItems.count { it.outcome == MatchOutcome.WIN }
                TrendPoint(
                    label = labelFormat.format(Date(sampleTime)),
                    matches = total,
                    wins = wins,
                    winPercentage = if (total > 0) (wins.toFloat() / total.toFloat()) * 100f else 0f
                )
            }
    }
}
