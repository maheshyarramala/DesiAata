package com.example.feature.traditional.setup

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.model.GameId
import com.example.core.model.MatchMode
import com.example.core.model.PlayerProfile
import com.example.domain.ai.AIDifficulty
import com.example.domain.game.GameRepository
import com.example.domain.game.TraditionalMatchRepository
import com.example.domain.game.engine.RulesetSpec
import com.example.domain.game.engine.TraditionalColorToken
import com.example.domain.game.engine.TraditionalMatchConfig
import com.example.domain.game.engine.TraditionalPlayerConfig
import com.example.domain.player.PlayerRepository
import com.example.feature.traditional.TraditionalGameSessionController
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

data class SetupPlayerDraft(
    val seatIndex: Int,
    val name: String,
    val colorToken: TraditionalColorToken,
    val isAi: Boolean = false,
    val playerId: String? = null
)

data class TraditionalSetupUiState(
    val gameId: GameId = GameId.CHOWKA_BARA,
    val gameDisplayName: String = "",
    val matchMode: MatchMode = MatchMode.HUMAN_VS_HUMAN,
    val selectedDifficulty: AIDifficulty = AIDifficulty.MEDIUM,
    val isChanceBasedOpponentOnly: Boolean = false,
    val supportedPlayerCounts: List<Int> = listOf(2),
    val selectedPlayerCount: Int = 2,
    val availableProfiles: List<PlayerProfile> = emptyList(),
    val playerDrafts: List<SetupPlayerDraft> = emptyList(),
    val availableRulesets: List<RulesetSpec> = emptyList(),
    val selectedRulesetId: String = "",
    val isPracticeMode: Boolean = false,
    val soundEnabled: Boolean = true,
    val isStarting: Boolean = false
) {
    val isAiMode: Boolean
        get() = matchMode == MatchMode.HUMAN_VS_AI

    val isTeamsModeActive: Boolean
        get() = gameId == GameId.PACHISI &&
            selectedRulesetId == "pachisi_royal_teams" &&
            selectedPlayerCount == 4
}

sealed interface TraditionalSetupEvent {
    data class MatchModeSelected(val mode: MatchMode) : TraditionalSetupEvent
    data class DifficultySelected(val difficulty: AIDifficulty) : TraditionalSetupEvent
    data class PlayerCountSelected(val count: Int) : TraditionalSetupEvent
    data class PlayerNameChanged(val seatIndex: Int, val name: String) : TraditionalSetupEvent
    data class ProfileAssignedToSeat(val seatIndex: Int, val profile: PlayerProfile?) : TraditionalSetupEvent
    data class PlayerColorSelected(val seatIndex: Int, val color: TraditionalColorToken) : TraditionalSetupEvent
    data class RulesetSelected(val rulesetId: String) : TraditionalSetupEvent
    data class PracticeModeToggled(val enabled: Boolean) : TraditionalSetupEvent
    data class SoundToggled(val enabled: Boolean) : TraditionalSetupEvent
}

