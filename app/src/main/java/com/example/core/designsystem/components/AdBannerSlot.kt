package com.example.core.designsystem.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.domain.ads.AdPlacement
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView

/**
 * Non-gameplay adaptive banner container with clean lifecycle disposal.
 * Renders nothing when [isEligible] is false (e.g., Premium users, no consent, or gameplay screens).
 */
@Composable
fun AdBannerSlot(
    isEligible: Boolean,
    placement: AdPlacement,
    adUnitId: String,
    isTestAd: Boolean,
    modifier: Modifier = Modifier
) {
    if (!isEligible || placement.isGameplayScreen || !adUnitId.startsWith("ca-app-pub-")) {
        return
    }

    val isPreview = LocalInspectionMode.current
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("ad_banner_${placement.name.lowercase()}"),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = if (isTestAd) "Advertisement (Test Mode)" else "Advertisement",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (!isPreview) {
                val adView = remember(context, adUnitId) {
                    runCatching {
                        AdView(context).apply {
                            setAdSize(AdSize.BANNER)
                            this.adUnitId = adUnitId
                            loadAd(AdRequest.Builder().build())
                        }
                    }.getOrNull()
                }
                if (adView != null) {
                    DisposableEffect(lifecycleOwner, adView) {
                        var isDestroyed = false
                        fun destroyOnce() {
                            if (!isDestroyed) {
                                isDestroyed = true
                                runCatching { adView.destroy() }
                            }
                        }
                        val observer = LifecycleEventObserver { _, event ->
                            when (event) {
                                Lifecycle.Event.ON_RESUME -> if (!isDestroyed) runCatching { adView.resume() }
                                Lifecycle.Event.ON_PAUSE -> if (!isDestroyed) runCatching { adView.pause() }
                                Lifecycle.Event.ON_DESTROY -> destroyOnce()
                                else -> Unit
                            }
                        }
                        lifecycleOwner.lifecycle.addObserver(observer)
                        onDispose {
                            lifecycleOwner.lifecycle.removeObserver(observer)
                            destroyOnce()
                        }
                    }
                    AndroidView(
                        factory = { adView },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                    )
                }
            }
        }
    }
}
