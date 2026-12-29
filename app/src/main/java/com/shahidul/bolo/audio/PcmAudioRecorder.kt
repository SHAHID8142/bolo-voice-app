package com.shahidul.bolo.audio

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioRecord
import android.media.MediaRecorder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.sqrt

data class RecordingCaptureResult(
    val filePath: String,
    val durationMs: Long,
    val peakRms: Float,
)

/**
 * Streams 16 kHz mono 16-bit PCM directly to disk with transient audio focus (Contract S11).
 */
class PcmAudioRecorder(private val context: Context) {
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private var focusRequest: AudioFocusRequest? = null
    private var audioRecord: AudioRecord? = null
    private var captureJob: Job? = null

    @Volatile private var startTimeMs: Long = 0L
    @Volatile private var peakRms: Float = 0f
    @Volatile private var currentFilePath: String = ""
    @Volatile private var stopped: Boolean = true

    @SuppressLint("MissingPermission")
    fun start(
        outputFile: File,
        scope: CoroutineScope,
        onLevel: (normalizedRms: Float, elapsedMs: Long) -> Unit,
        onFocusLost: () -> Unit,
        onFatalError: (String) -> Unit,
    ): Boolean {
        val minBuf = AudioRecord.getMinBufferSize(
            SAMPLE_RATE,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
        )
        if (minBuf <= 0) {
            onFatalError("Audio hardware unavailable on this device.")
            return false
        }

        requestAudioFocus(onFocusLost)

        val recorder = runCatching {
            AudioRecord(
                MediaRecorder.AudioSource.VOICE_RECOGNITION,
                SAMPLE_RATE,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                (minBuf * 2).coerceAtLeast(4096),
            )
        }.getOrNull()

        if (recorder == null || recorder.state != AudioRecord.STATE_INITIALIZED) {
            recorder?.release()
            abandonAudioFocus()
            onFatalError("Could not initialize microphone.")
            return false
        }

        audioRecord = recorder
        currentFilePath = outputFile.absolutePath
        peakRms = 0f
        startTimeMs = System.currentTimeMillis()
        stopped = false

        runCatching { recorder.startRecording() }.onFailure {
            recorder.release()
            audioRecord = null
            abandonAudioFocus()
            onFatalError("Microphone busy or blocked.")
            return false
        }

        captureJob = scope.launch(Dispatchers.IO) {
            val shortBuf = ShortArray(1024)
            val byteBuf = ByteArray(shortBuf.size * 2)
            // Hoist ByteBuffer outside the capture loop to avoid 16+ allocations/sec during long dictations
            val bb = ByteBuffer.wrap(byteBuf).order(ByteOrder.LITTLE_ENDIAN)
            var lastEmitMs = 0L
            runCatching {
                BufferedOutputStream(FileOutputStream(outputFile), 16_384).use { bos ->
                    while (isActive && !stopped) {
                        val read = recorder.read(shortBuf, 0, shortBuf.size)
                        if (read > 0) {
                            var sumSq = 0.0
                            bb.clear()
                            for (i in 0 until read) {
                                val s = shortBuf[i]
                                bb.putShort(s)
                                sumSq += s.toDouble() * s.toDouble()
                            }
                            bos.write(byteBuf, 0, read * 2)

                            val rms = (sqrt(sumSq / read) / 14_000.0).toFloat().coerceIn(0f, 1f)
                            if (rms > peakRms) peakRms = rms
                            val now = System.currentTimeMillis()
                            if (now - lastEmitMs >= 100L) {
                                lastEmitMs = now
                                onLevel(rms, now - startTimeMs)
                            }
                        }
                    }
                    bos.flush()
                }
            }.onFailure { err ->
                if (!stopped) onFatalError("Audio write failed: ${err.message ?: "I/O error"}")
            }
        }
        return true
    }

    /**
     * T04: flush gate. Returns only after the capture coroutine has exited its `use` block, so the
     * `BufferedOutputStream` is flushed and the segment file is closed on the IO dispatcher before
     * the segment is marked ready or a Send begins.
     */
    suspend fun stop(): RecordingCaptureResult = withContext(Dispatchers.IO) {
        stopped = true
        runCatching { audioRecord?.stop() }
        captureJob?.join()
        captureJob = null
        runCatching { audioRecord?.release() }
        audioRecord = null
        abandonAudioFocus()

        val elapsed = (System.currentTimeMillis() - startTimeMs).coerceAtLeast(0L)
        RecordingCaptureResult(
            filePath = currentFilePath,
            durationMs = elapsed,
            peakRms = peakRms,
        )
    }

    /**
     * Zero-Trust guard (ZT-01): synchronous teardown for Service.onDestroy() so the hardware
     * AudioRecord handle and audio focus are never leaked if the OS kills the service mid-capture.
     */
    fun forceAbortAndRelease() {
        stopped = true
        captureJob?.cancel()
        captureJob = null
        runCatching { audioRecord?.stop() }
        runCatching { audioRecord?.release() }
        audioRecord = null
        abandonAudioFocus()
    }

    private fun requestAudioFocus(onFocusLost: () -> Unit) {
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ASSISTANT)
            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
            .build()
        val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_EXCLUSIVE)
            .setAudioAttributes(attrs)
            .setOnAudioFocusChangeListener { change ->
                if (change == AudioManager.AUDIOFOCUS_LOSS ||
                    change == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT
                ) {
                    onFocusLost()
                }
            }
            .build()
        focusRequest = req
        runCatching { audioManager.requestAudioFocus(req) }
    }

    private fun abandonAudioFocus() {
        focusRequest?.let { runCatching { audioManager.abandonAudioFocusRequest(it) } }
        focusRequest = null
    }

    companion object {
        const val SAMPLE_RATE = 16_000
    }
}
