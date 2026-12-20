package com.example.feature.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.model.GameDefinition
import com.example.core.model.GameId
import com.example.core.model.PlayerProfile
import com.example.domain.game.GameRepository
import com.example.domain.player.PlayerRepository
import com.example.domain.statistics.AnalyticsCalculator
import com.example.domain.statistics.DateRangeFilter
import com.example.domain.statistics.EnrichedMatchHistoryItem
import com.example.domain.statistics.OpponentTypeFilter
import com.example.domain.statistics.OutcomeFilter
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

data class MatchHistoryUiState(
    val activePlayer: PlayerProfile? = null,
    val games: List<GameDefinition> = emptyList(),
    val selectedGameId: GameId? = null,
    val dateRangeFilter: DateRangeFilter = DateRangeFilter.ALL_TIME,
    val opponentTypeFilter: OpponentTypeFilter = OpponentTypeFilter.ALL,
    val outcomeFilter: OutcomeFilter = OutcomeFilter.ALL,
    val items: List<EnrichedMatchHistoryItem> = emptyList(),
    val totalUnfilteredCount: Int = 0
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class MatchHistoryViewModel @Inject constructor(
    playerRepository: PlayerRepository,
    private val statisticsRepository: StatisticsRepository,
    gameRepository: GameRepository,
    private val analyticsCalculator: AnalyticsCalculator
) : ViewModel() {

    private val selectedGame = MutableStateFlow<GameId?>(null)
    private val selectedDateRange = MutableStateFlow(DateRangeFilter.ALL_TIME)
    private val selectedOpponentType = MutableStateFlow(OpponentTypeFilter.ALL)
    private val selectedOutcome = MutableStateFlow(OutcomeFilter.ALL)

    private val activePlayerFlow = playerRepository.observeActivePlayer()
    private val historyFlow = activePlayerFlow.flatMapLatest { player ->
        statisticsRepository.observeEnrichedMatchHistory(player.playerId)
    }

    val uiState: StateFlow<MatchHistoryUiState> = combine(
        activePlayerFlow,
        gameRepository.observeAllGames(),
        historyFlow,
        combine(selectedGame, selectedDateRange) { g, d -> g to d },
        combine(selectedOpponentType, selectedOutcome) { op, out -> op to out }
    ) { player, games, history, (gameId, dateRange), (opponentType, outcome) ->
        val filtered = analyticsCalculator.filterHistory(
            items = history,
            gameFilter = gameId,
            dateRangeFilter = dateRange,
            opponentTypeFilter = opponentType,
            outcomeFilter = outcome
        )
        MatchHistoryUiState(
            activePlayer = player,
            games = games,
            selectedGameId = gameId,
            dateRangeFilter = dateRange,
            opponentTypeFilter = opponentType,
            outcomeFilter = outcome,
            items = filtered,
            totalUnfilteredCount = history.size
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MatchHistoryUiState()
    )

    fun selectGame(gameId: GameId?) {
        selectedGame.value = gameId
    }

    fun selectDateRange(filter: DateRangeFilter) {
        selectedDateRange.value = filter
    }

    fun selectOpponentType(filter: OpponentTypeFilter) {
        selectedOpponentType.value = filter
    }

    fun selectOutcome(filter: OutcomeFilter) {
        selectedOutcome.value = filter
    }

    fun clearFilters() {
        selectedGame.value = null
        selectedDateRange.value = DateRangeFilter.ALL_TIME
        selectedOpponentType.value = OpponentTypeFilter.ALL
        selectedOutcome.value = OutcomeFilter.ALL
    }
}
