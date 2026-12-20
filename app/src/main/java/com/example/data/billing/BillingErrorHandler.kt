package com.example.data.billing

import com.android.billingclient.api.BillingClient.BillingResponseCode
import com.example.domain.monetization.BillingError
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BillingErrorHandler @Inject constructor() {

    fun mapResponseCode(responseCode: Int, debugMessage: String = ""): BillingError =
        when (responseCode) {
            BillingResponseCode.USER_CANCELED -> BillingError.UserCancelled()
            BillingResponseCode.SERVICE_UNAVAILABLE,
            BillingResponseCode.NETWORK_ERROR -> BillingError.NetworkUnavailable()
            BillingResponseCode.BILLING_UNAVAILABLE,
            BillingResponseCode.FEATURE_NOT_SUPPORTED -> BillingError.BillingUnavailable()
            BillingResponseCode.SERVICE_DISCONNECTED -> BillingError.ServiceDisconnected()
            BillingResponseCode.ITEM_ALREADY_OWNED -> BillingError.ItemAlreadyOwned()
            BillingResponseCode.ITEM_UNAVAILABLE -> BillingError.ProductUnavailable()
            BillingResponseCode.DEVELOPER_ERROR -> BillingError.DeveloperError()
            BillingResponseCode.ERROR -> BillingError.PurchaseFailed(
                if (debugMessage.isNotBlank() && debugMessage.length < 120) {
                    "Google Play reported an error. Please try again later."
                } else {
                    "Google Play could not process the request right now."
                }
            )
            else -> BillingError.Unknown()
        }

    fun formatBillingPeriodLabel(isoPeriod: String): String = when (isoPeriod.uppercase()) {
        "P1W" -> "per week"
        "P1M" -> "per month"
        "P3M" -> "every 3 months"
        "P6M" -> "every 6 months"
        "P1Y" -> "per year"
        else -> isoPeriod.ifBlank { "recurring" }
    }
}
