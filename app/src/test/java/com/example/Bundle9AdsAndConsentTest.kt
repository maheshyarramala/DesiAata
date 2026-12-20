package com.example

import com.example.data.ads.AdEligibilityChecker
import com.example.data.ads.BannerAdController
import com.example.domain.ads.AdConfig
import com.example.domain.ads.AdContextSnapshot
import com.example.domain.ads.AdEligibilityResult
import com.example.domain.ads.AdPlacement
import com.example.domain.ads.BlockedReason
import com.example.domain.ads.ConsentState
import com.example.domain.ads.ConsentStatus
import com.example.domain.monetization.EntitlementSnapshot
import com.example.domain.monetization.EntitlementState
import com.example.domain.monetization.ProductCatalog
import com.example.domain.monetization.SubscriptionPlan
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class Bundle9AdsAndConsentTest {

    private val testConfig = AdConfig(
        useTestIds = true,
        bannerUnitId = AdConfig.OFFICIAL_TEST_BANNER_ID,
        interstitialUnitId = AdConfig.OFFICIAL_TEST_INTERSTITIAL_ID,
        rewardedUnitId = AdConfig.OFFICIAL_TEST_REWARDED_ID,
        interstitialCooldownMs = 180_000L,
        matchesBetweenInterstitials = 3
    )

    private val freeEntitlement = EntitlementSnapshot(effectiveState = EntitlementState.FREE)
    private val activePremium = EntitlementSnapshot(
        effectiveState = EntitlementState.PREMIUM_ACTIVE,
        activePlan = SubscriptionPlan.YEARLY,
        productId = ProductCatalog.YEARLY_PRODUCT_ID
    )
    private val gracePremium = EntitlementSnapshot(
        effectiveState = EntitlementState.PREMIUM_GRACE_PERIOD,
        activePlan = SubscriptionPlan.MONTHLY,
        productId = ProductCatalog.MONTHLY_PRODUCT_ID
    )
    private val consentedState = ConsentState(
        status = ConsentStatus.OBTAINED,
        canRequestAds = true,
        privacyOptionsRequired = false
    )
    private val noConsentState = ConsentState(
        status = ConsentStatus.REQUIRED,
        canRequestAds = false,
        privacyOptionsRequired = true
    )

    private val nowMs = 1_760_000_500_000L

    @Test
    fun `free user with consent is eligible for non-gameplay banner`() {
        val checker = AdEligibilityChecker(testConfig)
        val result = checker.evaluate(AdPlacement.HOME_BANNER, freeEntitlement, consentedState, nowEpochMs = nowMs)
        assertTrue(result.isEligible)
    }

    @Test
    fun `premium active and grace period suppress all ad formats`() {
        val checker = AdEligibilityChecker(testConfig)
        val context = AdContextSnapshot(completedMatchesSinceInterstitial = 10)
        for (placement in AdPlacement.entries) {
            val activeRes = checker.evaluate(placement, activePremium, consentedState, context, nowMs)
            assertEquals(AdEligibilityResult.Blocked(BlockedReason.PREMIUM_ENTITLEMENT), activeRes)

            val graceRes = checker.evaluate(placement, gracePremium, consentedState, context, nowMs)
            assertEquals(AdEligibilityResult.Blocked(BlockedReason.PREMIUM_ENTITLEMENT), graceRes)
        }
    }

    @Test
    fun `missing consent blocks all ad requests`() {
        val checker = AdEligibilityChecker(testConfig)
        for (placement in AdPlacement.entries) {
            val res = checker.evaluate(placement, freeEntitlement, noConsentState, nowEpochMs = nowMs)
            assertEquals(AdEligibilityResult.Blocked(BlockedReason.CONSENT_REQUIRED_OR_UNAVAILABLE), res)
        }
    }

    @Test
    fun `unconfigured release ad unit IDs block ads safely`() {
        val unconfigured = testConfig.copy(
            useTestIds = false,
            bannerUnitId = "",
            interstitialUnitId = "",
            rewardedUnitId = ""
        )
        val checker = AdEligibilityChecker(unconfigured)
        val res = checker.evaluate(AdPlacement.HOME_BANNER, freeEntitlement, consentedState, nowEpochMs = nowMs)
        assertEquals(AdEligibilityResult.Blocked(BlockedReason.AD_UNIT_NOT_CONFIGURED), res)
    }

    @Test
    fun `gameplay, tutorial, tournament round, and app launch block interstitials`() {
        val checker = AdEligibilityChecker(testConfig)

        assertEquals(
            AdEligibilityResult.Blocked(BlockedReason.ACTIVE_GAMEPLAY),
            checker.evaluate(
                AdPlacement.POST_MATCH_RESULTS_EXIT, freeEntitlement, consentedState,
                AdContextSnapshot(isInActiveGameplay = true, completedMatchesSinceInterstitial = 5), nowMs
            )
        )
        assertEquals(
            AdEligibilityResult.Blocked(BlockedReason.TUTORIAL_ACTIVE),
            checker.evaluate(
                AdPlacement.POST_MATCH_RESULTS_EXIT, freeEntitlement, consentedState,
                AdContextSnapshot(isInTutorial = true, completedMatchesSinceInterstitial = 5), nowMs
            )
        )
        assertEquals(
            AdEligibilityResult.Blocked(BlockedReason.TOURNAMENT_ROUND_ACTIVE),
            checker.evaluate(
                AdPlacement.POST_MATCH_RESULTS_EXIT, freeEntitlement, consentedState,
                AdContextSnapshot(isInTournamentRound = true, completedMatchesSinceInterstitial = 5), nowMs
            )
        )
        assertEquals(
            AdEligibilityResult.Blocked(BlockedReason.APP_LAUNCH_GUARD),
            checker.evaluate(
                AdPlacement.POST_MATCH_RESULTS_EXIT, freeEntitlement, consentedState,
                AdContextSnapshot(isAppLaunchPhase = true, completedMatchesSinceInterstitial = 5), nowMs
            )
        )
    }

    @Test
    fun `interstitial respects match interval and cooldown`() {
        val checker = AdEligibilityChecker(testConfig)

        val tooFewMatches = checker.evaluate(
            AdPlacement.POST_MATCH_RESULTS_EXIT, freeEntitlement, consentedState,
            AdContextSnapshot(completedMatchesSinceInterstitial = 2), nowMs
        )
        assertEquals(AdEligibilityResult.Blocked(BlockedReason.INTERSTITIAL_MATCH_INTERVAL), tooFewMatches)

        val coolingDown = checker.evaluate(
            AdPlacement.POST_MATCH_RESULTS_EXIT, freeEntitlement, consentedState,
            AdContextSnapshot(
                completedMatchesSinceInterstitial = 3,
                lastInterstitialShownEpochMs = nowMs - 60_000L
            ),
            nowMs
        )
        assertEquals(AdEligibilityResult.Blocked(BlockedReason.INTERSTITIAL_COOLDOWN), coolingDown)

        val eligible = checker.evaluate(
            AdPlacement.POST_MATCH_RESULTS_EXIT, freeEntitlement, consentedState,
            AdContextSnapshot(
                completedMatchesSinceInterstitial = 3,
                lastInterstitialShownEpochMs = nowMs - 200_000L
            ),
            nowMs
        )
        assertTrue(eligible.isEligible)
    }

    @Test
    fun `duplicate rewarded request ID is blocked`() {
        val checker = AdEligibilityChecker(testConfig)
        val duplicate = checker.evaluate(
            AdPlacement.REWARDED_BOARD_THEME_PREVIEW,
            freeEntitlement,
            consentedState,
            AdContextSnapshot(
                rewardRequestId = "reward_123",
                claimedRewardIds = setOf("reward_123")
            ),
            nowMs
        )
        assertEquals(AdEligibilityResult.Blocked(BlockedReason.DUPLICATE_REWARD_ID), duplicate)

        val fresh = checker.evaluate(
            AdPlacement.REWARDED_BOARD_THEME_PREVIEW,
            freeEntitlement,
            consentedState,
            AdContextSnapshot(
                rewardRequestId = "reward_456",
                claimedRewardIds = setOf("reward_123")
            ),
            nowMs
        )
        assertTrue(fresh.isEligible)
    }

    @Test
    fun `banner controller uses official test ids in debug builds`() {
        val controller = BannerAdController(testConfig)
        assertTrue(controller.isUsingTestIds)
        assertEquals(AdConfig.OFFICIAL_TEST_BANNER_ID, controller.unitIdFor(AdPlacement.HOME_BANNER))
        assertEquals(AdConfig.OFFICIAL_TEST_BANNER_ID, controller.unitIdFor(AdPlacement.GAMES_CATALOG_BANNER))
        assertFalse(AdPlacement.HOME_BANNER.isGameplayScreen)
    }
}
