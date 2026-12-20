package com.example.feature.tournaments

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.model.GameDefinition
import com.example.domain.game.GameRepository
import com.example.domain.tournament.LaunchedTournamentMatch
import com.example.domain.tournament.TournamentRepository
import com.example.domain.tournament.TournamentSnapshot
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class TournamentDetailUiState(
    val isLoading: Boolean = true,
    val snapshot: TournamentSnapshot? = null,
    val gameDefinition: GameDefinition? = null,
    val errorMessage: String? = null,
    val isLaunching: Boolean = false
)

@HiltViewModel
class TournamentDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val tournamentRepository: TournamentRepository,
    gameRepository: GameRepository
) : ViewModel() {

    private val tournamentId: String = checkNotNull(savedStateHandle["tournamentId"])
    private val errorState = MutableStateFlow<String?>(null)
    private val launchingState = MutableStateFlow(false)

    val uiState: StateFlow<TournamentDetailUiState> = combine(
        tournamentRepository.observeTournamentSnapshot(tournamentId),
        gameRepository.observeAllGames(),
        errorState,
        launchingState
    ) { snapshot, games, error, launching ->
        TournamentDetailUiState(
            isLoading = false,
            snapshot = snapshot,
            gameDefinition = snapshot?.let { snap -> games.firstOrNull { it.id == snap.metadata.gameId } },
            errorMessage = error,
            isLaunching = launching
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TournamentDetailUiState()
    )

    fun launchMatch(
        tournamentMatchId: String,
        onLaunched: (LaunchedTournamentMatch) -> Unit
    ) {
        if (launchingState.value) return
        launchingState.value = true
        errorState.value = null
        viewModelScope.launch {
            val result = tournamentRepository.launchTournamentMatch(tournamentMatchId)
            launchingState.value = false
            result.fold(
                onSuccess = onLaunched,
                onFailure = { err -> errorState.value = err.message ?: "Unable to start match." }
            )
        }
    }

    fun clearError() {
        errorState.value = null
    }
}
