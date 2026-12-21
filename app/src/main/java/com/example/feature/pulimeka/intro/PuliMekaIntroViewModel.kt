package com.example.feature.pulimeka.intro

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.model.GameId
import com.example.domain.game.GameRegistry
import com.example.domain.game.games.pulimeka.PuliMekaEngine
import com.example.domain.game.games.pulimeka.PuliMekaMatchMode
import com.example.domain.game.games.pulimeka.PuliMekaMatchRepository
import com.example.domain.game.games.pulimeka.PuliMekaPlayer
import com.example.domain.game.games.pulimeka.PuliMekaPlayerAssignment
import com.example.domain.game.games.pulimeka.PuliMekaRuleset
import com.example.domain.game.games.pulimeka.PuliMekaRulesetCatalog
import com.example.domain.game.games.pulimeka.PuliMekaSavedMatch
import com.example.domain.game.games.pulimeka.PuliMekaStatsSummary
import com.example.domain.game.games.pulimeka.ai.PuliMekaDifficulty
import com.example.domain.player.PlayerRepository
import com.example.domain.tutorial.TutorialRepository
import com.example.domain.tutorial.TutorialStatus
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class PuliMekaIntroUiState(
    val isLoading: Boolean = true,
    val selectedRuleset: PuliMekaRuleset = PuliMekaRulesetCatalog.CLASSIC_3_VS_15,
    val availableRulesets: List<PuliMekaRuleset> = PuliMekaRulesetCatalog.ALL_RULESETS,
    val activeMatch: PuliMekaSavedMatch? = null,
    val stats: PuliMekaStatsSummary = PuliMekaStatsSummary(),
    val showHowToPlay: Boolean = false,
    val showRulesetSheet: Boolean = false,
    val isFavorite: Boolean = false,
    val tutorialStatus: TutorialStatus = TutorialStatus.NOT_STARTED
)

sealed interface PuliMekaIntroEvent {
    data class SelectRuleset(val rulesetId: String) : PuliMekaIntroEvent
    data class ToggleHowToPlay(val show: Boolean) : PuliMekaIntroEvent
    data class ToggleRulesetSheet(val show: Boolean) : PuliMekaIntroEvent
    data class DiscardActiveMatch(val matchId: String) : PuliMekaIntroEvent
    data object ToggleFavorite : PuliMekaIntroEvent
}

@HiltViewModel
class PuliMekaIntroViewModel @Inject constructor(
    private val engine: PuliMekaEngine,
    private val repository: PuliMekaMatchRepository,
    private val playerRepository: PlayerRepository,
    tutorialRepository: TutorialRepository,
    gameRegistry: GameRegistry
) : ViewModel() {

    private val selectedRulesetId = MutableStateFlow(PuliMekaRulesetCatalog.CLASSIC_3_VS_15.rulesetId)
    private val showHowToPlay = MutableStateFlow(false)
    private val showRulesetSheet = MutableStateFlow(false)

    val gameDefinition = gameRegistry.getFeaturedGame()

    init {
        viewModelScope.launch {
            runCatching { repository.ensureRulesetsSeeded() }
        }
    }

    private val metaFlow = combine(
        showHowToPlay,
        showRulesetSheet,
        playerRepository.observeUserPreferences(),
        tutorialRepository.observeProgress(GameId.PULI_MEKA)
    ) { howTo, rulesetSheet, prefs, tutProgress ->
        IntroMetaState(
            showHowToPlay = howTo,
            showRulesetSheet = rulesetSheet,
            isFavorite = prefs.favoriteGameIds.contains(GameId.PULI_MEKA.stableKey),
            tutorialStatus = tutProgress.status
        )
    }

    val uiState: StateFlow<PuliMekaIntroUiState> = combine(
        repository.observeRulesets(),
        selectedRulesetId,
        repository.observeActiveMatch(),
        repository.observePuliMekaStatistics(),
        metaFlow
    ) { rulesets, chosenId, activeMatch, stats, meta ->
        val selected = rulesets.firstOrNull { it.rulesetId == chosenId }
            ?: rulesets.firstOrNull()
            ?: PuliMekaRulesetCatalog.CLASSIC_3_VS_15
        PuliMekaIntroUiState(
            isLoading = false,
            selectedRuleset = selected,
            availableRulesets = rulesets,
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
        initialValue = PuliMekaIntroUiState()
    )

    fun onEvent(event: PuliMekaIntroEvent) {
        when (event) {
            is PuliMekaIntroEvent.SelectRuleset -> {
                selectedRulesetId.value = event.rulesetId
                showRulesetSheet.value = false
            }
            is PuliMekaIntroEvent.ToggleHowToPlay -> {
                showHowToPlay.value = event.show
            }
            is PuliMekaIntroEvent.ToggleRulesetSheet -> {
                showRulesetSheet.value = event.show
            }
            is PuliMekaIntroEvent.DiscardActiveMatch -> {
                viewModelScope.launch {
                    repository.deleteMatch(event.matchId)
                }
            }
            PuliMekaIntroEvent.ToggleFavorite -> {
                viewModelScope.launch {
                    playerRepository.toggleFavoriteGame(GameId.PULI_MEKA.stableKey)
                }
            }
        }
    }

    fun quickStartMatch(onMatchCreated: (String) -> Unit) {
        viewModelScope.launch {
            val ruleset = repository.getRuleset(selectedRulesetId.value)
            val profile = runCatching { playerRepository.observeActivePlayer().first() }.getOrNull()
            val matchId = "pm_${UUID.randomUUID()}"
            val initialState = engine.initializeGame(
                matchId = matchId,
                ruleset = ruleset
            )
            val assignment = PuliMekaPlayerAssignment(
                tigerPlayerName = "AI (Medium)",
                goatPlayerName = profile?.nickname?.ifBlank { "You" } ?: "You",
                tigerPlayerId = null,
                goatPlayerId = profile?.playerId,
                isPracticeMode = true,
                matchMode = PuliMekaMatchMode.HUMAN_VS_AI,
                humanRole = PuliMekaPlayer.GOAT,
                aiDifficulty = PuliMekaDifficulty.MEDIUM
            )
            repository.saveMatchSnapshot(initialState, assignment)
            onMatchCreated(matchId)
        }
    }

    private data class IntroMetaState(
        val showHowToPlay: Boolean,
        val showRulesetSheet: Boolean,
        val isFavorite: Boolean,
        val tutorialStatus: TutorialStatus
    )
}
