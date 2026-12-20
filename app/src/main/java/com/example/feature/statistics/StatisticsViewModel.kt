package com.example.feature.statistics

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.model.GameDefinition
import com.example.core.model.GameId
import com.example.core.model.PlayerProfile
import com.example.domain.game.GameRepository
import com.example.domain.player.PlayerRepository
import com.example.domain.statistics.AnalyticsCalculator
import com.example.domain.statistics.DateRangeFilter
import com.example.domain.statistics.OpponentTypeFilter
import com.example.domain.statistics.StatisticsDashboardData
import com.example.domain.statistics.StatisticsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

data class StatisticsUiState(
    val activePlayer: PlayerProfile? = null,
    val selectedGameId: GameId? = null,
    val dateRangeFilter: DateRangeFilter = DateRangeFilter.ALL_TIME,
    val opponentTypeFilter: OpponentTypeFilter = OpponentTypeFilter.ALL,
    val games: List<GameDefinition> = emptyList(),
    val dashboard: StatisticsDashboardData = StatisticsDashboardData()
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class StatisticsViewModel @Inject constructor(
    playerRepository: PlayerRepository,
    private val statisticsRepository: StatisticsRepository,
    gameRepository: GameRepository,
    private val analyticsCalculator: AnalyticsCalculator
) : ViewModel() {

    private val selectedGameFilter = MutableStateFlow<GameId?>(null)
    private val dateRangeFilter = MutableStateFlow(DateRangeFilter.ALL_TIME)
    private val opponentTypeFilter = MutableStateFlow(OpponentTypeFilter.ALL)

    private val activePlayerFlow = playerRepository.observeActivePlayer()
    private val historyFlow = activePlayerFlow.flatMapLatest { player ->
        statisticsRepository.observeEnrichedMatchHistory(player.playerId)
    }

    val uiState: StateFlow<StatisticsUiState> = combine(
        activePlayerFlow,
        gameRepository.observeAllGames(),
        historyFlow,
        selectedGameFilter,
        combine(dateRangeFilter, opponentTypeFilter) { d, o -> d to o }
    ) { player, games, history, gameId, (dateRange, opponentType) ->
        val filtered = analyticsCalculator.filterHistory(
            items = history,
            gameFilter = gameId,
            dateRangeFilter = dateRange,
            opponentTypeFilter = opponentType
        )
        val dashboard = analyticsCalculator.calculateDashboard(filtered)
        StatisticsUiState(
            activePlayer = player,
            selectedGameId = gameId,
            dateRangeFilter = dateRange,
            opponentTypeFilter = opponentType,
            games = games,
            dashboard = dashboard
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = StatisticsUiState()
    )

    fun selectGame(gameId: GameId?) {
        selectedGameFilter.value = gameId
    }

    fun selectDateRange(filter: DateRangeFilter) {
        dateRangeFilter.value = filter
    }

    fun selectOpponentType(filter: OpponentTypeFilter) {
        opponentTypeFilter.value = filter
    }
}
