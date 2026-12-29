package com.shahidul.bolo

import com.shahidul.bolo.ai.GeminiRestClient
import com.shahidul.bolo.audio.SegmentDiskStore
import com.shahidul.bolo.session.DictationStateMachine
import com.shahidul.bolo.worker.OfflineQueueRetryWorker
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.file.Files

/** Verifies background battery-drain guards: pre-warm cooldown, WorkManager retry cap, and decoupled 10 Hz audio telemetry. */
class BatteryOptimizationPolicyTest {

    @Test
    fun preWarmRespectsThreeMinuteCooldown() {
        assertTrue(GeminiRestClient.shouldPreWarm(nowMs = 10_000L, lastPrewarmMs = 0L))
        assertFalse(GeminiRestClient.shouldPreWarm(nowMs = 100_000L, lastPrewarmMs = 10_000L))
        assertFalse(
            GeminiRestClient.shouldPreWarm(
                nowMs = 10_000L + GeminiRestClient.PRE_WARM_COOLDOWN_MS - 1L,
                lastPrewarmMs = 10_000L,
            )
        )
        assertTrue(
            GeminiRestClient.shouldPreWarm(
                nowMs = 10_000L + GeminiRestClient.PRE_WARM_COOLDOWN_MS,
                lastPrewarmMs = 10_000L,
            )
        )
    }

    @Test
    fun backgroundQueueStopsOnPermanentErrorsAndCapsRetries() {
        assertFalse(OfflineQueueRetryWorker.isErrorRetryableInBackground("Quota exhausted (HTTP 429)."))
        assertFalse(OfflineQueueRetryWorker.isErrorRetryableInBackground("API key rejected (HTTP 403)."))
        assertFalse(OfflineQueueRetryWorker.isErrorRetryableInBackground("Model/request error (HTTP 400)."))
        assertFalse(OfflineQueueRetryWorker.isErrorRetryableInBackground("Add a Gemini API key in Setup first."))

        assertTrue(OfflineQueueRetryWorker.isErrorRetryableInBackground("No internet connection (DNS unreachable)."))
        assertTrue(OfflineQueueRetryWorker.isErrorRetryableInBackground("Gemini temporarily busy (HTTP 503)."))

        assertTrue(OfflineQueueRetryWorker.shouldRescheduleBackgroundWork(runAttemptCount = 0, hadRetryableFailure = true))
        assertTrue(OfflineQueueRetryWorker.shouldRescheduleBackgroundWork(runAttemptCount = 3, hadRetryableFailure = true))
        assertFalse(OfflineQueueRetryWorker.shouldRescheduleBackgroundWork(runAttemptCount = 4, hadRetryableFailure = true))
        assertFalse(OfflineQueueRetryWorker.shouldRescheduleBackgroundWork(runAttemptCount = 1, hadRetryableFailure = false))
    }

    @Test
    fun liveMetricsEmitIndependentlyWithoutChurningMainSessionState() = runBlocking {
        val dir = Files.createTempDirectory("bolo_metrics_test").toFile()
        try {
            val sm = DictationStateMachine(SegmentDiskStore(dir))
            sm.beginSegment(locked = true)
            val snapshotBefore = sm.state.value
            val metricsBefore = sm.liveMetrics.value

            val tick = sm.updateLiveMetrics(normalizedRms = 0.6f, elapsedClipMs = 1_200L, micSource = "Phone mic")
            assertEquals(DictationStateMachine.LimitTickResult.NONE, tick)
            // Main session state object must not churn on routine waveform ticks
            assertSame(snapshotBefore, sm.state.value)
            assertNotSame(metricsBefore, sm.liveMetrics.value)
            assertEquals(1_200L, sm.liveMetrics.value.activeClipDurationMs)
        } finally {
            dir.deleteRecursively()
        }
    }
}
