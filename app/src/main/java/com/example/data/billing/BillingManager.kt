package com.example.data.billing

import android.app.Activity
import com.example.core.common.IoDispatcher
import com.example.domain.monetization.BillingConnectionState
import com.example.domain.monetization.BillingError
import com.example.domain.monetization.BillingRepository
import com.example.domain.monetization.BillingRestoreOutcome
import com.example.domain.monetization.BoardTheme
import com.example.domain.monetization.EntitlementSnapshot
import com.example.domain.monetization.PlayEntitlementRepository
import com.example.domain.monetization.ProductQueryResult
import com.example.domain.monetization.PurchaseOutcome
import com.example.domain.monetization.SubscriptionProduct
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/**
 * High-level Hilt-managed entry point coordinating startup refresh, subscription queries,
 * purchases, restoration, and board-theme cosmetic preferences without ever blocking gameplay.
 */
@Singleton
class BillingManager @Inject constructor(
    private val billingRepository: BillingRepository,
    private val entitlementRepository: PlayEntitlementRepository,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher
) {
    private val scope = CoroutineScope(SupervisorJob() + ioDispatcher)

    val entitlement: StateFlow<EntitlementSnapshot> = entitlementRepository.entitlement
    val connectionState: StateFlow<BillingConnectionState> = billingRepository.connectionState
    val products: StateFlow<List<SubscriptionProduct>> = billingRepository.products
    val lastError: StateFlow<BillingError?> = billingRepository.lastError
    val isRefreshing: StateFlow<Boolean> = billingRepository.isRefreshing

    fun warmUpNonBlocking() {
        scope.launch {
            runCatching {
                entitlementRepository.refreshFromCache()
                val connected = billingRepository.connect()
                if (connected) {
                    billingRepository.queryAndSyncExistingPurchases()
                    billingRepository.refreshProducts()
                }
            }
        }
    }

    suspend fun refreshCatalog(): ProductQueryResult = billingRepository.refreshProducts()

    suspend fun restorePurchases(): BillingRestoreOutcome =
        billingRepository.queryAndSyncExistingPurchases()

    suspend fun purchase(
        activity: Activity,
        product: SubscriptionProduct,
        offerToken: String? = null
    ): PurchaseOutcome = billingRepository.launchSubscriptionPurchase(activity, product, offerToken)

    suspend fun selectBoardTheme(theme: BoardTheme) =
        entitlementRepository.selectBoardTheme(theme)

    fun clearError() = billingRepository.clearError()
}
