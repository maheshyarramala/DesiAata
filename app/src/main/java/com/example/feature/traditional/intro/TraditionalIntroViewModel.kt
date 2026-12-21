package com.example.feature.traditional.intro

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.model.GameDefinition
import com.example.core.model.GameId
import com.example.core.model.MatchMode
import com.example.domain.ai.AIDifficulty
import com.example.domain.game.GameRepository
import com.example.domain.game.TraditionalGameStatsSummary
import com.example.domain.game.TraditionalMatchRepository
import com.example.domain.game.TraditionalSavedMatch
import com.example.domain.game.engine.RulesetSpec
import com.example.domain.game.engine.TraditionalColorToken
import com.example.domain.game.engine.TraditionalMatchConfig
import com.example.domain.game.engine.TraditionalPlayerConfig
import com.example.domain.player.PlayerRepository
import com.example.domain.tutorial.TutorialRepository
import com.example.domain.tutorial.TutorialStatus
import com.example.feature.traditional.TraditionalGameSessionController
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.UUID
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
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

    fun quickStartMatch(onMatchStarted: (gameIdKey: String, matchId: String) -> Unit) {
        viewModelScope.launch {
            val rulesetId = selectedRulesetId.value.ifBlank {
                availableRulesets.firstOrNull()?.rulesetId.orEmpty()
            }
            val profile = runCatching { playerRepository.observeActivePlayer().first() }.getOrNull()
            val humanName = profile?.nickname?.ifBlank { "You" } ?: "You"
            val matchConfig = TraditionalMatchConfig(
                isPracticeMode = true,
                matchMode = MatchMode.HUMAN_VS_AI,
                aiDifficulty = AIDifficulty.MEDIUM.name,
                players = listOf(
                    TraditionalPlayerConfig(
                        seatIndex = 0,
                        displayName = humanName,
                        colorToken = TraditionalColorToken.AMBER_GOLD,
                        teamIndex = null,
                        isAi = false,
                        playerId = profile?.playerId
                    ),
                    TraditionalPlayerConfig(
                        seatIndex = 1,
                        displayName = "AI (Medium)",
                        colorToken = TraditionalColorToken.TERRACOTTA,
                        teamIndex = null,
                        isAi = true,
                        playerId = null
                    )
                )
            )
            val matchId = "${gameId.stableKey.lowercase()}_${UUID.randomUUID()}"
            val snapshot = sessionController.initializeSession(
                gameId = gameId,
                matchId = matchId,
                rulesetId = rulesetId,
                matchConfig = matchConfig
            )
            matchRepository.saveMatchSnapshot(
                sessionController.toSavedMatch(
                    snapshot = snapshot,
                    moves = emptyList(),
                    isPaused = false
                )
            )
            onMatchStarted(gameId.stableKey, matchId)
        }
    }

    private data class IntroMetaState(
        val showHowToPlay: Boolean,
        val showRulesetSheet: Boolean,
        val isFavorite: Boolean,
        val tutorialStatus: TutorialStatus
    )
}
