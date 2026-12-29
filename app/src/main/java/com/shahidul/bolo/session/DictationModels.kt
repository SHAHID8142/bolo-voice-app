package com.shahidul.bolo.session

import com.shahidul.bolo.ai.DictationDeliveryResult
import com.shahidul.bolo.audio.JoinedAudioBundle
import com.shahidul.bolo.audio.StoredSegment

enum class DictationPhase {
    IDLE,
    RECORDING_HELD,
    RECORDING_LOCKED,
    SEGMENTS_READY,
    LIMIT_REACHED,
    PREPARING_SEND,
}

/** High-frequency 10 Hz audio envelope decoupled from DictationSessionState to prevent root UI recomposition. */
data class LiveAudioMetrics(
    val activeClipDurationMs: Long = 0L,
    val waveBars: List<Int> = List(14) { 4 },
)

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
    val lastResult: DictationDeliveryResult? = null,
    val pendingClipboardContext: String? = null,
    val isRerolling: Boolean = false,
) {
    val storedDurationMs: Long get() = segments.sumOf { it.durationMs }
    val totalDurationMs: Long get() = storedDurationMs + activeClipDurationMs
    val segmentCount: Int get() = segments.size
    val isRecording: Boolean
        get() = phase == DictationPhase.RECORDING_HELD || phase == DictationPhase.RECORDING_LOCKED
}
