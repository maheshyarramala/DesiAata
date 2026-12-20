package com.example

import com.android.billingclient.api.BillingClient.BillingResponseCode
import com.example.data.billing.BillingErrorHandler
import com.example.data.billing.LocalClientPurchaseVerifier
import com.example.data.billing.PurchaseProcessor
import com.example.domain.monetization.BillingError
import com.example.domain.monetization.BoardTheme
import com.example.domain.monetization.CachedEntitlement
import com.example.domain.monetization.EntitlementSnapshot
import com.example.domain.monetization.EntitlementState
import com.example.domain.monetization.EntitlementStateResolver
import com.example.domain.monetization.FeatureEntitlementMatrix
import com.example.domain.monetization.PlayEntitlementRepository
import com.example.domain.monetization.ProductCatalog
import com.example.domain.monetization.PurchaseOutcome
import com.example.domain.monetization.PurchaseRecord
import com.example.domain.monetization.PurchaseVerificationResult
import com.example.domain.monetization.RawPurchaseState
import com.example.domain.monetization.SubscriptionPlan
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.TimeUnit

class Bundle9EntitlementAndBillingTest {

    private val nowMs = 1_760_000_000_000L

    @Test
    fun `resolver handles all seven entitlement states accurately`() {
        val free = EntitlementStateResolver.resolve(CachedEntitlement(state = EntitlementState.FREE), nowMs, true)
        assertEquals(EntitlementState.FREE, free.effectiveState)
        assertFalse(free.isPremiumActive)
        assertFalse(free.shouldSuppressAds)

        val active = EntitlementStateResolver.resolve(
            CachedEntitlement(
                state = EntitlementState.PREMIUM_ACTIVE,
                productId = ProductCatalog.YEARLY_PRODUCT_ID,
                lastVerifiedEpochMs = nowMs - 10_000L,
                autoRenewing = true
            ),
            nowMs,
            billingReachable = true
        )
        assertEquals(EntitlementState.PREMIUM_ACTIVE, active.effectiveState)
        assertEquals(SubscriptionPlan.YEARLY, active.activePlan)
        assertTrue(active.isPremiumActive)
        assertTrue(active.shouldSuppressAds)

        val pending = EntitlementStateResolver.resolve(
            CachedEntitlement(state = EntitlementState.PREMIUM_PENDING, productId = ProductCatalog.MONTHLY_PRODUCT_ID),
            nowMs,
            billingReachable = true
        )
        assertEquals(EntitlementState.PREMIUM_PENDING, pending.effectiveState)
        assertFalse(pending.isPremiumActive)
        assertFalse(pending.shouldSuppressAds)

        val grace = EntitlementStateResolver.resolve(
            CachedEntitlement(
                state = EntitlementState.PREMIUM_GRACE_PERIOD,
                productId = ProductCatalog.MONTHLY_PRODUCT_ID,
                lastVerifiedEpochMs = nowMs - 5_000L,
                expiryEpochMs = nowMs + TimeUnit.DAYS.toMillis(3)
            ),
            nowMs,
            billingReachable = true
        )
        assertEquals(EntitlementState.PREMIUM_GRACE_PERIOD, grace.effectiveState)
        assertTrue(grace.isPremiumActive)
        assertTrue(grace.shouldSuppressAds)

        val onHold = EntitlementStateResolver.resolve(
            CachedEntitlement(state = EntitlementState.PREMIUM_ON_HOLD, productId = ProductCatalog.MONTHLY_PRODUCT_ID),
            nowMs,
            billingReachable = true
        )
        assertEquals(EntitlementState.PREMIUM_ON_HOLD, onHold.effectiveState)
        assertFalse(onHold.isPremiumActive)

        val expired = EntitlementStateResolver.resolve(
            CachedEntitlement(state = EntitlementState.PREMIUM_EXPIRED, productId = ProductCatalog.MONTHLY_PRODUCT_ID),
            nowMs,
            billingReachable = true
        )
        assertEquals(EntitlementState.PREMIUM_EXPIRED, expired.effectiveState)
        assertFalse(expired.isPremiumActive)

        val unknown = EntitlementStateResolver.resolve(
            CachedEntitlement(state = EntitlementState.PREMIUM_UNKNOWN, productId = ProductCatalog.MONTHLY_PRODUCT_ID),
            nowMs,
            billingReachable = false
        )
        assertEquals(EntitlementState.PREMIUM_UNKNOWN, unknown.effectiveState)
        assertFalse(unknown.isPremiumActive)
    }

