package com.shahidul.bolo

import com.shahidul.bolo.ai.DictationPipeline
import com.shahidul.bolo.data.DiagDelivery
import com.shahidul.bolo.data.DiagError
import com.shahidul.bolo.data.DiagnosticsEntry
import com.shahidul.bolo.data.DiagnosticsStore
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** T09: local-only diagnostics ring buffer. */
class DiagnosticsStoreTest {

    @After
    fun tearDown() {
        DiagnosticsStore.clear()
    }

    private fun entry(index: Int, error: DiagError = DiagError.NONE, delivery: DiagDelivery = DiagDelivery.COPIED_TO_CLIPBOARD) =
        DiagnosticsEntry(
            timestampMs = 1_700_000_000_000L + index * 1_000L,
            modeId = "everyday",
            segmentCount = 2,
            audioDurationMs = 4_200L,
            audioBytes = 120_000L,
            audioPrepMs = 140L,
            stage1Ms = 900L,
            stage2Ms = 600L,
            totalMs = 1_700L,
            stage1Http = 200,
            stage2Http = 200,
            error = error,
            delivery = delivery,
        )

    @Test
    fun ringBufferKeepsOnlyTheLastFiftyRequests() {
        repeat(60) { DiagnosticsStore.record(entry(it)) }
        assertEquals(DiagnosticsStore.MAX_ENTRIES, DiagnosticsStore.entries.value.size)
        // Oldest 10 were evicted.
        assertEquals(1_700_000_000_000L + 10_000L, DiagnosticsStore.entries.value.first().timestampMs)
    }

    @Test
    fun recentReturnsNewestFirstAndIsCappedAtTen() {
        repeat(25) { DiagnosticsStore.record(entry(it)) }
        val recent = DiagnosticsStore.recent()
        assertEquals(10, recent.size)
        assertEquals(1_700_000_000_000L + 24_000L, recent.first().timestampMs)
    }

    @Test
    fun summaryIsSanitizedAndContainsNoSecrets() {
        DiagnosticsStore.record(entry(1, DiagError.HTTP_429, DiagDelivery.QUEUED_OFFLINE))
        val summary = DiagnosticsStore.buildSummary()
        assertTrue(summary.contains("HTTP_429"))
        assertTrue(summary.contains("QUEUED_OFFLINE"))
        assertFalse(summary.contains("AIza"))
        assertFalse(summary.lowercase().contains("api key="))
    }

    @Test
    fun errorClassificationMapsTransportFailures() {
        assertEquals(DiagError.HTTP_429, DictationPipeline.classifyError("Quota exhausted (HTTP 429)."))
        assertEquals(DiagError.HTTP_503, DictationPipeline.classifyError("Gemini temporarily busy (HTTP 503)."))
        assertEquals(DiagError.TIMEOUT, DictationPipeline.classifyError("Request timed out after 90s"))
        assertEquals(DiagError.NO_INTERNET, DictationPipeline.classifyError("No internet connection (DNS unreachable)."))
        assertEquals(DiagError.STALE_EOF, DictationPipeline.classifyError("Network error: stale EOF"))
        assertEquals(DiagError.NONE, DiagError.NONE)
    }

    @Test
    fun serializationRoundTripPreservesAllDiagnosticFields() {
        val sample = listOf(
            entry(1, DiagError.HTTP_429, DiagDelivery.QUEUED_OFFLINE),
            entry(2, DiagError.NONE, DiagDelivery.COPIED_TO_CLIPBOARD),
        )
        val json = DiagnosticsStore.serialize(sample)
        val restored = DiagnosticsStore.deserialize(json)
        assertEquals(sample, restored)
    }
}
