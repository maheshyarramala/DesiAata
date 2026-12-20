package com.example.feature.traditional.intro

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.model.GameDefinition
import com.example.core.model.GameId
import com.example.domain.game.GameRepository
import com.example.domain.game.TraditionalGameStatsSummary
import com.example.domain.game.TraditionalMatchRepository
import com.example.domain.game.TraditionalSavedMatch
import com.example.domain.game.engine.RulesetSpec
import com.example.domain.player.PlayerRepository
import com.example.domain.tutorial.TutorialRepository
import com.example.domain.tutorial.TutorialStatus
import com.example.feature.traditional.TraditionalGameSessionController
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class TraditionalIntroUiState(
    val isLoading: Boolean = true,
    val game: GameDefinition? = null,
    val availableRulesets: List<RulesetSpec> = emptyList(),
    val selectedRuleset: RulesetSpec? = null,
    val activeMatch: TraditionalSavedMatch? = null,
    val stats: TraditionalGameStatsSummary? = null,
    val showHowToPlay: Boolean = false,
    val showRulesetSheet: Boolean = false,
    val isFavorite: Boolean = false,
    val tutorialStatus: TutorialStatus = TutorialStatus.NOT_STARTED
)

sealed interface TraditionalIntroEvent {
    data class SelectRuleset(val rulesetId: String) : TraditionalIntroEvent
    data class ToggleHowToPlay(val show: Boolean) : TraditionalIntroEvent
    data class ToggleRulesetSheet(val show: Boolean) : TraditionalIntroEvent
    data class DiscardActiveMatch(val matchId: String) : TraditionalIntroEvent
    data object ToggleFavorite : TraditionalIntroEvent
}

@HiltViewModel
class TraditionalIntroViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val gameRepository: GameRepository,
    private val matchRepository: TraditionalMatchRepository,
    private val sessionController: TraditionalGameSessionController,
    private val playerRepository: PlayerRepository,
    tutorialRepository: TutorialRepository
) : ViewModel() {

    private val gameIdKey: String = checkNotNull(savedStateHandle["gameId"])
    val gameId: GameId = GameId.fromKey(gameIdKey) ?: GameId.CHOWKA_BARA

    private val availableRulesets: List<RulesetSpec> = sessionController.getAvailableRulesets(gameId)
    private val selectedRulesetId = MutableStateFlow(availableRulesets.firstOrNull()?.rulesetId.orEmpty())
    private val showHowToPlay = MutableStateFlow(false)
    private val showRulesetSheet = MutableStateFlow(false)

    init {
        viewModelScope.launch {
            runCatching { gameRepository.ensureCatalogSeeded() }
        }
    }

    private val metaFlow = combine(
        showHowToPlay,
        showRulesetSheet,
        playerRepository.observeUserPreferences(),
        tutorialRepository.observeProgress(gameId)
    ) { howTo, rulesetSheet, prefs, tutProgress ->
        IntroMetaState(
            showHowToPlay = howTo,
            showRulesetSheet = rulesetSheet,
            isFavorite = prefs.favoriteGameIds.contains(gameId.stableKey),
            tutorialStatus = tutProgress.status
        )
    }

    val uiState: StateFlow<TraditionalIntroUiState> = combine(
        gameRepository.observeGame(gameId),
        matchRepository.observeActiveMatchForGame(gameId),
        matchRepository.observeGameStatistics(gameId),
        selectedRulesetId,
        metaFlow
    ) { game, activeMatch, stats, rulesetId, meta ->
        val selected = availableRulesets.firstOrNull { it.rulesetId == rulesetId } ?: availableRulesets.firstOrNull()
        TraditionalIntroUiState(
            isLoading = game == null,
            game = game,
            availableRulesets = availableRulesets,
            selectedRuleset = selected,
            activeMatch = activeMatch,
            stats = stats,
            showHowToPlay = meta.showHowToPlay,
            showRulesetSheet = meta.showRulesetSheet,
            isFavorite = meta.isFavorite,
            tutorialStatus = meta.tutorialStatus
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TraditionalIntroUiState(isLoading = true)
    )

    fun onEvent(event: TraditionalIntroEvent) {
        when (event) {
            is TraditionalIntroEvent.SelectRuleset -> {
                selectedRulesetId.value = event.rulesetId
                showRulesetSheet.value = false
            }
            is TraditionalIntroEvent.ToggleHowToPlay -> showHowToPlay.value = event.show
            is TraditionalIntroEvent.ToggleRulesetSheet -> showRulesetSheet.value = event.show
            is TraditionalIntroEvent.DiscardActiveMatch -> {
                viewModelScope.launch {
                    matchRepository.deleteMatch(event.matchId)
                }
            }
            TraditionalIntroEvent.ToggleFavorite -> {
                viewModelScope.launch {
                    playerRepository.toggleFavoriteGame(gameId.stableKey)
                }
            }
        }
    }

    private data class IntroMetaState(
        val showHowToPlay: Boolean,
        val showRulesetSheet: Boolean,
        val isFavorite: Boolean,
        val tutorialStatus: TutorialStatus
    )
}
