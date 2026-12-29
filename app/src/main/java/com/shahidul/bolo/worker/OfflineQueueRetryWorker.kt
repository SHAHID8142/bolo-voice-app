package com.shahidul.bolo.worker

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.shahidul.bolo.ai.PipelineOutcome
import com.shahidul.bolo.data.db.HistoryRepository
import com.shahidul.bolo.overlay.BoloNotifications
import com.shahidul.bolo.session.BoloSessionHolder
import com.shahidul.bolo.ui.components.BoloTone
import com.shahidul.bolo.ui.components.OutputLanguage
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * Retries queued offline / transient-failure dictation sessions automatically once
 * network connectivity returns (Contract S8 & PLAN §5).
 */
class OfflineQueueRetryWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        BoloSessionHolder.init(applicationContext)
        val repo = BoloSessionHolder.historyRepo
        val pending = repo.getPendingSessionsOnce()
        if (pending.isEmpty()) return Result.success()

        val retryablePending = pending.filter { isErrorRetryableInBackground(it.lastError) }
        var hadRetryableFailure = false
        for (item in retryablePending) {
            val outcome = processQueuedSession(item.sessionId)
            if (!outcome) {
                hadRetryableFailure = true
            }
        }
        return if (shouldRescheduleBackgroundWork(runAttemptCount, hadRetryableFailure)) {
            Result.retry()
        } else {
            Result.success()
        }
    }

    companion object {
        private const val UNIQUE_WORK_NAME = "bolo_offline_queue_retry"
        const val MAX_BACKGROUND_RETRY_ATTEMPTS = 4

        fun isErrorRetryableInBackground(lastError: String?): Boolean {
            val msg = lastError?.lowercase().orEmpty()
            if (msg.isEmpty()) return true
            val permanentMarkers = listOf(
                "add a gemini api key",
                "api key rejected",
                "http 400",
                "http 401",
                "http 403",
                "http 404",
                "quota exhausted",
                "http 429",
                "20 mb inline limit",
            )
            return permanentMarkers.none { msg.contains(it) }
        }

        fun shouldRescheduleBackgroundWork(runAttemptCount: Int, hadRetryableFailure: Boolean): Boolean =
            hadRetryableFailure && runAttemptCount < MAX_BACKGROUND_RETRY_ATTEMPTS

        fun enqueue(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val req = OneTimeWorkRequestBuilder<OfflineQueueRetryWorker>()
                .setConstraints(constraints)
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
                .build()
            WorkManager.getInstance(context.applicationContext)
                .enqueueUniqueWork(UNIQUE_WORK_NAME, ExistingWorkPolicy.REPLACE, req)
        }

        /**
         * Processes one queued session immediately (used both by background WorkManager and History Retry Now button).
         * Returns true if delivered or discarded as unrecoverable/empty; false if still retryable offline.
         */
        suspend fun processQueuedSession(sessionId: String): Boolean {
            val repo = BoloSessionHolder.historyRepo
            val sessions = repo.getPendingSessionsOnce()
            val target = sessions.find { it.sessionId == sessionId } ?: return true
            val segments = repo.getPendingSegmentsOnce(sessionId)
                .filter { File(it.filePath).let { f -> f.exists() && f.length() > 0L } }

            if (segments.isEmpty()) {
                repo.removeQueuedSession(sessionId)
                BoloSessionHolder.diskStore.deleteOutboxSession(sessionId)
                return true
            }

            val baseSettings = BoloSessionHolder.prefs.settings.value
            val effectiveSettings = baseSettings.copy(
                activeModeId = target.modeId,
                outputLanguage = OutputLanguage.entries.find { it.name == target.outputLanguage }
                    ?: baseSettings.outputLanguage,
                tone = BoloTone.entries.find { it.name == target.tone }
                    ?: baseSettings.tone,
            )

            return when (
                val outcome = BoloSessionHolder.pipeline.processSegments(
                    sessionId = sessionId,
                    segments = segments,
                    settings = effectiveSettings,
                    clipboardContext = target.clipboardContext,
                )
            ) {
                is PipelineOutcome.Delivered -> {
                    repo.recordDelivery(outcome.result, HistoryRepository.SOURCE_OFFLINE_QUEUE)
                    repo.removeQueuedSession(sessionId)
                    BoloSessionHolder.diskStore.deleteOutboxSession(sessionId)
                    BoloSessionHolder.stateMachine.publishDeliveredFromQueue(outcome.result)
                    BoloNotifications.notifyQueueDelivered(BoloSessionHolder.appContextOrNull())
                    true
                }
                is PipelineOutcome.FailedRetryable -> {
                    repo.saveQueuedSession(
                        sessionId = sessionId,
                        createdAtMs = target.createdAtMs,
                        segments = segments,
                        settings = effectiveSettings,
                        modeLabel = target.modeLabel,
                        clipboardContext = target.clipboardContext,
                        errorMessage = outcome.message,
                    )
                    false
                }
            }
        }
    }
}
