package com.example.domain.competitive

import com.example.core.model.GameId
import com.example.core.model.MatchMode
import com.example.domain.ai.AIDifficulty

enum class SeriesStatus(val displayName: String) {
    IN_PROGRESS("In Progress"),
    COMPLETED("Completed");

    companion object {
        fun fromKey(key: String?): SeriesStatus =
            entries.firstOrNull { it.name == key } ?: IN_PROGRESS
    }
}

enum class CompetitiveLinkType {
    TOURNAMENT,
    SERIES,
    CHALLENGE
}

data class SeriesRecord(
    val seriesId: String,
    val title: String,
    val gameId: GameId,
    val rulesetId: String,
    val bestOf: Int,
    val matchMode: MatchMode,
    val aiDifficulty: AIDifficulty?,
    val playerAId: String?,
    val playerAName: String,
    val playerBId: String?,
    val playerBName: String,
    val playerBIsAi: Boolean,
    val playerAWins: Int,
    val playerBWins: Int,
    val draws: Int,
    val status: SeriesStatus,
    val winnerSlot: String?,
    val winnerName: String?,
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long,
    val completedAtEpochMs: Long?
) {
    val winsNeeded: Int
        get() = (bestOf / 2) + 1
}

data class SeriesMatchRecord(
    val seriesMatchId: String,
    val seriesId: String,
    val gameNumber: Int,
    val linkedGameMatchId: String,
    val winnerSlot: String?,
    val isDraw: Boolean,
    val moveCount: Int,
    val completedAtEpochMs: Long
)

data class SeriesResultSubmission(
    val seriesId: String,
    val linkedGameMatchId: String,
    val winnerSlot: String?,
    val isDraw: Boolean,
    val moveCount: Int,
    val completedAtEpochMs: Long = System.currentTimeMillis()
)

data class SeriesEvaluationResult(
    val series: SeriesRecord,
    val recordedMatch: SeriesMatchRecord?,
    val duplicateIgnored: Boolean,
    val seriesJustCompleted: Boolean
)

data class LaunchedCompetitiveMatch(
    val gameIdKey: String,
    val gameMatchId: String,
    val linkType: CompetitiveLinkType
)

data class QuickMatchPreferences(
    val gameId: GameId = GameId.PULI_MEKA,
    val matchMode: MatchMode = MatchMode.HUMAN_VS_AI,
    val aiDifficulty: AIDifficulty = AIDifficulty.MEDIUM,
    val rulesetId: String? = null
)
