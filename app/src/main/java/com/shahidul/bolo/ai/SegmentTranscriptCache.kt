package com.shahidul.bolo.ai

import kotlinx.coroutines.Job

/**
 * T11: in-memory cache of Stage 1 transcripts for long finished segments.
 *
 * A finished segment at or above [LONG_SEGMENT_THRESHOLD_MS] starts transcribing in the background
 * the moment the user pauses to record another part. Short segments stay batched into the normal
 * Send so the free-tier daily request quota is not burned on every quick clip.
 */
class SegmentTranscriptCache {

    private val texts = java.util.concurrent.ConcurrentHashMap<String, String>()
    private val jobs = java.util.concurrent.ConcurrentHashMap<String, Job>()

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

    companion object {
        const val LONG_SEGMENT_THRESHOLD_MS = 8_000L
    }
}
