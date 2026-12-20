package com.example.feature.home

import com.example.core.model.GameDefinition
import com.example.core.model.MatchRecord
import com.example.core.model.MembershipTier
import com.example.core.model.PlayerProfile
import com.example.core.model.PlayerStatistics
import com.example.domain.achievements.PlayerAchievement
import com.example.domain.game.TraditionalSavedMatch
import com.example.domain.game.games.pulimeka.PuliMekaSavedMatch
import com.example.domain.monetization.EntitlementSnapshot

data class HomeUiState(
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val playerProfile: PlayerProfile? = null,
    val featuredGame: GameDefinition? = null,
    val popularGames: List<GameDefinition> = emptyList(),
    val recentMatches: List<MatchRecord> = emptyList(),
    val activePuliMekaMatch: PuliMekaSavedMatch? = null,
    val activeTraditionalMatch: TraditionalSavedMatch? = null,
    val statistics: PlayerStatistics = PlayerStatistics(),
    val unlockedAchievementCount: Int = 0,
    val totalAchievementCount: Int = 22,
    val nextAchievement: PlayerAchievement? = null,
    val membershipPlans: List<MembershipTier> = emptyList(),
    val entitlement: EntitlementSnapshot = EntitlementSnapshot(),
    val showBannerAd: Boolean = false,
    val bannerAdUnitId: String = "",
    val isTestAd: Boolean = true,
    val dailyChallengeTitle: String = "Puli Meka: Three-Tiger Trap",
    val dailyChallengeSubtitle: String = "All 8 traditional boards are playable offline with AI opponents; daily puzzle packs unlock in future updates."
)

sealed interface HomeUiEvent {
    data object RetryLoad : HomeUiEvent
}
