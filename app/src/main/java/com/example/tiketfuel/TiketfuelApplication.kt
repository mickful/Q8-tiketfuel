package com.example.tiketfuel

import android.app.Application
import kotlin.concurrent.thread

class TiketfuelApplication : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        // Leftovers of a scan interrupted by a killed process, removed off the main thread.
        thread(name = "scan-cleanup", isDaemon = true) { container.scanFiles.clear() }
    }
}
