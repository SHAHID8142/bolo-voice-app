package com.shahidul.bolo

import android.app.Application
import com.shahidul.bolo.session.BoloSessionHolder

class BoloApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        // Keep Application.onCreate ultra-fast; notification channels & WorkManager run off main thread
        BoloSessionHolder.init(this)
    }
}
