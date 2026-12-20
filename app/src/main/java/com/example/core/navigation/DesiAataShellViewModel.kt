package com.example.core.navigation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.audio.DesiAataSoundEngine
import com.example.core.audio.DesiSoundEffect
import com.example.domain.achievements.AchievementUnlockNotifier
import com.example.domain.achievements.UnlockedAchievementBanner
import com.example.domain.player.PlayerRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class DesiAataShellViewModel @Inject constructor(
    private val achievementUnlockNotifier: AchievementUnlockNotifier,
    private val playerRepository: PlayerRepository,
    private val soundEngine: DesiAataSoundEngine
) : ViewModel() {

    private val _currentBanner = MutableStateFlow<UnlockedAchievementBanner?>(null)
    val currentBanner: StateFlow<UnlockedAchievementBanner?> = _currentBanner.asStateFlow()

    private val _hasCompletedOnboarding = MutableStateFlow<Boolean?>(null)
    val hasCompletedOnboarding: StateFlow<Boolean?> = _hasCompletedOnboarding.asStateFlow()

    private val _animationsEnabled = MutableStateFlow(true)
    val animationsEnabled: StateFlow<Boolean> = _animationsEnabled.asStateFlow()

    private val pendingQueue = ArrayDeque<UnlockedAchievementBanner>()
    private var dismissJob: Job? = null

    init {
        viewModelScope.launch {
            playerRepository.observeUserPreferences().collect { prefs ->
                _hasCompletedOnboarding.value = prefs.hasCompletedOnboarding
                _animationsEnabled.value = prefs.animationsEnabled
                soundEngine.applySettings(
                    sfxEnabled = prefs.soundEnabled,
                    sfxVolume = prefs.sfxVolume,
                    musicEnabled = prefs.musicEnabled,
                    musicVolume = prefs.musicVolume
                )
            }
        }
        viewModelScope.launch {
            achievementUnlockNotifier.unlockEvents.collect { banners ->
                banners.forEach { pendingQueue.addLast(it) }
                if (_currentBanner.value == null) {
                    showNextBanner()
                }
            }
        }
    }

    fun playNavigationSound() {
        soundEngine.play(DesiSoundEffect.BUTTON_TAP)
    }

    fun dismissCurrentBanner() {
        dismissJob?.cancel()
        _currentBanner.value = null
        showNextBanner()
    }

    private fun showNextBanner() {
        val next = pendingQueue.removeFirstOrNull() ?: return
        _currentBanner.value = next
        soundEngine.play(DesiSoundEffect.ACHIEVEMENT_UNLOCKED)
        dismissJob?.cancel()
        dismissJob = viewModelScope.launch {
            delay(4_200L)
            _currentBanner.value = null
            showNextBanner()
        }
    }
}
