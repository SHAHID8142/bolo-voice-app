package com.shahidul.bolo.session

import com.shahidul.bolo.audio.JoinedAudioBundle
import com.shahidul.bolo.audio.SegmentDiskStore
import com.shahidul.bolo.audio.StoredSegment
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.File
import java.util.Locale
import java.util.UUID

enum class DictationPhase {
    IDLE,
    RECORDING_HELD,
    RECORDING_LOCKED,
    SEGMENTS_READY,
    LIMIT_REACHED,
    PREPARING_SEND,
}

data class DictationSessionState(
    val phase: DictationPhase = DictationPhase.IDLE,
    val sessionId: String? = null,
    val sessionCreatedAtMs: Long = 0L,
    val segments: List<StoredSegment> = emptyList(),
    val activeClipDurationMs: Long = 0L,
    val liveWaveBars: List<Int> = List(14) { 4 },
    val isSlideCancelArmed: Boolean = false,
    val isSlideLockArmed: Boolean = false,
    val isQuickMode: Boolean = false,
    val isWarningActive: Boolean = false,
    val isStaleSession: Boolean = false,
    val activeMicSource: String = "Phone mic",
    val statusNotice: String? = null,
    val errorNotice: String? = null,
    val lastPreparedBundle: JoinedAudioBundle? = null,
) {
    val storedDurationMs: Long get() = segments.sumOf { it.durationMs }
    val totalDurationMs: Long get() = storedDurationMs + activeClipDurationMs
    val segmentCount: Int get() = segments.size
    val isRecording: Boolean
        get() = phase == DictationPhase.RECORDING_HELD || phase == DictationPhase.RECORDING_LOCKED
}

/**
 * Atomic single-source state machine implementing Contract S6, S7, S9, and S10.
 * Guarded by a Mutex so rapid taps or double-Send never create race conditions.
 */
