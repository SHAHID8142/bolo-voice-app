package com.shahidul.bolo.ai

import java.io.File
import kotlin.math.sqrt

/** Half-open byte range `[startByte, endByteExclusive)` of a 16 kHz mono 16-bit PCM file to upload. */
data class TrimPlan(val startByte: Int, val endByteExclusive: Int) {
    val byteCount: Int get() = (endByteExclusive - startByte).coerceAtLeast(0)
}

/**
 * T05: trims excessive leading/trailing silence from each recorded segment.
 *
 * Long silences (from pausing mid-dictation) make `gemini-transcribe-1` drop the speech that
 * follows them. Trimming each edge down to a short pad keeps roughly a ~350 ms gap between
 * consecutive segments after concatenation, while leaving real speech untouched.
 */
object SegmentSilenceTrimmer {

    /** 10 ms frame at 16 kHz mono 16-bit. */
    const val FRAME_BYTES = 320

    /** Silence kept before speech so the first phoneme is never clipped. */
    const val MAX_LEADING_SILENCE_MS = 50

    /** Silence kept after speech; with the leading pad this yields a ~350 ms inter-segment gap. */
    const val MAX_TRAILING_SILENCE_MS = 300

    /** ~-43 dBFS: comfortably above phone-mic noise floor, well below normal speech. */
    const val DEFAULT_THRESHOLD_RMS = 220.0

    private const val BYTES_PER_MS = 32

    /**
     * Computes the byte range of [pcm] worth uploading, or `null` when no speech was found
     * (the caller then leaves the segment untouched).
     */
    fun planTrim(
        pcm: ByteArray,
        maxLeadingSilenceMs: Int = MAX_LEADING_SILENCE_MS,
        maxTrailingSilenceMs: Int = MAX_TRAILING_SILENCE_MS,
        thresholdRms: Double = DEFAULT_THRESHOLD_RMS,
    ): TrimPlan? {
        if (pcm.size < FRAME_BYTES) return null

        var firstSpeech = -1
        var lastSpeechEnd = -1
        var offset = 0
        while (offset + FRAME_BYTES <= pcm.size) {
            if (frameRms(pcm, offset) >= thresholdRms) {
                if (firstSpeech < 0) firstSpeech = offset
                lastSpeechEnd = offset + FRAME_BYTES
            }
            offset += FRAME_BYTES
        }
        if (firstSpeech < 0) return null

        val leadPad = maxLeadingSilenceMs * BYTES_PER_MS
        val trailPad = maxTrailingSilenceMs * BYTES_PER_MS
        val start = (firstSpeech - leadPad).coerceAtLeast(0)
        val end = (lastSpeechEnd + trailPad).coerceAtMost(pcm.size)
        // Sample alignment: 2 bytes per sample.
        val alignedStart = start and 1.inv()
        val alignedEnd = end and 1.inv()
        if (alignedEnd - alignedStart < FRAME_BYTES) return null
        return TrimPlan(alignedStart, alignedEnd)
    }

    fun planTrim(
        file: File,
        maxLeadingSilenceMs: Int = MAX_LEADING_SILENCE_MS,
        maxTrailingSilenceMs: Int = MAX_TRAILING_SILENCE_MS,
        thresholdRms: Double = DEFAULT_THRESHOLD_RMS,
    ): TrimPlan? {
        if (!file.exists() || file.length() < FRAME_BYTES) return null
        val pcm = runCatching { file.readBytes() }.getOrNull() ?: return null
        return planTrim(pcm, maxLeadingSilenceMs, maxTrailingSilenceMs, thresholdRms)
    }

    private fun frameRms(pcm: ByteArray, offset: Int): Double {
        var sumSq = 0.0
        val samples = FRAME_BYTES / 2
        var i = 0
        while (i < samples) {
            val byteIndex = offset + i * 2
            val lo = pcm[byteIndex].toInt() and 0xFF
            val hi = pcm[byteIndex + 1].toInt()
            val sample = ((hi shl 8) or lo).toShort().toInt()
            sumSq += sample.toDouble() * sample.toDouble()
            i++
        }
        return sqrt(sumSq / samples)
    }
}
