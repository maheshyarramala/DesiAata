package com.example.domain

import com.example.core.model.GameAvailabilityStatus
import com.example.core.model.GameCategory
import com.example.core.model.GameId
import com.example.core.model.MembershipTier
import com.example.core.monetization.Bundle1NoOpAdService
import com.example.core.monetization.Bundle1UnavailablePurchaseRepository
import com.example.core.monetization.LocalPlanCatalogSubscriptionRepository
import com.example.core.monetization.OfflineFreeEntitlementRepository
import com.example.core.monetization.PurchaseAvailability
import com.example.domain.game.GameRegistry
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GameRegistryAndMonetizationTest {

    private val registry = GameRegistry()

    @Test
    fun `registry contains all eight unique games`() {
        val games = registry.getAllGames()
        assertEquals(8, games.size)
        assertEquals(GameId.entries.toSet(), games.map { it.id }.toSet())
        assertEquals(8, games.map { it.rulesetId }.distinct().size)
    }

    @Test
    fun `all registered games have valid metadata and offline support`() {
        registry.getAllGames().forEach { game ->
            assertTrue(game.displayName.isNotBlank())
            assertTrue(game.shortDescription.isNotBlank())
            assertTrue(game.detailedDescription.isNotBlank())
            assertTrue(game.traditionalOrigin.isNotBlank())
            assertTrue(game.minPlayers in 1..game.maxPlayers)
            assertTrue(game.offlineSupported)
        }
    }

    @Test
    fun `all eight games are playable at 1_0_0 with offline AI across all games`() {
        val featured = registry.getFeaturedGame()
        assertEquals(GameId.PULI_MEKA, featured.id)
        assertEquals(GameAvailabilityStatus.PLAYABLE, featured.availabilityStatus)
        assertEquals(com.example.core.model.AiSupportStatus.AVAILABLE_OFFLINE, featured.aiSupportStatus)
        assertEquals("1.0.0", featured.version)
        assertEquals(1, featured.implementationOrder)

        val otherGames = registry.getAllGames().filter { it.id != GameId.PULI_MEKA }
        assertEquals(7, otherGames.size)
        assertTrue(otherGames.all { it.availabilityStatus == GameAvailabilityStatus.PLAYABLE })
        assertTrue(otherGames.all { it.version == "1.0.0" })
        val snakes = otherGames.first { it.id == GameId.SNAKES_AND_LADDERS }
        assertEquals(com.example.core.model.AiSupportStatus.AUTOMATED_OPPONENT, snakes.aiSupportStatus)
        assertTrue(
            otherGames.filter { it.id != GameId.SNAKES_AND_LADDERS }
                .all { it.aiSupportStatus == com.example.core.model.AiSupportStatus.AVAILABLE_OFFLINE }
        )
    }

    @Test
    fun `search and category filtering returns accurate matches`() {
        val huntGames = registry.searchAndFilter(query = "", category = GameCategory.STRATEGY_HUNT)
        assertEquals(setOf(GameId.PULI_MEKA, GameId.ALQUERQUE), huntGames.map { it.id }.toSet())

        val queryMatch = registry.searchAndFilter(query = "Paramapada", category = null)
        assertEquals(listOf(GameId.SNAKES_AND_LADDERS), queryMatch.map { it.id })
    }

    @Test
    fun `monetization plans exclude any lifetime tier and stay inactive in bundle 1`() = runTest {
        val subscriptionRepo = LocalPlanCatalogSubscriptionRepository()
        val plans = subscriptionRepo.getAvailablePlans()
        assertEquals(
            listOf(MembershipTier.FREE, MembershipTier.PREMIUM_MONTHLY, MembershipTier.PREMIUM_YEARLY),
            plans
        )
        assertFalse(plans.any { it.title.contains("Lifetime", ignoreCase = true) })
        assertEquals("₹49", MembershipTier.PREMIUM_MONTHLY.priceDisplay)
        assertEquals("₹399", MembershipTier.PREMIUM_YEARLY.priceDisplay)

        val adService = Bundle1NoOpAdService()
        assertFalse(adService.isReady())
        assertFalse(adService.isAdsEnabledForTier.first())

        val purchaseRepo = Bundle1UnavailablePurchaseRepository()
        assertEquals(
            PurchaseAvailability.UnavailableInOfflineFoundation,
            purchaseRepo.availability.first()
        )

        val entitlements = OfflineFreeEntitlementRepository().entitlements.first()
        assertEquals(MembershipTier.FREE, entitlements.tier)
        assertFalse(entitlements.isAdFree)
        assertNotNull(registry.getGameById(GameId.PACHISI))
    }
}
