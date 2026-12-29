package com.shahidul.bolo.audio

import java.io.File

/** Result of pre-upload validation for a set of recorded segment files. */
data class SegmentValidationResult(
    val validSegments: List<StoredSegment>,
    val rejected: List<RejectedSegment>,
) {
    val isValid: Boolean get() = rejected.isEmpty() && validSegments.isNotEmpty()

    /** One-line English reason suitable for a user-facing error notice. */
    fun rejectionSummary(): String = when {
        rejected.isEmpty() -> ""
        rejected.size == 1 -> "Audio segment ${rejected[0].index + 1} is invalid: ${rejected[0].reason}"
        else -> "${rejected.size} audio segments are invalid (${rejected.first().reason})."
    }
}

data class RejectedSegment(val index: Int, val reason: String)

/**
 * T04: pre-upload validation gate.
 *
 * Every segment must exist, be a readable, fully-closed regular file, and hold more than the
 * Contract §3.1 minimum clip length of 300 ms of 16 kHz mono 16-bit PCM. This catches the race
 * where the user taps Send immediately after stopping the microphone, before the recorder's
 * `BufferedOutputStream` has flushed and closed the file.
 */
object SegmentAudioValidator {

    /** 16 kHz * 16-bit mono = 32 bytes per millisecond. */
    const val BYTES_PER_MS = 32L

    /** Minimum valid clip: 300 ms, matching Contract §3.1's minimum clip guard. */
    const val MIN_VALID_BYTES = 300L * BYTES_PER_MS

    fun validate(segments: List<StoredSegment>): SegmentValidationResult {
        val valid = ArrayList<StoredSegment>(segments.size)
        val rejected = ArrayList<RejectedSegment>()
        segments.forEach { seg ->
            val file = File(seg.filePath)
            val reason = when {
                !file.exists() -> "file not found"
                !file.isFile -> "not a regular file"
                !file.canRead() -> "file is not readable"
                file.length() < MIN_VALID_BYTES -> "too short (${file.length()} bytes)"
                else -> null
            }
            if (reason == null) valid.add(seg) else rejected.add(RejectedSegment(seg.index, reason))
        }
        return SegmentValidationResult(valid, rejected)
    }
}
