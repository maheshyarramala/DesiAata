package com.example.core.monetization

import com.example.core.model.MembershipTier
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Architectural boundary for future AdMob integration.
 * Bundle 1 uses a no-op offline implementation.
 */
interface AdService {
    val isAdsEnabledForTier: Flow<Boolean>
    fun isReady(): Boolean
}

/**
 * Architectural boundary for future Google Play Billing subscriptions.
 * Supports Free, Monthly (₹49/mo), and Yearly (₹399/yr) only. No lifetime tier.
 */
interface SubscriptionRepository {
    fun getAvailablePlans(): List<MembershipTier>
    val currentTier: Flow<MembershipTier>
}

sealed interface PurchaseAvailability {
    data object UnavailableInOfflineFoundation : PurchaseAvailability
    data class Ready(val productIds: List<String>) : PurchaseAvailability
}

interface PurchaseRepository {
    val availability: Flow<PurchaseAvailability>
}

data class UserEntitlements(
    val tier: MembershipTier,
    val isAdFree: Boolean,
    val hasPremiumThemes: Boolean,
    val hasAdvancedAi: Boolean,
    val hasAdvancedStats: Boolean,
    val hasPremiumChallenges: Boolean
)

interface EntitlementRepository {
    val entitlements: Flow<UserEntitlements>
}

@Singleton
class Bundle1NoOpAdService @Inject constructor() : AdService {
    private val _adsEnabled = MutableStateFlow(false)
    override val isAdsEnabledForTier: Flow<Boolean> = _adsEnabled.asStateFlow()
    override fun isReady(): Boolean = false
}

@Singleton
class LocalPlanCatalogSubscriptionRepository @Inject constructor() : SubscriptionRepository {
    private val _currentTier = MutableStateFlow(MembershipTier.FREE)
    override val currentTier: Flow<MembershipTier> = _currentTier.asStateFlow()

    override fun getAvailablePlans(): List<MembershipTier> = listOf(
        MembershipTier.FREE,
        MembershipTier.PREMIUM_MONTHLY,
        MembershipTier.PREMIUM_YEARLY
    )
}

@Singleton
class Bundle1UnavailablePurchaseRepository @Inject constructor() : PurchaseRepository {
    private val _availability = MutableStateFlow<PurchaseAvailability>(
        PurchaseAvailability.UnavailableInOfflineFoundation
    )
    override val availability: Flow<PurchaseAvailability> = _availability.asStateFlow()
}

@Singleton
class OfflineFreeEntitlementRepository @Inject constructor() : EntitlementRepository {
    private val _entitlements = MutableStateFlow(
        UserEntitlements(
            tier = MembershipTier.FREE,
            isAdFree = false,
            hasPremiumThemes = false,
            hasAdvancedAi = false,
            hasAdvancedStats = false,
            hasPremiumChallenges = false
        )
    )
    override val entitlements: Flow<UserEntitlements> = _entitlements.asStateFlow()
}
