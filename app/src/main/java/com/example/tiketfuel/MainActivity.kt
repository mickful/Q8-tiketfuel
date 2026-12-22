package com.example.tiketfuel

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import com.example.tiketfuel.data.settings.AppSettings
import com.example.tiketfuel.ui.navigation.TiketfuelNavHost
import com.example.tiketfuel.ui.theme.TiketfuelTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val settingsFlow = (application as TiketfuelApplication).container.settingsRepository.settings
        setContent {
            val settings by settingsFlow.collectAsState(initial = AppSettings())
            TiketfuelTheme(accent = settings.accent, darkMode = settings.darkMode) {
                TiketfuelNavHost()
            }
        }
    }
}
