package com.shahidul.bolo.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Classified failure reason for a single dictation request (no message text, no audio, no keys). */
enum class DiagError {
    NONE,
    NO_INTERNET,
    TIMEOUT,
    STALE_EOF,
    CANCELLED,
    HTTP_429,
    HTTP_503,
    HTTP_400,
    AUDIO_INVALID,
    NO_API_KEY,
    UNKNOWN,
}

/** How the finished transcript left the app. */
enum class DiagDelivery {
    COPIED_TO_CLIPBOARD,
    QUEUED_OFFLINE,
    FAILED,
}

/** One small, secret-free record of a single Send attempt. */
data class DiagnosticsEntry(
    val timestampMs: Long,
    val modeId: String,
    val segmentCount: Int,
    val audioDurationMs: Long,
    val audioBytes: Long,
    val audioPrepMs: Long,
    val stage1Ms: Long,
    val stage2Ms: Long,
    val totalMs: Long,
    val stage1Http: Int?,
    val stage2Http: Int?,
    val error: DiagError,
    val delivery: DiagDelivery,
    val stage1Model: String = "",
    val stage2Model: String = "",
)

/**
 * T09: local-only ring buffer of the last 50 dictation requests.
 *
 * Deliberately stores no audio, no transcript text, no API keys and never leaves the device.
 * Used by the Settings "Diagnostics & Device Health" card and its sanitized copy action.
 */
object DiagnosticsStore {

    const val MAX_ENTRIES = 50
    private const val RECENT_FOR_UI = 10

    private val _entries = MutableStateFlow<List<DiagnosticsEntry>>(emptyList())
    val entries: StateFlow<List<DiagnosticsEntry>> = _entries.asStateFlow()

    fun record(entry: DiagnosticsEntry) {
        _entries.value = (_entries.value + entry).takeLast(MAX_ENTRIES)
    }

    fun recent(limit: Int = RECENT_FOR_UI): List<DiagnosticsEntry> =
        _entries.value.takeLast(limit).reversed()

    fun clear() {
        _entries.value = emptyList()
    }

    /** Compact one-line English summary of a single request, safe to show or copy. */
    fun formatEntry(entry: DiagnosticsEntry, timestampPattern: String = "HH:mm:ss"): String {
        val time = SimpleDateFormat(timestampPattern, Locale.US).format(Date(entry.timestampMs))
        return buildString {
            append(time).append("  ")
            append(entry.modeId).append("  ")
            append(entry.segmentCount).append("seg  ")
            append(entry.audioDurationMs / 1000).append("s  ")
            append("prep ").append(entry.audioPrepMs).append("ms  ")
            append("s1 ").append(entry.stage1Ms).append("ms  ")
            append("s2 ").append(entry.stage2Ms).append("ms  ")
            append("total ").append(entry.totalMs).append("ms  ")
            append("http ").append(entry.stage1Http ?: "-").append('/').append(entry.stage2Http ?: "-")
            if (entry.error != DiagError.NONE) append("  err ").append(entry.error.name)
            append("  ").append(entry.delivery.name)
        }
    }

    /** Sanitized multi-line diagnostic summary for the "Copy diagnostic summary" action. */
    fun buildSummary(newline: String = "\n"): String {
        val list = recent(MAX_ENTRIES)
        if (list.isEmpty()) return "Bolo diagnostics: no requests recorded yet."
        return buildString {
            append("Bolo diagnostics (").append(list.size).append(" recent requests, no audio or keys logged)")
            append(newline)
            list.forEach { append(formatEntry(it)).append(newline) }
        }.trimEnd()
    }
}
