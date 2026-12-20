package com.example.domain.monetization

import java.util.concurrent.TimeUnit

enum class SubscriptionPlan(
    val storageKey: String,
    val displayName: String,
    val productId: String?
) {
    FREE("free", "Free Heritage", null),
    MONTHLY("monthly", "Premium Monthly", ProductCatalog.MONTHLY_PRODUCT_ID),
    YEARLY("yearly", "Premium Yearly", ProductCatalog.YEARLY_PRODUCT_ID);

    companion object {
        fun fromProductId(productId: String?): SubscriptionPlan = when (productId) {
            ProductCatalog.MONTHLY_PRODUCT_ID -> MONTHLY
            ProductCatalog.YEARLY_PRODUCT_ID -> YEARLY
            else -> FREE
        }
    }
}

enum class EntitlementState(val displayLabel: String) {
    FREE("Free Plan"),
    PREMIUM_ACTIVE("Active"),
    PREMIUM_PENDING("Pending Payment"),
    PREMIUM_GRACE_PERIOD("Grace Period"),
    PREMIUM_ON_HOLD("Account Hold"),
    PREMIUM_EXPIRED("Expired"),
    PREMIUM_UNKNOWN("Checking Status");

    val grantsPremiumAccess: Boolean
        get() = this == PREMIUM_ACTIVE || this == PREMIUM_GRACE_PERIOD

    val suppressesAds: Boolean
        get() = grantsPremiumAccess
}

enum class BoardTheme(
    val storageKey: String,
    val displayName: String,
    val description: String,
    val isFree: Boolean,
    val darkWoodHex: Long,
    val lightWoodHex: Long,
    val inlayHex: Long
) {
    CLASSIC_TEAK(
        storageKey = "classic_teak",
        displayName = "Classic Teak",
        description = "Warm heritage teakwood & antique gold inlay",
        isFree = true,
        darkWoodHex = 0xFF2B1C13,
        lightWoodHex = 0xFF3D2719,
        inlayHex = 0xFFD6A84B
    ),
    ROYAL_SLATE(
        storageKey = "royal_slate",
        displayName = "Royal Slate",
        description = "Midnight indigo slate with brushed silver-gold lines",
        isFree = false,
        darkWoodHex = 0xFF141E2E,
        lightWoodHex = 0xFF23324A,
        inlayHex = 0xFFE7C271
    ),
    ANTIQUE_BRASS(
        storageKey = "antique_brass",
        displayName = "Antique Brass",
        description = "Deep rosewood timber paired with burnished brass",
        isFree = false,
        darkWoodHex = 0xFF321818,
        lightWoodHex = 0xFF4D2624,
        inlayHex = 0xFFF0C75E
    ),
    EMERALD_COURTYARD(
        storageKey = "emerald_courtyard",
        displayName = "Emerald Courtyard",
        description = "Jade palace stone inspired by Mysore courtyards",
        isFree = false,
        darkWoodHex = 0xFF102A24,
        lightWoodHex = 0xFF1A4036,
        inlayHex = 0xFFD6A84B
    );

    companion object {
        fun fromKey(key: String?): BoardTheme =
            entries.firstOrNull { it.storageKey == key } ?: CLASSIC_TEAK
    }
}

enum class PremiumFeature(
    val displayTitle: String,
    val freeLabel: String,
    val premiumLabel: String
) {
    AD_FREE_EXPERIENCE(
        displayTitle = "Ad-Free Play & Browsing",
        freeLabel = "Non-gameplay banners & sparse breaks",
        premiumLabel = "Zero ads everywhere"
    ),
    HERITAGE_BOARD_THEMES(
        displayTitle = "Heritage Board Themes",
        freeLabel = "Classic Teak + 24h ad preview",
        premiumLabel = "All 4 themes permanently"
    ),
    UNLIMITED_LOCAL_PROFILES(
        displayTitle = "Local Player Profiles",
        freeLabel = "Up to 3 profiles (existing kept)",
        premiumLabel = "Unlimited local profiles"
    )
}

data class FreeFeatureSummary(
    val title: String,
    val detail: String
)

