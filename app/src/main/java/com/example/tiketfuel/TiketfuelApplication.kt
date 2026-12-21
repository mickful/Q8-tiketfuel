package com.example.tiketfuel

import android.app.Application

class TiketfuelApplication : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        // Leftovers of a scan interrupted by a killed process.
        container.scanFiles.clear()
    }
}
