package com.example.feature.traditional.replay

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.model.GameId
import com.example.domain.game.GameRepository
import com.example.domain.game.TraditionalMatchRepository
import com.example.domain.game.TraditionalMoveRecord
import com.example.domain.game.TraditionalSavedMatch
import com.example.feature.traditional.TraditionalGameSessionController
import com.example.feature.traditional.TraditionalSessionSnapshot
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class TraditionalReplayUiState(
    val isLoading: Boolean = true,
    val notFound: Boolean = false,
    val gameDisplayName: String = "",
    val matchupTitle: String = "",
    val moves: List<TraditionalMoveRecord> = emptyList(),
    val stepIndex: Int = 0,
    val currentSnapshot: TraditionalSessionSnapshot? = null,
    val isAutoPlaying: Boolean = false,
    val isVerifiedConsistent: Boolean = false
)

sealed interface TraditionalReplayEvent {
    data object FirstStep : TraditionalReplayEvent
    data object PreviousStep : TraditionalReplayEvent
    data object NextStep : TraditionalReplayEvent
    data object LastStep : TraditionalReplayEvent
    data class JumpToStep(val stepIndex: Int) : TraditionalReplayEvent
    data object ToggleAutoPlay : TraditionalReplayEvent
}

@HiltViewModel
class TraditionalReplayViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val gameRepository: GameRepository,
    private val matchRepository: TraditionalMatchRepository,
    private val sessionController: TraditionalGameSessionController
) : ViewModel() {

    private val gameIdKey: String = checkNotNull(savedStateHandle["gameId"])
    private val matchId: String = checkNotNull(savedStateHandle["matchId"])
    private val gameId: GameId = GameId.fromKey(gameIdKey) ?: GameId.CHOWKA_BARA

    private val _uiState = MutableStateFlow(
        TraditionalReplayUiState(gameDisplayName = gameId.stableKey.replace("_", " "))
    )
    val uiState: StateFlow<TraditionalReplayUiState> = _uiState.asStateFlow()

    private var timeline: List<TraditionalSessionSnapshot> = emptyList()
    private var autoPlayJob: Job? = null

    init {
        loadReplay()
    }

    override fun onCleared() {
        autoPlayJob?.cancel()
        autoPlayJob = null
        super.onCleared()
    }

    private fun loadReplay() {
        viewModelScope.launch {
            val game = runCatching {
                gameRepository.ensureCatalogSeeded()
                gameRepository.observeGame(gameId).first()
            }.getOrNull()
            val saved: TraditionalSavedMatch? = matchRepository.getMatchById(matchId)
            if (saved == null) {
                _uiState.update { it.copy(isLoading = false, notFound = true) }
                return@launch
            }

            val sortedMoves = saved.moves.sortedBy { it.moveNumber }
            val builtTimeline = mutableListOf<TraditionalSessionSnapshot>()
            var allVerified = true
            for (step in 0..sortedMoves.size) {
                val (snap, ok) = sessionController.reconstructAtMoveCount(saved, step)
                if (!ok) allVerified = false
                builtTimeline.add(snap)
            }

            val finalSnap = builtTimeline.lastOrNull()
            val verified = allVerified &&
                finalSnap != null &&
                finalSnap.moveCount == saved.moveCount

            timeline = builtTimeline
            val matchup = saved.matchConfig.players.joinToString(" vs ") { it.displayName }

            _uiState.update {
                it.copy(
                    isLoading = false,
                    notFound = false,
                    gameDisplayName = game?.displayName ?: it.gameDisplayName,
                    matchupTitle = matchup,
                    moves = sortedMoves,
                    stepIndex = 0,
                    currentSnapshot = builtTimeline.firstOrNull(),
                    isVerifiedConsistent = verified
                )
            }
        }
    }

    fun onEvent(event: TraditionalReplayEvent) {
        when (event) {
            TraditionalReplayEvent.FirstStep -> setStep(0, stopAuto = true)
            TraditionalReplayEvent.PreviousStep -> setStep(_uiState.value.stepIndex - 1, stopAuto = true)
            TraditionalReplayEvent.NextStep -> setStep(_uiState.value.stepIndex + 1, stopAuto = true)
            TraditionalReplayEvent.LastStep -> setStep(timeline.lastIndex, stopAuto = true)
            is TraditionalReplayEvent.JumpToStep -> setStep(event.stepIndex, stopAuto = true)
            TraditionalReplayEvent.ToggleAutoPlay -> toggleAutoPlay()
        }
    }

    private fun setStep(target: Int, stopAuto: Boolean) {
        if (timeline.isEmpty()) return
        if (stopAuto) {
            autoPlayJob?.cancel()
            autoPlayJob = null
        }
        val clamped = target.coerceIn(0, timeline.lastIndex)
        _uiState.update {
            it.copy(
                stepIndex = clamped,
                currentSnapshot = timeline[clamped],
                isAutoPlaying = if (stopAuto) false else it.isAutoPlaying
            )
        }
    }

    private fun toggleAutoPlay() {
        if (_uiState.value.isAutoPlaying) {
            autoPlayJob?.cancel()
            autoPlayJob = null
            _uiState.update { it.copy(isAutoPlaying = false) }
            return
        }
        if (_uiState.value.stepIndex >= timeline.lastIndex) {
            setStep(0, stopAuto = false)
        }
        _uiState.update { it.copy(isAutoPlaying = true) }
        autoPlayJob = viewModelScope.launch {
            while (_uiState.value.stepIndex < timeline.lastIndex) {
                delay(750L)
                setStep(_uiState.value.stepIndex + 1, stopAuto = false)
            }
            _uiState.update { it.copy(isAutoPlaying = false) }
        }
    }
}
