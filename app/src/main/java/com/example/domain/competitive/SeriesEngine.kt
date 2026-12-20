package com.example.domain.competitive

import javax.inject.Inject
import javax.inject.Singleton

/**
 * Pure Best-of series engine supporting Best of 3, 5, and 7 with duplicate match protection.
 */
@Singleton
class SeriesEngine @Inject constructor() {

    val supportedBestOfValues: List<Int> = listOf(3, 5, 7)

    fun isValidBestOf(bestOf: Int): Boolean = bestOf in supportedBestOfValues

    fun winsRequired(bestOf: Int): Int = (bestOf / 2) + 1

    fun applyResult(
        series: SeriesRecord,
        existingMatches: List<SeriesMatchRecord>,
        submission: SeriesResultSubmission
    ): SeriesEvaluationResult {
        if (series.status == SeriesStatus.COMPLETED) {
            return SeriesEvaluationResult(series, null, duplicateIgnored = true, seriesJustCompleted = false)
        }
        if (existingMatches.any { it.linkedGameMatchId == submission.linkedGameMatchId }) {
            return SeriesEvaluationResult(series, null, duplicateIgnored = true, seriesJustCompleted = false)
        }

        val gameNumber = existingMatches.size + 1
        var nextAWins = series.playerAWins
        var nextBWins = series.playerBWins
        var nextDraws = series.draws

        val recordedSlot = when {
            submission.isDraw -> {
                nextDraws += 1
                null
            }
            submission.winnerSlot == "A" -> {
                nextAWins += 1
                "A"
            }
            submission.winnerSlot == "B" -> {
                nextBWins += 1
                "B"
            }
            else -> throw IllegalArgumentException("Invalid winnerSlot '${submission.winnerSlot}' for non-draw series match.")
        }

        val target = winsRequired(series.bestOf)
        val winnerSlot = when {
            nextAWins >= target -> "A"
            nextBWins >= target -> "B"
            else -> null
        }
        val completed = winnerSlot != null
        val winnerName = when (winnerSlot) {
            "A" -> series.playerAName
            "B" -> series.playerBName
            else -> null
        }

        val matchRecord = SeriesMatchRecord(
            seriesMatchId = "${series.seriesId}_G$gameNumber",
            seriesId = series.seriesId,
            gameNumber = gameNumber,
            linkedGameMatchId = submission.linkedGameMatchId,
            winnerSlot = recordedSlot,
            isDraw = submission.isDraw,
            moveCount = submission.moveCount,
            completedAtEpochMs = submission.completedAtEpochMs
        )

        val updatedSeries = series.copy(
            playerAWins = nextAWins,
            playerBWins = nextBWins,
            draws = nextDraws,
            status = if (completed) SeriesStatus.COMPLETED else SeriesStatus.IN_PROGRESS,
            winnerSlot = winnerSlot,
            winnerName = winnerName,
            updatedAtEpochMs = submission.completedAtEpochMs,
            completedAtEpochMs = if (completed) submission.completedAtEpochMs else null
        )

        return SeriesEvaluationResult(
            series = updatedSeries,
            recordedMatch = matchRecord,
            duplicateIgnored = false,
            seriesJustCompleted = completed
        )
    }
}
