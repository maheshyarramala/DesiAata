package com.example.data.ads

import com.example.domain.ads.AdConfig
import com.example.domain.ads.AdPlacement
import com.google.android.gms.ads.AdRequest
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BannerAdController @Inject constructor(
    private val adConfig: AdConfig
) {
    fun buildAdRequest(): AdRequest = AdRequest.Builder().build()

    fun unitIdFor(placement: AdPlacement): String {
        require(!placement.isGameplayScreen) {
            "Banner ads are prohibited on active gameplay screens."
        }
        return adConfig.unitIdFor(placement)
    }

    val isUsingTestIds: Boolean
        get() = adConfig.useTestIds
}
