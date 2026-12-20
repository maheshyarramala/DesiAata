package com.example.feature.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.audio.DesiAataSoundEngine
import com.example.core.audio.DesiSoundEffect
import com.example.core.model.PlayerAvatar
import com.example.core.model.ThemePreference
import com.example.domain.player.PlayerRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class OnboardingUiState(
    val stepIndex: Int = 0,
    val nickname: String = "",
    val selectedAvatar: PlayerAvatar = PlayerAvatar.TIGER_CREST,
    val selectedTheme: ThemePreference = ThemePreference.DARK
)

@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val playerRepository: PlayerRepository,
    private val soundEngine: DesiAataSoundEngine
) : ViewModel() {

    private val _uiState = MutableStateFlow(OnboardingUiState())
    val uiState: StateFlow<OnboardingUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            playerRepository.ensureDefaultPlayerExists()
            val player = playerRepository.observeActivePlayer().first()
            val prefs = playerRepository.observeUserPreferences().first()
            _uiState.update {
                it.copy(
                    nickname = player.nickname,
                    selectedAvatar = player.avatar,
                    selectedTheme = prefs.themePreference
                )
            }
        }
    }

    fun onNicknameChanged(value: String) {
        _uiState.update { it.copy(nickname = value.take(24)) }
    }

    fun onAvatarSelected(avatar: PlayerAvatar) {
        soundEngine.play(DesiSoundEffect.PIECE_SELECT)
        _uiState.update { it.copy(selectedAvatar = avatar) }
    }

    fun onThemeSelected(theme: ThemePreference) {
        soundEngine.play(DesiSoundEffect.BUTTON_TAP)
        _uiState.update { it.copy(selectedTheme = theme) }
        viewModelScope.launch {
            playerRepository.updateThemePreference(theme)
        }
    }

    fun onNextStep() {
        soundEngine.play(DesiSoundEffect.BUTTON_TAP)
        _uiState.update { it.copy(stepIndex = (it.stepIndex + 1).coerceAtMost(2)) }
    }

    fun onPreviousStep() {
        soundEngine.play(DesiSoundEffect.BUTTON_TAP)
        _uiState.update { it.copy(stepIndex = (it.stepIndex - 1).coerceAtLeast(0)) }
    }

    fun onFinish(onDone: () -> Unit) {
        val state = _uiState.value
        soundEngine.play(DesiSoundEffect.MATCH_VICTORY)
        viewModelScope.launch {
            playerRepository.ensureDefaultPlayerExists()
            if (state.nickname.trim().isNotEmpty()) {
                playerRepository.updateNickname(state.nickname.trim())
            }
            playerRepository.updateAvatar(state.selectedAvatar)
            playerRepository.updateThemePreference(state.selectedTheme)
            playerRepository.setOnboardingCompleted(true)
            onDone()
        }
    }

    fun onSkip(onDone: () -> Unit) {
        soundEngine.play(DesiSoundEffect.BUTTON_TAP)
        viewModelScope.launch {
            playerRepository.ensureDefaultPlayerExists()
            playerRepository.setOnboardingCompleted(true)
            onDone()
        }
    }
}
