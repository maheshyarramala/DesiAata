package com.example.feature.challenges

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.domain.challenge.ChallengePeriod
import com.example.domain.challenge.ChallengeRepository
import com.example.domain.player.PlayerRepository
import com.example.domain.tournament.TournamentRepository
import com.example.domain.tournament.TournamentStatus
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ChallengesViewModel @Inject constructor(
    private val playerRepository: PlayerRepository,
    private val challengeRepository: ChallengeRepository,
    private val tournamentRepository: TournamentRepository
) : ViewModel() {

    private val selectedPeriod = MutableStateFlow<ChallengePeriod?>(null)
    private val refreshTick = MutableStateFlow(0)
    private val statusMessage = MutableStateFlow<String?>(null)
    private val errorMessage = MutableStateFlow<String?>(null)

    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<ChallengesUiState> = combine(
        playerRepository.observeActivePlayer(),
        refreshTick
    ) { player, _ -> player }
        .onEach { player ->
            challengeRepository.ensureAndRefreshChallenges(player.playerId)
        }
        .flatMapLatest { player ->
            combine(
                challengeRepository.observeChallengesForPlayer(player.playerId),
                challengeRepository.observeRewardsForPlayer(player.playerId),
                tournamentRepository.observeAllTournaments(),
                selectedPeriod,
                statusMessage,
                errorMessage
            ) { values ->
                @Suppress("UNCHECKED_CAST")
                val challenges = values[0] as List<com.example.domain.challenge.ChallengeInstance>
                @Suppress("UNCHECKED_CAST")
                val rewards = values[1] as List<com.example.domain.challenge.ChallengeReward>
                @Suppress("UNCHECKED_CAST")
                val tournaments = values[2] as List<com.example.domain.tournament.TournamentMetadata>
                val period = values[3] as ChallengePeriod?
                val status = values[4] as String?
                val error = values[5] as String?

                val activeTournaments = tournaments.count { it.status != TournamentStatus.COMPLETED }
                ChallengesUiState(
                    isLoading = false,
                    playerId = player.playerId,
                    playerName = player.nickname,
                    selectedPeriod = period,
                    dailyChallenges = challenges.filter { it.period == ChallengePeriod.DAILY },
                    weeklyChallenges = challenges.filter { it.period == ChallengePeriod.WEEKLY },
                    specialChallenges = challenges.filter { it.period == ChallengePeriod.SPECIAL },
                    claimedRewards = rewards,
                    totalChallengePoints = rewards.sumOf { it.pointsAwarded },
                    activeTournamentCount = activeTournaments,
                    statusMessage = status,
                    errorMessage = error
                )
            }
        }
        .catch { throwable ->
            emit(
                ChallengesUiState(
                    isLoading = false,
                    errorMessage = throwable.message ?: "Unable to load challenges."
                )
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = ChallengesUiState(isLoading = true)
        )

    fun onEvent(event: ChallengesUiEvent) {
        when (event) {
            ChallengesUiEvent.Refresh -> {
                errorMessage.value = null
                refreshTick.value += 1
            }
            is ChallengesUiEvent.SelectPeriodFilter -> {
                selectedPeriod.value = event.period
            }
            is ChallengesUiEvent.ClaimReward -> {
                val playerId = uiState.value.playerId
                if (playerId.isBlank()) return
                viewModelScope.launch {
                    val result = challengeRepository.claimReward(playerId, event.challengeId)
                    result.onSuccess { reward ->
                        errorMessage.value = null
                        statusMessage.value = "Claimed ${reward.rewardLabel} (+${reward.pointsAwarded} pts)"
                    }.onFailure { err ->
                        statusMessage.value = null
                        errorMessage.value = err.message ?: "Could not claim challenge reward."
                    }
                }
            }
            ChallengesUiEvent.DismissMessage -> {
                statusMessage.value = null
                errorMessage.value = null
            }
        }
    }
}
