package com.shahidul.bolo.overlay

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.shahidul.bolo.MainActivity
import com.shahidul.bolo.R

/**
 * T02 + ZT-04: keeps a silent `specialUse` foreground notification alive for the whole Send duration.
 *
 * Always enters startForeground() before honoring a rapid stop request, preventing Android 12-16
 * ForegroundServiceDidNotStartInTimeException when a send fails validation immediately.
 */
class SendKeepAliveService : Service() {

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val text = intent?.getStringExtra(EXTRA_TEXT).orEmpty().ifBlank { DEFAULT_TEXT }
        val fgsType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
        } else {
            0
        }
        runCatching {
            ServiceCompat.startForeground(
                this,
                NOTIFICATION_ID,
                buildNotification(text),
                fgsType,
            )
        }
        if (intent?.action == ACTION_STOP || stopRequested) {
            stopRequested = false
            runCatching { ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE) }
            stopSelf(startId)
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        stopRequested = false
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
        private const val ACTION_START = "com.shahidul.bolo.SEND_START"
        private const val ACTION_STOP = "com.shahidul.bolo.SEND_STOP"
        private const val EXTRA_TEXT = "text"
        private const val DEFAULT_TEXT = "Uploading audio to Gemini..."
        @Volatile private var stopRequested = false

        fun start(context: Context, text: String = DEFAULT_TEXT) {
            stopRequested = false
            runCatching {
                val intent = Intent(context, SendKeepAliveService::class.java)
                    .setAction(ACTION_START)
                    .putExtra(EXTRA_TEXT, text)
                ContextCompat.startForegroundService(context, intent)
            }
        }

        fun stop(context: Context) {
            stopRequested = true
            runCatching {
                context.stopService(Intent(context, SendKeepAliveService::class.java))
            }
        }
    }
}
