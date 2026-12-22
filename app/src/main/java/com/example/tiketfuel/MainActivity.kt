package com.example.tiketfuel

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.tiketfuel.ui.theme.TiketfuelTheme
import com.example.tiketfuel.ui.navigation.TiketfuelNavHost

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            TiketfuelTheme {
                TiketfuelNavHost()
            }
        }
    }
}
