package com.shahidul.bolo.ai

import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import com.shahidul.bolo.audio.SegmentDiskStore
import com.shahidul.bolo.audio.StoredSegment
import java.io.File
import java.io.FileInputStream

data class EncodedAudioAsset(
    val file: File,
    val mimeType: String,
    val sizeBytes: Long,
    val totalDurationMs: Long,
)

/**
 * Compresses concatenated 16 kHz mono 16-bit PCM segments into compact ~24 kbps Ogg/Opus
 * using Android 12-16 built-in MediaCodec + MediaMuxer (Contract §3.1).
 * Automatically falls back to 32 kbps M4A/AAC, then WAV if an OEM encoder rejects Opus.
 */
class OpusAudioEncoder(
    private val cacheDir: File,
    private val diskStore: SegmentDiskStore,
) {
    fun encodeSegments(sessionId: String, segments: List<StoredSegment>): EncodedAudioAsset {
        val outDir = File(cacheDir, "ai_upload").apply { mkdirs() }
        val totalDurationMs = segments.sumOf { it.durationMs }

        // 1. Primary: 16 kHz mono Ogg/Opus @ 24 kbps (~180 KB/min -> 10 min ~= 1.8 MB << 20 MB limit)
        val oggFile = File(outDir, "bolo_${sessionId}.ogg")
        val opusOk = runCatching {
            encodeWithMediaCodec(
                segments = segments,
                outputFile = oggFile,
                mimeType = MediaFormat.MIMETYPE_AUDIO_OPUS,
                muxerFormat = MediaMuxer.OutputFormat.MUXER_OUTPUT_OGG,
                bitRate = 24_000,
                isAac = false,
            )
        }.getOrDefault(false)
        if (opusOk && oggFile.exists() && oggFile.length() > 64L) {
            return EncodedAudioAsset(oggFile, "audio/ogg", oggFile.length(), totalDurationMs)
        }
        oggFile.delete()

        // 2. Fallback 1: 16 kHz mono M4A/AAC-LC @ 32 kbps (~240 KB/min)
        val m4aFile = File(outDir, "bolo_${sessionId}.m4a")
        val aacOk = runCatching {
            encodeWithMediaCodec(
                segments = segments,
                outputFile = m4aFile,
                mimeType = MediaFormat.MIMETYPE_AUDIO_AAC,
                muxerFormat = MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4,
                bitRate = 32_000,
                isAac = true,
            )
        }.getOrDefault(false)
        if (aacOk && m4aFile.exists() && m4aFile.length() > 64L) {
            return EncodedAudioAsset(m4aFile, "audio/mp4", m4aFile.length(), totalDurationMs)
        }
        m4aFile.delete()

        // 3. Fallback 2: Uncompressed 16 kHz WAV (never drops user speech)
        val bundle = diskStore.joinSegmentsToWav(sessionId, segments)
        return EncodedAudioAsset(bundle.file, "audio/wav", bundle.totalBytes, bundle.totalDurationMs)
    }

    private fun encodeWithMediaCodec(
        segments: List<StoredSegment>,
        outputFile: File,
        mimeType: String,
        muxerFormat: Int,
        bitRate: Int,
        isAac: Boolean,
    ): Boolean {
        if (outputFile.exists()) outputFile.delete()
        val format = MediaFormat.createAudioFormat(mimeType, SAMPLE_RATE, CHANNELS).apply {
            setInteger(MediaFormat.KEY_BIT_RATE, bitRate)
            setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, PCM_CHUNK_BYTES)
            if (isAac) {
                setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
            }
        }

        val codec = MediaCodec.createEncoderByType(mimeType)
        var muxer: MediaMuxer? = null
        var muxerStarted = false
        var trackIndex = -1

        try {
            codec.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            codec.start()
            muxer = MediaMuxer(outputFile.absolutePath, muxerFormat)

            val bufferInfo = MediaCodec.BufferInfo()
            val pcmChunk = ByteArray(PCM_CHUNK_BYTES)
            var totalBytesFed = 0L
            var inputDone = false
            var outputDone = false

            val existingFiles = segments.map { File(it.filePath) }.filter { it.exists() && it.length() > 0L }
            if (existingFiles.isEmpty()) return false
            var fileIdx = 0
            var currentStream: FileInputStream? = FileInputStream(existingFiles[0])

            try {
                while (!outputDone) {
                    if (!inputDone) {
                        val inIdx = codec.dequeueInputBuffer(DEQUEUE_TIMEOUT_US)
                        if (inIdx >= 0) {
                            val inBuf = codec.getInputBuffer(inIdx)!!
                            inBuf.clear()
                            val maxRead = inBuf.remaining().coerceAtMost(pcmChunk.size)
                            var readBytes = readNextPcm(currentStream, pcmChunk, maxRead)
                            while (readBytes <= 0 && fileIdx + 1 < existingFiles.size) {
                                currentStream?.close()
                                fileIdx++
                                currentStream = FileInputStream(existingFiles[fileIdx])
                                readBytes = readNextPcm(currentStream, pcmChunk, maxRead)
                            }
                            if (readBytes > 0) {
                                inBuf.put(pcmChunk, 0, readBytes)
                                val ptsUs = (totalBytesFed / 2L) * 1_000_000L / SAMPLE_RATE
                                totalBytesFed += readBytes
                                codec.queueInputBuffer(inIdx, 0, readBytes, ptsUs, 0)
                            } else {
                                currentStream?.close()
                                currentStream = null
                                val ptsUs = (totalBytesFed / 2L) * 1_000_000L / SAMPLE_RATE
                                codec.queueInputBuffer(inIdx, 0, 0, ptsUs, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                inputDone = true
                            }
                        }
                    }

                    // Drain all ready output packets immediately (zero 10ms polling stalls)
                    val outWaitUs = if (inputDone) EOS_TIMEOUT_US else 0L
                    while (!outputDone) {
                        val outIdx = codec.dequeueOutputBuffer(bufferInfo, outWaitUs)
                        when {
                            outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                                if (!muxerStarted) {
                                    trackIndex = muxer.addTrack(codec.outputFormat)
                                    muxer.start()
                                    muxerStarted = true
                                }
                            }
                            outIdx >= 0 -> {
                                val outBuf = codec.getOutputBuffer(outIdx)
                                val isConfig = (bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) != 0
                                if (!isConfig && bufferInfo.size > 0 && muxerStarted && outBuf != null) {
                                    outBuf.position(bufferInfo.offset)
                                    outBuf.limit(bufferInfo.offset + bufferInfo.size)
                                    muxer.writeSampleData(trackIndex, outBuf, bufferInfo)
                                }
                                if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                                    outputDone = true
                                }
                                codec.releaseOutputBuffer(outIdx, false)
                            }
                            else -> break
                        }
                    }
                }
            } finally {
                runCatching { currentStream?.close() }
            }
            return muxerStarted && totalBytesFed > 0L
        } finally {
            runCatching { codec.stop() }
            runCatching { codec.release() }
            if (muxerStarted) {
                runCatching { muxer?.stop() }
            }
            runCatching { muxer?.release() }
        }
    }

    private fun readNextPcm(stream: FileInputStream?, buf: ByteArray, maxLen: Int): Int {
        if (stream == null) return -1
        return stream.read(buf, 0, maxLen)
    }

    companion object {
        private const val SAMPLE_RATE = 16_000
        private const val CHANNELS = 1
        private const val PCM_CHUNK_BYTES = 32_768
        private const val DEQUEUE_TIMEOUT_US = 1_500L
        private const val EOS_TIMEOUT_US = 2_000L
    }
}
