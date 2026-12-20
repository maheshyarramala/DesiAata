package com.example.domain.monetization

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

object ProductCatalog {
    const val MONTHLY_PRODUCT_ID = "desiaata_premium_monthly"
    const val YEARLY_PRODUCT_ID = "desiaata_premium_yearly"

    val ALL_SUBSCRIPTION_IDS: List<String> = listOf(
        MONTHLY_PRODUCT_ID,
        YEARLY_PRODUCT_ID
    )

    fun isKnownSubscription(productId: String): Boolean =
        productId in ALL_SUBSCRIPTION_IDS

    fun planForProductId(productId: String?): SubscriptionPlan =
        SubscriptionPlan.fromProductId(productId)

    fun productIdForPlan(plan: SubscriptionPlan): String? = plan.productId

    fun buildManageSubscriptionsUrl(
        packageName: String,
        productId: String? = null
    ): String {
        val base = "https://play.google.com/store/account/subscriptions"
        return if (!productId.isNullOrBlank()) {
            "$base?sku=$productId&package=$packageName"
        } else {
            "$base?package=$packageName"
        }
    }
}

enum class BillingConnectionState {
    DISCONNECTED,
    CONNECTING,
    CONNECTED,
    UNAVAILABLE
}

data class SubscriptionOffer(
    val offerToken: String,
    val basePlanId: String,
    val formattedPrice: String,
    val priceAmountMicros: Long,
    val priceCurrencyCode: String,
    val billingPeriodIso: String,
    val billingPeriodLabel: String,
    val offerTags: List<String> = emptyList()
)

data class SubscriptionProduct(
    val productId: String,
    val plan: SubscriptionPlan,
    val title: String,
    val description: String,
    val offers: List<SubscriptionOffer>
) {
    val primaryOffer: SubscriptionOffer?
        get() = offers.firstOrNull()
}

enum class RawPurchaseState {
    PURCHASED,
    PENDING,
    UNSPECIFIED
}

/**
 * Redacts sensitive tokens in toString() so purchase tokens and order IDs are never leaked in logs.
 */
data class PurchaseRecord(
    val productIds: List<String>,
    val purchaseToken: String,
    val orderId: String?,
    val purchaseTimeEpochMs: Long,
    val purchaseState: RawPurchaseState,
    val isAcknowledged: Boolean,
    val isAutoRenewing: Boolean,
    val isGracePeriod: Boolean = false,
    val isOnHold: Boolean = false
) {
    val primaryProductId: String?
        get() = productIds.firstOrNull()

    override fun toString(): String =
        "PurchaseRecord(productIds=$productIds, purchaseState=$purchaseState, " +
            "isAcknowledged=$isAcknowledged, isAutoRenewing=$isAutoRenewing, " +
            "isGracePeriod=$isGracePeriod, isOnHold=$isOnHold, token=<redacted>, orderId=<redacted>)"
}

sealed interface PurchaseVerificationResult {
    data object Verified : PurchaseVerificationResult
    data class Rejected(val reason: String) : PurchaseVerificationResult
    data object PendingBackendVerification : PurchaseVerificationResult
}

/**
 * Extensible verification boundary.
 *
 * SECURITY NOTE: LocalClientPurchaseVerifier performs only basic client-side structural validation.
 * Client-side checks cannot fully prevent tampering on rooted/modified devices. For production
 * hardening when a backend is introduced, implement this interface using server-side verification
 * against the Google Play Developer Subscriptions API (purchases.subscriptionsv2.get).
 */
interface PurchaseVerifier {
    suspend fun verify(purchase: PurchaseRecord): PurchaseVerificationResult
}

sealed interface BillingError {
    val userMessage: String

    data class BillingUnavailable(
        override val userMessage: String = "Google Play Billing is unavailable on this device right now."
    ) : BillingError

    data class NetworkUnavailable(
        override val userMessage: String = "No connection to Google Play. Core offline games remain fully playable."
    ) : BillingError

    data class ServiceDisconnected(
        override val userMessage: String = "Disconnected from Google Play Store. Please try again."
    ) : BillingError

    data class ProductUnavailable(
        override val userMessage: String = "Subscription plans are not configured in Google Play Console yet."
    ) : BillingError

    data class UserCancelled(
        override val userMessage: String = "Purchase was cancelled."
    ) : BillingError

    data class ItemAlreadyOwned(
        override val userMessage: String = "You already own this subscription. Tap Restore Purchases to refresh."
    ) : BillingError

    data class PaymentPending(
        override val userMessage: String = "Your payment is pending confirmation in Google Play."
    ) : BillingError

    data class AcknowledgementFailed(
        override val userMessage: String = "Purchase received, but confirmation is pending. It will retry automatically."
    ) : BillingError

    data class DeveloperError(
        override val userMessage: String = "Billing configuration needs attention in Google Play Console."
    ) : BillingError

    data class PurchaseFailed(
        override val userMessage: String
    ) : BillingError

    data class Unknown(
        override val userMessage: String = "Unable to complete billing request right now."
    ) : BillingError
}

sealed interface PurchaseOutcome {
    data class Success(val snapshot: EntitlementSnapshot) : PurchaseOutcome
    data class Pending(val productId: String) : PurchaseOutcome
    data object Cancelled : PurchaseOutcome
    data object AlreadyOwned : PurchaseOutcome
    data class Error(val error: BillingError) : PurchaseOutcome
}

sealed interface BillingRestoreOutcome {
    data class Restored(val snapshot: EntitlementSnapshot) : BillingRestoreOutcome
    data object NothingToRestore : BillingRestoreOutcome
    data class Error(val error: BillingError) : BillingRestoreOutcome
}

sealed interface ProductQueryResult {
    data class Success(
        val products: List<SubscriptionProduct>,
        val unfetchedProductIds: List<String> = emptyList()
    ) : ProductQueryResult

    data class Failure(val error: BillingError) : ProductQueryResult
}

interface BillingRepository {
    val connectionState: StateFlow<BillingConnectionState>
    val products: StateFlow<List<SubscriptionProduct>>
    val lastError: StateFlow<BillingError?>
    val isRefreshing: StateFlow<Boolean>

    suspend fun connect(): Boolean
    suspend fun refreshProducts(): ProductQueryResult
    suspend fun queryAndSyncExistingPurchases(): BillingRestoreOutcome
    suspend fun launchSubscriptionPurchase(
        activity: android.app.Activity,
        product: SubscriptionProduct,
        offerToken: String? = null
    ): PurchaseOutcome
    fun clearError()
}

interface PlayEntitlementRepository {
    val entitlement: StateFlow<EntitlementSnapshot>
    val isBillingReachable: StateFlow<Boolean>

    suspend fun refreshFromCache(nowEpochMs: Long = System.currentTimeMillis())
    suspend fun updateFromPlayPurchase(
        state: EntitlementState,
        productId: String?,
        expiryEpochMs: Long,
        autoRenewing: Boolean,
        pendingAcknowledgement: Boolean,
        nowEpochMs: Long = System.currentTimeMillis()
    ): EntitlementSnapshot

    suspend fun setBillingReachable(reachable: Boolean, nowEpochMs: Long = System.currentTimeMillis())
    suspend fun selectBoardTheme(theme: BoardTheme)
    suspend fun grantTemporaryThemeUnlock(
        theme: BoardTheme,
        durationMs: Long = FeatureEntitlementMatrix.REWARDED_THEME_PREVIEW_DURATION_MS,
        nowEpochMs: Long = System.currentTimeMillis()
    )
}
