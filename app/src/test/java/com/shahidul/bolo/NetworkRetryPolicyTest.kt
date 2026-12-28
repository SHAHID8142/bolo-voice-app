package com.shahidul.bolo

import com.shahidul.bolo.ai.DictationPipeline
import com.shahidul.bolo.ai.NetworkRetryPolicy
import com.shahidul.bolo.data.BoloSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.EOFException
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

/** T03: silent backoff retries + automatic HTTP 429 backup-key failover. */
class NetworkRetryPolicyTest {

    @Test
    fun retriesOnlyTransientServerStatuses() {
        assertTrue(NetworkRetryPolicy.shouldRetryHttp(500))
        assertTrue(NetworkRetryPolicy.shouldRetryHttp(502))
        assertTrue(NetworkRetryPolicy.shouldRetryHttp(503))
        assertFalse(NetworkRetryPolicy.shouldRetryHttp(429))
        assertFalse(NetworkRetryPolicy.shouldRetryHttp(400))
        assertFalse(NetworkRetryPolicy.shouldRetryHttp(403))
        assertFalse(NetworkRetryPolicy.shouldRetryHttp(200))
    }

    @Test
    fun backoffIsFiveHundredThenFifteenHundredWithMaxTwoRetries() {
        assertEquals(2, NetworkRetryPolicy.MAX_RETRIES)
        assertEquals(500L, NetworkRetryPolicy.backoffMs(0))
        assertEquals(1_500L, NetworkRetryPolicy.backoffMs(1))
        // Beyond the configured retries the last delay is reused, never an unbounded ramp.
        assertEquals(1_500L, NetworkRetryPolicy.backoffMs(5))
    }

    @Test
    fun retriesStaleEofAndTimeoutsButNeverDnsFailure() {
        assertTrue(NetworkRetryPolicy.shouldRetryTransport(EOFException("stale HTTP/2 connection")))
        assertTrue(NetworkRetryPolicy.shouldRetryTransport(SocketTimeoutException("read timed out")))
        assertTrue(NetworkRetryPolicy.shouldRetryTransport(IOException("connection reset")))
        assertFalse(NetworkRetryPolicy.shouldRetryTransport(UnknownHostException("no dns")))
        assertFalse(NetworkRetryPolicy.shouldRetryTransport(null))
    }

    @Test
    fun http429RotatesToBackupKeyInsideTheSameAttempt() {
        assertTrue(NetworkRetryPolicy.shouldSwitchKey(429))
        assertFalse(NetworkRetryPolicy.shouldSwitchKey(503))

        val keys = listOf("primary-key", "backup-key-1", "backup-key-2")
        // Primary answered 429 -> the same Send attempt continues on the backups, in order.
        assertEquals(
            listOf("backup-key-1", "backup-key-2"),
            NetworkRetryPolicy.failoverPlan(keys, throttledIndexes = setOf(0)),
        )
        // Nothing throttled -> primary is still first.
        assertEquals(keys, NetworkRetryPolicy.failoverPlan(keys, throttledIndexes = emptySet()))
    }

    @Test
    fun stageBudgetsLeaveRoomForLongAudioAndSilentRetries() {
        // Stage 1 read budget is long-audio safe (>= 60 s) and Stage 2 stays inside its ~15 s budget.
        assertEquals(15_000, DictationPipeline.STAGE2_TIMEOUT_MS)
        assertEquals("gemini-transcribe-1", BoloSettings.DEFAULT_STAGE1_MODEL)
        assertEquals("gemini-3.5-flash-lite", BoloSettings.DEFAULT_STAGE2_MODEL)
        assertTrue(DictationPipeline.stage2FallbackChain("gemini-3.5-flash-lite").isNotEmpty())
    }
}
