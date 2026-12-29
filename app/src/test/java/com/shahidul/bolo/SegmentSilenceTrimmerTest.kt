package com.shahidul.bolo

import com.shahidul.bolo.ai.SegmentSilenceTrimmer
import com.shahidul.bolo.ai.TrimPlan
import com.shahidul.bolo.audio.SegmentAudioValidator
import com.shahidul.bolo.audio.StoredSegment
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/** T05: silence trimming rules + multi-segment ordering and validation. */
class SegmentSilenceTrimmerTest {

    @get:Rule val temp = TemporaryFolder()

    /** Builds 10 ms frames of 16-bit PCM at the given amplitude for [ms] milliseconds. */
    private fun pcm(vararg blocks: Pair<Int, Int>): ByteArray {
        val out = java.io.ByteArrayOutputStream()
        blocks.forEach { (ms, amplitude) ->
            val frames = ms / 10
            repeat(frames) { writeFrame(out, amplitude) }
        }
        return out.toByteArray()
    }

    private fun writeFrame(out: java.io.ByteArrayOutputStream, amplitude: Int) {
        val buffer = ByteArray(SegmentSilenceTrimmer.FRAME_BYTES)
        var i = 0
        while (i < buffer.size) {
            val sample = amplitude.toShort().toInt()
            buffer[i] = (sample and 0xFF).toByte()
            buffer[i + 1] = ((sample shr 8) and 0xFF).toByte()
            i += 2
        }
        out.write(buffer)
    }

    @Test
    fun trimsLongLeadingAndTrailingSilenceButKeepsSpeech() {
        // 3000 ms silence, 1000 ms speech, 4000 ms silence
        val audio = pcm(3000 to 0, 1000 to 4000, 4000 to 0)
        val plan = SegmentSilenceTrimmer.planTrim(audio)
        assertNotNull(plan)
        plan!!

        // Speech occupies [3000ms, 4000ms) = bytes [96000, 128000)
        val leadingKeptMs = (96_000 - plan.startByte) / 32
        val trailingKeptMs = (plan.endByteExclusive - 128_000) / 32
        assertTrue(
            "leading pad must be <= ${SegmentSilenceTrimmer.MAX_LEADING_SILENCE_MS}ms",
            leadingKeptMs <= SegmentSilenceTrimmer.MAX_LEADING_SILENCE_MS,
        )
        assertTrue(
            "trailing pad must be <= ${SegmentSilenceTrimmer.MAX_TRAILING_SILENCE_MS}ms",
            trailingKeptMs <= SegmentSilenceTrimmer.MAX_TRAILING_SILENCE_MS,
        )
        // Speech itself is never clipped.
        assertTrue(plan.startByte <= 96_000)
        assertTrue(plan.endByteExclusive >= 128_000)
        // Total inter-segment gap budget is ~350 ms.
        assertEquals(350, SegmentSilenceTrimmer.MAX_LEADING_SILENCE_MS + SegmentSilenceTrimmer.MAX_TRAILING_SILENCE_MS)
    }

    @Test
    fun streamingFileTrimMatchesInMemoryAcrossLargeChunkBoundary() {
        // 40,960+ bytes (> 32 KB streaming buffer) with leading silence, speech, trailing silence
        val audio = pcm(1000 to 0, 500 to 4000, 1000 to 0)
        val f = File(temp.root, "large_seg.pcm")
        f.writeBytes(audio)
        val memPlan = SegmentSilenceTrimmer.planTrim(audio)
        val filePlan = SegmentSilenceTrimmer.planTrim(f)
        assertEquals(memPlan, filePlan)
    }

    @Test
    fun returnsNullWhenNoSpeechIsDetected() {
        val silent = pcm(2000 to 0)
        assertNull(SegmentSilenceTrimmer.planTrim(silent))
    }

    @Test
    fun audioWithNoSilenceIsKeptFully() {
        val speechOnly = pcm(500 to 5000)
        val plan = SegmentSilenceTrimmer.planTrim(speechOnly)
        assertNotNull(plan)
        assertEquals(0, plan!!.startByte)
        assertEquals(speechOnly.size, plan.endByteExclusive)
    }

    @Test
    fun trimPlanIsSampleAlignedAndNeverEmpty() {
        val audio = pcm(500 to 0, 300 to 3000, 500 to 0)
        val plan = SegmentSilenceTrimmer.planTrim(audio)!!
        assertEquals("start must be 2-byte aligned", 0, plan.startByte % 2)
        assertEquals("end must be 2-byte aligned", 0, plan.endByteExclusive % 2)
        assertTrue(plan.byteCount >= SegmentSilenceTrimmer.FRAME_BYTES)
    }

    @Test
    fun planNeverReadsPastEndOfFileForRealSegmentFiles() {
        val f = File(temp.root, "seg_000.pcm")
        f.writeBytes(pcm(1000 to 0, 400 to 4000, 1000 to 0))
        val plan: TrimPlan? = SegmentSilenceTrimmer.planTrim(f)
        assertNotNull(plan)
        assertTrue(plan!!.endByteExclusive <= f.length().toInt())
        assertTrue(plan.startByte >= 0)
    }

    @Test
    fun multiSegmentOrderIsRecomputedStrictlyByIndex() {
        fun seg(index: Int, name: String, bytes: Int) =
            StoredSegment(index, File(temp.root, name).apply { writeBytes(ByteArray(bytes)) }.absolutePath, 500L, 1_000L)

        // Deliberately out of order, as they can arrive after a disk restore.
        val unordered = listOf(seg(2, "c.pcm", 16_000), seg(0, "a.pcm", 16_000), seg(1, "b.pcm", 16_000))
        val validation = SegmentAudioValidator.validate(unordered)
        assertTrue(validation.isValid)
        val ordered = validation.validSegments.sortedBy { it.index }
        assertEquals(listOf(0, 1, 2), ordered.map { it.index })
        assertEquals(listOf("a.pcm", "b.pcm", "c.pcm"), ordered.map { File(it.filePath).name })
    }
}
