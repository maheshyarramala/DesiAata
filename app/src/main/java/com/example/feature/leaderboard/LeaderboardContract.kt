package com.example.feature.leaderboard

import com.example.core.model.GameDefinition
import com.example.core.model.GameId
import com.example.core.model.MatchRecord
import com.example.core.model.PlayerProfile
import com.example.core.model.PlayerStatistics
import com.example.domain.statistics.DateRangeFilter
import com.example.domain.statistics.LeaderboardCategory
import com.example.domain.statistics.LeaderboardSortBy
import com.example.domain.statistics.LocalLeaderboardEntry
import com.example.domain.statistics.OpponentTypeFilter

data class LeaderboardUiState(
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val playerProfile: PlayerProfile? = null,
    val category: LeaderboardCategory = LeaderboardCategory.MATCH_STANDINGS,
    val sortBy: LeaderboardSortBy = LeaderboardSortBy.WINS,
    val gameFilter: GameId? = null,
    val opponentFilter: OpponentTypeFilter = OpponentTypeFilter.ALL,
    val dateRange: DateRangeFilter = DateRangeFilter.ALL_TIME,
    val minMatchesForWinRate: Int = 3,
    val leaderboardEntries: List<LocalLeaderboardEntry> = emptyList(),
    val statistics: PlayerStatistics = PlayerStatistics(),
    val recentMatches: List<MatchRecord> = emptyList(),
    val mostPlayedGame: GameDefinition? = null,
    val allGames: List<GameDefinition> = emptyList(),
    val gameLookup: Map<String, GameDefinition> = emptyMap()
)

sealed interface LeaderboardUiEvent {
    data object Refresh : LeaderboardUiEvent
    data class SelectCategory(val category: LeaderboardCategory) : LeaderboardUiEvent
    data class SelectSort(val sortBy: LeaderboardSortBy) : LeaderboardUiEvent
    data class SelectGameFilter(val gameId: GameId?) : LeaderboardUiEvent
    data class SelectOpponentFilter(val filter: OpponentTypeFilter) : LeaderboardUiEvent
    data class SelectDateRange(val range: DateRangeFilter) : LeaderboardUiEvent
}
