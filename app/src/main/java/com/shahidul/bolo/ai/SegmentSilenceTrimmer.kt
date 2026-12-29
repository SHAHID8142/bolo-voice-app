package com.shahidul.bolo.ai

import java.io.File
import java.io.FileInputStream
import kotlin.math.sqrt

/** Half-open byte range `[startByte, endByteExclusive)` of a 16 kHz mono 16-bit PCM file to upload. */
data class TrimPlan(val startByte: Int, val endByteExclusive: Int) {
    val byteCount: Int get() = (endByteExclusive - startByte).coerceAtLeast(0)
}

/**
 * T05: streaming edge silence trimmer for 16 kHz mono 16-bit PCM segments.
 *
 * Scans frames sequentially with a fixed 32 KB buffer (never loading multi-megabyte PCM files
 * completely onto the heap) and leaves an ~80 ms lead + ~270 ms trail pad (~350 ms inter-segment gap)
 * so initial soft Bangla consonants never clip while long silences are stripped.
 */
object SegmentSilenceTrimmer {

    /** 10 ms frame at 16 kHz mono 16-bit. */
    const val FRAME_BYTES = 320

    /** Gentle pre-roll so soft initial consonants are never clipped. */
    const val MAX_LEADING_SILENCE_MS = 80

    /** Trail pad; combined with next segment lead gives ~350 ms inter-segment gap. */
    const val MAX_TRAILING_SILENCE_MS = 270

    /** ~-43 dBFS: comfortably above phone-mic noise floor, well below normal speech. */
    const val DEFAULT_THRESHOLD_RMS = 220.0

    private const val BYTES_PER_MS = 32
    private const val STREAM_CHUNK_BYTES = FRAME_BYTES * 100 // 32 KB exact multiple of FRAME_BYTES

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
        return buildPlan(pcm.size, firstSpeech, lastSpeechEnd, maxLeadingSilenceMs, maxTrailingSilenceMs)
    }

    /** Streaming file scan using constant ~32 KB heap memory regardless of segment length. */
    fun planTrim(
        file: File,
        maxLeadingSilenceMs: Int = MAX_LEADING_SILENCE_MS,
        maxTrailingSilenceMs: Int = MAX_TRAILING_SILENCE_MS,
        thresholdRms: Double = DEFAULT_THRESHOLD_RMS,
    ): TrimPlan? {
        val fileSize = file.length()
        if (!file.exists() || fileSize < FRAME_BYTES) return null

        var firstSpeech = -1
        var lastSpeechEnd = -1
        val buf = ByteArray(STREAM_CHUNK_BYTES)
        var carry = 0
        var totalOffset = 0

        runCatching {
            FileInputStream(file).use { fis ->
                while (true) {
                    val read = fis.read(buf, carry, buf.size - carry)
                    if (read <= 0) break
                    val validBytes = carry + read
                    var pos = 0
                    while (pos + FRAME_BYTES <= validBytes) {
                        if (frameRms(buf, pos) >= thresholdRms) {
                            val absOffset = totalOffset + pos
                            if (firstSpeech < 0) firstSpeech = absOffset
                            lastSpeechEnd = absOffset + FRAME_BYTES
                        }
                        pos += FRAME_BYTES
                    }
                    totalOffset += pos
                    carry = validBytes - pos
                    if (carry > 0) {
                        System.arraycopy(buf, pos, buf, 0, carry)
                    }
                }
            }
        }.onFailure { return null }

        return buildPlan(fileSize.toInt(), firstSpeech, lastSpeechEnd, maxLeadingSilenceMs, maxTrailingSilenceMs)
    }

    private fun buildPlan(
        totalBytes: Int,
        firstSpeech: Int,
        lastSpeechEnd: Int,
        maxLeadingSilenceMs: Int,
        maxTrailingSilenceMs: Int,
    ): TrimPlan? {
        if (firstSpeech < 0) return null
        val leadPad = maxLeadingSilenceMs * BYTES_PER_MS
        val trailPad = maxTrailingSilenceMs * BYTES_PER_MS
        val start = (firstSpeech - leadPad).coerceAtLeast(0) and 1.inv()
        val end = (lastSpeechEnd + trailPad).coerceAtMost(totalBytes) and 1.inv()
        if (end - start < FRAME_BYTES) return null
        return TrimPlan(start, end)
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
