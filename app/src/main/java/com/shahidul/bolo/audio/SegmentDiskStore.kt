package com.shahidul.bolo.audio

import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Locale

data class StoredSegment(
    val index: Int,
    val filePath: String,
    val durationMs: Long,
    val createdAtMs: Long,
)

data class PendingSessionSnapshot(
    val sessionId: String,
    val createdAtMs: Long,
    val segments: List<StoredSegment>,
    val isStaleOver24h: Boolean,
)

data class JoinedAudioBundle(
    val file: File,
    val totalBytes: Long,
    val totalDurationMs: Long,
    val segmentCount: Int,
)

/**
 * Crash-safe disk store for 16 kHz mono 16-bit PCM segments (Contract S9 & S15).
 * Uses atomic temp-write + rename for session metadata so power loss never corrupts pending audio.
 */
class SegmentDiskStore(
    private val rootDir: File,
    private val nowProvider: () -> Long = { System.currentTimeMillis() },
) {
    private val segmentsRoot = File(rootDir, "segments")
    private val outboxRoot = File(rootDir, "outbox")
    private val metaFile = File(segmentsRoot, "pending_session.tsv")

    fun createSegmentFile(sessionId: String, index: Int): File {
        val dir = File(segmentsRoot, sessionId).apply { mkdirs() }
        return File(dir, String.format(Locale.US, "seg_%03d.pcm", index))
    }

    fun savePendingSession(sessionId: String, createdAtMs: Long, segments: List<StoredSegment>) {
        segmentsRoot.mkdirs()
        if (segments.isEmpty()) {
            metaFile.delete()
            return
        }
        val tmp = File(segmentsRoot, "pending_session.tsv.tmp")
        val sb = StringBuilder()
        sb.append("SESSION\t").append(sessionId).append('\t').append(createdAtMs).append('\n')
        for (seg in segments) {
            sb.append("SEG\t")
                .append(seg.index).append('\t')
                .append(seg.durationMs).append('\t')
                .append(seg.createdAtMs).append('\t')
                .append(seg.filePath).append('\n')
        }
        tmp.writeText(sb.toString(), Charsets.UTF_8)
        if (!tmp.renameTo(metaFile)) {
            tmp.copyTo(metaFile, overwrite = true)
            tmp.delete()
        }
    }

    fun restorePendingSession(): PendingSessionSnapshot? {
        if (!metaFile.exists()) return null
        val lines = runCatching { metaFile.readLines(Charsets.UTF_8) }.getOrNull() ?: return null
        val header = lines.firstOrNull()?.split('\t') ?: return null
        if (header.size < 3 || header[0] != "SESSION") return null
        val sessionId = header[1]
        val createdAtMs = header[2].toLongOrNull() ?: return null

        val validSegments = lines.drop(1).mapNotNull { line ->
            val parts = line.split('\t')
            if (parts.size < 5 || parts[0] != "SEG") return@mapNotNull null
            val index = parts[1].toIntOrNull() ?: return@mapNotNull null
            val durationMs = parts[2].toLongOrNull() ?: return@mapNotNull null
            val segCreated = parts[3].toLongOrNull() ?: createdAtMs
            val path = parts[4]
            val f = File(path)
            if (f.exists() && f.length() > 0L) {
                StoredSegment(index, path, durationMs, segCreated)
            } else {
                null
            }
        }

        if (validSegments.isEmpty()) {
            metaFile.delete()
            return null
        }

        val ageMs = nowProvider() - createdAtMs
        return PendingSessionSnapshot(
            sessionId = sessionId,
            createdAtMs = createdAtMs,
            segments = validSegments,
            isStaleOver24h = ageMs > STALE_THRESHOLD_MS,
        )
    }

    fun deleteSegmentFile(path: String) {
        runCatching { File(path).delete() }
    }

    fun clearSession(sessionId: String) {
        runCatching { File(segmentsRoot, sessionId).deleteRecursively() }
        runCatching { metaFile.delete() }
    }

    /**
     * Moves pending segments to isolated outbox storage for background WorkManager retry
     * so the user can start fresh dictations immediately without overwriting offline audio.
     */
    fun moveSessionToOutbox(sessionId: String, segments: List<StoredSegment>): List<StoredSegment> {
        val targetDir = File(outboxRoot, sessionId).apply { mkdirs() }
        val moved = segments.mapNotNull { seg ->
            val src = File(seg.filePath)
            if (!src.exists()) return@mapNotNull null
            val dst = File(targetDir, String.format(Locale.US, "seg_%03d.pcm", seg.index))
            if (!src.renameTo(dst)) {
                src.copyTo(dst, overwrite = true)
                src.delete()
            }
            seg.copy(filePath = dst.absolutePath)
        }
        runCatching { File(segmentsRoot, sessionId).deleteRecursively() }
        runCatching { metaFile.delete() }
        return moved
    }

    fun deleteOutboxSession(sessionId: String) {
        runCatching { File(outboxRoot, sessionId).deleteRecursively() }
    }

    /**
     * Joins stored raw 16 kHz mono 16-bit PCM segments into a valid WAV file for Chunk 1 proof
     * (and as clean input for Chunk 2's Opus ~24 kbps encoder).
     */
    fun joinSegmentsToWav(sessionId: String, segments: List<StoredSegment>): JoinedAudioBundle {
        require(segments.isNotEmpty()) { "Cannot join an empty segment list" }
        outboxRoot.mkdirs()
        val outFile = File(outboxRoot, "bolo_${sessionId}.wav")
        val pcmBytes = segments.sumOf { File(it.filePath).length() }
        val totalDurationMs = segments.sumOf { it.durationMs }

        FileOutputStream(outFile).use { fos ->
            fos.write(buildWavHeader(pcmBytes))
            for (seg in segments) {
                val f = File(seg.filePath)
                if (f.exists()) {
                    f.inputStream().use { input -> input.copyTo(fos) }
                }
            }
            fos.flush()
        }

        return JoinedAudioBundle(
            file = outFile,
            totalBytes = outFile.length(),
            totalDurationMs = totalDurationMs,
            segmentCount = segments.size,
        )
    }

    private fun buildWavHeader(pcmDataBytes: Long): ByteArray {
        val sampleRate = 16_000
        val channels = 1
        val bitsPerSample = 16
        val byteRate = sampleRate * channels * (bitsPerSample / 8)
        val blockAlign = (channels * (bitsPerSample / 8)).toShort()
        val chunkSize = (36L + pcmDataBytes).toInt()

        return ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray(Charsets.US_ASCII))
            putInt(chunkSize)
            put("WAVE".toByteArray(Charsets.US_ASCII))
            put("fmt ".toByteArray(Charsets.US_ASCII))
            putInt(16)
            putShort(1) // PCM
            putShort(channels.toShort())
            putInt(sampleRate)
            putInt(byteRate)
            putShort(blockAlign)
            putShort(bitsPerSample.toShort())
            put("data".toByteArray(Charsets.US_ASCII))
            putInt(pcmDataBytes.toInt())
        }.array()
    }

    companion object {
        const val STALE_THRESHOLD_MS = 24L * 60L * 60L * 1000L
    }
}
