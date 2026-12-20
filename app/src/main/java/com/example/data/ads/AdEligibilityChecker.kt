package com.example.data.ads

import com.example.domain.ads.AdConfig
import com.example.domain.ads.AdContextSnapshot
import com.example.domain.ads.AdEligibilityResult
import com.example.domain.ads.AdPlacement
import com.example.domain.ads.BlockedReason
import com.example.domain.ads.ConsentState
import com.example.domain.monetization.EntitlementSnapshot
import com.example.domain.monetization.FeatureEntitlementMatrix
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Pure, centralized ad eligibility checker enforcing premium suppression, UMP consent gating,
 * gameplay/tutorial/tournament protection, interstitial cooldowns, and reward deduplication.
 */
@Singleton
class AdEligibilityChecker @Inject constructor(
    private val adConfig: AdConfig
) {
    fun evaluate(
        placement: AdPlacement,
        entitlement: EntitlementSnapshot,
        consentState: ConsentState,
        context: AdContextSnapshot = AdContextSnapshot(),
        nowEpochMs: Long = System.currentTimeMillis()
    ): AdEligibilityResult {
        if (FeatureEntitlementMatrix.shouldSuppressAds(entitlement)) {
            return AdEligibilityResult.Blocked(BlockedReason.PREMIUM_ENTITLEMENT)
        }

        if (!consentState.canRequestAds) {
            return AdEligibilityResult.Blocked(BlockedReason.CONSENT_REQUIRED_OR_UNAVAILABLE)
        }

        if (!adConfig.hasValidUnitIdFor(placement)) {
            return AdEligibilityResult.Blocked(BlockedReason.AD_UNIT_NOT_CONFIGURED)
        }

        if (context.isInActiveGameplay) {
            return AdEligibilityResult.Blocked(BlockedReason.ACTIVE_GAMEPLAY)
        }

        if (context.isInTutorial) {
            return AdEligibilityResult.Blocked(BlockedReason.TUTORIAL_ACTIVE)
        }

        if (placement == AdPlacement.POST_MATCH_RESULTS_EXIT) {
            if (context.isAppLaunchPhase) {
                return AdEligibilityResult.Blocked(BlockedReason.APP_LAUNCH_GUARD)
            }
            if (context.isInTournamentRound) {
                return AdEligibilityResult.Blocked(BlockedReason.TOURNAMENT_ROUND_ACTIVE)
            }
            if (context.completedMatchesSinceInterstitial < adConfig.matchesBetweenInterstitials) {
                return AdEligibilityResult.Blocked(BlockedReason.INTERSTITIAL_MATCH_INTERVAL)
            }
            if (context.lastInterstitialShownEpochMs > 0L) {
                val elapsed = (nowEpochMs - context.lastInterstitialShownEpochMs).coerceAtLeast(0L)
                if (elapsed < adConfig.interstitialCooldownMs) {
                    return AdEligibilityResult.Blocked(BlockedReason.INTERSTITIAL_COOLDOWN)
                }
            }
        }

        if (placement == AdPlacement.REWARDED_BOARD_THEME_PREVIEW) {
            val reqId = context.rewardRequestId
            if (!reqId.isNullOrBlank() && reqId in context.claimedRewardIds) {
                return AdEligibilityResult.Blocked(BlockedReason.DUPLICATE_REWARD_ID)
            }
        }

        return AdEligibilityResult.Eligible
    }
}