class DictationStateMachine(
    private val store: SegmentDiskStore,
    private val nowProvider: () -> Long = { System.currentTimeMillis() },
) {
    private val mutex = Mutex()
    private val _state = MutableStateFlow(DictationSessionState())
    val state: StateFlow<DictationSessionState> = _state.asStateFlow()

    suspend fun restoreFromDisk() = mutex.withLock {
        val restored = store.restorePendingSession() ?: return@withLock
        val total = restored.segments.sumOf { it.durationMs }
        val limitHit = total >= MAX_DURATION_MS
        _state.value = DictationSessionState(
            phase = if (limitHit) DictationPhase.LIMIT_REACHED else DictationPhase.SEGMENTS_READY,
            sessionId = restored.sessionId,
            sessionCreatedAtMs = restored.createdAtMs,
            segments = restored.segments,
            isWarningActive = total >= WARN_DURATION_MS,
            isStaleSession = restored.isStaleOver24h,
            statusNotice = if (restored.isStaleOver24h) {
                "Restored recording from over 24 hours ago. Send or discard when ready."
            } else {
                "Recovered ${restored.segments.size} unsent segment(s)."
            },
        )
    }

    suspend fun beginSegment(
        locked: Boolean,
        quickMode: Boolean = false,
    ): File? = mutex.withLock {
        val cur = _state.value
        if (cur.isRecording || cur.phase == DictationPhase.PREPARING_SEND) return@withLock null
        if (cur.storedDurationMs >= MAX_DURATION_MS) {
            _state.value = cur.copy(
                phase = DictationPhase.LIMIT_REACHED,
                isWarningActive = true,
                statusNotice = "10:00 limit reached. Tap Send or Undo.",
            )
            return@withLock null
        }

        val sessionId = cur.sessionId ?: UUID.randomUUID().toString().take(8)
        val createdAt = if (cur.sessionCreatedAtMs == 0L) nowProvider() else cur.sessionCreatedAtMs
        val nextIndex = (cur.segments.maxOfOrNull { it.index } ?: -1) + 1
        val targetFile = store.createSegmentFile(sessionId, nextIndex)

        _state.value = cur.copy(
            phase = if (locked) DictationPhase.RECORDING_LOCKED else DictationPhase.RECORDING_HELD,
            sessionId = sessionId,
            sessionCreatedAtMs = createdAt,
            activeClipDurationMs = 0L,
            liveWaveBars = List(14) { 4 },
            isSlideCancelArmed = false,
            isSlideLockArmed = locked,
            isQuickMode = quickMode,
            isStaleSession = false,
            errorNotice = null,
            statusNotice = null,
        )
        targetFile
    }

    suspend fun setSlideCues(cancelArmed: Boolean, lockArmed: Boolean) = mutex.withLock {
        val cur = _state.value
        if (cur.phase != DictationPhase.RECORDING_HELD) return@withLock
        _state.value = cur.copy(
            isSlideCancelArmed = cancelArmed,
            isSlideLockArmed = lockArmed,
        )
    }

    suspend fun lockActiveRecording() = mutex.withLock {
        val cur = _state.value
        if (cur.phase != DictationPhase.RECORDING_HELD) return@withLock
        _state.value = cur.copy(
            phase = DictationPhase.RECORDING_LOCKED,
            isSlideCancelArmed = false,
            isSlideLockArmed = true,
        )
    }

    /**
     * Updates live amplitude envelope and checks 9:00 warning / 10:00 cap (Contract S10).
     * Returns a LimitTickResult so the service can fire warning haptics or auto-stop cleanly.
     */
    suspend fun updateLiveMetrics(
        normalizedRms: Float,
        elapsedClipMs: Long,
        micSource: String,
    ): LimitTickResult = mutex.withLock {
        val cur = _state.value
        if (!cur.isRecording) return@withLock LimitTickResult.NONE

        val barHeight = (4 + (normalizedRms.coerceIn(0f, 1f) * 24f)).toInt().coerceIn(4, 28)
        val shifted = cur.liveWaveBars.drop(1) + barHeight
        val total = cur.storedDurationMs + elapsedClipMs
        val reachedWarn = total >= WARN_DURATION_MS
        val newlyWarned = reachedWarn && !cur.isWarningActive
        val reachedMax = total >= MAX_DURATION_MS

        _state.value = cur.copy(
            activeClipDurationMs = elapsedClipMs,
            liveWaveBars = shifted,
            isWarningActive = reachedWarn,
            activeMicSource = micSource,
        )

        when {
            reachedMax -> LimitTickResult.CAP_REACHED
            newlyWarned -> LimitTickResult.WARN_TRIGGERED
            else -> LimitTickResult.NONE
        }
    }

    /**
     * Finalizes the active recording clip. Discards clips under 300ms, silent clips, or slide-cancels (Contract S6).
     * Returns true if Quick Mode should trigger immediate bundle preparation.
     */
    suspend fun finishSegment(
        filePath: String,
        durationMs: Long,
        peakRms: Float,
        cancelled: Boolean,
        interruptionNotice: String? = null,
    ): Boolean = mutex.withLock {
        val cur = _state.value
        if (!cur.isRecording) return@withLock false

        val tooShort = durationMs < MIN_VALID_CLIP_MS
        val silent = peakRms < SILENCE_PEAK_THRESHOLD
        val discard = cancelled || tooShort || silent

        if (discard) {
            store.deleteSegmentFile(filePath)
            val hasStored = cur.segments.isNotEmpty()
            val nextPhase = when {
                !hasStored -> DictationPhase.IDLE
                cur.storedDurationMs >= MAX_DURATION_MS -> DictationPhase.LIMIT_REACHED
                else -> DictationPhase.SEGMENTS_READY
            }
            _state.value = cur.copy(
                phase = nextPhase,
                sessionId = if (hasStored) cur.sessionId else null,
                sessionCreatedAtMs = if (hasStored) cur.sessionCreatedAtMs else 0L,
                activeClipDurationMs = 0L,
                isSlideCancelArmed = false,
                isSlideLockArmed = false,
                isQuickMode = false,
                statusNotice = when {
                    cancelled -> "Segment cancelled."
                    tooShort -> null
                    silent -> "No speech detected — clip discarded."
                    else -> interruptionNotice
                },
            )
            return@withLock false
        }

        val sessionId = cur.sessionId ?: UUID.randomUUID().toString().take(8)
        val nextIndex = (cur.segments.maxOfOrNull { it.index } ?: -1) + 1
        val added = StoredSegment(nextIndex, filePath, durationMs, nowProvider())
        val updatedSegments = cur.segments + added
        store.savePendingSession(sessionId, cur.sessionCreatedAtMs, updatedSegments)

        val total = updatedSegments.sumOf { it.durationMs }
        val hitCap = total >= MAX_DURATION_MS
        val nextPhase = if (hitCap) DictationPhase.LIMIT_REACHED else DictationPhase.SEGMENTS_READY

        _state.value = cur.copy(
            phase = nextPhase,
            sessionId = sessionId,
            segments = updatedSegments,
            activeClipDurationMs = 0L,
            isSlideCancelArmed = false,
            isSlideLockArmed = false,
            isWarningActive = total >= WARN_DURATION_MS,
            statusNotice = when {
                hitCap -> "10:00 limit reached. Recording saved — tap Send."
                interruptionNotice != null -> interruptionNotice
                else -> null
            },
        )
        cur.isQuickMode && !hitCap
    }

    suspend fun undoLastSegment() = mutex.withLock {
        val cur = _state.value
        if (cur.isRecording || cur.phase == DictationPhase.PREPARING_SEND || cur.segments.isEmpty()) {
            return@withLock
        }
        val removed = cur.segments.last()
        store.deleteSegmentFile(removed.filePath)
        val remaining = cur.segments.dropLast(1)
        val sessionId = cur.sessionId
        if (remaining.isEmpty()) {
            if (sessionId != null) store.clearSession(sessionId)
            _state.value = DictationSessionState(statusNotice = "Removed last segment.")
        } else {
            if (sessionId != null) {
                store.savePendingSession(sessionId, cur.sessionCreatedAtMs, remaining)
            }
            val total = remaining.sumOf { it.durationMs }
            _state.value = cur.copy(
                phase = DictationPhase.SEGMENTS_READY,
                segments = remaining,
                isWarningActive = total >= WARN_DURATION_MS,
                statusNotice = "Removed last segment (${remaining.size} left).",
            )
        }
    }

    suspend fun discardSession() = mutex.withLock {
        val cur = _state.value
        if (cur.isRecording || cur.phase == DictationPhase.PREPARING_SEND) return@withLock
        cur.sessionId?.let { store.clearSession(it) }
        _state.value = DictationSessionState(statusNotice = "Discarded pending segments.")
    }

    /**
     * Chunk 1 Send action: atomically joins stored 16 kHz PCM segments into a verified WAV bundle on disk.
     * Prevents double-Send races (Contract S7). Chunk 2 wires Opus encoding + Gemini upload here.
     */
    suspend fun prepareBundleForSend(): JoinedAudioBundle? = mutex.withLock {
        val cur = _state.value
        if (cur.phase == DictationPhase.PREPARING_SEND || cur.isRecording || cur.segments.isEmpty()) {
            return@withLock null
        }
        val sessionId = cur.sessionId ?: return@withLock null
        _state.value = cur.copy(phase = DictationPhase.PREPARING_SEND, errorNotice = null)

        val result = runCatching { store.joinSegmentsToWav(sessionId, cur.segments) }
        return@withLock result.fold(
            onSuccess = { bundle ->
                store.clearSession(sessionId)
                val kb = (bundle.totalBytes / 1024L).coerceAtLeast(1L)
                _state.value = DictationSessionState(
                    lastPreparedBundle = bundle,
                    statusNotice = "Saved ${bundle.segmentCount} segment(s) (${formatDuration(bundle.totalDurationMs)}, ${kb} KB WAV). Gemini send arrives in Chunk 2.",
                )
                bundle
            },
            onFailure = { err ->
                _state.value = cur.copy(
                    phase = DictationPhase.SEGMENTS_READY,
                    errorNotice = "Could not assemble recording: ${err.message ?: "storage error"}",
                )
                null
            },
        )
    }

    suspend fun reportError(message: String) = mutex.withLock {
        val cur = _state.value
        val fallbackPhase = if (cur.segments.isNotEmpty()) DictationPhase.SEGMENTS_READY else DictationPhase.IDLE
        _state.value = cur.copy(
            phase = fallbackPhase,
            activeClipDurationMs = 0L,
            isSlideCancelArmed = false,
            isSlideLockArmed = false,
            errorNotice = message,
        )
    }

    /** Non-suspending error publication for pre-FGS permission gates (Contract S13). */
    fun reportErrorImmediate(message: String) {
        val cur = _state.value
        val fallbackPhase = if (cur.segments.isNotEmpty()) DictationPhase.SEGMENTS_READY else DictationPhase.IDLE
        _state.value = cur.copy(
            phase = fallbackPhase,
            activeClipDurationMs = 0L,
            isSlideCancelArmed = false,
            isSlideLockArmed = false,
            errorNotice = message,
        )
    }

    fun clearNotices() {
        val cur = _state.value
        if (cur.statusNotice != null || cur.errorNotice != null) {
            _state.value = cur.copy(statusNotice = null, errorNotice = null)
        }
    }

    enum class LimitTickResult { NONE, WARN_TRIGGERED, CAP_REACHED }

    companion object {
        const val MIN_VALID_CLIP_MS = 300L
        const val WARN_DURATION_MS = 540_000L // 9:00
        const val MAX_DURATION_MS = 600_000L // 10:00
        const val SILENCE_PEAK_THRESHOLD = 0.008f

        fun formatDuration(ms: Long): String {
            val totalSeconds = (ms / 1000L).coerceAtLeast(0L)
            val mins = totalSeconds / 60L
            val secs = totalSeconds % 60L
            return String.format(Locale.US, "%d:%02d", mins, secs)
        }
    }
}
