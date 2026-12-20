package com.example.data.billing

import com.example.domain.monetization.BillingError
import com.example.domain.monetization.EntitlementSnapshot
import com.example.domain.monetization.EntitlementState
import com.example.domain.monetization.PlayEntitlementRepository
import com.example.domain.monetization.ProductCatalog
import com.example.domain.monetization.PurchaseOutcome
import com.example.domain.monetization.PurchaseRecord
import com.example.domain.monetization.PurchaseVerificationResult
import com.example.domain.monetization.PurchaseVerifier
import com.example.domain.monetization.RawPurchaseState
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Validates, deduplicates, acknowledges, and maps Play purchases into app entitlements.
 */
@Singleton
class PurchaseProcessor @Inject constructor(
    private val purchaseVerifier: PurchaseVerifier,
    private val entitlementRepository: PlayEntitlementRepository
) {
    private val mutex = Mutex()
    private val inFlightTokens = mutableSetOf<String>()

    suspend fun processPurchases(
        purchases: List<PurchaseRecord>,
        acknowledge: suspend (purchaseToken: String) -> Result<Unit>,
        nowEpochMs: Long = System.currentTimeMillis()
    ): PurchaseOutcome = mutex.withLock {
        val relevant = purchases.filter { record ->
            record.productIds.any { ProductCatalog.isKnownSubscription(it) }
        }
        if (relevant.isEmpty()) {
            return PurchaseOutcome.Error(BillingError.ProductUnavailable("No matching DesiAata subscription found."))
        }

        // Prefer an active PURCHASED subscription if multiple records exist (e.g. plan change).
        val ordered = relevant.sortedByDescending {
            when (it.purchaseState) {
                RawPurchaseState.PURCHASED -> 3
                RawPurchaseState.PENDING -> 2
                RawPurchaseState.UNSPECIFIED -> 1
            }
        }

        val target = ordered.first()
        val productId = target.productIds.firstOrNull { ProductCatalog.isKnownSubscription(it) }
            ?: return PurchaseOutcome.Error(BillingError.ProductUnavailable())

        when (val verifyResult = purchaseVerifier.verify(target)) {
            is PurchaseVerificationResult.Rejected -> {
                return PurchaseOutcome.Error(BillingError.PurchaseFailed(verifyResult.reason))
            }
            PurchaseVerificationResult.PendingBackendVerification -> {
                val pendingSnapshot = entitlementRepository.updateFromPlayPurchase(
                    state = EntitlementState.PREMIUM_PENDING,
                    productId = productId,
                    expiryEpochMs = 0L,
                    autoRenewing = target.isAutoRenewing,
                    pendingAcknowledgement = !target.isAcknowledged,
                    nowEpochMs = nowEpochMs
                )
                return PurchaseOutcome.Success(pendingSnapshot)
            }
            PurchaseVerificationResult.Verified -> Unit
        }

        return when (target.purchaseState) {
            RawPurchaseState.PENDING -> {
                entitlementRepository.updateFromPlayPurchase(
                    state = EntitlementState.PREMIUM_PENDING,
                    productId = productId,
                    expiryEpochMs = 0L,
                    autoRenewing = target.isAutoRenewing,
                    pendingAcknowledgement = false,
                    nowEpochMs = nowEpochMs
                )
                PurchaseOutcome.Pending(productId)
            }
            RawPurchaseState.UNSPECIFIED -> {
                PurchaseOutcome.Error(BillingError.PurchaseFailed("Purchase state could not be confirmed."))
            }
            RawPurchaseState.PURCHASED -> {
                if (target.purchaseToken in inFlightTokens && !target.isAcknowledged) {
                    return PurchaseOutcome.Error(BillingError.AcknowledgementFailed())
                }

                var pendingAck = !target.isAcknowledged
                if (pendingAck) {
                    inFlightTokens.add(target.purchaseToken)
                    val ackResult = try {
                        acknowledge(target.purchaseToken)
                    } finally {
                        inFlightTokens.remove(target.purchaseToken)
                    }
                    if (ackResult.isSuccess) {
                        pendingAck = false
                    } else {
                        // Persist state with pendingAck=true so Play Billing retries cleanly on next sync.
                        val state = mapActiveState(target)
                        entitlementRepository.updateFromPlayPurchase(
                            state = state,
                            productId = productId,
                            expiryEpochMs = 0L,
                            autoRenewing = target.isAutoRenewing,
                            pendingAcknowledgement = true,
                            nowEpochMs = nowEpochMs
                        )
                        return PurchaseOutcome.Error(BillingError.AcknowledgementFailed())
                    }
                }

                val targetState = mapActiveState(target)
                val snapshot = entitlementRepository.updateFromPlayPurchase(
                    state = targetState,
                    productId = productId,
                    expiryEpochMs = 0L,
                    autoRenewing = target.isAutoRenewing,
                    pendingAcknowledgement = pendingAck,
                    nowEpochMs = nowEpochMs
                )
                PurchaseOutcome.Success(snapshot)
            }
        }
    }

    suspend fun syncNoActivePurchasesFound(
        nowEpochMs: Long = System.currentTimeMillis()
    ): EntitlementSnapshot {
        val current = entitlementRepository.entitlement.value
        val nextState = if (current.effectiveState.grantsPremiumAccess) {
            EntitlementState.PREMIUM_EXPIRED
        } else {
            EntitlementState.FREE
        }
        return entitlementRepository.updateFromPlayPurchase(
            state = nextState,
            productId = if (nextState == EntitlementState.FREE) null else current.productId,
            expiryEpochMs = 0L,
            autoRenewing = false,
            pendingAcknowledgement = false,
            nowEpochMs = nowEpochMs
        )
    }

    private fun mapActiveState(record: PurchaseRecord): EntitlementState = when {
        record.isOnHold -> EntitlementState.PREMIUM_ON_HOLD
        record.isGracePeriod -> EntitlementState.PREMIUM_GRACE_PERIOD
        else -> EntitlementState.PREMIUM_ACTIVE
    }
}
