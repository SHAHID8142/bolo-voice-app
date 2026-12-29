package com.shahidul.bolo.ai

import com.shahidul.bolo.audio.StoredSegment
import kotlinx.coroutines.Job
import kotlinx.coroutines.withTimeoutOrNull
import java.util.concurrent.ConcurrentHashMap

/**
 * T11: in-memory cache of Stage 1 transcripts for long finished segments.
 *
 * A finished segment at or above [LONG_SEGMENT_THRESHOLD_MS] starts transcribing in the background
 * the moment the user pauses to record another part. Short segments stay batched into the normal
 * Send so the free-tier daily request quota is not burned on every quick clip.
 */
class SegmentTranscriptCache {

    private val texts = ConcurrentHashMap<String, String>()
    private val jobs = ConcurrentHashMap<String, Job>()

    /** Only long segments are worth a background request. */
    fun shouldPreTranscribe(durationMs: Long): Boolean = durationMs >= LONG_SEGMENT_THRESHOLD_MS

    fun get(segmentKey: String): String? = texts[segmentKey]

    fun has(segmentKey: String): Boolean = texts.containsKey(segmentKey)

    fun put(segmentKey: String, text: String) {
        if (text.isNotBlank()) texts[segmentKey] = text.trim()
    }

    fun attachJob(segmentKey: String, job: Job) {
        jobs[segmentKey] = job
    }

    fun isJobTracked(segmentKey: String, job: Job): Boolean = jobs[segmentKey] === job

    fun releaseJob(segmentKey: String, job: Job) {
        jobs.remove(segmentKey, job)
    }

    /** Undo / Cancel: drop the cached text and cancel any in-flight transcription. */
    fun invalidate(segmentKey: String) {
        texts.remove(segmentKey)
        jobs.remove(segmentKey)?.cancel()
    }

    fun clear() {
        jobs.values.forEach { it.cancel() }
        jobs.clear()
        texts.clear()
    }

    /** Snapshot handed to the pipeline on Send. */
    fun snapshot(): Map<String, String> = HashMap(texts)

    /**
     * Waits briefly for any in-flight pre-transcription jobs before Send reads the cache,
     * avoiding duplicate Stage 1 uploads and wasted quota for an already running upload.
     */
    suspend fun awaitInFlightAndSnapshot(): Map<String, String> {
        val activeJobs = jobs.values.filter { it.isActive }
        if (activeJobs.isNotEmpty()) {
            withTimeoutOrNull(IN_FLIGHT_AWAIT_MS) {
                activeJobs.forEach { it.join() }
            }
        }
        return HashMap(texts)
    }

    companion object {
        const val LONG_SEGMENT_THRESHOLD_MS = 8_000L
        private const val IN_FLIGHT_AWAIT_MS = 12_000L

        /**
         * Splits uncached segments into contiguous runs separated by already-cached segments.
         * This preserves chronological spoken order whenever cached and uncached segments interleave
         * (e.g. [0(uncached), 1(cached), 2(uncached)] encodes as [0] and [2], never merging [0, 2]).
         */
        fun groupContiguousUncachedRuns(
            allSorted: List<StoredSegment>,
            cachedIndices: Set<Int>,
        ): List<List<StoredSegment>> {
            val runs = ArrayList<List<StoredSegment>>()
            var currentRun = ArrayList<StoredSegment>()
            for (seg in allSorted) {
                if (seg.index in cachedIndices) {
                    if (currentRun.isNotEmpty()) {
                        runs.add(currentRun)
                        currentRun = ArrayList()
                    }
                } else {
                    currentRun.add(seg)
                }
            }
            if (currentRun.isNotEmpty()) {
                runs.add(currentRun)
            }
            return runs
        }
    }
}
