package com.example.data.ads

import android.app.Activity
import android.content.Context
import com.example.domain.ads.AdConfig
import com.example.domain.ads.AdPlacement
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class InterstitialAdController @Inject constructor(
    @ApplicationContext private val context: Context,
    private val adConfig: AdConfig
) {
    private var loadedAd: InterstitialAd? = null
    private val isLoading = AtomicBoolean(false)

    private val _isReady = MutableStateFlow(false)
    val isReady: StateFlow<Boolean> = _isReady.asStateFlow()

    fun preloadIfNeeded() {
        if (loadedAd != null) return
        val unitId = adConfig.unitIdFor(AdPlacement.POST_MATCH_RESULTS_EXIT)
        if (!unitId.startsWith("ca-app-pub-")) return
        if (!isLoading.compareAndSet(false, true)) return

        runCatching {
            InterstitialAd.load(
                context,
                unitId,
                AdRequest.Builder().build(),
                object : InterstitialAdLoadCallback() {
                    override fun onAdLoaded(ad: InterstitialAd) {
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

    fun showIfLoaded(activity: Activity, onShown: () -> Unit, onFinished: () -> Unit): Boolean {
        val ad = loadedAd ?: run {
            onFinished()
            return false
        }
        loadedAd = null
        _isReady.value = false

        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdShowedFullScreenContent() {
                onShown()
            }

            override fun onAdDismissedFullScreenContent() {
                onFinished()
                preloadIfNeeded()
            }

            override fun onAdFailedToShowFullScreenContent(error: AdError) {
                onFinished()
                preloadIfNeeded()
            }
        }
        return runCatching {
            ad.show(activity)
            true
        }.getOrElse {
            onFinished()
            false
        }
    }

    fun clear() {
        loadedAd = null
        _isReady.value = false
        isLoading.set(false)
    }
}