object FeatureEntitlementMatrix {
    const val FREE_LOCAL_PROFILE_LIMIT = 3
    val REWARDED_THEME_PREVIEW_DURATION_MS: Long = TimeUnit.HOURS.toMillis(24)

    val alwaysFreeFeatures: List<FreeFeatureSummary> = listOf(
        FreeFeatureSummary("All 8 Traditional Games", "Puli Meka, Chowka Bara, Ashta Chamma, Navakankari, Pachisi, Snakes & Ladders, Pagade, and Alquerque."),
        FreeFeatureSummary("Offline Play & Local Multiplayer", "Pass-and-play multiplayer and offline AI/auto-bot modes with zero login."),
        FreeFeatureSummary("Tutorials, Stats & Achievements", "Interactive tutorials, full match history, analytics, and all 27 milestones."),
        FreeFeatureSummary("Tournaments & Challenges", "Offline brackets, series, daily/weekly challenges, and local leaderboards."),
        FreeFeatureSummary("Local Backup & Restore", "Encrypted .desiaata backup export, import, and device migration.")
    )

    val comparisonFeatures: List<PremiumFeature> = PremiumFeature.entries

    fun canCreateAdditionalProfile(
        existingProfileCount: Int,
        entitlement: EntitlementSnapshot
    ): Boolean {
        if (entitlement.isPremiumActive) return true
        // Existing profiles are grandfathered and never locked or removed.
        return existingProfileCount < FREE_LOCAL_PROFILE_LIMIT
    }

    fun isBoardThemeUnlocked(
        theme: BoardTheme,
        entitlement: EntitlementSnapshot,
        nowEpochMs: Long
    ): Boolean {
        if (theme.isFree) return true
        if (entitlement.isPremiumActive) return true
        return entitlement.temporaryThemeUnlockKey == theme.storageKey &&
            entitlement.temporaryThemeUnlockExpiryMs > nowEpochMs
    }

    fun shouldSuppressAds(entitlement: EntitlementSnapshot): Boolean =
        entitlement.effectiveState.suppressesAds
}

data class CachedEntitlement(
    val state: EntitlementState = EntitlementState.FREE,
    val productId: String? = null,
    val lastVerifiedEpochMs: Long = 0L,
    val expiryEpochMs: Long = 0L,
    val autoRenewing: Boolean = false,
    val pendingAcknowledgement: Boolean = false,
    val offlineGraceWindowMs: Long = DEFAULT_OFFLINE_GRACE_MS,
    val selectedBoardThemeKey: String = BoardTheme.CLASSIC_TEAK.storageKey,
    val temporaryThemeUnlockKey: String? = null,
    val temporaryThemeUnlockExpiryMs: Long = 0L
) {
    companion object {
        val DEFAULT_OFFLINE_GRACE_MS: Long = TimeUnit.DAYS.toMillis(7)
    }
}

data class EntitlementSnapshot(
    val effectiveState: EntitlementState = EntitlementState.FREE,
    val activePlan: SubscriptionPlan = SubscriptionPlan.FREE,
    val productId: String? = null,
    val lastVerifiedEpochMs: Long = 0L,
    val expiryEpochMs: Long = 0L,
    val autoRenewing: Boolean = false,
    val pendingAcknowledgement: Boolean = false,
    val isOfflineGraceApplied: Boolean = false,
    val selectedBoardTheme: BoardTheme = BoardTheme.CLASSIC_TEAK,
    val temporaryThemeUnlockKey: String? = null,
    val temporaryThemeUnlockExpiryMs: Long = 0L
) {
    val isPremiumActive: Boolean
        get() = effectiveState.grantsPremiumAccess

    val shouldSuppressAds: Boolean
        get() = effectiveState.suppressesAds

    fun effectiveBoardTheme(nowEpochMs: Long): BoardTheme {
        return if (FeatureEntitlementMatrix.isBoardThemeUnlocked(selectedBoardTheme, this, nowEpochMs)) {
            selectedBoardTheme
        } else {
            BoardTheme.CLASSIC_TEAK
        }
    }

    fun hasActiveTemporaryUnlock(theme: BoardTheme, nowEpochMs: Long): Boolean =
        !theme.isFree &&
            temporaryThemeUnlockKey == theme.storageKey &&
            temporaryThemeUnlockExpiryMs > nowEpochMs
}

