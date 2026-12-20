package com.example.data.billing

import android.content.Context
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.PurchasesUpdatedListener
import com.example.domain.monetization.BillingConnectionState
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume

/**
 * Manages a single Play Billing 9.x client connection lifecycle with auto-reconnection.
 */
@Singleton
class BillingConnectionManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val _connectionState = MutableStateFlow(BillingConnectionState.DISCONNECTED)
    val connectionState: StateFlow<BillingConnectionState> = _connectionState.asStateFlow()

    private val connectMutex = Mutex()
    private var billingClient: BillingClient? = null
    private var purchasesListener: PurchasesUpdatedListener? = null

    fun setPurchasesUpdatedListener(listener: PurchasesUpdatedListener) {
        purchasesListener = listener
    }

    fun getOrCreateClient(): BillingClient {
        billingClient?.let { return it }
        val pendingParams = PendingPurchasesParams.newBuilder()
            .enableOneTimeProducts()
            .enablePrepaidPlans()
            .build()

        val client = BillingClient.newBuilder(context)
            .setListener { billingResult, purchases ->
                purchasesListener?.onPurchasesUpdated(billingResult, purchases)
            }
            .enablePendingPurchases(pendingParams)
            .enableAutoServiceReconnection()
            .build()
        billingClient = client
        return client
    }

    suspend fun ensureConnected(): Boolean = connectMutex.withLock {
        val client = try {
            getOrCreateClient()
        } catch (_: Throwable) {
            _connectionState.value = BillingConnectionState.UNAVAILABLE
            return false
        }

        if (client.isReady) {
            _connectionState.value = BillingConnectionState.CONNECTED
            return true
        }

        _connectionState.value = BillingConnectionState.CONNECTING
        val connected = suspendCancellableCoroutine { cont ->
            val resumed = AtomicBoolean(false)
            try {
                client.startConnection(object : BillingClientStateListener {
                    override fun onBillingSetupFinished(billingResult: BillingResult) {
                        val ok = billingResult.responseCode == BillingClient.BillingResponseCode.OK
                        _connectionState.value = if (ok) {
                            BillingConnectionState.CONNECTED
                        } else {
                            BillingConnectionState.UNAVAILABLE
                        }
                        if (resumed.compareAndSet(false, true) && cont.isActive) {
                            cont.resume(ok)
                        }
                    }

                    override fun onBillingServiceDisconnected() {
                        _connectionState.value = BillingConnectionState.DISCONNECTED
                        if (resumed.compareAndSet(false, true) && cont.isActive) {
                            cont.resume(false)
                        }
                    }
                })
            } catch (_: Throwable) {
                _connectionState.value = BillingConnectionState.UNAVAILABLE
                if (resumed.compareAndSet(false, true) && cont.isActive) {
                    cont.resume(false)
                }
            }
        }
        return connected
    }

    fun disconnect() {
        runCatching { billingClient?.endConnection() }
        billingClient = null
        _connectionState.value = BillingConnectionState.DISCONNECTED
    }
}
