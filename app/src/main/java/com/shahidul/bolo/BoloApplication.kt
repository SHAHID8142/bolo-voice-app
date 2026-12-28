package com.shahidul.bolo

import android.app.Application
import com.shahidul.bolo.overlay.BoloNotifications
import com.shahidul.bolo.session.BoloSessionHolder

class BoloApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        BoloNotifications.ensureChannels(this)
        BoloSessionHolder.init(this)
    }
}