/**
 * Pure resolver converting persisted entitlement cache + clock time into the single source of truth.
 * Never immediately revokes a valid cached subscription while offline, and respects bounded grace windows.
 */
object EntitlementStateResolver {
    fun resolve(
        cached: CachedEntitlement,
        nowEpochMs: Long,
        billingReachable: Boolean
    ): EntitlementSnapshot {
        val plan = SubscriptionPlan.fromProductId(cached.productId)
        val selectedTheme = BoardTheme.fromKey(cached.selectedBoardThemeKey)

        if (cached.state == EntitlementState.FREE) {
            return EntitlementSnapshot(
                effectiveState = EntitlementState.FREE,
                activePlan = SubscriptionPlan.FREE,
                productId = null,
                lastVerifiedEpochMs = cached.lastVerifiedEpochMs,
                expiryEpochMs = 0L,
                autoRenewing = false,
                pendingAcknowledgement = false,
                isOfflineGraceApplied = false,
                selectedBoardTheme = selectedTheme,
                temporaryThemeUnlockKey = cached.temporaryThemeUnlockKey,
                temporaryThemeUnlockExpiryMs = cached.temporaryThemeUnlockExpiryMs
            )
        }

        val elapsedSinceVerify = (nowEpochMs - cached.lastVerifiedEpochMs).coerceAtLeast(0L)
        val withinOfflineGrace = cached.lastVerifiedEpochMs > 0L &&
            elapsedSinceVerify <= cached.offlineGraceWindowMs
        val isPastExplicitExpiry = cached.expiryEpochMs > 0L && nowEpochMs > cached.expiryEpochMs

        var offlineGraceApplied = false
        val effectiveState = when (cached.state) {
            EntitlementState.PREMIUM_ACTIVE -> when {
                isPastExplicitExpiry && !cached.autoRenewing -> EntitlementState.PREMIUM_EXPIRED
                !billingReachable && withinOfflineGrace -> {
                    offlineGraceApplied = true
                    EntitlementState.PREMIUM_ACTIVE
                }
                !billingReachable && !withinOfflineGrace -> EntitlementState.PREMIUM_UNKNOWN
                else -> EntitlementState.PREMIUM_ACTIVE
            }
            EntitlementState.PREMIUM_GRACE_PERIOD -> {
                if (isPastExplicitExpiry) {
                    EntitlementState.PREMIUM_ON_HOLD
                } else {
                    if (!billingReachable) offlineGraceApplied = true
                    EntitlementState.PREMIUM_GRACE_PERIOD
                }
            }
            EntitlementState.PREMIUM_PENDING -> EntitlementState.PREMIUM_PENDING
            EntitlementState.PREMIUM_ON_HOLD -> EntitlementState.PREMIUM_ON_HOLD
            EntitlementState.PREMIUM_EXPIRED -> EntitlementState.PREMIUM_EXPIRED
            EntitlementState.PREMIUM_UNKNOWN -> EntitlementState.PREMIUM_UNKNOWN
            EntitlementState.FREE -> EntitlementState.FREE
        }

        val activePlan = if (effectiveState.grantsPremiumAccess) plan else SubscriptionPlan.FREE

        return EntitlementSnapshot(
            effectiveState = effectiveState,
            activePlan = activePlan,
            productId = cached.productId,
            lastVerifiedEpochMs = cached.lastVerifiedEpochMs,
            expiryEpochMs = cached.expiryEpochMs,
            autoRenewing = cached.autoRenewing,
            pendingAcknowledgement = cached.pendingAcknowledgement,
            isOfflineGraceApplied = offlineGraceApplied,
            selectedBoardTheme = selectedTheme,
            temporaryThemeUnlockKey = cached.temporaryThemeUnlockKey,
            temporaryThemeUnlockExpiryMs = cached.temporaryThemeUnlockExpiryMs
        )
    }
}
