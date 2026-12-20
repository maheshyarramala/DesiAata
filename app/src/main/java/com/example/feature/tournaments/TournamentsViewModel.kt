package com.example.feature.tournaments

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.model.GameDefinition
import com.example.domain.game.GameRepository
import com.example.domain.tournament.TournamentMetadata
import com.example.domain.tournament.TournamentRepository
import com.example.domain.tournament.TournamentStatus
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class TournamentsUiState(
    val isLoading: Boolean = true,
    val activeTournaments: List<TournamentMetadata> = emptyList(),
    val completedTournaments: List<TournamentMetadata> = emptyList(),
    val gameLookup: Map<String, GameDefinition> = emptyMap()
)

@HiltViewModel
class TournamentsViewModel @Inject constructor(
    private val tournamentRepository: TournamentRepository,
    gameRepository: GameRepository
) : ViewModel() {

    val uiState: StateFlow<TournamentsUiState> = combine(
        tournamentRepository.observeAllTournaments(),
        gameRepository.observeAllGames()
    ) { tournaments, games ->
        TournamentsUiState(
            isLoading = false,
            activeTournaments = tournaments.filter { it.status != TournamentStatus.COMPLETED },
            completedTournaments = tournaments.filter { it.status == TournamentStatus.COMPLETED },
            gameLookup = games.associateBy { it.id.stableKey }
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TournamentsUiState()
    )

    fun deleteTournament(tournamentId: String) {
        viewModelScope.launch {
            tournamentRepository.deleteTournament(tournamentId)
        }
    }
}
