package com.example.data.ads

import android.content.Context
import com.example.domain.ads.AdConfig
import com.google.android.gms.ads.MobileAds
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Single-initialization wrapper around Google Mobile Ads SDK.
 * Strictly gated by UMP consent (never initializes or requests ads before consent allows it).
 */
@Singleton
class AdsInitializer @Inject constructor(
    @ApplicationContext private val context: Context,
    private val adConfig: AdConfig
) {
    private val initStarted = AtomicBoolean(false)
    private val _isInitialized = MutableStateFlow(false)
    val isInitialized: StateFlow<Boolean> = _isInitialized.asStateFlow()

    fun initializeIfPermitted(canRequestAds: Boolean) {
        if (!canRequestAds) return
        if (!adConfig.bannerUnitId.startsWith("ca-app-pub-") &&
            !adConfig.interstitialUnitId.startsWith("ca-app-pub-") &&
            !adConfig.rewardedUnitId.startsWith("ca-app-pub-")
        ) {
            return
        }
        if (!initStarted.compareAndSet(false, true)) return

        runCatching {
            MobileAds.initialize(context) {
                _isInitialized.value = true
            }
        }.onFailure {
            initStarted.set(false)
            _isInitialized.value = false
        }
    }
}