    @Test
    fun `offline cache preserves active entitlement within grace window and marks unknown after window`() {
        val withinGrace = EntitlementStateResolver.resolve(
            CachedEntitlement(
                state = EntitlementState.PREMIUM_ACTIVE,
                productId = ProductCatalog.MONTHLY_PRODUCT_ID,
                lastVerifiedEpochMs = nowMs - TimeUnit.DAYS.toMillis(3),
                autoRenewing = true,
                offlineGraceWindowMs = TimeUnit.DAYS.toMillis(7)
            ),
            nowMs,
            billingReachable = false
        )
        assertEquals(EntitlementState.PREMIUM_ACTIVE, withinGrace.effectiveState)
        assertTrue(withinGrace.isOfflineGraceApplied)
        assertTrue(withinGrace.isPremiumActive)

        val pastGrace = EntitlementStateResolver.resolve(
            CachedEntitlement(
                state = EntitlementState.PREMIUM_ACTIVE,
                productId = ProductCatalog.MONTHLY_PRODUCT_ID,
                lastVerifiedEpochMs = nowMs - TimeUnit.DAYS.toMillis(10),
                autoRenewing = true,
                offlineGraceWindowMs = TimeUnit.DAYS.toMillis(7)
            ),
            nowMs,
            billingReachable = false
        )
        assertEquals(EntitlementState.PREMIUM_UNKNOWN, pastGrace.effectiveState)
        assertFalse(pastGrace.isPremiumActive)
    }

    @Test
    fun `explicit past expiry on non-renewing subscription transitions to expired`() {
        val resolved = EntitlementStateResolver.resolve(
            CachedEntitlement(
                state = EntitlementState.PREMIUM_ACTIVE,
                productId = ProductCatalog.MONTHLY_PRODUCT_ID,
                lastVerifiedEpochMs = nowMs - 1_000L,
                expiryEpochMs = nowMs - 500L,
                autoRenewing = false
            ),
            nowMs,
            billingReachable = false
        )
        assertEquals(EntitlementState.PREMIUM_EXPIRED, resolved.effectiveState)
        assertFalse(resolved.isPremiumActive)
    }

    @Test
    fun `feature matrix enforces free profile limit without locking themes for premium or active preview`() {
        val freeSnap = EntitlementSnapshot(
            effectiveState = EntitlementState.FREE,
            selectedBoardTheme = BoardTheme.ROYAL_SLATE,
            temporaryThemeUnlockKey = BoardTheme.ROYAL_SLATE.storageKey,
            temporaryThemeUnlockExpiryMs = nowMs + 60_000L
        )
        assertTrue(FeatureEntitlementMatrix.canCreateAdditionalProfile(2, freeSnap))
        assertFalse(FeatureEntitlementMatrix.canCreateAdditionalProfile(3, freeSnap))
        assertFalse(FeatureEntitlementMatrix.canCreateAdditionalProfile(5, freeSnap))
        assertTrue(FeatureEntitlementMatrix.isBoardThemeUnlocked(BoardTheme.CLASSIC_TEAK, freeSnap, nowMs))
        assertTrue(FeatureEntitlementMatrix.isBoardThemeUnlocked(BoardTheme.ROYAL_SLATE, freeSnap, nowMs))
        assertFalse(FeatureEntitlementMatrix.isBoardThemeUnlocked(BoardTheme.ROYAL_SLATE, freeSnap, nowMs + 120_000L))
        assertFalse(FeatureEntitlementMatrix.isBoardThemeUnlocked(BoardTheme.ANTIQUE_BRASS, freeSnap, nowMs))

        val premiumSnap = EntitlementSnapshot(
            effectiveState = EntitlementState.PREMIUM_ACTIVE,
            activePlan = SubscriptionPlan.YEARLY,
            productId = ProductCatalog.YEARLY_PRODUCT_ID
        )
        assertTrue(FeatureEntitlementMatrix.canCreateAdditionalProfile(10, premiumSnap))
        assertTrue(FeatureEntitlementMatrix.isBoardThemeUnlocked(BoardTheme.ANTIQUE_BRASS, premiumSnap, nowMs))
        assertTrue(FeatureEntitlementMatrix.isBoardThemeUnlocked(BoardTheme.EMERALD_COURTYARD, premiumSnap, nowMs))
    }

