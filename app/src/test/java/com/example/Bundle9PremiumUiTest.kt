package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import com.example.core.designsystem.DesiAataTheme
import com.example.core.model.PlayerAvatar
import com.example.core.model.PlayerProfile
import com.example.core.model.ThemePreference
import com.example.domain.ads.ConsentState
import com.example.domain.ads.ConsentStatus
import com.example.domain.monetization.BillingConnectionState
import com.example.domain.monetization.BillingError
import com.example.domain.monetization.EntitlementSnapshot
import com.example.domain.monetization.EntitlementState
import com.example.domain.monetization.ProductCatalog
import com.example.domain.monetization.SubscriptionOffer
import com.example.domain.monetization.SubscriptionPlan
import com.example.domain.monetization.SubscriptionProduct
import com.example.feature.premium.PremiumScreen
import com.example.feature.premium.PremiumUiEvent
import com.example.feature.premium.PremiumUiState
import com.example.feature.profile.ProfileScreen
import com.example.feature.profile.ProfileUiEvent
import com.example.feature.profile.ProfileUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class Bundle9PremiumUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val sampleMonthly = SubscriptionProduct(
        productId = ProductCatalog.MONTHLY_PRODUCT_ID,
        plan = SubscriptionPlan.MONTHLY,
        title = "DesiAata Monthly",
        description = "Ad-free play & all heritage board themes.",
        offers = listOf(
            SubscriptionOffer(
                offerToken = "tok_m",
                basePlanId = "monthly-base",
                formattedPrice = "$1.99",
                priceAmountMicros = 1_990_000L,
                priceCurrencyCode = "USD",
                billingPeriodIso = "P1M",
                billingPeriodLabel = "per month"
            )
        )
    )

    private val sampleYearly = SubscriptionProduct(
        productId = ProductCatalog.YEARLY_PRODUCT_ID,
        plan = SubscriptionPlan.YEARLY,
        title = "DesiAata Yearly",
        description = "Annual access to all heritage board themes & ad-free play.",
        offers = listOf(
            SubscriptionOffer(
                offerToken = "tok_y",
                basePlanId = "yearly-base",
                formattedPrice = "$14.99",
                priceAmountMicros = 14_990_000L,
                priceCurrencyCode = "USD",
                billingPeriodIso = "P1Y",
                billingPeriodLabel = "per year"
            )
        )
    )

    @Test
    fun premiumScreen_displaysLiveLocalizedPricesAndSelectsPlan() {
        val events = mutableListOf<PremiumUiEvent>()
        composeRule.setContent {
            DesiAataTheme(themePreference = ThemePreference.DARK) {
                PremiumScreen(
                    uiState = PremiumUiState(
                        isLoading = false,
                        connectionState = BillingConnectionState.CONNECTED,
                        products = listOf(sampleMonthly, sampleYearly),
                        selectedPlan = SubscriptionPlan.YEARLY
                    ),
                    onEvent = { events.add(it) },
                    onBackClick = {}
                )
            }
        }

        composeRule.onNodeWithTag("premium_plan_monthly").assertIsDisplayed()
        composeRule.onNodeWithTag("premium_plan_yearly").assertIsDisplayed()
        composeRule.onNodeWithText("$1.99").assertIsDisplayed()
        composeRule.onNodeWithText("$14.99").assertIsDisplayed()
        composeRule.onNodeWithTag("premium_subscribe_button")
            .performScrollTo()
            .assertIsDisplayed()

        composeRule.onNodeWithTag("premium_plan_monthly").performScrollTo().performClick()
        assertTrue(events.any { it == PremiumUiEvent.SelectPlan(SubscriptionPlan.MONTHLY) })
    }

    @Test
    fun premiumScreen_unavailableStateShowsNoFakeHardcodedPrices() {
        composeRule.setContent {
            DesiAataTheme(themePreference = ThemePreference.DARK) {
                PremiumScreen(
                    uiState = PremiumUiState(
                        isLoading = false,
                        connectionState = BillingConnectionState.UNAVAILABLE,
                        products = emptyList(),
                        billingError = BillingError.NetworkUnavailable()
                    ),
                    onEvent = {},
                    onBackClick = {}
                )
            }
        }

        composeRule.onNodeWithTag("premium_products_unavailable").assertIsDisplayed()
        composeRule.onNodeWithTag("premium_error_banner").assertIsDisplayed()
        composeRule.onNodeWithText("₹49").assertDoesNotExist()
        composeRule.onNodeWithText("₹399").assertDoesNotExist()
        composeRule.onNodeWithTag("premium_privacy_policy_link").assertDoesNotExist()
        composeRule.onNodeWithTag("premium_terms_link").assertDoesNotExist()
    }

    @Test
    fun premiumScreen_activeOfflineGraceStateRendersNotice() {
        composeRule.setContent {
            DesiAataTheme(themePreference = ThemePreference.DARK) {
                PremiumScreen(
                    uiState = PremiumUiState(
                        isLoading = false,
                        entitlement = EntitlementSnapshot(
                            effectiveState = EntitlementState.PREMIUM_ACTIVE,
                            activePlan = SubscriptionPlan.YEARLY,
                            productId = ProductCatalog.YEARLY_PRODUCT_ID,
                            isOfflineGraceApplied = true
                        ),
                        products = listOf(sampleMonthly, sampleYearly)
                    ),
                    onEvent = {},
                    onBackClick = {}
                )
            }
        }

        composeRule.onAllNodesWithText("Active").onFirst().assertIsDisplayed()
        composeRule.onNodeWithText("Offline mode: using cached verified subscription status.").assertIsDisplayed()
    }

    @Test
    fun profileScreen_exposesSubscriptionCardAndPrivacyChoicesWhenRequired() {
        val events = mutableListOf<ProfileUiEvent>()
        var openedPremium = false
        val profile = PlayerProfile(
            playerId = "p1",
            nickname = "Aarav",
            avatar = PlayerAvatar.TIGER_CREST,
            createdAtEpochMs = 1L,
            updatedAtEpochMs = 1L
        )
        composeRule.setContent {
            DesiAataTheme(themePreference = ThemePreference.DARK) {
                ProfileScreen(
                    uiState = ProfileUiState(
                        isLoading = false,
                        playerProfile = profile,
                        allProfiles = listOf(profile),
                        entitlement = EntitlementSnapshot(effectiveState = EntitlementState.FREE),
                        consentState = ConsentState(
                            status = ConsentStatus.OBTAINED,
                            canRequestAds = true,
                            privacyOptionsRequired = true
                        )
                    ),
                    onEvent = { events.add(it) },
                    onOpenPremium = { openedPremium = true }
                )
            }
        }

        composeRule.onNodeWithTag("profile_screen")
            .performScrollToNode(hasTestTag("profile_open_premium_button"))
        composeRule.onNodeWithTag("profile_open_premium_button").assertIsDisplayed()
        composeRule.onNodeWithTag("profile_screen")
            .performScrollToNode(hasTestTag("profile_restore_purchases_button"))
        composeRule.onNodeWithTag("profile_restore_purchases_button").assertIsDisplayed()
        composeRule.onNodeWithTag("profile_screen")
            .performScrollToNode(hasTestTag("profile_manage_subscription_button"))
        composeRule.onNodeWithTag("profile_manage_subscription_button").assertIsDisplayed()
        composeRule.onNodeWithTag("profile_screen")
            .performScrollToNode(hasTestTag("profile_privacy_choices_button"))
        composeRule.onNodeWithTag("profile_privacy_choices_button").assertIsDisplayed()
        assertEquals(false, openedPremium)
    }
}
