package com.example.feature.leaderboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.model.GameDefinition
import com.example.core.model.GameId
import com.example.core.model.PlayerProfile
import com.example.domain.game.GameRepository
import com.example.domain.player.PlayerRepository
import com.example.domain.statistics.DateRangeFilter
import com.example.domain.statistics.LeaderboardCategory
import com.example.domain.statistics.LeaderboardQuery
import com.example.domain.statistics.LeaderboardSortBy
import com.example.domain.statistics.OpponentTypeFilter
import com.example.domain.statistics.StatisticsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

private data class LeaderboardFilterSnapshot(
    val category: LeaderboardCategory,
    val sortBy: LeaderboardSortBy,
    val gameFilter: GameId?,
    val opponentFilter: OpponentTypeFilter,
    val dateRange: DateRangeFilter,
    val player: PlayerProfile,
    val games: List<GameDefinition>
)

@HiltViewModel
class LeaderboardViewModel @Inject constructor(
    playerRepository: PlayerRepository,
    gameRepository: GameRepository,
    statisticsRepository: StatisticsRepository
) : ViewModel() {

    private val refreshTick = MutableStateFlow(0)
    private val selectedCategory = MutableStateFlow(LeaderboardCategory.MATCH_STANDINGS)
    private val selectedSort = MutableStateFlow(LeaderboardSortBy.WINS)
    private val selectedGameFilter = MutableStateFlow<GameId?>(null)
    private val selectedOpponentFilter = MutableStateFlow(OpponentTypeFilter.ALL)
    private val selectedDateRange = MutableStateFlow(DateRangeFilter.ALL_TIME)

    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<LeaderboardUiState> = combine(
        combine(refreshTick, selectedCategory, selectedSort) { _, cat, sort -> cat to sort },
        combine(selectedGameFilter, selectedOpponentFilter, selectedDateRange) { game, opp, range ->
            Triple(game, opp, range)
        },
        playerRepository.observeActivePlayer(),
        gameRepository.observeAllGames()
    ) { (cat, sort), (game, opp, range), player, games ->
        LeaderboardFilterSnapshot(
            category = cat,
            sortBy = sort,
            gameFilter = game,
            opponentFilter = opp,
            dateRange = range,
            player = player,
            games = games
        )
    }.flatMapLatest { snap ->
        val lookup = snap.games.associateBy { it.id.stableKey }
        val query = LeaderboardQuery(
            category = snap.category,
            sortBy = snap.sortBy,
            gameFilter = snap.gameFilter,
            opponentFilter = snap.opponentFilter,
            dateRange = snap.dateRange,
            minMatchesForWinRate = 3
        )
        combine(
            statisticsRepository.observeFilteredLeaderboard(query, snap.player.playerId),
            statisticsRepository.observePlayerStatistics(snap.player.playerId),
            statisticsRepository.observeMatchHistory(snap.player.playerId)
        ) { entries, stats, history ->
            LeaderboardUiState(
                isLoading = false,
                playerProfile = snap.player,
                category = snap.category,
                sortBy = snap.sortBy,
                gameFilter = snap.gameFilter,
                opponentFilter = snap.opponentFilter,
                dateRange = snap.dateRange,
                minMatchesForWinRate = query.minMatchesForWinRate,
                leaderboardEntries = entries.map { it.copy(isActive = it.playerId == snap.player.playerId) },
                statistics = stats,
                recentMatches = history,
                mostPlayedGame = stats.mostPlayedGameId?.let { lookup[it.stableKey] },
                allGames = snap.games,
                gameLookup = lookup
            )
        }
    }.catch { throwable ->
        emit(
            LeaderboardUiState(
                isLoading = false,
                errorMessage = throwable.message ?: "Unable to load local leaderboard."
            )
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = LeaderboardUiState(isLoading = true)
    )

    fun onEvent(event: LeaderboardUiEvent) {
        when (event) {
            LeaderboardUiEvent.Refresh -> refreshTick.value += 1
            is LeaderboardUiEvent.SelectCategory -> selectedCategory.value = event.category
            is LeaderboardUiEvent.SelectSort -> selectedSort.value = event.sortBy
            is LeaderboardUiEvent.SelectGameFilter -> selectedGameFilter.value = event.gameId
            is LeaderboardUiEvent.SelectOpponentFilter -> selectedOpponentFilter.value = event.filter
            is LeaderboardUiEvent.SelectDateRange -> selectedDateRange.value = event.range
        }
    }
}