    @Test
    fun `purchase record toString redacts sensitive token and orderId`() {
        val record = PurchaseRecord(
            productIds = listOf(ProductCatalog.MONTHLY_PRODUCT_ID),
            purchaseToken = "super-secret-token-12345",
            orderId = "GPA.1234-5678-9012-34567",
            purchaseTimeEpochMs = nowMs,
            purchaseState = RawPurchaseState.PURCHASED,
            isAcknowledged = false,
            isAutoRenewing = true
        )
        val rendered = record.toString()
        assertFalse(rendered.contains("super-secret-token-12345"))
        assertFalse(rendered.contains("GPA.1234"))
        assertTrue(rendered.contains("token=<redacted>"))
    }

    @Test
    fun `local verifier rejects invalid purchases and accepts valid subscription`() = runTest {
        val verifier = LocalClientPurchaseVerifier()
        val missingToken = PurchaseRecord(
            listOf(ProductCatalog.MONTHLY_PRODUCT_ID), "", "o1", nowMs, RawPurchaseState.PURCHASED, false, true
        )
        assertTrue(verifier.verify(missingToken) is PurchaseVerificationResult.Rejected)

        val unknownProduct = PurchaseRecord(
            listOf("fake_lifetime_sku"), "tok", "o2", nowMs, RawPurchaseState.PURCHASED, false, false
        )
        assertTrue(verifier.verify(unknownProduct) is PurchaseVerificationResult.Rejected)

        val valid = PurchaseRecord(
            listOf(ProductCatalog.YEARLY_PRODUCT_ID), "valid-tok", "o3", nowMs, RawPurchaseState.PURCHASED, false, true
        )
        assertEquals(PurchaseVerificationResult.Verified, verifier.verify(valid))
    }

