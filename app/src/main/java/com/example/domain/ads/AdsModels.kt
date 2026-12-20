package com.example.domain.ads

import com.example.BuildConfig
import com.example.domain.monetization.BoardTheme

enum class AdPlacement(
    val isGameplayScreen: Boolean,
    val isUserInitiated: Boolean
) {
    HOME_BANNER(isGameplayScreen = false, isUserInitiated = false),
    GAMES_CATALOG_BANNER(isGameplayScreen = false, isUserInitiated = false),
    POST_MATCH_RESULTS_EXIT(isGameplayScreen = false, isUserInitiated = false),
    REWARDED_BOARD_THEME_PREVIEW(isGameplayScreen = false, isUserInitiated = true)
}

enum class ConsentStatus {
    UNKNOWN,
    NOT_REQUIRED,
    REQUIRED,
    OBTAINED,
    UNAVAILABLE
}

data class ConsentState(
    val status: ConsentStatus = ConsentStatus.UNKNOWN,
    val canRequestAds: Boolean = false,
    val privacyOptionsRequired: Boolean = false,
    val lastErrorMessage: String? = null
)

data class AdConfig(
    val useTestIds: Boolean,
    val bannerUnitId: String,
    val interstitialUnitId: String,
    val rewardedUnitId: String,
    val interstitialCooldownMs: Long = DEFAULT_INTERSTITIAL_COOLDOWN_MS,
    val matchesBetweenInterstitials: Int = DEFAULT_MATCHES_BETWEEN_INTERSTITIALS
) {
    fun hasValidUnitIdFor(placement: AdPlacement): Boolean {
        val unitId = unitIdFor(placement)
        return unitId.isNotBlank() && unitId.startsWith("ca-app-pub-")
    }

    fun unitIdFor(placement: AdPlacement): String = when (placement) {
        AdPlacement.HOME_BANNER,
        AdPlacement.GAMES_CATALOG_BANNER -> bannerUnitId
        AdPlacement.POST_MATCH_RESULTS_EXIT -> interstitialUnitId
        AdPlacement.REWARDED_BOARD_THEME_PREVIEW -> rewardedUnitId
    }

    companion object {
        const val OFFICIAL_TEST_APP_ID = "ca-app-pub-3940256099942544~3347511713"
        const val OFFICIAL_TEST_BANNER_ID = "ca-app-pub-3940256099942544/6300978111"
        const val OFFICIAL_TEST_INTERSTITIAL_ID = "ca-app-pub-3940256099942544/1033173712"
        const val OFFICIAL_TEST_REWARDED_ID = "ca-app-pub-3940256099942544/5224354917"
        const val DEFAULT_INTERSTITIAL_COOLDOWN_MS = 180_000L // 3 minutes
        const val DEFAULT_MATCHES_BETWEEN_INTERSTITIALS = 3

        fun fromBuildConfig(): AdConfig = AdConfig(
            useTestIds = BuildConfig.ADS_USE_TEST_IDS,
            bannerUnitId = BuildConfig.ADMOB_BANNER_UNIT_ID,
            interstitialUnitId = BuildConfig.ADMOB_INTERSTITIAL_UNIT_ID,
            rewardedUnitId = BuildConfig.ADMOB_REWARDED_UNIT_ID
        )
    }
}

sealed interface AdEligibilityResult {
    data object Eligible : AdEligibilityResult
    data class Blocked(val reason: BlockedReason) : AdEligibilityResult

    val isEligible: Boolean
        get() = this is Eligible
}

enum class BlockedReason {
    PREMIUM_ENTITLEMENT,
    CONSENT_REQUIRED_OR_UNAVAILABLE,
    AD_UNIT_NOT_CONFIGURED,
    ACTIVE_GAMEPLAY,
    TUTORIAL_ACTIVE,
    TOURNAMENT_ROUND_ACTIVE,
    APP_LAUNCH_GUARD,
    INTERSTITIAL_COOLDOWN,
    INTERSTITIAL_MATCH_INTERVAL,
    DUPLICATE_REWARD_ID
}

data class AdContextSnapshot(
    val isInActiveGameplay: Boolean = false,
    val isInTutorial: Boolean = false,
    val isInTournamentRound: Boolean = false,
    val isAppLaunchPhase: Boolean = false,
    val lastInterstitialShownEpochMs: Long = 0L,
    val completedMatchesSinceInterstitial: Int = 0,
    val rewardRequestId: String? = null,
    val claimedRewardIds: Set<String> = emptySet()
)

sealed interface RewardedAdResult {
    data class RewardEarned(
        val theme: BoardTheme,
        val rewardRequestId: String,
        val durationMs: Long
    ) : RewardedAdResult

    data object DismissedWithoutReward : RewardedAdResult
    data class NotEligible(val reason: BlockedReason) : RewardedAdResult
    data class Unavailable(val message: String) : RewardedAdResult
}
