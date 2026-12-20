package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.audio.DesiAataSoundEngine
import com.example.core.designsystem.DesiAataTheme
import com.example.core.navigation.DesiAataAppShell
import com.example.data.ads.AdsManager
import com.example.data.billing.BillingManager
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var soundEngine: DesiAataSoundEngine

    @Inject
    lateinit var billingManager: BillingManager

    @Inject
    lateinit var adsManager: AdsManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Strictly non-blocking & offline-safe warm-up.
        billingManager.warmUpNonBlocking()
        adsManager.refreshConsentStatusFromCache()
        adsManager.initializeWithConsent(this)
        setContent {
            val themeViewModel: AppThemeViewModel = hiltViewModel()
            val themePreference by themeViewModel.themePreference.collectAsStateWithLifecycle()
            val boardTheme by themeViewModel.boardTheme.collectAsStateWithLifecycle()
            DesiAataTheme(
                themePreference = themePreference,
                boardTheme = boardTheme
            ) {
                DesiAataAppShell()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        soundEngine.onAppForeground()
    }

    override fun onPause() {
        soundEngine.onAppBackground()
        super.onPause()
    }
}
