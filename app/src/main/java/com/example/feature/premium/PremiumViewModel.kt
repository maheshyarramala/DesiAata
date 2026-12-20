package com.example.feature.premium

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.data.ads.AdsManager
import com.example.data.billing.BillingManager
import com.example.domain.ads.AdPlacement
import com.example.domain.ads.RewardedAdResult
import com.example.domain.monetization.BillingRestoreOutcome
import com.example.domain.monetization.BoardTheme
import com.example.domain.monetization.FeatureEntitlementMatrix
import com.example.domain.monetization.PurchaseOutcome
import com.example.domain.monetization.SubscriptionPlan
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class PremiumViewModel @Inject constructor(
    private val billingManager: BillingManager,
    private val adsManager: AdsManager
) : ViewModel() {

    private val selectedPlan = MutableStateFlow(SubscriptionPlan.YEARLY)
    private val isPurchasing = MutableStateFlow(false)
    private val statusMessage = MutableStateFlow<String?>(null)

    init {
        viewModelScope.launch {
            billingManager.refreshCatalog()
        }
    }

    val uiState: StateFlow<PremiumUiState> = combine(
        combine(
            billingManager.entitlement,
            billingManager.connectionState,
            billingManager.products
        ) { entitlement, connection, products -> Triple(entitlement, connection, products) },
        combine(
            billingManager.lastError,
            billingManager.isRefreshing,
            isPurchasing
        ) { error, refreshing, purchasing -> Triple(error, refreshing, purchasing) },
        combine(
            selectedPlan,
            statusMessage,
            adsManager.isRewardedReady
        ) { plan, message, rewardedReady -> Triple(plan, message, rewardedReady) }
    ) { (entitlement, connection, products), (error, refreshing, purchasing), (plan, message, rewardedReady) ->
        val canPreview = !entitlement.shouldSuppressAds &&
            adsManager.evaluateBannerEligibility(AdPlacement.REWARDED_BOARD_THEME_PREVIEW).isEligible
        PremiumUiState(
            isLoading = refreshing,
            isPurchasing = purchasing,
            entitlement = entitlement,
            connectionState = connection,
            products = products,
            selectedPlan = plan,
            billingError = error,
            statusMessage = message,
            privacyPolicyUrl = BuildConfig.PRIVACY_POLICY_URL,
            termsOfUseUrl = BuildConfig.TERMS_OF_USE_URL,
            canWatchRewardedThemePreview = canPreview,
            isRewardedReady = rewardedReady,
            nowEpochMs = System.currentTimeMillis()
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = PremiumUiState(isLoading = true)
    )

    fun onEvent(event: PremiumUiEvent) {
        when (event) {
            is PremiumUiEvent.SelectPlan -> {
                selectedPlan.value = event.plan
            }
            PremiumUiEvent.RefreshCatalog -> {
                viewModelScope.launch {
                    billingManager.refreshCatalog()
                }
            }
            PremiumUiEvent.RestorePurchases -> {
                viewModelScope.launch {
                    when (val result = billingManager.restorePurchases()) {
                        is BillingRestoreOutcome.Restored -> {
                            statusMessage.value = if (result.snapshot.isPremiumActive) {
                                "Subscription restored: ${result.snapshot.activePlan.displayName}."
                            } else {
                                "Subscription status updated: ${result.snapshot.effectiveState.displayLabel}."
                            }
                        }
                        BillingRestoreOutcome.NothingToRestore -> {
                            statusMessage.value = "No active Google Play subscription found for this account."
                        }
                        is BillingRestoreOutcome.Error -> {
                            statusMessage.value = result.error.userMessage
                        }
                    }
                }
            }
            is PremiumUiEvent.PurchaseSelected -> {
                val product = uiState.value.selectedProduct ?: run {
                    statusMessage.value = "No subscription plans are currently available from Google Play."
                    return
                }
                viewModelScope.launch {
                    isPurchasing.value = true
                    val outcome = billingManager.purchase(
                        activity = event.activity,
                        product = product
                    )
                    isPurchasing.value = false
                    statusMessage.value = when (outcome) {
                        is PurchaseOutcome.Success -> "Welcome to ${outcome.snapshot.activePlan.displayName}!"
                        is PurchaseOutcome.Pending -> "Payment is pending confirmation in Google Play."
                        PurchaseOutcome.Cancelled -> "Purchase cancelled."
                        PurchaseOutcome.AlreadyOwned -> "Already subscribed. Tap Restore Purchases to refresh."
                        is PurchaseOutcome.Error -> outcome.error.userMessage
                    }
                }
            }
            is PremiumUiEvent.SelectBoardTheme -> {
                val entitlement = uiState.value.entitlement
                val now = System.currentTimeMillis()
                if (FeatureEntitlementMatrix.isBoardThemeUnlocked(event.theme, entitlement, now)) {
                    viewModelScope.launch {
                        billingManager.selectBoardTheme(event.theme)
                        statusMessage.value = "Board theme set to ${event.theme.displayName}."
                    }
                } else {
                    statusMessage.value = "${event.theme.displayName} is included with Premium or available as a 24-hour ad preview."
                }
            }
            is PremiumUiEvent.WatchRewardedPreview -> {
                viewModelScope.launch {
                    when (val result = adsManager.showRewardedThemePreview(event.activity, event.theme)) {
                        is RewardedAdResult.RewardEarned -> {
                            statusMessage.value = "${event.theme.displayName} unlocked for 24 hours!"
                        }
                        RewardedAdResult.DismissedWithoutReward -> {
                            statusMessage.value = "Preview ad closed before completion — theme was not unlocked."
                        }
                        is RewardedAdResult.NotEligible -> {
                            statusMessage.value = "Ad preview is unavailable right now."
                        }
                        is RewardedAdResult.Unavailable -> {
                            statusMessage.value = result.message
                        }
                    }
                }
            }
            PremiumUiEvent.DismissBanner -> {
                statusMessage.value = null
                billingManager.clearError()
            }
        }
    }
}
