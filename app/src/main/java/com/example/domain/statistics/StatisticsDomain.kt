package com.example.domain.statistics

import com.example.core.database.entity.MatchParticipantEntity
import com.example.core.database.entity.PlayerGameStatisticsEntity
import com.example.core.model.GameId
import com.example.core.model.MatchOutcome
import com.example.core.model.MatchRecord
import com.example.core.model.PlayerStatistics
import com.example.domain.achievements.MatchCompletionContext
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

data class ParticipantMatchCompletionRequest(
    val primaryMatch: MatchRecord,
    val participants: List<MatchParticipantEntity>,
    val achievementContexts: List<MatchCompletionContext>
)

interface StatisticsRepository {
    fun observePlayerStatistics(playerId: String): Flow<PlayerStatistics>
    fun observeMatchHistory(playerId: String): Flow<List<MatchRecord>>
    fun observeEnrichedMatchHistory(playerId: String): Flow<List<EnrichedMatchHistoryItem>>
    fun observeMatchDetail(matchId: String, sourceType: MatchSourceType): Flow<MatchDetailRecord?>
    fun observePlayerGameStatistics(playerId: String): Flow<List<PlayerGameStatisticsEntity>>
    fun observeLeaderboardEntries(
        sortBy: LeaderboardSortBy = LeaderboardSortBy.WINS
    ): Flow<List<LocalLeaderboardEntry>>
    fun observeFilteredLeaderboard(
        query: LeaderboardQuery,
        activePlayerId: String
    ): Flow<List<LocalLeaderboardEntry>> = observeLeaderboardEntries(query.sortBy)

    suspend fun recordMatch(match: MatchRecord)
    suspend fun recordParticipantMatch(request: ParticipantMatchCompletionRequest)
    suspend fun clearHistory(playerId: String)
}

@Singleton
class StatisticsCalculator @Inject constructor() {

    fun calculate(matches: List<MatchRecord>): PlayerStatistics {
        if (matches.isEmpty()) {
            return PlayerStatistics()
        }

        val wins = matches.count { it.outcome == MatchOutcome.WIN }
        val losses = matches.count { it.outcome == MatchOutcome.LOSS }
        val draws = matches.count { it.outcome == MatchOutcome.DRAW }
        val totalMatches = matches.size
        val winPercentage = if (totalMatches > 0) {
            (wins.toFloat() / totalMatches.toFloat()) * 100f
        } else {
            0f
        }

        val mostPlayedGameId: GameId? = matches
            .groupBy { it.gameId }
            .maxWithOrNull(
                compareBy<Map.Entry<GameId, List<MatchRecord>>> { it.value.size }
                    .thenBy { entry -> entry.value.maxOf { it.startTimeEpochMs } }
            )
            ?.key

        val chronological = matches.sortedBy { it.startTimeEpochMs }
        var bestStreak = 0
        var runningStreak = 0
        chronological.forEach { record ->
            when (record.outcome) {
                MatchOutcome.WIN -> {
                    runningStreak += 1
                    if (runningStreak > bestStreak) {
                        bestStreak = runningStreak
                    }
                }
                MatchOutcome.LOSS, MatchOutcome.ABANDONED -> {
                    runningStreak = 0
                }
                MatchOutcome.DRAW -> {
                    // Draws do not extend a win streak and reset consecutive win chains
                    runningStreak = 0
                }
            }
        }

        val recentMatches = matches.sortedByDescending { it.startTimeEpochMs }

        return PlayerStatistics(
            totalMatches = totalMatches,
            wins = wins,
            losses = losses,
            draws = draws,
            winPercentage = winPercentage,
            mostPlayedGameId = mostPlayedGameId,
            bestWinStreak = bestStreak,
            currentWinStreak = runningStreak,
            recentMatches = recentMatches
        )
    }
}
