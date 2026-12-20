package com.example.feature.tournaments

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.model.GameDefinition
import com.example.core.model.GameId
import com.example.core.model.PlayerAvatar
import com.example.core.model.PlayerProfile
import com.example.domain.ai.AIDifficulty
import com.example.domain.game.GameRepository
import com.example.domain.game.engine.RulesetSpec
import com.example.domain.player.PlayerRepository
import com.example.domain.tournament.ParticipantType
import com.example.domain.tournament.TournamentConfiguration
import com.example.domain.tournament.TournamentEngine
import com.example.domain.tournament.TournamentFormat
import com.example.domain.tournament.TournamentParticipantInput
import com.example.domain.tournament.TournamentRepository
import com.example.domain.tournament.TournamentValidationResult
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

data class CreateTournamentUiState(
    val name: String = "DesiAata Local Cup",
    val availableGames: List<GameDefinition> = emptyList(),
    val selectedGameId: GameId = GameId.PULI_MEKA,
    val availableRulesets: List<RulesetSpec> = emptyList(),
    val selectedRulesetId: String = "classic_3_vs_15",
    val selectedFormat: TournamentFormat = TournamentFormat.SINGLE_ELIMINATION,
    val aiDifficulty: AIDifficulty = AIDifficulty.MEDIUM,
    val leagueLegs: Int = 2,
    val grandFinalResetEnabled: Boolean = true,
    val durationLabel: String = "Flexible Offline",
    val availableProfiles: List<PlayerProfile> = emptyList(),
    val participants: List<TournamentParticipantInput> = emptyList(),
    val validationErrors: List<String> = emptyList(),
    val isCreating: Boolean = false
) {
    val supportsVerifiedAi: Boolean
        get() = TournamentEngine.supportsVerifiedAi(selectedGameId)
}

