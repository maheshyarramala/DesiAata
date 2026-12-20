package com.example.feature.premium

import android.app.Activity
import com.example.domain.monetization.BillingConnectionState
import com.example.domain.monetization.BillingError
import com.example.domain.monetization.BoardTheme
import com.example.domain.monetization.EntitlementSnapshot
import com.example.domain.monetization.SubscriptionPlan
import com.example.domain.monetization.SubscriptionProduct

data class PremiumUiState(
    val isLoading: Boolean = false,
    val isPurchasing: Boolean = false,
    val entitlement: EntitlementSnapshot = EntitlementSnapshot(),
    val connectionState: BillingConnectionState = BillingConnectionState.DISCONNECTED,
    val products: List<SubscriptionProduct> = emptyList(),
    val selectedPlan: SubscriptionPlan = SubscriptionPlan.YEARLY,
    val billingError: BillingError? = null,
    val statusMessage: String? = null,
    val privacyPolicyUrl: String = "",
    val termsOfUseUrl: String = "",
    val canWatchRewardedThemePreview: Boolean = false,
    val isRewardedReady: Boolean = false,
    val nowEpochMs: Long = System.currentTimeMillis()
) {
    val selectedProduct: SubscriptionProduct?
        get() = products.firstOrNull { it.plan == selectedPlan }
            ?: products.firstOrNull()

    val hasLiveProducts: Boolean
        get() = products.isNotEmpty()
}

sealed interface PremiumUiEvent {
    data class SelectPlan(val plan: SubscriptionPlan) : PremiumUiEvent
    data object RefreshCatalog : PremiumUiEvent
    data object RestorePurchases : PremiumUiEvent
    data class PurchaseSelected(val activity: Activity) : PremiumUiEvent
    data class SelectBoardTheme(val theme: BoardTheme) : PremiumUiEvent
    data class WatchRewardedPreview(val activity: Activity, val theme: BoardTheme) : PremiumUiEvent
    data object DismissBanner : PremiumUiEvent
}
