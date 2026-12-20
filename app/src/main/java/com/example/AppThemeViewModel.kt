package com.example

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.model.ThemePreference
import com.example.domain.monetization.BoardTheme
import com.example.domain.monetization.PlayEntitlementRepository
import com.example.domain.player.PlayerRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class AppThemeViewModel @Inject constructor(
    playerRepository: PlayerRepository,
    entitlementRepository: PlayEntitlementRepository
) : ViewModel() {

    val themePreference: StateFlow<ThemePreference> = playerRepository.observeUserPreferences()
        .map { it.themePreference }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = ThemePreference.DARK
        )

    val boardTheme: StateFlow<BoardTheme> = entitlementRepository.entitlement
        .map { it.effectiveBoardTheme(System.currentTimeMillis()) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = BoardTheme.CLASSIC_TEAK
        )
}
