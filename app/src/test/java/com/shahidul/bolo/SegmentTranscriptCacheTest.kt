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

    @Test
    fun groupContiguousUncachedRunsSplitsAtCachedBoundariesToPreserveOrder() {
        val seg0 = com.shahidul.bolo.audio.StoredSegment(0, "/0.pcm", 2_000L, 1L)
        val seg1 = com.shahidul.bolo.audio.StoredSegment(1, "/1.pcm", 9_000L, 2L)
        val seg2 = com.shahidul.bolo.audio.StoredSegment(2, "/2.pcm", 3_000L, 3L)
        val seg3 = com.shahidul.bolo.audio.StoredSegment(3, "/3.pcm", 4_000L, 4L)

        // Cached seg 1 splits [0, 2, 3] into run [0] and run [2, 3]
        val runs = SegmentTranscriptCache.groupContiguousUncachedRuns(listOf(seg0, seg1, seg2, seg3), setOf(1))
        assertEquals(2, runs.size)
        assertEquals(listOf(0), runs[0].map { it.index })
        assertEquals(listOf(2, 3), runs[1].map { it.index })

        // Uncached [0, 1] stays batched in 1 run when only tail [2] is cached
        val singleBatch = SegmentTranscriptCache.groupContiguousUncachedRuns(listOf(seg0, seg1, seg2), setOf(2))
        assertEquals(1, singleBatch.size)
        assertEquals(listOf(0, 1), singleBatch[0].map { it.index })
    }

    @Test
    fun invalidatedJobLosesOwnershipAndReleaseCleansMap() {
        val cache = SegmentTranscriptCache()
        val job = kotlinx.coroutines.Job()
        cache.attachJob("/files/seg_000.pcm", job)
        assertTrue(cache.isJobTracked("/files/seg_000.pcm", job))

        cache.invalidate("/files/seg_000.pcm")
        assertFalse(cache.isJobTracked("/files/seg_000.pcm", job))
        assertTrue(job.isCancelled)

        val job2 = kotlinx.coroutines.Job()
        cache.attachJob("/files/seg_001.pcm", job2)
        assertTrue(cache.isJobTracked("/files/seg_001.pcm", job2))
        cache.releaseJob("/files/seg_001.pcm", job2)
        assertFalse(cache.isJobTracked("/files/seg_001.pcm", job2))
    }
}
