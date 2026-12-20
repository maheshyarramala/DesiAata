package com.example.feature.pulimeka.setup

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.model.PlayerProfile
import com.example.domain.game.games.pulimeka.PuliMekaEngine
import com.example.domain.game.games.pulimeka.PuliMekaMatchMode
import com.example.domain.game.games.pulimeka.PuliMekaMatchRepository
import com.example.domain.game.games.pulimeka.PuliMekaPlayer
import com.example.domain.game.games.pulimeka.PuliMekaPlayerAssignment
import com.example.domain.game.games.pulimeka.PuliMekaRuleset
import com.example.domain.game.games.pulimeka.PuliMekaRulesetCatalog
import com.example.domain.game.games.pulimeka.ai.PuliMekaDifficulty
import com.example.domain.player.PlayerRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

data class PuliMekaSetupUiState(
    val matchMode: PuliMekaMatchMode = PuliMekaMatchMode.HUMAN_VS_HUMAN,
    val selectedDifficulty: PuliMekaDifficulty = PuliMekaDifficulty.MEDIUM,
    val availableProfiles: List<PlayerProfile> = emptyList(),
    val playerOneProfileId: String? = null,
    val playerTwoProfileId: String? = null,
    val playerOneName: String = "Player 1",
    val playerTwoName: String = "Player 2",
    val playerOneRole: PuliMekaPlayer = PuliMekaPlayer.GOAT,
    val selectedRulesetId: String = PuliMekaRulesetCatalog.CLASSIC_3_VS_15.rulesetId,
    val availableRulesets: List<PuliMekaRuleset> = PuliMekaRulesetCatalog.ALL_RULESETS,
    val isPracticeMode: Boolean = false,
    val soundEnabled: Boolean = true,
    val isStarting: Boolean = false
) {
    val isAiMode: Boolean
        get() = matchMode == PuliMekaMatchMode.HUMAN_VS_AI

    val playerTwoRole: PuliMekaPlayer
        get() = playerOneRole.opponent()

    val aiOpponentDisplayName: String
        get() = "DesiAata AI (${selectedDifficulty.displayName})"

    val resolvedPlayerOneName: String
        get() = playerOneName.trim().ifBlank { "Player 1" }

    val resolvedOpponentName: String
        get() = if (isAiMode) aiOpponentDisplayName else playerTwoName.trim().ifBlank { "Player 2" }

    val tigerPlayerName: String
        get() = if (playerOneRole == PuliMekaPlayer.TIGER) resolvedPlayerOneName else resolvedOpponentName

    val goatPlayerName: String
        get() = if (playerOneRole == PuliMekaPlayer.GOAT) resolvedPlayerOneName else resolvedOpponentName

    val tigerPlayerId: String?
        get() = if (playerOneRole == PuliMekaPlayer.TIGER) {
            playerOneProfileId
        } else if (!isAiMode) {
            playerTwoProfileId
        } else null

    val goatPlayerId: String?
        get() = if (playerOneRole == PuliMekaPlayer.GOAT) {
            playerOneProfileId
        } else if (!isAiMode) {
            playerTwoProfileId
        } else null
}

sealed interface PuliMekaSetupEvent {
    data class MatchModeSelected(val mode: PuliMekaMatchMode) : PuliMekaSetupEvent
    data class DifficultySelected(val difficulty: PuliMekaDifficulty) : PuliMekaSetupEvent
    data class HumanRoleSelected(val role: PuliMekaPlayer) : PuliMekaSetupEvent
    data class PlayerOneNameChanged(val name: String) : PuliMekaSetupEvent
    data class PlayerTwoNameChanged(val name: String) : PuliMekaSetupEvent
    data class PlayerOneProfileSelected(val profile: PlayerProfile?) : PuliMekaSetupEvent
    data class PlayerTwoProfileSelected(val profile: PlayerProfile?) : PuliMekaSetupEvent
    data object SwapRoles : PuliMekaSetupEvent
    data class RulesetSelected(val rulesetId: String) : PuliMekaSetupEvent
    data class PracticeModeToggled(val enabled: Boolean) : PuliMekaSetupEvent
    data class SoundToggled(val enabled: Boolean) : PuliMekaSetupEvent
}

