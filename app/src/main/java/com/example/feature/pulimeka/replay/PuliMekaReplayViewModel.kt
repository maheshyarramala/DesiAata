package com.example.feature.pulimeka.replay

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.domain.game.games.pulimeka.PuliMekaActionResult
import com.example.domain.game.games.pulimeka.PuliMekaEngine
import com.example.domain.game.games.pulimeka.PuliMekaGameState
import com.example.domain.game.games.pulimeka.PuliMekaMatchRepository
import com.example.domain.game.games.pulimeka.PuliMekaMove
import com.example.domain.game.games.pulimeka.PuliMekaPlayerAssignment
import com.example.domain.game.games.pulimeka.PuliMekaRuleset
import com.example.domain.game.games.pulimeka.PuliMekaRulesetCatalog
import com.example.domain.game.games.pulimeka.PuliMekaStandardBoard
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class PuliMekaReplayUiState(
    val isLoading: Boolean = true,
    val notFound: Boolean = false,
    val matchId: String = "",
    val ruleset: PuliMekaRuleset = PuliMekaRulesetCatalog.CLASSIC_3_VS_15,
    val assignment: PuliMekaPlayerAssignment = PuliMekaPlayerAssignment(),
    val moves: List<PuliMekaMove> = emptyList(),
    val stepIndex: Int = 0,
    val currentState: PuliMekaGameState? = null,
    val isAutoPlaying: Boolean = false,
    val isVerifiedConsistent: Boolean = false
)

sealed interface PuliMekaReplayEvent {
    data object FirstStep : PuliMekaReplayEvent
    data object PreviousStep : PuliMekaReplayEvent
    data object NextStep : PuliMekaReplayEvent
    data object LastStep : PuliMekaReplayEvent
    data class JumpToStep(val stepIndex: Int) : PuliMekaReplayEvent
    data object ToggleAutoPlay : PuliMekaReplayEvent
}

@HiltViewModel
class PuliMekaReplayViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val engine: PuliMekaEngine,
    private val matchRepository: PuliMekaMatchRepository
) : ViewModel() {

    private val matchId: String = savedStateHandle.get<String>("matchId").orEmpty()
    private val _uiState = MutableStateFlow(PuliMekaReplayUiState(matchId = matchId))
    val uiState: StateFlow<PuliMekaReplayUiState> = _uiState.asStateFlow()

    private var stateTimeline: List<PuliMekaGameState> = emptyList()
    private var autoPlayJob: Job? = null

    init {
        loadMatchReplay()
    }

    private fun loadMatchReplay() {
        viewModelScope.launch {
            val saved = matchRepository.getMatchById(matchId)
            if (saved == null) {
                _uiState.update { it.copy(isLoading = false, notFound = true) }
                return@launch
            }

            val timeline = mutableListOf<PuliMekaGameState>()
            var rolling = engine.initializeGame(
                matchId = saved.state.matchId,
                ruleset = saved.ruleset,
                topology = PuliMekaStandardBoard.topology,
                nowEpochMs = saved.state.createdAtEpochMs
            )
            timeline.add(rolling)

            val sortedMoves = saved.moves.sortedBy { it.moveNumber }
            for (move in sortedMoves) {
                val res = engine.applyMove(
                    state = rolling,
                    move = move,
                    topology = PuliMekaStandardBoard.topology,
                    ruleset = saved.ruleset,
                    nowEpochMs = move.timestampEpochMs
                )
                if (res is PuliMekaActionResult.Success) {
                    rolling = res.newState
                    timeline.add(rolling)
                } else {
                    break
                }
            }

            stateTimeline = timeline
            val finalReconstructed = timeline.lastOrNull()
            val verified = finalReconstructed != null &&
                finalReconstructed.boardOccupancy == saved.state.boardOccupancy &&
                finalReconstructed.capturedGoatCount == saved.state.capturedGoatCount &&
                finalReconstructed.moveCount == saved.state.moveCount

            val initialStep = 0
            _uiState.update {
                it.copy(
                    isLoading = false,
                    notFound = false,
                    ruleset = saved.ruleset,
                    assignment = saved.assignment,
                    moves = sortedMoves,
                    stepIndex = initialStep,
                    currentState = timeline.getOrNull(initialStep),
                    isVerifiedConsistent = verified
                )
            }
        }
    }

    fun onEvent(event: PuliMekaReplayEvent) {
        when (event) {
            PuliMekaReplayEvent.FirstStep -> setStep(0, stopAuto = true)
            PuliMekaReplayEvent.PreviousStep -> setStep(_uiState.value.stepIndex - 1, stopAuto = true)
            PuliMekaReplayEvent.NextStep -> setStep(_uiState.value.stepIndex + 1, stopAuto = true)
            PuliMekaReplayEvent.LastStep -> setStep(stateTimeline.lastIndex, stopAuto = true)
            is PuliMekaReplayEvent.JumpToStep -> setStep(event.stepIndex, stopAuto = true)
            PuliMekaReplayEvent.ToggleAutoPlay -> toggleAutoPlay()
        }
    }

    private fun setStep(target: Int, stopAuto: Boolean) {
        if (stateTimeline.isEmpty()) return
        if (stopAuto) {
            autoPlayJob?.cancel()
            autoPlayJob = null
        }
        val clamped = target.coerceIn(0, stateTimeline.lastIndex)
        _uiState.update {
            it.copy(
                stepIndex = clamped,
                currentState = stateTimeline[clamped],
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

        if (_uiState.value.stepIndex >= stateTimeline.lastIndex) {
            setStep(0, stopAuto = false)
        }

        _uiState.update { it.copy(isAutoPlaying = true) }
        autoPlayJob = viewModelScope.launch {
            while (_uiState.value.stepIndex < stateTimeline.lastIndex) {
                delay(750L)
                val next = _uiState.value.stepIndex + 1
                setStep(next, stopAuto = false)
            }
            _uiState.update { it.copy(isAutoPlaying = false) }
        }
    }
}
