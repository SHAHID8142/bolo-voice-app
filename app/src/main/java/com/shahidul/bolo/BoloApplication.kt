package com.shahidul.bolo

import android.app.Application
import com.shahidul.bolo.overlay.BoloNotifications
import com.shahidul.bolo.session.BoloSessionHolder
import com.shahidul.bolo.updater.DailyUpdateCheckWorker

class BoloApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        BoloNotifications.ensureChannels(this)
        BoloSessionHolder.init(this)
        DailyUpdateCheckWorker.schedule(this)
    }
}
