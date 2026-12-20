package com.example.domain.statistics

import com.example.core.model.GameId
import com.example.core.model.MatchMode
import com.example.core.model.MatchOutcome
import com.example.core.model.MatchRecord
import com.example.core.model.PlayerProfile
import javax.inject.Inject
import javax.inject.Singleton

data class LeaderboardQuery(
    val category: LeaderboardCategory = LeaderboardCategory.MATCH_STANDINGS,
    val sortBy: LeaderboardSortBy = LeaderboardSortBy.WINS,
    val gameFilter: GameId? = null,
    val opponentFilter: OpponentTypeFilter = OpponentTypeFilter.ALL,
    val dateRange: DateRangeFilter = DateRangeFilter.ALL_TIME,
    val minMatchesForWinRate: Int = 3,
    val nowEpochMs: Long = System.currentTimeMillis()
)

/**
 * Pure, deterministic device-local leaderboard ranking engine.
 * Explicitly excludes ABANDONED matches, separates incompatible competition metrics,
 * applies a minimum match threshold when sorting by win percentage, and breaks ties consistently.
 */
@Singleton
class LeaderboardCalculator @Inject constructor(
    private val statisticsCalculator: StatisticsCalculator
) {

    fun calculate(
        profiles: List<PlayerProfile>,
        activePlayerId: String,
        matchesByPlayer: Map<String, List<MatchRecord>>,
        tournamentWinsByPlayer: Map<String, Int>,
        challengePointsByPlayer: Map<String, Int>,
        query: LeaderboardQuery
    ): List<LocalLeaderboardEntry> {
        val cutoffEpochMs = dateRangeCutoff(query.dateRange, query.nowEpochMs)

        val entries = profiles.map { profile ->
            val rawMatches = matchesByPlayer[profile.playerId].orEmpty()
            val validMatches = rawMatches.filter { record ->
                record.outcome != MatchOutcome.ABANDONED &&
                    (query.gameFilter == null || record.gameId == query.gameFilter) &&
                    when (query.opponentFilter) {
                        OpponentTypeFilter.ALL -> true
                        OpponentTypeFilter.HUMAN_VS_AI -> record.matchMode == MatchMode.HUMAN_VS_AI
                        OpponentTypeFilter.HUMAN_VS_HUMAN -> record.matchMode == MatchMode.HUMAN_VS_HUMAN
                    } &&
                    (cutoffEpochMs == null || record.endTimeEpochMs >= cutoffEpochMs)
            }
            val stats = statisticsCalculator.calculate(validMatches)
            val aiWins = validMatches.count { it.matchMode == MatchMode.HUMAN_VS_AI && it.outcome == MatchOutcome.WIN }
            LocalLeaderboardEntry(
                rank = 1,
                playerId = profile.playerId,
                nickname = profile.nickname,
                avatar = profile.avatar,
                preferredColorToken = profile.preferredColorToken,
                isGuest = profile.isGuest,
                isActive = profile.playerId == activePlayerId,
                totalMatches = stats.totalMatches,
                wins = stats.wins,
                losses = stats.losses,
                draws = stats.draws,
                winPercentage = stats.winPercentage,
                bestWinStreak = stats.bestWinStreak,
                currentWinStreak = stats.currentWinStreak,
                favoriteGameId = stats.mostPlayedGameId,
                tournamentWins = tournamentWinsByPlayer[profile.playerId] ?: 0,
                challengePoints = challengePointsByPlayer[profile.playerId] ?: 0,
                aiWins = aiWins
            )
        }

        val comparator: Comparator<LocalLeaderboardEntry> = when (query.category) {
            LeaderboardCategory.TOURNAMENTS -> compareByDescending<LocalLeaderboardEntry> { it.tournamentWins }
                .thenByDescending { it.wins }
                .thenByDescending { it.totalMatches }
                .thenBy { it.nickname.lowercase() }
            LeaderboardCategory.CHALLENGES -> compareByDescending<LocalLeaderboardEntry> { it.challengePoints }
                .thenByDescending { it.wins }
                .thenByDescending { it.totalMatches }
                .thenBy { it.nickname.lowercase() }
            LeaderboardCategory.MATCH_STANDINGS -> when (query.sortBy) {
                LeaderboardSortBy.WINS -> compareByDescending<LocalLeaderboardEntry> { it.wins }
                    .thenByDescending { it.winPercentage }
                    .thenByDescending { it.totalMatches }
                    .thenBy { it.nickname.lowercase() }
                LeaderboardSortBy.WIN_RATE -> compareByDescending<LocalLeaderboardEntry> {
                    it.totalMatches >= query.minMatchesForWinRate
                }
                    .thenByDescending { it.winPercentage }
                    .thenByDescending { it.wins }
                    .thenByDescending { it.totalMatches }
                    .thenBy { it.nickname.lowercase() }
                LeaderboardSortBy.MATCHES -> compareByDescending<LocalLeaderboardEntry> { it.totalMatches }
                    .thenByDescending { it.wins }
                    .thenBy { it.nickname.lowercase() }
                LeaderboardSortBy.BEST_STREAK -> compareByDescending<LocalLeaderboardEntry> { it.bestWinStreak }
                    .thenByDescending { it.wins }
                    .thenByDescending { it.totalMatches }
                    .thenBy { it.nickname.lowercase() }
                LeaderboardSortBy.TOURNAMENT_WINS -> compareByDescending<LocalLeaderboardEntry> { it.tournamentWins }
                    .thenByDescending { it.wins }
                    .thenBy { it.nickname.lowercase() }
                LeaderboardSortBy.CHALLENGE_POINTS -> compareByDescending<LocalLeaderboardEntry> { it.challengePoints }
                    .thenByDescending { it.wins }
                    .thenBy { it.nickname.lowercase() }
                LeaderboardSortBy.AI_WINS -> compareByDescending<LocalLeaderboardEntry> { it.aiWins }
                    .thenByDescending { it.wins }
                    .thenBy { it.nickname.lowercase() }
            }
        }

        val sorted = entries.sortedWith(comparator)
        return assignCompetitionRanks(sorted, query)
    }

    private fun assignCompetitionRanks(
        sorted: List<LocalLeaderboardEntry>,
        query: LeaderboardQuery
    ): List<LocalLeaderboardEntry> {
        if (sorted.isEmpty()) return emptyList()
        val result = mutableListOf<LocalLeaderboardEntry>()
        for (i in sorted.indices) {
            val current = sorted[i]
            val rank = if (i == 0) {
                1
            } else {
                val prev = sorted[i - 1]
                if (metricValueEqual(prev, current, query)) result[i - 1].rank else i + 1
            }
            result += current.copy(rank = rank)
        }
        return result
    }

    private fun metricValueEqual(
        a: LocalLeaderboardEntry,
        b: LocalLeaderboardEntry,
        query: LeaderboardQuery
    ): Boolean = when (query.category) {
        LeaderboardCategory.TOURNAMENTS -> a.tournamentWins == b.tournamentWins && a.wins == b.wins
        LeaderboardCategory.CHALLENGES -> a.challengePoints == b.challengePoints && a.wins == b.wins
        LeaderboardCategory.MATCH_STANDINGS -> when (query.sortBy) {
            LeaderboardSortBy.WINS -> a.wins == b.wins && a.winPercentage == b.winPercentage
            LeaderboardSortBy.WIN_RATE ->
                (a.totalMatches >= query.minMatchesForWinRate) == (b.totalMatches >= query.minMatchesForWinRate) &&
                    a.winPercentage == b.winPercentage && a.wins == b.wins
            LeaderboardSortBy.MATCHES -> a.totalMatches == b.totalMatches && a.wins == b.wins
            LeaderboardSortBy.BEST_STREAK -> a.bestWinStreak == b.bestWinStreak && a.wins == b.wins
            LeaderboardSortBy.TOURNAMENT_WINS -> a.tournamentWins == b.tournamentWins && a.wins == b.wins
            LeaderboardSortBy.CHALLENGE_POINTS -> a.challengePoints == b.challengePoints && a.wins == b.wins
            LeaderboardSortBy.AI_WINS -> a.aiWins == b.aiWins && a.wins == b.wins
        }
    }

    private fun dateRangeCutoff(range: DateRangeFilter, nowEpochMs: Long): Long? = when (range) {
        DateRangeFilter.ALL_TIME -> null
        DateRangeFilter.TODAY -> nowEpochMs - 24L * 60L * 60L * 1000L
        DateRangeFilter.LAST_7_DAYS -> nowEpochMs - 7L * 24L * 60L * 60L * 1000L
        DateRangeFilter.LAST_30_DAYS -> nowEpochMs - 30L * 24L * 60L * 60L * 1000L
    }
}
