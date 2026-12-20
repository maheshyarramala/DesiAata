package com.example.data.billing

import android.app.Activity
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryPurchasesParams
import com.example.core.common.IoDispatcher
import com.example.domain.monetization.BillingConnectionState
import com.example.domain.monetization.BillingError
import com.example.domain.monetization.BillingRepository
import com.example.domain.monetization.BillingRestoreOutcome
import com.example.domain.monetization.PlayEntitlementRepository
import com.example.domain.monetization.ProductQueryResult
import com.example.domain.monetization.PurchaseOutcome
import com.example.domain.monetization.PurchaseRecord
import com.example.domain.monetization.RawPurchaseState
import com.example.domain.monetization.SubscriptionProduct
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume

@Singleton
class PlayBillingRepository @Inject constructor(
    private val connectionManager: BillingConnectionManager,
    private val subscriptionManager: SubscriptionManager,
    private val purchaseProcessor: PurchaseProcessor,
    private val entitlementRepository: PlayEntitlementRepository,
    private val errorHandler: BillingErrorHandler,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher
) : BillingRepository, PurchasesUpdatedListener {

    private val scope = CoroutineScope(SupervisorJob() + ioDispatcher)
    private val purchaseFlowMutex = Mutex()

    override val connectionState: StateFlow<BillingConnectionState> =
        connectionManager.connectionState

    private val _products = MutableStateFlow<List<SubscriptionProduct>>(emptyList())
    override val products: StateFlow<List<SubscriptionProduct>> = _products.asStateFlow()

    private val _lastError = MutableStateFlow<BillingError?>(null)
    override val lastError: StateFlow<BillingError?> = _lastError.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    override val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    private var pendingPurchaseContinuation: ((PurchaseOutcome) -> Unit)? = null

    init {
        connectionManager.setPurchasesUpdatedListener(this)
    }

    override suspend fun connect(): Boolean {
        val connected = connectionManager.ensureConnected()
        entitlementRepository.setBillingReachable(connected)
        if (!connected) {
            _lastError.value = BillingError.BillingUnavailable()
        }
        return connected
    }

    override suspend fun refreshProducts(): ProductQueryResult {
        _isRefreshing.value = true
        return try {
            if (!connect()) {
                val err = BillingError.NetworkUnavailable()
                _lastError.value = err
                return ProductQueryResult.Failure(err)
            }
            val client = connectionManager.getOrCreateClient()
            val result = subscriptionManager.querySubscriptionProducts(client)
            when (result) {
                is ProductQueryResult.Success -> {
                    _products.value = result.products
                    _lastError.value = null
                }
                is ProductQueryResult.Failure -> {
                    _lastError.value = result.error
                }
            }
            result
        } catch (_: Throwable) {
            val err = BillingError.Unknown()
            _lastError.value = err
            ProductQueryResult.Failure(err)
        } finally {
            _isRefreshing.value = false
        }
    }

    override suspend fun queryAndSyncExistingPurchases(): BillingRestoreOutcome {
        _isRefreshing.value = true
        return try {
            if (!connect()) {
                val err = BillingError.NetworkUnavailable()
                _lastError.value = err
                return BillingRestoreOutcome.Error(err)
            }
            val client = connectionManager.getOrCreateClient()
            val queryResult = queryExistingSubscriptions(client)
            val records = queryResult.getOrElse { error ->
                val billingErr = BillingError.PurchaseFailed(
                    error.message ?: "Unable to verify purchases with Google Play."
                )
                _lastError.value = billingErr
                return BillingRestoreOutcome.Error(billingErr)
            }

            if (records.isEmpty()) {
                purchaseProcessor.syncNoActivePurchasesFound()
                _lastError.value = null
                return BillingRestoreOutcome.NothingToRestore
            }

            when (val outcome = purchaseProcessor.processPurchases(records, ::acknowledgePurchaseToken)) {
                is PurchaseOutcome.Success -> {
                    _lastError.value = null
                    BillingRestoreOutcome.Restored(outcome.snapshot)
                }
                is PurchaseOutcome.Pending -> {
                    _lastError.value = BillingError.PaymentPending()
                    BillingRestoreOutcome.Error(BillingError.PaymentPending())
                }
                is PurchaseOutcome.Error -> {
                    _lastError.value = outcome.error
                    BillingRestoreOutcome.Error(outcome.error)
                }
                PurchaseOutcome.Cancelled, PurchaseOutcome.AlreadyOwned -> {
                    BillingRestoreOutcome.NothingToRestore
                }
            }
        } catch (_: Throwable) {
            val err = BillingError.Unknown()
            _lastError.value = err
            BillingRestoreOutcome.Error(err)
        } finally {
            _isRefreshing.value = false
        }
    }

    override suspend fun launchSubscriptionPurchase(
        activity: Activity,
        product: SubscriptionProduct,
        offerToken: String?
    ): PurchaseOutcome = purchaseFlowMutex.withLock {
        if (!connect()) {
            val err = BillingError.BillingUnavailable()
            _lastError.value = err
            return PurchaseOutcome.Error(err)
        }
        val details = subscriptionManager.getCachedProductDetails(product.productId)
            ?: return PurchaseOutcome.Error(BillingError.ProductUnavailable()).also {
                _lastError.value = it.error
            }
        val resolvedOfferToken = offerToken ?: product.primaryOffer?.offerToken
            ?: return PurchaseOutcome.Error(BillingError.ProductUnavailable()).also {
                _lastError.value = it.error
            }

        val params = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(
                listOf(
                    BillingFlowParams.ProductDetailsParams.newBuilder()
                        .setProductDetails(details)
                        .setOfferToken(resolvedOfferToken)
                        .build()
                )
            )
            .build()

        val client = connectionManager.getOrCreateClient()
        return suspendCancellableCoroutine { cont ->
            val resumed = AtomicBoolean(false)
            pendingPurchaseContinuation = { outcome ->
                if (resumed.compareAndSet(false, true) && cont.isActive) {
                    cont.resume(outcome)
                }
            }
            cont.invokeOnCancellation {
                pendingPurchaseContinuation = null
            }

            val launchResult = client.launchBillingFlow(activity, params)
            if (launchResult.responseCode != BillingClient.BillingResponseCode.OK) {
                pendingPurchaseContinuation = null
                val mapped = mapBillingFailure(launchResult)
                if (resumed.compareAndSet(false, true) && cont.isActive) {
                    cont.resume(mapped)
                }
            }
        }
    }

    override fun clearError() {
        _lastError.value = null
    }

    override fun onPurchasesUpdated(
        billingResult: BillingResult,
        purchases: MutableList<Purchase>?
    ) {
        scope.launch {
            val outcome = when (billingResult.responseCode) {
                BillingClient.BillingResponseCode.OK -> {
                    if (purchases.isNullOrEmpty()) {
                        PurchaseOutcome.Error(BillingError.Unknown("No purchase details returned."))
                    } else {
                        val records = purchases.map(::mapPurchase)
                        purchaseProcessor.processPurchases(records, ::acknowledgePurchaseToken)
                    }
                }
                else -> mapBillingFailure(billingResult)
            }

            if (outcome is PurchaseOutcome.Error) {
                _lastError.value = outcome.error
            } else if (outcome is PurchaseOutcome.Pending) {
                _lastError.value = BillingError.PaymentPending()
            } else if (outcome is PurchaseOutcome.Success) {
                _lastError.value = null
            }

            val callback = pendingPurchaseContinuation
            pendingPurchaseContinuation = null
            callback?.invoke(outcome)
        }
    }

    private suspend fun queryExistingSubscriptions(client: BillingClient): Result<List<PurchaseRecord>> =
        suspendCancellableCoroutine { cont ->
            val resumed = AtomicBoolean(false)
            val params = QueryPurchasesParams.newBuilder()
                .setProductType(BillingClient.ProductType.SUBS)
                .build()
            client.queryPurchasesAsync(params) { billingResult, purchases ->
                if (resumed.compareAndSet(false, true) && cont.isActive) {
                    if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                        cont.resume(Result.success(purchases.map(::mapPurchase)))
                    } else {
                        val err = errorHandler.mapResponseCode(
                            billingResult.responseCode,
                            billingResult.debugMessage
                        )
                        cont.resume(Result.failure(IllegalStateException(err.userMessage)))
                    }
                }
            }
        }

    private suspend fun acknowledgePurchaseToken(purchaseToken: String): Result<Unit> {
        val client = connectionManager.getOrCreateClient()
        return suspendCancellableCoroutine { cont ->
            val resumed = AtomicBoolean(false)
            val params = AcknowledgePurchaseParams.newBuilder()
                .setPurchaseToken(purchaseToken)
                .build()
            client.acknowledgePurchase(params) { billingResult ->
                if (resumed.compareAndSet(false, true) && cont.isActive) {
                    if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                        cont.resume(Result.success(Unit))
                    } else {
                        cont.resume(
                            Result.failure(
                                IllegalStateException(
                                    errorHandler.mapResponseCode(
                                        billingResult.responseCode,
                                        billingResult.debugMessage
                                    ).userMessage
                                )
                            )
                        )
                    }
                }
            }
        }
    }

    private fun mapPurchase(purchase: Purchase): PurchaseRecord = PurchaseRecord(
        productIds = purchase.products,
        purchaseToken = purchase.purchaseToken,
        orderId = purchase.orderId,
        purchaseTimeEpochMs = purchase.purchaseTime,
        purchaseState = when (purchase.purchaseState) {
            Purchase.PurchaseState.PURCHASED -> RawPurchaseState.PURCHASED
            Purchase.PurchaseState.PENDING -> RawPurchaseState.PENDING
            else -> RawPurchaseState.UNSPECIFIED
        },
        isAcknowledged = purchase.isAcknowledged,
        isAutoRenewing = purchase.isAutoRenewing
    )

    private fun mapBillingFailure(billingResult: BillingResult): PurchaseOutcome =
        when (billingResult.responseCode) {
            BillingClient.BillingResponseCode.USER_CANCELED -> PurchaseOutcome.Cancelled
            BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED -> PurchaseOutcome.AlreadyOwned
            else -> PurchaseOutcome.Error(
                errorHandler.mapResponseCode(billingResult.responseCode, billingResult.debugMessage)
            )
        }
}