    @Test
    fun `purchase processor handles ack success, ack failure, pending, and restore clearing`() = runTest {
        val repo = FakePlayEntitlementRepository()
        val processor = PurchaseProcessor(LocalClientPurchaseVerifier(), repo)

        var ackCalls = 0
        val purchase = PurchaseRecord(
            productIds = listOf(ProductCatalog.YEARLY_PRODUCT_ID),
            purchaseToken = "tok-1",
            orderId = "ord-1",
            purchaseTimeEpochMs = nowMs,
            purchaseState = RawPurchaseState.PURCHASED,
            isAcknowledged = false,
            isAutoRenewing = true
        )

        val ackFail = processor.processPurchases(
            purchases = listOf(purchase),
            acknowledge = { Result.failure(IllegalStateException("Network fail")) },
            nowEpochMs = nowMs
        )
        assertTrue(ackFail is PurchaseOutcome.Error)
        assertTrue((ackFail as PurchaseOutcome.Error).error is BillingError.AcknowledgementFailed)
        assertTrue(repo.entitlement.value.pendingAcknowledgement)

        val ackOk = processor.processPurchases(
            purchases = listOf(purchase),
            acknowledge = { ackCalls++; Result.success(Unit) },
            nowEpochMs = nowMs
        )
        assertTrue(ackOk is PurchaseOutcome.Success)
        assertEquals(1, ackCalls)
        assertTrue(repo.entitlement.value.isPremiumActive)
        assertFalse(repo.entitlement.value.pendingAcknowledgement)

        val pendingRecord = purchase.copy(purchaseToken = "tok-pending", purchaseState = RawPurchaseState.PENDING)
        val pendingResult = processor.processPurchases(
            purchases = listOf(pendingRecord),
            acknowledge = { Result.success(Unit) },
            nowEpochMs = nowMs
        )
        assertTrue(pendingResult is PurchaseOutcome.Pending)
        assertEquals(EntitlementState.PREMIUM_PENDING, repo.entitlement.value.effectiveState)

        // Restore with empty list transitions previously active subscription to expired.
        repo.updateFromPlayPurchase(EntitlementState.PREMIUM_ACTIVE, ProductCatalog.YEARLY_PRODUCT_ID, 0L, true, false, nowMs)
        val cleared = processor.syncNoActivePurchasesFound(nowMs)
        assertEquals(EntitlementState.PREMIUM_EXPIRED, cleared.effectiveState)
    }

    @Test
    fun `billing error handler maps Play response codes and ISO periods`() {
        val handler = BillingErrorHandler()
        assertTrue(handler.mapResponseCode(BillingResponseCode.USER_CANCELED) is BillingError.UserCancelled)
        assertTrue(handler.mapResponseCode(BillingResponseCode.BILLING_UNAVAILABLE) is BillingError.BillingUnavailable)
        assertTrue(handler.mapResponseCode(BillingResponseCode.SERVICE_DISCONNECTED) is BillingError.ServiceDisconnected)
        assertTrue(handler.mapResponseCode(BillingResponseCode.ITEM_ALREADY_OWNED) is BillingError.ItemAlreadyOwned)
        assertTrue(handler.mapResponseCode(BillingResponseCode.NETWORK_ERROR) is BillingError.NetworkUnavailable)
        assertEquals("per month", handler.formatBillingPeriodLabel("P1M"))
        assertEquals("per year", handler.formatBillingPeriodLabel("P1Y"))
    }

    private class FakePlayEntitlementRepository : PlayEntitlementRepository {
        private val _entitlement = MutableStateFlow(EntitlementSnapshot())
        override val entitlement: StateFlow<EntitlementSnapshot> = _entitlement
        private val _reachable = MutableStateFlow(true)
        override val isBillingReachable: StateFlow<Boolean> = _reachable

        override suspend fun refreshFromCache(nowEpochMs: Long) = Unit

        override suspend fun updateFromPlayPurchase(
            state: EntitlementState,
            productId: String?,
            expiryEpochMs: Long,
            autoRenewing: Boolean,
            pendingAcknowledgement: Boolean,
            nowEpochMs: Long
        ): EntitlementSnapshot {
            val snap = EntitlementSnapshot(
                effectiveState = state,
                activePlan = if (state.grantsPremiumAccess) SubscriptionPlan.fromProductId(productId) else SubscriptionPlan.FREE,
                productId = productId,
                lastVerifiedEpochMs = nowEpochMs,
                expiryEpochMs = expiryEpochMs,
                autoRenewing = autoRenewing,
                pendingAcknowledgement = pendingAcknowledgement
            )
            _entitlement.value = snap
            return snap
        }

        override suspend fun setBillingReachable(reachable: Boolean, nowEpochMs: Long) {
            _reachable.value = reachable
        }

        override suspend fun selectBoardTheme(theme: BoardTheme) = Unit

        override suspend fun grantTemporaryThemeUnlock(theme: BoardTheme, durationMs: Long, nowEpochMs: Long) = Unit
    }
}
