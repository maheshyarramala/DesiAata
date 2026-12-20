package com.example.domain.competitive

import com.example.core.model.GameId
import com.example.core.model.MatchMode
import com.example.domain.ai.AIDifficulty
import kotlinx.coroutines.flow.Flow

interface CompetitiveRepository {
    fun observeAllSeries(): Flow<List<SeriesRecord>>
    fun observeSeries(seriesId: String): Flow<SeriesRecord?>
    fun observeSeriesMatches(seriesId: String): Flow<List<SeriesMatchRecord>>
    suspend fun createSeries(
        title: String,
        gameId: GameId,
        rulesetId: String,
        bestOf: Int,
        matchMode: MatchMode,
        aiDifficulty: AIDifficulty?,
        playerAId: String?,
        playerAName: String,
        playerBId: String?,
        playerBName: String
    ): Result<SeriesRecord>
    suspend fun launchNextSeriesMatch(seriesId: String): Result<LaunchedCompetitiveMatch>
    suspend fun deleteSeries(seriesId: String)

    suspend fun launchQuickMatch(prefs: QuickMatchPreferences): Result<LaunchedCompetitiveMatch>
    suspend fun getQuickMatchPreferences(): QuickMatchPreferences
    suspend fun saveQuickMatchPreferences(prefs: QuickMatchPreferences)

    suspend fun getMatchLinkLabel(gameMatchId: String): String?

    /**
     * Resolves any linked Tournament or Series progression when a real (non-Practice) match finishes,
     * and refreshes active challenge progress for all participating local player profiles.
     */
    suspend fun onRealMatchCompleted(
        gameMatchId: String,
        gameId: GameId,
        winnerSeatIndex: Int?,
        winnerName: String?,
        isDraw: Boolean,
        isPracticeMode: Boolean,
        moveCount: Int,
        durationMs: Long,
        participatingPlayerIds: List<String>,
        completedAtEpochMs: Long
    )
}
