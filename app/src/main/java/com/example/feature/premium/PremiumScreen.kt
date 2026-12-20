package com.example.feature.premium

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.OfflineBolt
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.designsystem.DesiAataThemeTokens
import com.example.core.designsystem.components.StatusPill
import com.example.core.designsystem.components.indianJaaliPattern
import com.example.domain.monetization.BoardTheme
import com.example.domain.monetization.EntitlementState
import com.example.domain.monetization.FeatureEntitlementMatrix
import com.example.domain.monetization.ProductCatalog
import com.example.domain.monetization.SubscriptionPlan
import com.example.domain.monetization.SubscriptionProduct

@Composable
fun PremiumRouteScreen(
    onBackClick: () -> Unit,
    viewModel: PremiumViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    PremiumScreen(
        uiState = uiState,
        onEvent = viewModel::onEvent,
        onBackClick = onBackClick
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PremiumScreen(
    uiState: PremiumUiState,
    onEvent: (PremiumUiEvent) -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val activity = context.findActivity()
    val extended = DesiAataThemeTokens.colors
    val spacing = DesiAataThemeTokens.spacing

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("premium_screen"),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "DesiAata Premium",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBackClick,
                        modifier = Modifier.testTag("premium_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = { onEvent(PremiumUiEvent.RefreshCatalog) },
                        modifier = Modifier.testTag("premium_refresh_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Refresh subscription plans"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .indianJaaliPattern(tint = extended.subtlePatternTint),
            contentPadding = PaddingValues(horizontal = spacing.md, vertical = spacing.sm),
            verticalArrangement = Arrangement.spacedBy(spacing.md)
        ) {
            uiState.statusMessage?.let { message ->
                item {
                    Snackbar(
                        modifier = Modifier.testTag("premium_status_banner"),
                        action = {
                            TextButton(onClick = { onEvent(PremiumUiEvent.DismissBanner) }) {
                                Text("OK")
                            }
                        }
                    ) {
                        Text(message)
                    }
                }
            }

            uiState.billingError?.let { error ->
                item {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("premium_error_banner"),
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.errorContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f))
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.OfflineBolt,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onErrorContainer
                            )
                            Text(
                                text = error.userMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Hero header + current entitlement status
            item {
                PremiumHeroStatusCard(uiState = uiState)
            }

            // Live Play Billing subscription plan selection
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Choose Your Subscription",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold
                    )

                    if (uiState.isLoading && !uiState.hasLiveProducts) {
                        OutlinedCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("premium_loading_plans"),
                            shape = MaterialTheme.shapes.large
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(20.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.5.dp)
                                Text(
                                    text = "Loading localized pricing from Google Play…",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                    } else if (!uiState.hasLiveProducts) {
                        OutlinedCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("premium_products_unavailable"),
                            shape = MaterialTheme.shapes.large
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Google Play Plans Unavailable",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Live pricing and purchases load directly from Google Play once the subscription products (desiaata_premium_monthly & desiaata_premium_yearly) are active in Play Console and this device is online. All 8 offline games remain completely playable.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                OutlinedButton(
                                    onClick = { onEvent(PremiumUiEvent.RefreshCatalog) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("premium_retry_catalog_button")
                                ) {
                                    Icon(imageVector = Icons.Rounded.Refresh, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Retry Google Play")
                                }
                            }
                        }
                    } else {
                        uiState.products.forEach { product ->
                            SubscriptionPlanCard(
                                product = product,
                                isSelected = uiState.selectedPlan == product.plan,
                                isCurrentPlan = uiState.entitlement.isPremiumActive &&
                                    uiState.entitlement.activePlan == product.plan,
                                onSelect = { onEvent(PremiumUiEvent.SelectPlan(product.plan)) }
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        val ctaEnabled = !uiState.isPurchasing && activity != null && uiState.selectedProduct != null
                        Button(
                            onClick = {
                                if (activity != null) {
                                    onEvent(PremiumUiEvent.PurchaseSelected(activity))
                                }
                            },
                            enabled = ctaEnabled,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("premium_subscribe_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = extended.goldAccent,
                                contentColor = Color(0xFF101827)
                            )
                        ) {
                            if (uiState.isPurchasing) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp,
                                    color = Color(0xFF101827)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                            }
                            Text(
                                text = when {
                                    uiState.isPurchasing -> "Opening Google Play…"
                                    uiState.entitlement.isPremiumActive &&
                                        uiState.entitlement.activePlan == uiState.selectedPlan -> "Current Plan"
                                    uiState.entitlement.isPremiumActive -> "Switch Plan in Google Play"
                                    else -> "Continue with Google Play"
                                },
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // Manage & Restore actions (clearly distinct from Bundle 8 Local Backup Restore)
            item {
                OutlinedCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Subscription Controls",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        OutlinedButton(
                            onClick = { onEvent(PremiumUiEvent.RestorePurchases) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("premium_restore_purchases_button")
                        ) {
                            Icon(imageVector = Icons.Rounded.Restore, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Restore Purchases (Google Play)")
                        }
                        OutlinedButton(
                            onClick = {
                                val url = ProductCatalog.buildManageSubscriptionsUrl(
                                    packageName = context.packageName,
                                    productId = uiState.entitlement.productId
                                )
                                openExternalUrl(context, url)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("premium_manage_subscription_button")
                        ) {
                            Icon(imageVector = Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Manage Subscription on Google Play")
                        }
                        Text(
                            text = "Subscriptions renew automatically through Google Play unless cancelled before the next renewal date. Manage or cancel anytime in Google Play → Payments & subscriptions. Note: Restoring purchases refreshes your Google Play subscription; it is separate from Data & Backup (.desiaata file restore).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Free vs Premium Comparison Matrix
            item {
                OutlinedCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("premium_comparison_card"),
                    shape = MaterialTheme.shapes.large
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Free vs. Premium",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        FeatureEntitlementMatrix.comparisonFeatures.forEachIndexed { index, feature ->
                            if (index > 0) HorizontalDivider()
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = feature.displayTitle,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "FREE",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = feature.freeLabel,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "PREMIUM",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = extended.goldAccent,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = feature.premiumLabel,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Genuine Heritage Board Themes (Premium permanent unlock OR 24h rewarded preview)
            item {
                OutlinedCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Palette,
                                contentDescription = null,
                                tint = extended.goldAccent
                            )
                            Text(
                                text = "Heritage Board Themes",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        BoardTheme.entries.forEach { theme ->
                            val unlocked = FeatureEntitlementMatrix.isBoardThemeUnlocked(
                                theme = theme,
                                entitlement = uiState.entitlement,
                                nowEpochMs = uiState.nowEpochMs
                            )
                            val isSelected = uiState.entitlement.effectiveBoardTheme(uiState.nowEpochMs) == theme
                            val isTemp = uiState.entitlement.hasActiveTemporaryUnlock(theme, uiState.nowEpochMs)
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(MaterialTheme.shapes.medium)
                                    .clickable {
                                        if (unlocked) {
                                            onEvent(PremiumUiEvent.SelectBoardTheme(theme))
                                        }
                                    }
                                    .testTag("board_theme_${theme.storageKey}"),
                                shape = MaterialTheme.shapes.medium,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.surfaceContainerHigh
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerLow
                                },
                                border = BorderStroke(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) extended.goldAccent else MaterialTheme.colorScheme.outlineVariant
                                )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(
                                                Brush.linearGradient(
                                                    listOf(
                                                        Color(theme.darkWoodHex),
                                                        Color(theme.lightWoodHex)
                                                    )
                                                )
                                            )
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(12.dp)
                                                .align(Alignment.Center)
                                                .clip(CircleShape)
                                                .background(Color(theme.inlayHex))
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = theme.displayName,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = when {
                                                isTemp -> "24-hour preview active"
                                                else -> theme.description
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = "Selected theme",
                                            tint = extended.goldAccent
                                        )
                                    } else if (unlocked) {
                                        StatusPill(
                                            text = if (theme.isFree) "Free" else "Unlocked",
                                            containerColor = extended.successContainer,
                                            contentColor = extended.onSuccessContainer
                                        )
                                    } else if (uiState.canWatchRewardedThemePreview && activity != null) {
                                        OutlinedButton(
                                            onClick = {
                                                onEvent(PremiumUiEvent.WatchRewardedPreview(activity, theme))
                                            },
                                            modifier = Modifier
                                                .height(48.dp)
                                                .testTag("rewarded_preview_${theme.storageKey}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.PlayCircleOutline,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("24h Ad")
                                        }
                                    } else {
                                        Icon(
                                            imageVector = Icons.Rounded.Lock,
                                            contentDescription = "Premium theme",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Always-Free Core Heritage Guarantee
            item {
                OutlinedCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Shield,
                                contentDescription = null,
                                tint = extended.success
                            )
                            Text(
                                text = "Always Free in DesiAata",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        FeatureEntitlementMatrix.alwaysFreeFeatures.forEach { item ->
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = item.detail,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // Legal links — rendered ONLY when real publisher URLs are configured
            if (uiState.privacyPolicyUrl.isNotBlank() || uiState.termsOfUseUrl.isNotBlank()) {
                item {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
                    ) {
                        if (uiState.privacyPolicyUrl.isNotBlank()) {
                            TextButton(
                                onClick = { openExternalUrl(context, uiState.privacyPolicyUrl) },
                                modifier = Modifier.testTag("premium_privacy_policy_link")
                            ) {
                                Text("Privacy Policy")
                            }
                        }
                        if (uiState.termsOfUseUrl.isNotBlank()) {
                            TextButton(
                                onClick = { openExternalUrl(context, uiState.termsOfUseUrl) },
                                modifier = Modifier.testTag("premium_terms_link")
                            ) {
                                Text("Terms of Use")
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(spacing.md)) }
        }
    }
}

@Composable
private fun PremiumHeroStatusCard(uiState: PremiumUiState) {
    val extended = DesiAataThemeTokens.colors
    val entitlement = uiState.entitlement
    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("premium_status_card"),
        shape = MaterialTheme.shapes.large
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        listOf(Color(0xFF101827), Color(0xFF1D2C44))
                    )
                )
                .padding(20.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WorkspacePremium,
                            contentDescription = null,
                            tint = Color(0xFFE7C271),
                            modifier = Modifier.size(28.dp)
                        )
                        Text(
                            text = "DesiAata Heritage+",
                            style = MaterialTheme.typography.titleLarge,
                            color = Color(0xFFF6F0E4),
                            fontWeight = FontWeight.Bold
                        )
                    }
                    val pillColors = when (entitlement.effectiveState) {
                        EntitlementState.PREMIUM_ACTIVE,
                        EntitlementState.PREMIUM_GRACE_PERIOD -> extended.successContainer to extended.onSuccessContainer
                        EntitlementState.PREMIUM_PENDING,
                        EntitlementState.PREMIUM_ON_HOLD -> Color(0xFF473715) to Color(0xFFF5D78D)
                        EntitlementState.PREMIUM_EXPIRED,
                        EntitlementState.PREMIUM_UNKNOWN,
                        EntitlementState.FREE -> Color(0xFF28364C) to Color(0xFFD6DCE6)
                    }
                    StatusPill(
                        text = entitlement.effectiveState.displayLabel,
                        containerColor = pillColors.first,
                        contentColor = pillColors.second
                    )
                }
                Text(
                    text = when (entitlement.effectiveState) {
                        EntitlementState.PREMIUM_ACTIVE ->
                            "Active plan: ${entitlement.activePlan.displayName}. Enjoy ad-free heritage play, all board themes, and unlimited local profiles."
                        EntitlementState.PREMIUM_GRACE_PERIOD ->
                            "Grace period active. Please update your payment method in Google Play to keep Premium uninterrupted."
                        EntitlementState.PREMIUM_PENDING ->
                            "Your Google Play payment is pending confirmation. Benefits unlock automatically once cleared."
                        EntitlementState.PREMIUM_ON_HOLD ->
                            "Your subscription is on hold in Google Play. Update payment details to restore Premium benefits."
                        EntitlementState.PREMIUM_EXPIRED ->
                            "Your previous subscription has expired. All 8 offline games and saved matches remain safe and free."
                        EntitlementState.PREMIUM_UNKNOWN ->
                            "Connect to Google Play to re-verify your subscription status."
                        EntitlementState.FREE ->
                            "Support ongoing traditional board craftsmanship. Enjoy ad-free play, every heritage board theme, and unlimited local profiles."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFFD6DCE6)
                )
                if (entitlement.isOfflineGraceApplied) {
                    Text(
                        text = "Offline mode: using cached verified subscription status.",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFE7C271)
                    )
                }
            }
        }
    }
}

@Composable
private fun SubscriptionPlanCard(
    product: SubscriptionProduct,
    isSelected: Boolean,
    isCurrentPlan: Boolean,
    onSelect: () -> Unit
) {
    val extended = DesiAataThemeTokens.colors
    val offer = product.primaryOffer ?: return
    val isYearly = product.plan == SubscriptionPlan.YEARLY

    OutlinedCard(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .clickable(onClick = onSelect)
            .testTag("premium_plan_${product.plan.storageKey}"),
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(
            width = if (isSelected || isYearly) 2.dp else 1.dp,
            color = when {
                isSelected -> extended.goldAccent
                isYearly -> extended.goldAccent.copy(alpha = 0.55f)
                else -> MaterialTheme.colorScheme.outlineVariant
            }
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    if (isSelected) MaterialTheme.colorScheme.surfaceContainerHigh
                    else MaterialTheme.colorScheme.surface
                )
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = product.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    if (isCurrentPlan) {
                        StatusPill(
                            text = "Active",
                            containerColor = extended.successContainer,
                            contentColor = extended.onSuccessContainer
                        )
                    } else if (isYearly) {
                        StatusPill(
                            text = "Annual",
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
                Text(
                    text = product.description.ifBlank { "Ad-free play, all board themes & unlimited profiles." },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = offer.formattedPrice,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = extended.goldAccent
                )
                Text(
                    text = offer.billingPeriodLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

private fun openExternalUrl(context: Context, url: String) {
    if (url.isBlank() || !url.startsWith("https://")) return
    runCatching {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
