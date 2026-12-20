package com.example.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.monetization.SubscriptionRepository
import com.example.domain.achievements.AchievementRepository
import com.example.domain.game.GameRepository
import com.example.domain.game.TraditionalMatchRepository
import com.example.domain.game.games.pulimeka.PuliMekaMatchRepository
import com.example.domain.player.PlayerRepository
import com.example.domain.statistics.StatisticsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val gameRepository: GameRepository,
    private val playerRepository: PlayerRepository,
    private val statisticsRepository: StatisticsRepository,
    private val achievementRepository: AchievementRepository,
    private val puliMekaMatchRepository: PuliMekaMatchRepository,
    private val traditionalMatchRepository: TraditionalMatchRepository,
    subscriptionRepository: SubscriptionRepository
) : ViewModel() {

    private val refreshTrigger = MutableStateFlow(0)

    init {
        viewModelScope.launch {
            runCatching {
                gameRepository.ensureCatalogSeeded()
                playerRepository.ensureDefaultPlayerExists()
                puliMekaMatchRepository.ensureRulesetsSeeded()
            }
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<HomeUiState> = combine(
        refreshTrigger,
        playerRepository.observeActivePlayer(),
        gameRepository.observeFeaturedGame(),
        gameRepository.observeAllGames()
    ) { _, player, featured, allGames ->
        Triple(player, featured, allGames)
    }.flatMapLatest { (player, featured, allGames) ->
        combine(
            statisticsRepository.observePlayerStatistics(player.playerId),
            statisticsRepository.observeMatchHistory(player.playerId),
            achievementRepository.observeAchievementsForPlayer(player.playerId),
            puliMekaMatchRepository.observeActiveMatch(),
            traditionalMatchRepository.observeLatestActiveMatch()
        ) { stats, matches, achievements, activePuliMeka, activeTraditional ->
            val unlocked = achievements.count { it.isUnlocked }
            val nextMilestone = achievements
                .filter { !it.isUnlocked }
                .maxByOrNull { it.progressFraction }
                ?: achievements.firstOrNull { it.isUnlocked }

            HomeUiState(
                isLoading = false,
                playerProfile = player,
                featuredGame = featured,
                popularGames = allGames,
                recentMatches = matches.take(3),
                activePuliMekaMatch = activePuliMeka,
                activeTraditionalMatch = activeTraditional,
                statistics = stats,
                unlockedAchievementCount = unlocked,
                totalAchievementCount = achievements.size.coerceAtLeast(22),
                nextAchievement = nextMilestone,
                membershipPlans = subscriptionRepository.getAvailablePlans()
            )
        }
    }.catch { throwable ->
        emit(
            HomeUiState(
                isLoading = false,
                errorMessage = throwable.message ?: "Unable to load DesiAata home data."
            )
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HomeUiState(isLoading = true)
    )

    fun onEvent(event: HomeUiEvent) {
        when (event) {
            HomeUiEvent.RetryLoad -> {
                viewModelScope.launch {
                    gameRepository.ensureCatalogSeeded()
                    playerRepository.ensureDefaultPlayerExists()
                    refreshTrigger.value += 1
                }
            }
        }
    }
}
