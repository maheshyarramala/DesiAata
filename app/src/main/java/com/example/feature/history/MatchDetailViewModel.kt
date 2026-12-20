package com.example.feature.history

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.example.core.model.GameDefinition
import com.example.core.navigation.MatchDetailRoute
import com.example.domain.game.GameRepository
import com.example.domain.statistics.MatchDetailRecord
import com.example.domain.statistics.MatchSourceType
import com.example.domain.statistics.StatisticsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

data class MatchDetailUiState(
    val isLoading: Boolean = true,
    val detail: MatchDetailRecord? = null,
    val gameDefinition: GameDefinition? = null
)

@HiltViewModel
class MatchDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    statisticsRepository: StatisticsRepository,
    gameRepository: GameRepository
) : ViewModel() {

    private val route = savedStateHandle.toRoute<MatchDetailRoute>()
    private val sourceType = MatchSourceType.entries.firstOrNull { it.name == route.sourceType }
        ?: MatchSourceType.TRADITIONAL

    val uiState: StateFlow<MatchDetailUiState> = combine(
        statisticsRepository.observeMatchDetail(route.matchId, sourceType),
        gameRepository.observeAllGames()
    ) { detail, games ->
        MatchDetailUiState(
            isLoading = false,
            detail = detail,
            gameDefinition = detail?.let { rec -> games.firstOrNull { it.id == rec.summary.gameId } }
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MatchDetailUiState(isLoading = true)
    )
}
