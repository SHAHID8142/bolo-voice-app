package com.shahidul.bolo

import com.shahidul.bolo.audio.SegmentAudioValidator
import com.shahidul.bolo.audio.StoredSegment
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/** T04: pre-upload segment validation gate. */
class SegmentAudioValidatorTest {

    @get:Rule val temp = TemporaryFolder()

    private fun segment(index: Int, name: String, bytes: Int, createdAtMs: Long = 1_000L): StoredSegment {
        val f = File(temp.root, name)
        f.writeBytes(ByteArray(bytes))
        return StoredSegment(index = index, filePath = f.absolutePath, durationMs = 500L, createdAtMs = createdAtMs)
    }

    @Test
    fun acceptsSegmentsThatAreClosedAndAboveTheMinimumClipLength() {
        val segments = listOf(
            segment(0, "seg_000.pcm", 16_000),
            segment(1, "seg_001.pcm", 32_000),
        )
        val result = SegmentAudioValidator.validate(segments)
        assertTrue(result.isValid)
        assertEquals(2, result.validSegments.size)
        assertTrue(result.rejected.isEmpty())
    }

    @Test
    fun rejectsSegmentBelowTheThreeHundredMillisecondFloor() {
        // 300 ms at 16 kHz mono 16-bit is exactly 9,600 bytes; one byte under is rejected.
        val short = segment(0, "short.pcm", (SegmentAudioValidator.MIN_VALID_BYTES - 1).toInt())
        val result = SegmentAudioValidator.validate(listOf(short))
        assertFalse(result.isValid)
        assertEquals(1, result.rejected.size)
        assertTrue(result.rejected[0].reason.contains("too short"))
        assertTrue(result.rejectionSummary().contains("Audio segment 1"))
    }

    @Test
    fun rejectsMissingOrEmptySegmentFiles() {
        val missing = StoredSegment(0, File(temp.root, "never_written.pcm").absolutePath, 800L, 1_000L)
        val empty = segment(1, "empty.pcm", 0)
        val result = SegmentAudioValidator.validate(listOf(missing, empty))
        assertFalse(result.isValid)
        assertEquals(2, result.rejected.size)
        assertEquals("file not found", result.rejected[0].reason)
        assertTrue(result.rejected[1].reason.contains("too short"))
    }

    @Test
    fun rejectsDirectoryMasqueradingAsSegmentFile() {
        val dir = temp.newFolder("directory.bin")
        val seg = StoredSegment(0, dir.absolutePath, 800L, 1_000L)
        val result = SegmentAudioValidator.validate(listOf(seg))
        assertFalse(result.isValid)
        assertEquals("not a regular file", result.rejected[0].reason)
    }

    @Test
    fun emptySegmentListIsNotValid() {
        val result = SegmentAudioValidator.validate(emptyList())
        assertFalse(result.isValid)
        assertTrue(result.rejected.isEmpty())
    }
}
