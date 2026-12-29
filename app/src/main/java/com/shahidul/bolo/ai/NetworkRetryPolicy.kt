package com.shahidul.bolo.ai

import java.io.EOFException
import java.io.IOException
import java.net.ConnectException
import java.net.SocketException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

/**
 * T03: deterministic, unit-testable decisions for silent retries and HTTP 429 key failover.
 *
 * Retries are thrown away rather than surfaced: the user never sees a "stale HTTP/2 EOF" or a
 * "503 busy" toast, they just get their transcript a moment later.
 */
object NetworkRetryPolicy {

    /** At most two silent retries per attempt, then fall back / fail honestly. */
    const val MAX_RETRIES = 2

    /** Exponential backoff between silent retries: 500 ms, then 1500 ms. */
    val BACKOFF_MS: List<Long> = listOf(500L, 1_500L)

    fun backoffMs(retryIndex: Int): Long =
        BACKOFF_MS.getOrElse(retryIndex) { BACKOFF_MS.last() }

    /** Only transient server-side statuses are retried on the same key (503 and other 5xx). */
    fun shouldRetryHttp(code: Int): Boolean = code in 500..599

    /**
     * HTTP 429 is not retried on the same key — the Send switches silently to the next configured
     * backup key inside the same attempt. 403/401 rotate for the same reason.
     */
    fun shouldSwitchKey(httpCode: Int): Boolean = httpCode == 429 || httpCode == 401 || httpCode == 403

    /**
     * Transport errors worth a silent retry: stale HTTP/2 `EOFException`, socket timeouts, and
     * transient socket/IO fragmentation. A DNS failure means "no internet" and must NOT retry.
     */
    fun shouldRetryTransport(error: Throwable?): Boolean {
        if (error == null) return false
        return when (error) {
            is UnknownHostException -> false
            is EOFException -> true
            is SocketTimeoutException -> true
            is ConnectException -> true
            is SocketException -> true
            is IOException -> true
            else -> false
        }
    }

    /**
     * Builds the silent failover plan for one Send: every configured key in order, minus the ones
     * already throttled (HTTP 429) during this attempt.
     */
    fun <T> failoverPlan(keys: List<T>, throttledIndexes: Set<Int>): List<T> =
        keys.filterIndexed { index, _ -> index !in throttledIndexes }
}
