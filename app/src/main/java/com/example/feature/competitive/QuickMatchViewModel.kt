package com.example.feature.competitive

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.model.GameDefinition
import com.example.core.model.GameId
import com.example.core.model.MatchMode
import com.example.domain.ai.AIDifficulty
import com.example.domain.competitive.CompetitiveRepository
import com.example.domain.competitive.LaunchedCompetitiveMatch
import com.example.domain.competitive.QuickMatchPreferences
import com.example.domain.game.GameRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class QuickMatchUiState(
    val isLoading: Boolean = true,
    val isLaunching: Boolean = false,
    val games: List<GameDefinition> = emptyList(),
    val selectedGameId: GameId = GameId.PULI_MEKA,
    val matchMode: MatchMode = MatchMode.HUMAN_VS_AI,
    val aiDifficulty: AIDifficulty = AIDifficulty.MEDIUM,
    val errorMessage: String? = null
)

@HiltViewModel
class QuickMatchViewModel @Inject constructor(
    private val gameRepository: GameRepository,
    private val competitiveRepository: CompetitiveRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(QuickMatchUiState())
    val uiState: StateFlow<QuickMatchUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val games = gameRepository.observeAllGames().first()
            val prefs = competitiveRepository.getQuickMatchPreferences()
            _uiState.update {
                it.copy(
                    isLoading = false,
                    games = games,
                    selectedGameId = prefs.gameId,
                    matchMode = prefs.matchMode,
                    aiDifficulty = prefs.aiDifficulty
                )
            }
        }
    }

    fun selectGame(gameId: GameId) {
        _uiState.update { it.copy(selectedGameId = gameId, errorMessage = null) }
    }

    fun selectMode(mode: MatchMode) {
        _uiState.update { it.copy(matchMode = mode, errorMessage = null) }
    }

    fun selectDifficulty(difficulty: AIDifficulty) {
        _uiState.update { it.copy(aiDifficulty = difficulty, errorMessage = null) }
    }

    fun launch(onLaunched: (LaunchedCompetitiveMatch) -> Unit) {
        val state = _uiState.value
        if (state.isLaunching) return
        _uiState.update { it.copy(isLaunching = true, errorMessage = null) }
        viewModelScope.launch {
            val prefs = QuickMatchPreferences(
                gameId = state.selectedGameId,
                matchMode = state.matchMode,
                aiDifficulty = state.aiDifficulty,
                rulesetId = null
            )
            competitiveRepository.saveQuickMatchPreferences(prefs)
            competitiveRepository.launchQuickMatch(prefs)
                .onSuccess { launched ->
                    _uiState.update { it.copy(isLaunching = false) }
                    onLaunched(launched)
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isLaunching = false,
                            errorMessage = err.message ?: "Unable to start Quick Match."
                        )
                    }
                }
        }
    }
}
