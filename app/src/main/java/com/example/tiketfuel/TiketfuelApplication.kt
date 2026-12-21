package com.example.tiketfuel

import android.app.Application
import kotlin.concurrent.thread

class TiketfuelApplication : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        // Taken before anything of this process can create a scan file.
        val startMillis = System.currentTimeMillis()
        container = AppContainer(this)
        // Leftovers of a scan interrupted by a killed process, removed off the main thread;
        // files created by this process meanwhile (a photo being taken) are kept.
        thread(name = "scan-cleanup", isDaemon = true) { container.scanFiles.clearLeftovers(startMillis) }
    }
}
