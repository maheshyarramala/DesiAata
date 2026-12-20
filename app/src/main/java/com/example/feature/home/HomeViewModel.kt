package com.example.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.monetization.SubscriptionRepository
import com.example.data.ads.AdsManager
import com.example.domain.achievements.AchievementRepository
import com.example.domain.ads.AdPlacement
import com.example.domain.game.GameRepository
import com.example.domain.game.TraditionalMatchRepository
import com.example.domain.game.games.pulimeka.PuliMekaMatchRepository
import com.example.domain.monetization.PlayEntitlementRepository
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
    subscriptionRepository: SubscriptionRepository,
    entitlementRepository: PlayEntitlementRepository,
    adsManager: AdsManager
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
            combine(
                statisticsRepository.observePlayerStatistics(player.playerId),
                statisticsRepository.observeMatchHistory(player.playerId),
                achievementRepository.observeAchievementsForPlayer(player.playerId)
            ) { stats, matches, achievements -> Triple(stats, matches, achievements) },
            combine(
                puliMekaMatchRepository.observeActiveMatch(),
                traditionalMatchRepository.observeLatestActiveMatch()
            ) { activePm, activeTrad -> activePm to activeTrad },
            combine(
                entitlementRepository.entitlement,
                adsManager.consentState
            ) { ent, consent -> ent to consent }
        ) { (stats, matches, achievements), (activePuliMeka, activeTraditional), (entitlement, _) ->
            val unlocked = achievements.count { it.isUnlocked }
            val nextMilestone = achievements
                .filter { !it.isUnlocked }
                .maxByOrNull { it.progressFraction }
                ?: achievements.firstOrNull { it.isUnlocked }
            val bannerEligible = adsManager.evaluateBannerEligibility(AdPlacement.HOME_BANNER).isEligible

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
                membershipPlans = subscriptionRepository.getAvailablePlans(),
                entitlement = entitlement,
                showBannerAd = bannerEligible,
                bannerAdUnitId = adsManager.adConfig.unitIdFor(AdPlacement.HOME_BANNER),
                isTestAd = adsManager.adConfig.useTestIds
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