@HiltViewModel
class CreateTournamentViewModel @Inject constructor(
    private val tournamentRepository: TournamentRepository,
    private val tournamentEngine: TournamentEngine,
    private val gameRepository: GameRepository,
    private val playerRepository: PlayerRepository,
    private val sessionController: TraditionalGameSessionController
) : ViewModel() {

    private val _uiState = MutableStateFlow(CreateTournamentUiState())
    val uiState: StateFlow<CreateTournamentUiState> = _uiState.asStateFlow()

    private val colorTokens = listOf("AMBER_GOLD", "PEACOCK_TEAL", "TERRACOTTA", "LOTUS_ROSE", "ROYAL_INDIGO", "EMERALD_JADE")

    init {
        viewModelScope.launch {
            gameRepository.ensureCatalogSeeded()
            playerRepository.ensureDefaultPlayerExists()
            val games = gameRepository.observeAllGames().first()
            val profiles = playerRepository.observeAllProfiles().first()
            val active = playerRepository.observeActivePlayer().first()

            val initialParticipants = buildList {
                add(
                    TournamentParticipantInput(
                        participantId = "p_${UUID.randomUUID()}",
                        displayName = active.nickname,
                        type = ParticipantType.LOCAL_PROFILE,
                        playerId = active.playerId,
                        avatar = active.avatar,
                        colorToken = active.preferredColorToken
                    )
                )
                profiles.filter { it.playerId != active.playerId }.take(3).forEachIndexed { idx, profile ->
                    add(
                        TournamentParticipantInput(
                            participantId = "p_${UUID.randomUUID()}",
                            displayName = profile.nickname,
                            type = ParticipantType.LOCAL_PROFILE,
                            playerId = profile.playerId,
                            avatar = profile.avatar,
                            colorToken = colorTokens[(idx + 1) % colorTokens.size]
                        )
                    )
                }
                if (size < 4) {
                    var guestNum = 1
                    while (size < 4) {
                        add(
                            TournamentParticipantInput(
                                participantId = "p_${UUID.randomUUID()}",
                                displayName = "Guest $guestNum",
                                type = ParticipantType.GUEST,
                                avatar = PlayerAvatar.entries[(guestNum) % PlayerAvatar.entries.size],
                                colorToken = colorTokens[guestNum % colorTokens.size]
                            )
                        )
                        guestNum++
                    }
                }
            }

            _uiState.update {
                it.copy(
                    availableGames = games,
                    availableProfiles = profiles,
                    participants = initialParticipants,
                    selectedRulesetId = defaultRulesetId(GameId.PULI_MEKA)
                )
            }
        }
    }

    fun updateName(value: String) {
        _uiState.update { it.copy(name = value.take(40), validationErrors = emptyList()) }
    }

    fun selectGame(gameId: GameId) {
        val rulesets = if (gameId == GameId.PULI_MEKA) emptyList() else sessionController.getAvailableRulesets(gameId)
        val rulesetId = if (gameId == GameId.PULI_MEKA) "classic_3_vs_15" else rulesets.firstOrNull()?.rulesetId.orEmpty()
        _uiState.update { state ->
            val sanitizedParticipants = if (!TournamentEngine.supportsVerifiedAi(gameId)) {
                state.participants.filter { it.type != ParticipantType.VERIFIED_AI }
            } else state.participants
            state.copy(
                selectedGameId = gameId,
                availableRulesets = rulesets,
                selectedRulesetId = rulesetId,
                participants = sanitizedParticipants,
                validationErrors = emptyList()
            )
        }
    }

    fun selectRuleset(rulesetId: String) {
        _uiState.update { it.copy(selectedRulesetId = rulesetId) }
    }

    fun selectFormat(format: TournamentFormat) {
        _uiState.update { it.copy(selectedFormat = format, validationErrors = emptyList()) }
    }

    fun selectAiDifficulty(difficulty: AIDifficulty) {
        _uiState.update { state ->
            state.copy(
                aiDifficulty = difficulty,
                participants = state.participants.map { p ->
                    if (p.type == ParticipantType.VERIFIED_AI) {
                        p.copy(aiDifficulty = difficulty, displayName = "AI ${difficulty.displayName}")
                    } else p
                }
            )
        }
    }

    fun selectLeagueLegs(legs: Int) {
        _uiState.update { it.copy(leagueLegs = legs.coerceIn(1, 3)) }
    }

    fun toggleGrandFinalReset(enabled: Boolean) {
        _uiState.update { it.copy(grandFinalResetEnabled = enabled) }
    }

    fun updateDurationLabel(label: String) {
        _uiState.update { it.copy(durationLabel = label.take(28)) }
    }

    fun addGuest() {
        _uiState.update { state ->
            if (state.participants.size >= state.selectedFormat.maxParticipants) return@update state
            val num = state.participants.count { it.type == ParticipantType.GUEST } + 1
            state.copy(
                participants = state.participants + TournamentParticipantInput(
                    participantId = "p_${UUID.randomUUID()}",
                    displayName = "Guest $num",
                    type = ParticipantType.GUEST,
                    avatar = PlayerAvatar.entries[state.participants.size % PlayerAvatar.entries.size],
                    colorToken = colorTokens[state.participants.size % colorTokens.size]
                ),
                validationErrors = emptyList()
            )
        }
    }

    fun addAiOpponent() {
        _uiState.update { state ->
            if (!state.supportsVerifiedAi || state.participants.size >= state.selectedFormat.maxParticipants) {
                return@update state
            }
            val num = state.participants.count { it.type == ParticipantType.VERIFIED_AI } + 1
            state.copy(
                participants = state.participants + TournamentParticipantInput(
                    participantId = "p_${UUID.randomUUID()}",
                    displayName = if (num == 1) "AI ${state.aiDifficulty.displayName}" else "AI ${state.aiDifficulty.displayName} #$num",
                    type = ParticipantType.VERIFIED_AI,
                    avatar = PlayerAvatar.CHAKRA_SHIELD,
                    colorToken = colorTokens[state.participants.size % colorTokens.size],
                    aiDifficulty = state.aiDifficulty
                ),
                validationErrors = emptyList()
            )
        }
    }

    fun addLocalProfile(profile: PlayerProfile) {
        _uiState.update { state ->
            if (state.participants.any { it.playerId == profile.playerId }) return@update state
            if (state.participants.size >= state.selectedFormat.maxParticipants) return@update state
            state.copy(
                participants = state.participants + TournamentParticipantInput(
                    participantId = "p_${UUID.randomUUID()}",
                    displayName = profile.nickname,
                    type = ParticipantType.LOCAL_PROFILE,
                    playerId = profile.playerId,
                    avatar = profile.avatar,
                    colorToken = profile.preferredColorToken
                ),
                validationErrors = emptyList()
            )
        }
    }

    fun removeParticipant(participantId: String) {
        _uiState.update { state ->
            state.copy(
                participants = state.participants.filterNot { it.participantId == participantId },
                validationErrors = emptyList()
            )
        }
    }

    fun create(onCreated: (String) -> Unit) {
        val state = _uiState.value
        if (state.isCreating) return
        val config = TournamentConfiguration(
            tournamentId = "cup_${UUID.randomUUID()}",
            name = state.name,
            gameId = state.selectedGameId,
            format = state.selectedFormat,
            rulesetId = state.selectedRulesetId.ifBlank { defaultRulesetId(state.selectedGameId) },
            aiDifficulty = if (state.participants.any { it.type == ParticipantType.VERIFIED_AI }) state.aiDifficulty else null,
            participants = state.participants,
            leagueLegs = state.leagueLegs,
            grandFinalResetEnabled = state.grandFinalResetEnabled,
            durationLabel = state.durationLabel.takeIf { it.isNotBlank() }
        )
        when (val validation = tournamentEngine.validate(config)) {
            is TournamentValidationResult.Invalid -> {
                _uiState.update { it.copy(validationErrors = validation.errors) }
                return
            }
            TournamentValidationResult.Valid -> Unit
        }
        _uiState.update { it.copy(isCreating = true, validationErrors = emptyList()) }
        viewModelScope.launch {
            val res = tournamentRepository.createTournament(config)
            res.fold(
                onSuccess = { snap ->
                    _uiState.update { it.copy(isCreating = false) }
                    onCreated(snap.metadata.tournamentId)
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isCreating = false,
                            validationErrors = listOf(err.message ?: "Unable to create tournament.")
                        )
                    }
                }
            )
        }
    }

    private fun defaultRulesetId(gameId: GameId): String =
        if (gameId == GameId.PULI_MEKA) "classic_3_vs_15"
        else sessionController.getAvailableRulesets(gameId).firstOrNull()?.rulesetId.orEmpty()
}
