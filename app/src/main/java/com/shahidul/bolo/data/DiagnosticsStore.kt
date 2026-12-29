package com.shahidul.bolo.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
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
 * T09: persisted local-only ring buffer of the last 50 dictation requests.
 *
 * Deliberately stores no audio, no transcript text, no API keys and is excluded from cloud backup
 * (`data_extraction_rules.xml` excludes all SharedPreferences).
 */
object DiagnosticsStore {

    const val MAX_ENTRIES = 50
    private const val RECENT_FOR_UI = 10
    private const val PREFS_NAME = "bolo_diagnostics_prefs"
    private const val KEY_ENTRIES_JSON = "entries_json"

    private val lock = Any()
    @Volatile private var prefs: SharedPreferences? = null

    private val _entries = MutableStateFlow<List<DiagnosticsEntry>>(emptyList())
    val entries: StateFlow<List<DiagnosticsEntry>> = _entries.asStateFlow()

    fun init(context: Context) {
        synchronized(lock) {
            if (prefs != null) return
            val sp = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs = sp
            val raw = sp.getString(KEY_ENTRIES_JSON, null)
            if (!raw.isNullOrBlank()) {
                _entries.value = deserialize(raw).takeLast(MAX_ENTRIES)
            }
        }
    }

    fun record(entry: DiagnosticsEntry) {
        synchronized(lock) {
            val next = (_entries.value + entry).takeLast(MAX_ENTRIES)
            _entries.value = next
            prefs?.edit()?.putString(KEY_ENTRIES_JSON, serialize(next))?.apply()
        }
    }

    fun recent(limit: Int = RECENT_FOR_UI): List<DiagnosticsEntry> =
        _entries.value.takeLast(limit).reversed()

    fun clear() {
        synchronized(lock) {
            _entries.value = emptyList()
            prefs?.edit()?.remove(KEY_ENTRIES_JSON)?.apply()
        }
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

    internal fun serialize(list: List<DiagnosticsEntry>): String {
        val arr = JSONArray()
        list.forEach { e ->
            arr.put(
                JSONObject()
                    .put("ts", e.timestampMs)
                    .put("m", e.modeId)
                    .put("sc", e.segmentCount)
                    .put("ad", e.audioDurationMs)
                    .put("ab", e.audioBytes)
                    .put("ap", e.audioPrepMs)
                    .put("s1", e.stage1Ms)
                    .put("s2", e.stage2Ms)
                    .put("tt", e.totalMs)
                    .put("h1", e.stage1Http ?: JSONObject.NULL)
                    .put("h2", e.stage2Http ?: JSONObject.NULL)
                    .put("er", e.error.name)
                    .put("dl", e.delivery.name)
                    .put("m1", e.stage1Model)
                    .put("m2", e.stage2Model)
            )
        }
        return arr.toString()
    }

    internal fun deserialize(json: String): List<DiagnosticsEntry> {
        val arr = runCatching { JSONArray(json) }.getOrNull() ?: return emptyList()
        val out = ArrayList<DiagnosticsEntry>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val err = DiagError.entries.find { it.name == o.optString("er") } ?: DiagError.NONE
            val del = DiagDelivery.entries.find { it.name == o.optString("dl") } ?: DiagDelivery.FAILED
            out.add(
                DiagnosticsEntry(
                    timestampMs = o.optLong("ts"),
                    modeId = o.optString("m", "everyday"),
                    segmentCount = o.optInt("sc"),
                    audioDurationMs = o.optLong("ad"),
                    audioBytes = o.optLong("ab"),
                    audioPrepMs = o.optLong("ap"),
                    stage1Ms = o.optLong("s1"),
                    stage2Ms = o.optLong("s2"),
                    totalMs = o.optLong("tt"),
                    stage1Http = if (o.isNull("h1")) null else o.optInt("h1"),
                    stage2Http = if (o.isNull("h2")) null else o.optInt("h2"),
                    error = err,
                    delivery = del,
                    stage1Model = o.optString("m1", ""),
                    stage2Model = o.optString("m2", ""),
                )
            )
        }
        return out
    }
}
