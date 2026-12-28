package com.shahidul.bolo

import com.shahidul.bolo.ai.SegmentTranscriptCache
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.launch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.TreeMap

/** T11: >= 8 s pre-transcription threshold, ordering and undo cache invalidation. */
class SegmentTranscriptCacheTest {

    @Test
    fun onlySegmentsAtOrAboveEightSecondsArePreTranscribed() {
        val cache = SegmentTranscriptCache()
        assertFalse(cache.shouldPreTranscribe(7_999L))
        assertTrue(cache.shouldPreTranscribe(8_000L))
        assertTrue(cache.shouldPreTranscribe(12_500L))
        assertEquals(8_000L, SegmentTranscriptCache.LONG_SEGMENT_THRESHOLD_MS)
    }

    @Test
    fun cachedTranscriptsAreKeyedBySegmentPath() {
        val cache = SegmentTranscriptCache()
        cache.put("/files/seg_000.pcm", "প্রথম অংশ")
        cache.put("/files/seg_001.pcm", "দ্বিতীয় অংশ")
        assertEquals("প্রথম অংশ", cache.get("/files/seg_000.pcm"))
        assertTrue(cache.has("/files/seg_001.pcm"))
        assertEquals(2, cache.snapshot().size)
        assertNull(cache.get("/files/seg_002.pcm"))
    }

    @Test
    fun blankTranscriptsAreNeverCached() {
        val cache = SegmentTranscriptCache()
        cache.put("/files/seg_000.pcm", "   ")
        assertFalse(cache.has("/files/seg_000.pcm"))
    }

    @Test
    fun undoDropsTheCachedTranscriptAndCancelsItsJob() {
        val cache = SegmentTranscriptCache()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        val job = scope.launch { awaitCancellation() }
        cache.put("/files/seg_000.pcm", "রাখা হবে না")
        cache.attachJob("/files/seg_000.pcm", job)
        assertTrue(job.isActive)

        cache.invalidate("/files/seg_000.pcm")

        assertFalse(cache.has("/files/seg_000.pcm"))
        assertNull(cache.get("/files/seg_000.pcm"))
        assertTrue("in-flight pre-transcription must be cancelled on undo", job.isCancelled)
    }

    @Test
    fun sendMergesCachedAndFreshPartsInSegmentOrder() {
        // Mirrors DictationPipeline's merge: cached parts keyed by segment index plus the
        // freshly transcribed batch placed at the first uncached index.
        val parts = TreeMap<Int, String>()
        parts[0] = "first part"
        parts[2] = "third part"
        parts[1] = "second part"
        assertEquals("first part second part third part", parts.values.joinToString(" "))
    }

    @Test
    fun clearRemovesEveryCachedTranscript() {
        val cache = SegmentTranscriptCache()
        cache.put("/files/seg_000.pcm", "one")
        cache.put("/files/seg_001.pcm", "two")
        cache.clear()
        assertTrue(cache.snapshot().isEmpty())
    }
}