@HiltViewModel
class TraditionalSetupViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val gameRepository: GameRepository,
    private val matchRepository: TraditionalMatchRepository,
    private val playerRepository: PlayerRepository,
    private val sessionController: TraditionalGameSessionController
) : ViewModel() {

    private val gameIdKey: String = checkNotNull(savedStateHandle["gameId"])
    private val gameId: GameId = GameId.fromKey(gameIdKey) ?: GameId.CHOWKA_BARA
    private val requestedRulesetId: String? = savedStateHandle["rulesetId"]

    private val supportedCounts: List<Int> = sessionController.supportsPlayerCount(gameId)
    private val availableRulesets: List<RulesetSpec> = sessionController.getAvailableRulesets(gameId)
    private val initialRulesetId: String = availableRulesets
        .firstOrNull { it.rulesetId == requestedRulesetId }?.rulesetId
        ?: availableRulesets.firstOrNull()?.rulesetId.orEmpty()

    private val defaultColors = listOf(
        TraditionalColorToken.AMBER_GOLD,
        TraditionalColorToken.TERRACOTTA,
        TraditionalColorToken.EMERALD,
        TraditionalColorToken.INDIGO
    )

    private val _uiState = MutableStateFlow(
        TraditionalSetupUiState(
            gameId = gameId,
            gameDisplayName = gameId.stableKey.replace("_", " "),
            isChanceBasedOpponentOnly = gameId == GameId.SNAKES_AND_LADDERS,
            supportedPlayerCounts = supportedCounts,
            selectedPlayerCount = supportedCounts.first(),
            playerDrafts = buildDefaultDrafts(
                playerOneName = "Player 1",
                playerOneId = null,
                matchMode = MatchMode.HUMAN_VS_HUMAN,
                difficulty = AIDifficulty.MEDIUM
            ),
            availableRulesets = availableRulesets,
            selectedRulesetId = initialRulesetId
        )
    )
    val uiState: StateFlow<TraditionalSetupUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            runCatching {
                gameRepository.ensureCatalogSeeded()
                playerRepository.ensureDefaultPlayerExists()
                val game = gameRepository.observeGame(gameId).first()
                val activeProfile = playerRepository.observeActivePlayer().first()
                val allProfiles = playerRepository.observeAllProfiles().first()
                val prefs = playerRepository.observeUserPreferences().first()
                _uiState.update { state ->
                    val updatedDrafts = state.playerDrafts.map { draft ->
                        if (draft.seatIndex == 0) {
                            draft.copy(
                                name = activeProfile.nickname.ifBlank { "Player 1" },
                                playerId = activeProfile.playerId,
                                colorToken = resolvePreferredToken(activeProfile.preferredColorToken, draft.colorToken)
                            )
                        } else {
                            draft
                        }
                    }
                    state.copy(
                        gameDisplayName = game?.displayName ?: state.gameDisplayName,
                        availableProfiles = allProfiles,
                        playerDrafts = updatedDrafts,
                        soundEnabled = prefs.soundEnabled
                    )
                }
            }
        }
    }

    private fun resolvePreferredToken(tokenKey: String?, fallback: TraditionalColorToken): TraditionalColorToken =
        TraditionalColorToken.entries.firstOrNull { it.name == tokenKey } ?: fallback

    private fun buildDefaultDrafts(
        playerOneName: String,
        playerOneId: String?,
        matchMode: MatchMode,
        difficulty: AIDifficulty
    ): List<SetupPlayerDraft> =
        (0 until 4).map { seat ->
            val aiSeat = matchMode == MatchMode.HUMAN_VS_AI && seat > 0
            SetupPlayerDraft(
                seatIndex = seat,
                name = when {
                    seat == 0 -> playerOneName
                    aiSeat -> aiSeatLabel(seat, difficulty)
                    else -> "Player ${seat + 1}"
                },
                colorToken = defaultColors[seat],
                isAi = aiSeat,
                playerId = if (seat == 0) playerOneId else null
            )
        }

    private fun aiSeatLabel(seat: Int, difficulty: AIDifficulty): String =
        if (gameId == GameId.SNAKES_AND_LADDERS) {
            if (seat == 1) "Auto Bot" else "Auto Bot $seat"
        } else {
            val prefix = if (seat == 1) "DesiAata AI" else "AI $seat"
            "$prefix (${difficulty.displayName})"
        }

    fun onEvent(event: TraditionalSetupEvent) {
        when (event) {
            is TraditionalSetupEvent.MatchModeSelected -> {
                _uiState.update { state ->
                    val nextDrafts = state.playerDrafts.map { draft ->
                        val aiSeat = event.mode == MatchMode.HUMAN_VS_AI && draft.seatIndex > 0
                        val nextName = when {
                            draft.seatIndex == 0 -> draft.name
                            aiSeat -> aiSeatLabel(draft.seatIndex, state.selectedDifficulty)
                            draft.isAi -> "Player ${draft.seatIndex + 1}"
                            else -> draft.name
                        }
                        draft.copy(
                            isAi = aiSeat,
                            name = nextName,
                            playerId = if (aiSeat) null else draft.playerId
                        )
                    }
                    state.copy(
                        matchMode = event.mode,
                        playerDrafts = nextDrafts
                    )
                }
            }

            is TraditionalSetupEvent.DifficultySelected -> {
                _uiState.update { state ->
                    val nextDrafts = state.playerDrafts.map { draft ->
                        if (draft.isAi) {
                            draft.copy(name = aiSeatLabel(draft.seatIndex, event.difficulty))
                        } else {
                            draft
                        }
                    }
                    state.copy(
                        selectedDifficulty = event.difficulty,
                        playerDrafts = nextDrafts
                    )
                }
            }

            is TraditionalSetupEvent.PlayerCountSelected -> {
                if (event.count in _uiState.value.supportedPlayerCounts) {
                    _uiState.update { it.copy(selectedPlayerCount = event.count) }
                }
            }

            is TraditionalSetupEvent.PlayerNameChanged -> {
                _uiState.update { state ->
                    state.copy(
                        playerDrafts = state.playerDrafts.map { draft ->
                            if (draft.seatIndex == event.seatIndex && !draft.isAi) {
                                draft.copy(name = event.name.take(24))
                            } else {
                                draft
                            }
                        }
                    )
                }
            }

            is TraditionalSetupEvent.ProfileAssignedToSeat -> {
                _uiState.update { state ->
                    state.copy(
                        playerDrafts = state.playerDrafts.map { draft ->
                            if (draft.seatIndex == event.seatIndex && !draft.isAi) {
                                val profile = event.profile
                                if (profile != null) {
                                    draft.copy(
                                        name = profile.nickname,
                                        playerId = profile.playerId
                                    )
                                } else {
                                    draft.copy(
                                        name = "Guest ${draft.seatIndex + 1}",
                                        playerId = null
                                    )
                                }
                            } else {
                                draft
                            }
                        }
                    )
                }
            }

            is TraditionalSetupEvent.PlayerColorSelected -> {
                _uiState.update { state ->
                    val currentOwnerColor = state.playerDrafts
                        .firstOrNull { it.seatIndex == event.seatIndex }?.colorToken
                        ?: event.color
                    state.copy(
                        playerDrafts = state.playerDrafts.map { draft ->
                            when {
                                draft.seatIndex == event.seatIndex -> draft.copy(colorToken = event.color)
                                draft.colorToken == event.color -> draft.copy(colorToken = currentOwnerColor)
                                else -> draft
                            }
                        }
                    )
                }
            }

            is TraditionalSetupEvent.RulesetSelected -> {
                _uiState.update { it.copy(selectedRulesetId = event.rulesetId) }
            }

            is TraditionalSetupEvent.PracticeModeToggled -> {
                _uiState.update { it.copy(isPracticeMode = event.enabled) }
            }

            is TraditionalSetupEvent.SoundToggled -> {
                _uiState.update { it.copy(soundEnabled = event.enabled) }
                viewModelScope.launch {
                    playerRepository.updateSoundEnabled(event.enabled)
                }
            }
        }
    }

    fun startMatch(onMatchStarted: (gameIdKey: String, matchId: String) -> Unit) {
        val current = _uiState.value
        if (current.isStarting) return
        _uiState.update { it.copy(isStarting = true) }

        viewModelScope.launch {
            val activeCount = current.selectedPlayerCount
            val teamsActive = current.isTeamsModeActive
            val players = current.playerDrafts.take(activeCount).map { draft ->
                TraditionalPlayerConfig(
                    seatIndex = draft.seatIndex,
                    displayName = draft.name.trim().ifBlank { "Player ${draft.seatIndex + 1}" },
                    colorToken = draft.colorToken,
                    teamIndex = if (teamsActive) draft.seatIndex % 2 else null,
                    isAi = draft.isAi,
                    playerId = if (draft.isAi) null else draft.playerId
                )
            }
            val effectiveDifficulty = if (current.isAiMode) {
                if (current.isChanceBasedOpponentOnly) AIDifficulty.MEDIUM.name else current.selectedDifficulty.name
            } else {
                null
            }
            val matchConfig = TraditionalMatchConfig(
                isPracticeMode = current.isPracticeMode,
                players = players,
                matchMode = current.matchMode,
                aiDifficulty = effectiveDifficulty
            )
            val matchId = "${current.gameId.stableKey.lowercase()}_${UUID.randomUUID()}"
            val initialSnapshot = sessionController.initializeSession(
                gameId = current.gameId,
                matchId = matchId,
                rulesetId = current.selectedRulesetId,
                matchConfig = matchConfig
            )
            matchRepository.saveMatchSnapshot(
                sessionController.toSavedMatch(
                    snapshot = initialSnapshot,
                    moves = emptyList(),
                    isPaused = false
                )
            )
            _uiState.update { it.copy(isStarting = false) }
            onMatchStarted(current.gameId.stableKey, matchId)
        }
    }
}
