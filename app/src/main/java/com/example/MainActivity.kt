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
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var soundEngine: DesiAataSoundEngine

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val themeViewModel: AppThemeViewModel = hiltViewModel()
            val themePreference by themeViewModel.themePreference.collectAsStateWithLifecycle()
            DesiAataTheme(themePreference = themePreference) {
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
