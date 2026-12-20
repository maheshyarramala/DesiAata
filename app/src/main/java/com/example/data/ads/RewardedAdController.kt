package com.example.data.ads

import android.app.Activity
import android.content.Context
import com.example.domain.ads.AdConfig
import com.example.domain.ads.AdPlacement
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume

@Singleton
class RewardedAdController @Inject constructor(
    @ApplicationContext private val context: Context,
    private val adConfig: AdConfig
) {
    private var loadedAd: RewardedAd? = null
    private val isLoading = AtomicBoolean(false)

    private val _isReady = MutableStateFlow(false)
    val isReady: StateFlow<Boolean> = _isReady.asStateFlow()

    fun preloadIfNeeded() {
        if (loadedAd != null) return
        val unitId = adConfig.unitIdFor(AdPlacement.REWARDED_BOARD_THEME_PREVIEW)
        if (!unitId.startsWith("ca-app-pub-")) return
        if (!isLoading.compareAndSet(false, true)) return

        runCatching {
            RewardedAd.load(
                context,
                unitId,
                AdRequest.Builder().build(),
                object : RewardedAdLoadCallback() {
                    override fun onAdLoaded(ad: RewardedAd) {
                        loadedAd = ad
                        _isReady.value = true
                        isLoading.set(false)
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        loadedAd = null
                        _isReady.value = false
                        isLoading.set(false)
                    }
                }
            )
        }.onFailure {
            loadedAd = null
            _isReady.value = false
            isLoading.set(false)
        }
    }

    /**
     * Shows a preloaded rewarded ad and returns true strictly when the SDK reward callback fires.
     */
    suspend fun showForReward(activity: Activity): Boolean? {
        val ad = loadedAd ?: return null
        loadedAd = null
        _isReady.value = false

        return suspendCancellableCoroutine { cont ->
            val rewardEarned = AtomicBoolean(false)
            val resumed = AtomicBoolean(false)

            ad.fullScreenContentCallback = object : FullScreenContentCallback() {
                override fun onAdDismissedFullScreenContent() {
                    preloadIfNeeded()
                    if (resumed.compareAndSet(false, true) && cont.isActive) {
                        cont.resume(rewardEarned.get())
                    }
                }

                override fun onAdFailedToShowFullScreenContent(error: AdError) {
                    preloadIfNeeded()
                    if (resumed.compareAndSet(false, true) && cont.isActive) {
                        cont.resume(null)
                    }
                }
            }

            try {
                ad.show(activity) { _ ->
                    rewardEarned.set(true)
                }
            } catch (_: Throwable) {
                if (resumed.compareAndSet(false, true) && cont.isActive) {
                    cont.resume(null)
                }
            }
        }
    }

    fun clear() {
        loadedAd = null
        _isReady.value = false
        isLoading.set(false)
    }
}
