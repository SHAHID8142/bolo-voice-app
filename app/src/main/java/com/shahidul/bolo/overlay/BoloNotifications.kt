package com.shahidul.bolo.overlay

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.shahidul.bolo.MainActivity
import com.shahidul.bolo.R

object BoloNotifications {
    const val CHANNEL_OVERLAY_IDLE = "bolo_overlay_idle"
    const val CHANNEL_MIC_ACTIVE = "bolo_mic_active"
    const val CHANNEL_UPDATES = "bolo_updates"
    const val ID_OVERLAY_IDLE = 1001
    const val ID_MIC_ACTIVE = 1002
    const val ID_UPDATE_AVAILABLE = 1003
    const val ID_QUEUE_DELIVERED = 1004

    fun ensureChannels(context: Context) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val idle = NotificationChannel(
            CHANNEL_OVERLAY_IDLE,
            "Floating Voice Orb",
            NotificationManager.IMPORTANCE_MIN,
        ).apply {
            description = "Keeps the floating Bolo voice button ready over other apps."
            setShowBadge(false)
            setSound(null, null)
            enableVibration(false)
        }

        val mic = NotificationChannel(
            CHANNEL_MIC_ACTIVE,
            "Active Voice Recording",
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = "Shown while Bolo is actively capturing speech segments."
            setShowBadge(false)
            setSound(null, null)
            enableVibration(false)
        }

        val updates = NotificationChannel(
            CHANNEL_UPDATES,
            "App Updates",
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = "Notifies when a newer verified Bolo release is available on GitHub."
        }

        nm.createNotificationChannel(idle)
        nm.createNotificationChannel(mic)
        nm.createNotificationChannel(updates)
    }

    fun buildOverlayIdleNotification(context: Context): Notification {
        val openIntent = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val hideIntent = PendingIntent.getService(
            context,
            1,
            Intent(context, OverlayKeepAliveService::class.java).setAction(OverlayKeepAliveService.ACTION_STOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

        return NotificationCompat.Builder(context, CHANNEL_OVERLAY_IDLE)
            .setSmallIcon(R.drawable.ic_bolo_mark_mono)
            .setContentTitle("Bolo floating orb is ready")
            .setContentText("Hold the orb to speak, or tap to open Quick Ball.")
            .setOngoing(true)
            .setSilent(true)
            .setContentIntent(openIntent)
            .addAction(R.drawable.ic_ms_visibility_off, "Hide", hideIntent)
            .build()
    }

    fun buildMicRecordingNotification(context: Context, micSource: String): Notification {
        val stopIntent = PendingIntent.getService(
            context,
            2,
            Intent(context, MicRecordingService::class.java).setAction(MicRecordingService.ACTION_STOP_AND_SAVE),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

        return NotificationCompat.Builder(context, CHANNEL_MIC_ACTIVE)
            .setSmallIcon(R.drawable.ic_bolo_mark_mono)
            .setContentTitle("Bolo is listening")
            .setContentText("Recording 16 kHz audio via $micSource")
            .setOngoing(true)
            .setSilent(true)
            .addAction(R.drawable.ic_ms_stop, "Stop", stopIntent)
            .build()
    }

    fun buildUpdateAvailableNotification(context: Context, tagName: String): Notification {
        val openSetup = PendingIntent.getActivity(
            context,
            3,
            Intent(context, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
                .putExtra(MainActivity.EXTRA_INITIAL_TAB, MainActivity.TAB_SETUP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

        return NotificationCompat.Builder(context, CHANNEL_UPDATES)
            .setSmallIcon(R.drawable.ic_bolo_mark_mono)
            .setContentTitle("Bolo $tagName is available")
            .setContentText("Tap to download and verify the signed update.")
            .setAutoCancel(true)
            .setContentIntent(openSetup)
            .build()
    }

    fun notifyQueueDelivered(context: Context?) {
        context ?: return
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val openHistory = PendingIntent.getActivity(
            context,
            4,
            Intent(context, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
                .putExtra(MainActivity.EXTRA_INITIAL_TAB, MainActivity.TAB_HISTORY),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val n = NotificationCompat.Builder(context, CHANNEL_UPDATES)
            .setSmallIcon(R.drawable.ic_bolo_mark_mono)
            .setContentTitle("Queued dictation delivered")
            .setContentText("Copied to clipboard and saved in History.")
            .setAutoCancel(true)
            .setContentIntent(openHistory)
            .build()
        runCatching { nm.notify(ID_QUEUE_DELIVERED, n) }
    }
}
