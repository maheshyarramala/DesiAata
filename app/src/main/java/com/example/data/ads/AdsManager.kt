package com.example.data.ads

import android.app.Activity
import com.example.core.common.IoDispatcher
import com.example.core.datastore.PreferencesDataSource
import com.example.domain.ads.AdConfig
import com.example.domain.ads.AdContextSnapshot
import com.example.domain.ads.AdEligibilityResult
import com.example.domain.ads.AdPlacement
import com.example.domain.ads.ConsentState
import com.example.domain.ads.RewardedAdResult
import com.example.domain.monetization.BoardTheme
import com.example.domain.monetization.FeatureEntitlementMatrix
import com.example.domain.monetization.PlayEntitlementRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Central coordinator for AdMob consent, initialization, eligibility, interstitial pacing,
 * and duplicate-safe optional rewarded board theme previews.
 */
@Singleton
class AdsManager @Inject constructor(
    val adConfig: AdConfig,
    val bannerAdController: BannerAdController,
    private val consentManager: AdConsentManager,
    private val adsInitializer: AdsInitializer,
    private val eligibilityChecker: AdEligibilityChecker,
    private val interstitialController: InterstitialAdController,
    private val rewardedController: RewardedAdController,
    private val entitlementRepository: PlayEntitlementRepository,
    private val preferencesDataSource: PreferencesDataSource,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher
) {
    private val scope = CoroutineScope(SupervisorJob() + ioDispatcher)

    val consentState: StateFlow<ConsentState> = consentManager.consentState
    val isSdkInitialized: StateFlow<Boolean> = adsInitializer.isInitialized
    val isRewardedReady: StateFlow<Boolean> = rewardedController.isReady

    @Volatile
    var isGameplayActive: Boolean = false

    @Volatile
    var isTutorialActive: Boolean = false

    @Volatile
    var isTournamentRoundActive: Boolean = false

    init {
        scope.launch {
            entitlementRepository.entitlement.collect { snapshot ->
                if (snapshot.shouldSuppressAds) {
                    interstitialController.clear()
                    rewardedController.clear()
                }
            }
        }
    }

    fun initializeWithConsent(activity: Activity) {
        scope.launch {
            runCatching {
                val consent = consentManager.requestConsentUpdate(activity)
                val entitlement = entitlementRepository.entitlement.value
                if (!entitlement.shouldSuppressAds && consent.canRequestAds) {
                    adsInitializer.initializeIfPermitted(canRequestAds = true)
                    interstitialController.preloadIfNeeded()
                    rewardedController.preloadIfNeeded()
                }
            }
        }
    }

    suspend fun openPrivacyOptions(activity: Activity): ConsentState {
        val updated = consentManager.showPrivacyOptionsForm(activity)
        if (!updated.canRequestAds) {
            interstitialController.clear()
            rewardedController.clear()
        } else if (!entitlementRepository.entitlement.value.shouldSuppressAds) {
            adsInitializer.initializeIfPermitted(canRequestAds = true)
            interstitialController.preloadIfNeeded()
            rewardedController.preloadIfNeeded()
        }
        return updated
    }

    fun evaluateBannerEligibility(placement: AdPlacement): AdEligibilityResult =
        eligibilityChecker.evaluate(
            placement = placement,
            entitlement = entitlementRepository.entitlement.value,
            consentState = consentManager.consentState.value,
            context = AdContextSnapshot(
                isInActiveGameplay = isGameplayActive,
                isInTutorial = isTutorialActive,
                isInTournamentRound = isTournamentRoundActive
            )
        )

    fun recordMatchCompletedAndMaybeShowInterstitial(
        activity: Activity?,
        isTournamentMatch: Boolean,
        onComplete: () -> Unit
    ) {
        scope.launch {
            val currentCount = preferencesDataSource.getCompletedMatchesSinceInterstitial() + 1
            preferencesDataSource.setCompletedMatchesSinceInterstitial(currentCount)

            val lastShown = preferencesDataSource.getLastInterstitialShownEpochMs()
            val eligibility = eligibilityChecker.evaluate(
                placement = AdPlacement.POST_MATCH_RESULTS_EXIT,
                entitlement = entitlementRepository.entitlement.value,
                consentState = consentManager.consentState.value,
                context = AdContextSnapshot(
                    isInActiveGameplay = false,
                    isInTutorial = isTutorialActive,
                    isInTournamentRound = isTournamentMatch || isTournamentRoundActive,
                    isAppLaunchPhase = false,
                    lastInterstitialShownEpochMs = lastShown,
                    completedMatchesSinceInterstitial = currentCount
                )
            )

            if (!eligibility.isEligible || activity == null) {
                withContext(Dispatchers.Main.immediate) { onComplete() }
                return@launch
            }

            activity.runOnUiThread {
                val shown = interstitialController.showIfLoaded(
                    activity = activity,
                    onShown = {
                        scope.launch {
                            preferencesDataSource.setLastInterstitialShownEpochMs(System.currentTimeMillis())
                            preferencesDataSource.setCompletedMatchesSinceInterstitial(0)
                        }
                    },
                    onFinished = onComplete
                )
                if (!shown) {
                    interstitialController.preloadIfNeeded()
                }
            }
        }
    }

    suspend fun showRewardedThemePreview(
        activity: Activity,
        theme: BoardTheme,
        rewardRequestId: String = "theme_${theme.storageKey}_${UUID.randomUUID()}"
    ): RewardedAdResult {
        val claimedIds = preferencesDataSource.getClaimedRewardIds()
        val eligibility = eligibilityChecker.evaluate(
            placement = AdPlacement.REWARDED_BOARD_THEME_PREVIEW,
            entitlement = entitlementRepository.entitlement.value,
            consentState = consentManager.consentState.value,
            context = AdContextSnapshot(
                isInActiveGameplay = isGameplayActive,
                isInTutorial = isTutorialActive,
                isInTournamentRound = isTournamentRoundActive,
                rewardRequestId = rewardRequestId,
                claimedRewardIds = claimedIds
            )
        )
        if (eligibility is AdEligibilityResult.Blocked) {
            return RewardedAdResult.NotEligible(eligibility.reason)
        }

        val earned = rewardedController.showForReward(activity)
            ?: return RewardedAdResult.Unavailable(
                "Rewarded preview isn't ready yet. Check your connection and try again."
            )

        if (!earned) {
            return RewardedAdResult.DismissedWithoutReward
        }

        // Prevent duplicate grant if callback fires twice or request ID is replayed.
        val refreshedClaimed = preferencesDataSource.getClaimedRewardIds()
        if (rewardRequestId in refreshedClaimed) {
            return RewardedAdResult.NotEligible(com.example.domain.ads.BlockedReason.DUPLICATE_REWARD_ID)
        }
        preferencesDataSource.addClaimedRewardId(rewardRequestId)
        val durationMs = FeatureEntitlementMatrix.REWARDED_THEME_PREVIEW_DURATION_MS
        entitlementRepository.grantTemporaryThemeUnlock(
            theme = theme,
            durationMs = durationMs
        )
        return RewardedAdResult.RewardEarned(
            theme = theme,
            rewardRequestId = rewardRequestId,
            durationMs = durationMs
        )
    }

    fun refreshConsentStatusFromCache() {
        consentManager.refreshCachedState()
    }
}
