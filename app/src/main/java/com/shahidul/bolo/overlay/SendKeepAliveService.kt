package com.shahidul.bolo.overlay

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.shahidul.bolo.MainActivity
import com.shahidul.bolo.R

/**
 * T02: keeps a silent `specialUse` foreground notification alive for the whole Send duration.
 *
 * OxygenOS 16 freezes or kills plain background work when the orb collapses or the user leaves
 * Bolo, which is what made long-audio sends die after 2-10 s. This service is started before the
 * Gemini upload begins and stopped in a `finally` block, so the network call always runs under an
 * active foreground service. It never records audio and never holds an API key.
 */
class SendKeepAliveService : Service() {

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val text = intent?.getStringExtra(EXTRA_TEXT).orEmpty().ifBlank { DEFAULT_TEXT }
        runCatching {
            ServiceCompat.startForeground(
                this,
                NOTIFICATION_ID,
                buildNotification(text),
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE,
            )
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        runCatching { ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE) }
        super.onDestroy()
    }

    private fun buildNotification(text: String): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        return NotificationCompat.Builder(this, BoloNotifications.CHANNEL_OVERLAY_IDLE)
            .setSmallIcon(R.drawable.ic_bolo_mark_mono)
            .setContentTitle("Bolo is sending your dictation")
            .setContentText(text)
            .setOngoing(true)
            .setSilent(true)
            .setContentIntent(openIntent)
            .build()
    }

    companion object {
        private const val NOTIFICATION_ID = 1005
        private const val EXTRA_TEXT = "text"
        private const val DEFAULT_TEXT = "Uploading audio to Gemini..."

        fun start(context: Context, text: String = DEFAULT_TEXT) {
            runCatching {
                val intent = Intent(context, SendKeepAliveService::class.java).putExtra(EXTRA_TEXT, text)
                ContextCompat.startForegroundService(context, intent)
            }
        }

        fun stop(context: Context) {
            runCatching {
                context.stopService(Intent(context, SendKeepAliveService::class.java))
            }
        }
    }
}
