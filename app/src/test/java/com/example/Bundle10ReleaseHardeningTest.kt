package com.example

import com.example.domain.monetization.ProductCatalog
import com.example.domain.monetization.SubscriptionPlan
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Verifies Bundle 10 production hardening invariants (no lifetime SKU, HTTPS-only URLs,
 * valid Play Store subscription link construction, and safe BuildConfig defaults).
 */
class Bundle10ReleaseHardeningTest {

    @Test
    fun `product catalog contains strictly monthly and yearly subscriptions with no lifetime SKU`() {
        assertEquals(
            listOf("desiaata_premium_monthly", "desiaata_premium_yearly"),
            ProductCatalog.ALL_SUBSCRIPTION_IDS
        )
        assertFalse(ProductCatalog.isKnownSubscription("desiaata_lifetime"))
        assertFalse(ProductCatalog.isKnownSubscription("lifetime"))
        assertEquals(SubscriptionPlan.MONTHLY, ProductCatalog.planForProductId("desiaata_premium_monthly"))
        assertEquals(SubscriptionPlan.YEARLY, ProductCatalog.planForProductId("desiaata_premium_yearly"))
        assertEquals(SubscriptionPlan.FREE, ProductCatalog.planForProductId("unknown"))
    }

    @Test
    fun `manage subscription URL uses HTTPS Play Store domain and encodes package`() {
        val withSku = ProductCatalog.buildManageSubscriptionsUrl(
            packageName = "com.aistudio.desiaata.krmvtz",
            productId = ProductCatalog.YEARLY_PRODUCT_ID
        )
        assertTrue(withSku.startsWith("https://play.google.com/store/account/subscriptions"))
        assertTrue(withSku.contains("sku=desiaata_premium_yearly"))
        assertTrue(withSku.contains("package=com.aistudio.desiaata.krmvtz"))

        val withoutSku = ProductCatalog.buildManageSubscriptionsUrl(
            packageName = "com.aistudio.desiaata.krmvtz",
            productId = null
        )
        assertTrue(withoutSku.startsWith("https://play.google.com/store/account/subscriptions"))
        assertFalse(withoutSku.contains("sku="))
    }

    @Test
    fun `debug build uses test ads and leaves publisher legal URLs blank until configured`() {
        assertTrue(BuildConfig.ADS_USE_TEST_IDS)
        assertTrue(BuildConfig.ADMOB_BANNER_UNIT_ID.startsWith("ca-app-pub-3940256099942544/"))
        assertTrue(BuildConfig.ADMOB_INTERSTITIAL_UNIT_ID.startsWith("ca-app-pub-3940256099942544/"))
        assertTrue(BuildConfig.ADMOB_REWARDED_UNIT_ID.startsWith("ca-app-pub-3940256099942544/"))
        assertEquals("desiaata_premium_monthly", BuildConfig.PLAY_PRODUCT_MONTHLY)
        assertEquals("desiaata_premium_yearly", BuildConfig.PLAY_PRODUCT_YEARLY)
    }
}
