package com.example.tiketfuel

import android.os.Bundle
import android.graphics.Color
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import com.example.tiketfuel.ui.navigation.TiketfuelNavHost
import com.example.tiketfuel.ui.theme.DarkModePref
import com.example.tiketfuel.ui.theme.TiketfuelTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val settingsFlow = (application as TiketfuelApplication).container.settingsRepository.settings
        // First stored value, read once before the first frame: no flash of the default accent.
        val initialSettings = runBlocking { settingsFlow.first() }
        setContent {
            val settings by settingsFlow.collectAsState(initial = initialSettings)
            val dark = when (settings.darkMode) {
                DarkModePref.SYSTEM -> isSystemInDarkTheme()
                DarkModePref.LIGHT -> false
                DarkModePref.DARK -> true
            }
            // Status and navigation bar icons follow the app theme, not the phone's.
            DisposableEffect(dark) {
                enableEdgeToEdge(
                    statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark },
                    navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark },
                )
                onDispose {}
            }
            TiketfuelTheme(accent = settings.accent, darkMode = settings.darkMode) {
                TiketfuelNavHost()
            }
        }
    }
}
