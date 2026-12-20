package com.example.data.billing

import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.QueryProductDetailsParams
import com.example.domain.monetization.BillingError
import com.example.domain.monetization.ProductCatalog
import com.example.domain.monetization.ProductQueryResult
import com.example.domain.monetization.SubscriptionOffer
import com.example.domain.monetization.SubscriptionPlan
import com.example.domain.monetization.SubscriptionProduct
import kotlinx.coroutines.suspendCancellableCoroutine
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume

/**
 * Queries live localized subscription pricing and offers from Google Play Billing 9.x.
 * Never fabricates or hardcodes prices when Play Console products are unavailable.
 */
@Singleton
class SubscriptionManager @Inject constructor(
    private val errorHandler: BillingErrorHandler
) {
    private val cachedProductDetails = mutableMapOf<String, ProductDetails>()

    fun getCachedProductDetails(productId: String): ProductDetails? =
        cachedProductDetails[productId]

    suspend fun querySubscriptionProducts(client: BillingClient): ProductQueryResult {
        val productList = ProductCatalog.ALL_SUBSCRIPTION_IDS.map { productId ->
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(productId)
                .setProductType(BillingClient.ProductType.SUBS)
                .build()
        }
        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(productList)
            .build()

        return suspendCancellableCoroutine { cont ->
            val resumed = AtomicBoolean(false)
            client.queryProductDetailsAsync(params) { billingResult, queryResult ->
                if (resumed.compareAndSet(false, true) && cont.isActive) {
                    if (billingResult.responseCode != BillingClient.BillingResponseCode.OK) {
                        val error = errorHandler.mapResponseCode(
                            billingResult.responseCode,
                            billingResult.debugMessage
                        )
                        cont.resume(ProductQueryResult.Failure(error))
                        return@queryProductDetailsAsync
                    }

                    val detailsList = queryResult.productDetailsList
                    val unfetchedIds = queryResult.unfetchedProductList.map { it.productId }
                    cachedProductDetails.clear()
                    detailsList.forEach { cachedProductDetails[it.productId] = it }

                    val mapped = detailsList
                        .mapNotNull(::mapProductDetails)
                        .sortedBy { product ->
                            when (product.plan) {
                                SubscriptionPlan.MONTHLY -> 0
                                SubscriptionPlan.YEARLY -> 1
                                SubscriptionPlan.FREE -> 2
                            }
                        }

                    if (mapped.isEmpty()) {
                        cont.resume(
                            ProductQueryResult.Failure(BillingError.ProductUnavailable())
                        )
                    } else {
                        cont.resume(
                            ProductQueryResult.Success(
                                products = mapped,
                                unfetchedProductIds = unfetchedIds
                            )
                        )
                    }
                }
            }
        }
    }

    private fun mapProductDetails(details: ProductDetails): SubscriptionProduct? {
        val plan = ProductCatalog.planForProductId(details.productId)
        if (plan == SubscriptionPlan.FREE) return null

        val offers = details.subscriptionOfferDetails.orEmpty().mapNotNull { offer ->
            val recurringPhase = offer.pricingPhases.pricingPhaseList.lastOrNull()
                ?: return@mapNotNull null
            SubscriptionOffer(
                offerToken = offer.offerToken,
                basePlanId = offer.basePlanId,
                formattedPrice = recurringPhase.formattedPrice,
                priceAmountMicros = recurringPhase.priceAmountMicros,
                priceCurrencyCode = recurringPhase.priceCurrencyCode,
                billingPeriodIso = recurringPhase.billingPeriod,
                billingPeriodLabel = errorHandler.formatBillingPeriodLabel(recurringPhase.billingPeriod),
                offerTags = offer.offerTags
            )
        }

        if (offers.isEmpty()) return null

        return SubscriptionProduct(
            productId = details.productId,
            plan = plan,
            title = details.name.ifBlank { plan.displayName },
            description = details.description,
            offers = offers
        )
    }
}
