package com.shahidul.bolo.updater

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.shahidul.bolo.overlay.BoloNotifications
import java.util.concurrent.TimeUnit

/**
 * Runs once every 24 hours on a connected network using conditional ETag headers (Contract §5.3).
 * Never auto-downloads APKs in the background; posts a calm notification so the owner initiates download.
 */
class DailyUpdateCheckWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val updater = GitHubReleaseUpdater(applicationContext)
        return when (val check = updater.checkForUpdate(forceBypassEtag = false)) {
            is UpdateCheckResult.UpdateAvailable -> {
                notifyOwner(check.release.tagName)
                Result.success()
            }
            is UpdateCheckResult.UpToDate,
            is UpdateCheckResult.NoReleasesYet -> Result.success()
            is UpdateCheckResult.Error -> Result.retry()
        }
    }

    private fun notifyOwner(tagName: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val hasNotify = ContextCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!hasNotify) return
        }

        BoloNotifications.ensureChannels(applicationContext)
        val notification = BoloNotifications.buildUpdateAvailableNotification(applicationContext, tagName)
        runCatching {
            NotificationManagerCompat.from(applicationContext)
                .notify(BoloNotifications.ID_UPDATE_AVAILABLE, notification)
        }
    }

    companion object {
        private const val UNIQUE_WORK_NAME = "bolo_daily_update_check"

        fun schedule(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val request = PeriodicWorkRequestBuilder<DailyUpdateCheckWorker>(24, TimeUnit.HOURS)
                .setConstraints(constraints)
                .build()
            WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
                UNIQUE_WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request,
            )
        }
    }
}
