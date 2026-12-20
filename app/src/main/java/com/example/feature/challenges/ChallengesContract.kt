package com.example.feature.challenges

import com.example.core.model.GameId
import com.example.domain.challenge.ChallengeInstance
import com.example.domain.challenge.ChallengePeriod
import com.example.domain.challenge.ChallengeReward

data class ChallengesUiState(
    val isLoading: Boolean = true,
    val playerId: String = "",
    val playerName: String = "",
    val selectedPeriod: ChallengePeriod? = null,
    val dailyChallenges: List<ChallengeInstance> = emptyList(),
    val weeklyChallenges: List<ChallengeInstance> = emptyList(),
    val specialChallenges: List<ChallengeInstance> = emptyList(),
    val claimedRewards: List<ChallengeReward> = emptyList(),
    val totalChallengePoints: Int = 0,
    val activeTournamentCount: Int = 0,
    val statusMessage: String? = null,
    val errorMessage: String? = null
)

sealed interface ChallengesUiEvent {
    data object Refresh : ChallengesUiEvent
    data class SelectPeriodFilter(val period: ChallengePeriod?) : ChallengesUiEvent
    data class ClaimReward(val challengeId: String) : ChallengesUiEvent
    data object DismissMessage : ChallengesUiEvent
}

fun ChallengeInstance.recommendedGameId(): GameId = gameId ?: GameId.PULI_MEKA