@HiltViewModel
class PuliMekaSetupViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val engine: PuliMekaEngine,
    private val matchRepository: PuliMekaMatchRepository,
    private val playerRepository: PlayerRepository
) : ViewModel() {

    private val initialRulesetId: String =
        savedStateHandle.get<String>("rulesetId") ?: PuliMekaRulesetCatalog.CLASSIC_3_VS_15.rulesetId

    private val _uiState = MutableStateFlow(
        PuliMekaSetupUiState(selectedRulesetId = initialRulesetId)
    )
    val uiState: StateFlow<PuliMekaSetupUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            runCatching {
                matchRepository.ensureRulesetsSeeded()
                playerRepository.ensureDefaultPlayerExists()
                val profile = playerRepository.observeActivePlayer().first()
                val allProfiles = playerRepository.observeAllProfiles().first()
                val prefs = playerRepository.observeUserPreferences().first()
                val rulesets = matchRepository.observeRulesets().first()
                _uiState.update { state ->
                    state.copy(
                        availableProfiles = allProfiles,
                        playerOneProfileId = profile.playerId,
                        playerOneName = profile.nickname.ifBlank { "Player 1" },
                        availableRulesets = rulesets,
                        soundEnabled = prefs.soundEnabled
                    )
                }
            }
        }
    }

    fun onEvent(event: PuliMekaSetupEvent) {
        when (event) {
            is PuliMekaSetupEvent.MatchModeSelected -> {
                _uiState.update { it.copy(matchMode = event.mode) }
            }
            is PuliMekaSetupEvent.DifficultySelected -> {
                _uiState.update { it.copy(selectedDifficulty = event.difficulty) }
            }
            is PuliMekaSetupEvent.HumanRoleSelected -> {
                _uiState.update { it.copy(playerOneRole = event.role) }
            }
            is PuliMekaSetupEvent.PlayerOneNameChanged -> {
                _uiState.update { it.copy(playerOneName = event.name.take(24)) }
            }
            is PuliMekaSetupEvent.PlayerTwoNameChanged -> {
                _uiState.update { it.copy(playerTwoName = event.name.take(24)) }
            }
            is PuliMekaSetupEvent.PlayerOneProfileSelected -> {
                _uiState.update {
                    it.copy(
                        playerOneProfileId = event.profile?.playerId,
                        playerOneName = event.profile?.nickname ?: "Guest 1"
                    )
                }
            }
            is PuliMekaSetupEvent.PlayerTwoProfileSelected -> {
                _uiState.update {
                    it.copy(
                        playerTwoProfileId = event.profile?.playerId,
                        playerTwoName = event.profile?.nickname ?: "Guest 2"
                    )
                }
            }
            PuliMekaSetupEvent.SwapRoles -> {
                _uiState.update { it.copy(playerOneRole = it.playerOneRole.opponent()) }
            }
            is PuliMekaSetupEvent.RulesetSelected -> {
                _uiState.update { it.copy(selectedRulesetId = event.rulesetId) }
            }
            is PuliMekaSetupEvent.PracticeModeToggled -> {
                _uiState.update { it.copy(isPracticeMode = event.enabled) }
            }
            is PuliMekaSetupEvent.SoundToggled -> {
                _uiState.update { it.copy(soundEnabled = event.enabled) }
                viewModelScope.launch {
                    playerRepository.updateSoundEnabled(event.enabled)
                }
            }
        }
    }

    fun startMatch(onMatchCreated: (String) -> Unit) {
        val snapshot = _uiState.value
        if (snapshot.isStarting) return
        _uiState.update { it.copy(isStarting = true) }

        viewModelScope.launch {
            val ruleset = matchRepository.getRuleset(snapshot.selectedRulesetId)
            val matchId = "pm_${UUID.randomUUID()}"
            val initialState = engine.initializeGame(
                matchId = matchId,
                ruleset = ruleset
            )
            val assignment = PuliMekaPlayerAssignment(
                tigerPlayerName = snapshot.tigerPlayerName,
                goatPlayerName = snapshot.goatPlayerName,
                tigerPlayerId = snapshot.tigerPlayerId,
                goatPlayerId = snapshot.goatPlayerId,
                isPracticeMode = snapshot.isPracticeMode,
                matchMode = snapshot.matchMode,
                humanRole = snapshot.playerOneRole,
                aiDifficulty = if (snapshot.isAiMode) snapshot.selectedDifficulty else null
            )
            matchRepository.saveMatchSnapshot(initialState, assignment)
            _uiState.update { it.copy(isStarting = false) }
            onMatchCreated(matchId)
        }
    }
}
