package com.example.feature.competitive

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.example.core.model.GameDefinition
import com.example.core.model.GameId
import com.example.core.model.MatchMode
import com.example.core.model.PlayerProfile
import com.example.core.navigation.SeriesDetailRoute
import com.example.domain.ai.AIDifficulty
import com.example.domain.competitive.CompetitiveRepository
import com.example.domain.competitive.LaunchedCompetitiveMatch
import com.example.domain.competitive.SeriesMatchRecord
import com.example.domain.competitive.SeriesRecord
import com.example.domain.game.GameRepository
import com.example.domain.player.PlayerRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SeriesHubUiState(
    val isLoading: Boolean = true,
    val allSeries: List<SeriesRecord> = emptyList(),
    val gameLookup: Map<String, GameDefinition> = emptyMap()
)

@HiltViewModel
class SeriesHubViewModel @Inject constructor(
    private val competitiveRepository: CompetitiveRepository,
    gameRepository: GameRepository
) : ViewModel() {

    val uiState: StateFlow<SeriesHubUiState> = combine(
        competitiveRepository.observeAllSeries(),
        gameRepository.observeAllGames()
    ) { seriesList, games ->
        SeriesHubUiState(
            isLoading = false,
            allSeries = seriesList,
            gameLookup = games.associateBy { it.id.stableKey }
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SeriesHubUiState(isLoading = true)
    )

    fun deleteSeries(seriesId: String) {
        viewModelScope.launch {
            competitiveRepository.deleteSeries(seriesId)
        }
    }
}

data class CreateSeriesUiState(
    val isLoading: Boolean = true,
    val isCreating: Boolean = false,
    val title: String = "",
    val games: List<GameDefinition> = emptyList(),
    val profiles: List<PlayerProfile> = emptyList(),
    val selectedGameId: GameId = GameId.PULI_MEKA,
    val bestOf: Int = 3,
    val matchMode: MatchMode = MatchMode.HUMAN_VS_AI,
    val aiDifficulty: AIDifficulty = AIDifficulty.MEDIUM,
    val playerA: PlayerProfile? = null,
    val playerB: PlayerProfile? = null,
    val playerBNameInput: String = "Player 2",
    val errorMessage: String? = null
)

@HiltViewModel
class CreateSeriesViewModel @Inject constructor(
    private val gameRepository: GameRepository,
    private val playerRepository: PlayerRepository,
    private val competitiveRepository: CompetitiveRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(CreateSeriesUiState())
    val uiState: StateFlow<CreateSeriesUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val games = gameRepository.observeAllGames().first()
            val profiles = playerRepository.observeAllProfiles().first()
            val active = playerRepository.observeActivePlayer().first()
            val second = profiles.firstOrNull { it.playerId != active.playerId }
            _uiState.update {
                it.copy(
                    isLoading = false,
                    games = games,
                    profiles = profiles,
                    playerA = active,
                    playerB = second,
                    playerBNameInput = second?.nickname ?: "Player 2"
                )
            }
        }
    }

    fun updateTitle(title: String) = _uiState.update { it.copy(title = title, errorMessage = null) }
    fun selectGame(gameId: GameId) = _uiState.update { it.copy(selectedGameId = gameId, errorMessage = null) }
    fun selectBestOf(bestOf: Int) = _uiState.update { it.copy(bestOf = bestOf, errorMessage = null) }
    fun selectMode(mode: MatchMode) = _uiState.update { it.copy(matchMode = mode, errorMessage = null) }
    fun selectDifficulty(diff: AIDifficulty) = _uiState.update { it.copy(aiDifficulty = diff, errorMessage = null) }
    fun selectPlayerA(profile: PlayerProfile) = _uiState.update { it.copy(playerA = profile, errorMessage = null) }
    fun selectPlayerB(profile: PlayerProfile?) = _uiState.update {
        it.copy(
            playerB = profile,
            playerBNameInput = profile?.nickname ?: it.playerBNameInput,
            errorMessage = null
        )
    }
    fun updatePlayerBName(name: String) = _uiState.update {
        it.copy(playerB = null, playerBNameInput = name, errorMessage = null)
    }

    fun create(onCreated: (String) -> Unit) {
        val state = _uiState.value
        if (state.isCreating) return
        val playerA = state.playerA
        val playerAName = playerA?.nickname ?: "Player 1"
        val playerBName = if (state.matchMode == MatchMode.HUMAN_VS_AI) {
            if (state.selectedGameId == GameId.SNAKES_AND_LADDERS) "Auto Bot" else "DesiAata AI"
        } else {
            state.playerB?.nickname ?: state.playerBNameInput.trim().ifBlank { "Player 2" }
        }

        _uiState.update { it.copy(isCreating = true, errorMessage = null) }
        viewModelScope.launch {
            competitiveRepository.createSeries(
                title = state.title.ifBlank { "Best of ${state.bestOf}" },
                gameId = state.selectedGameId,
                rulesetId = "default",
                bestOf = state.bestOf,
                matchMode = state.matchMode,
                aiDifficulty = if (state.matchMode == MatchMode.HUMAN_VS_AI) state.aiDifficulty else null,
                playerAId = playerA?.playerId,
                playerAName = playerAName,
                playerBId = if (state.matchMode == MatchMode.HUMAN_VS_AI) null else state.playerB?.playerId,
                playerBName = playerBName
            ).onSuccess { series ->
                _uiState.update { it.copy(isCreating = false) }
                onCreated(series.seriesId)
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isCreating = false,
                        errorMessage = err.message ?: "Unable to create series."
                    )
                }
            }
        }
    }
}

data class SeriesDetailUiState(
    val isLoading: Boolean = true,
    val isLaunching: Boolean = false,
    val series: SeriesRecord? = null,
    val matches: List<SeriesMatchRecord> = emptyList(),
    val gameName: String = "",
    val errorMessage: String? = null
)

@HiltViewModel
class SeriesDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val competitiveRepository: CompetitiveRepository,
    gameRepository: GameRepository
) : ViewModel() {

    private val route = savedStateHandle.toRoute<SeriesDetailRoute>()
    private val launching = MutableStateFlow(false)
    private val error = MutableStateFlow<String?>(null)

    val uiState: StateFlow<SeriesDetailUiState> = combine(
        competitiveRepository.observeSeries(route.seriesId),
        competitiveRepository.observeSeriesMatches(route.seriesId),
        gameRepository.observeAllGames(),
        launching,
        error
    ) { series, matches, games, isLaunching, err ->
        val name = series?.let { s ->
            games.firstOrNull { it.id == s.gameId }?.displayName ?: s.gameId.stableKey
        } ?: ""
        SeriesDetailUiState(
            isLoading = false,
            isLaunching = isLaunching,
            series = series,
            matches = matches,
            gameName = name,
            errorMessage = err
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SeriesDetailUiState(isLoading = true)
    )

    fun launchNextGame(onLaunched: (LaunchedCompetitiveMatch) -> Unit) {
        if (launching.value) return
        launching.value = true
        error.value = null
        viewModelScope.launch {
            competitiveRepository.launchNextSeriesMatch(route.seriesId)
                .onSuccess { launched ->
                    launching.value = false
                    onLaunched(launched)
                }
                .onFailure { err ->
                    launching.value = false
                    error.value = err.message ?: "Unable to launch next game."
                }
        }
    }
}
