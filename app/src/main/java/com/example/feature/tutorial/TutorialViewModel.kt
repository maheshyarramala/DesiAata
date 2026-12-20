package com.example.feature.tutorial

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.audio.DesiAataSoundEngine
import com.example.core.audio.DesiSoundEffect
import com.example.core.model.GameId
import com.example.domain.player.PlayerRepository
import com.example.domain.tutorial.GameTutorial
import com.example.domain.tutorial.TutorialAction
import com.example.domain.tutorial.TutorialCatalog
import com.example.domain.tutorial.TutorialStatus
import com.example.domain.tutorial.TutorialRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class TutorialUiState(
    val tutorial: GameTutorial,
    val currentStepIndex: Int = 0,
    val stepActionCompleted: Boolean = false,
    val feedbackMessage: String? = null,
    val isFeedbackError: Boolean = false,
    val simulatedRollLabel: String? = null,
    val isCompleted: Boolean = false,
    val animationsEnabled: Boolean = true,
    val priorStatus: TutorialStatus = TutorialStatus.NOT_STARTED
) {
    val currentStep = tutorial.steps.getOrElse(currentStepIndex) { tutorial.steps.last() }
    val totalSteps: Int = tutorial.steps.size
    val canProceed: Boolean
        get() = currentStep.requiredAction is TutorialAction.ReadAndContinue || stepActionCompleted
}

@HiltViewModel
class TutorialViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val tutorialRepository: TutorialRepository,
    private val playerRepository: PlayerRepository,
    private val soundEngine: DesiAataSoundEngine
) : ViewModel() {

    private val gameIdArg: String = savedStateHandle.get<String>("gameId").orEmpty()
    private val gameId: GameId = GameId.fromKey(gameIdArg) ?: GameId.PULI_MEKA
    private val tutorial: GameTutorial = TutorialCatalog.getForGame(gameId)

    private val _uiState = MutableStateFlow(TutorialUiState(tutorial = tutorial))
    val uiState: StateFlow<TutorialUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val prefs = playerRepository.observeUserPreferences().first()
            val progress = tutorialRepository.observeProgress(gameId).first()
            _uiState.update {
                it.copy(
                    animationsEnabled = prefs.animationsEnabled,
                    priorStatus = progress.status
                )
            }
            if (progress.status == TutorialStatus.NOT_STARTED) {
                tutorialRepository.saveProgress(gameId, TutorialStatus.IN_PROGRESS, 0)
            }
        }
    }

    fun onNodeTapped(nodeId: String) {
        val state = _uiState.value
        if (state.isCompleted) return
        val action = state.currentStep.requiredAction
        if (action is TutorialAction.TapNode) {
            if (nodeId == action.expectedNodeId) {
                soundEngine.play(DesiSoundEffect.TOKEN_PLACEMENT)
                _uiState.update {
                    it.copy(
                        stepActionCompleted = true,
                        feedbackMessage = "Correct! Node $nodeId is a legal move. Tap Next to continue.",
                        isFeedbackError = false
                    )
                }
            } else {
                soundEngine.play(DesiSoundEffect.INVALID_MOVE)
                _uiState.update {
                    it.copy(
                        feedbackMessage = action.hintOnWrongTap,
                        isFeedbackError = true
                    )
                }
            }
        } else {
            soundEngine.play(DesiSoundEffect.PIECE_SELECT)
        }
    }

    fun onRollActionTapped() {
        val state = _uiState.value
        val action = state.currentStep.requiredAction as? TutorialAction.RollAction ?: return
        val sound = if (gameId == GameId.SNAKES_AND_LADDERS || gameId == GameId.PAGADE) {
            DesiSoundEffect.DICE_ROLL
        } else {
            DesiSoundEffect.COWRIE_RESULT
        }
        soundEngine.play(sound)
        _uiState.update {
            it.copy(
                stepActionCompleted = true,
                simulatedRollLabel = action.simulatedRollLabel,
                feedbackMessage = "Result revealed: ${action.simulatedRollLabel}",
                isFeedbackError = false
            )
        }
    }

    fun onNextStep() {
        val state = _uiState.value
        if (!state.canProceed && !state.isCompleted) {
            soundEngine.play(DesiSoundEffect.INVALID_MOVE)
            _uiState.update {
                it.copy(
                    feedbackMessage = "Complete the guided action above to unlock the next step.",
                    isFeedbackError = true
                )
            }
            return
        }
        val nextIndex = state.currentStepIndex + 1
        if (nextIndex >= state.totalSteps) {
            soundEngine.play(DesiSoundEffect.ACHIEVEMENT_UNLOCKED)
            _uiState.update { it.copy(isCompleted = true, feedbackMessage = null) }
            viewModelScope.launch {
                tutorialRepository.saveProgress(gameId, TutorialStatus.COMPLETED, state.totalSteps - 1)
            }
        } else {
            soundEngine.play(DesiSoundEffect.BUTTON_TAP)
            _uiState.update {
                it.copy(
                    currentStepIndex = nextIndex,
                    stepActionCompleted = false,
                    feedbackMessage = null,
                    isFeedbackError = false,
                    simulatedRollLabel = null
                )
            }
            viewModelScope.launch {
                tutorialRepository.saveProgress(gameId, TutorialStatus.IN_PROGRESS, nextIndex)
            }
        }
    }

    fun onPreviousStep() {
        val state = _uiState.value
        if (state.currentStepIndex <= 0 && !state.isCompleted) return
        soundEngine.play(DesiSoundEffect.BUTTON_TAP)
        _uiState.update {
            it.copy(
                isCompleted = false,
                currentStepIndex = (it.currentStepIndex - 1).coerceAtLeast(0),
                stepActionCompleted = false,
                feedbackMessage = null,
                isFeedbackError = false,
                simulatedRollLabel = null
            )
        }
    }

    fun onRestartTutorial() {
        soundEngine.play(DesiSoundEffect.BUTTON_TAP)
        _uiState.update {
            TutorialUiState(
                tutorial = tutorial,
                animationsEnabled = it.animationsEnabled,
                priorStatus = it.priorStatus
            )
        }
        viewModelScope.launch {
            tutorialRepository.saveProgress(gameId, TutorialStatus.IN_PROGRESS, 0)
        }
    }
}
