package com.example.data.billing

import com.example.domain.monetization.ProductCatalog
import com.example.domain.monetization.PurchaseRecord
import com.example.domain.monetization.PurchaseVerificationResult
import com.example.domain.monetization.PurchaseVerifier
import com.example.domain.monetization.RawPurchaseState
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Local structural purchase verifier used while DesiAata remains offline-first without a backend.
 *
 * LIMITATION: Client-side verification cannot defend against binary patching or fake billing
 * responses on compromised devices. Before scaling paid monetization, replace or augment this
 * binding with a backend service verifying purchase tokens via the Google Play Developer API.
 */
@Singleton
class LocalClientPurchaseVerifier @Inject constructor() : PurchaseVerifier {

    override suspend fun verify(purchase: PurchaseRecord): PurchaseVerificationResult {
        if (purchase.purchaseToken.isBlank()) {
            return PurchaseVerificationResult.Rejected("Missing purchase token.")
        }
        val knownProduct = purchase.productIds.any { ProductCatalog.isKnownSubscription(it) }
        if (!knownProduct) {
            return PurchaseVerificationResult.Rejected("Unknown subscription product ID.")
        }
        if (purchase.purchaseState == RawPurchaseState.UNSPECIFIED) {
            return PurchaseVerificationResult.Rejected("Unspecified purchase state.")
        }
        return PurchaseVerificationResult.Verified
    }
}
