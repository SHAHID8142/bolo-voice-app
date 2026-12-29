package com.shahidul.bolo.ai

import com.shahidul.bolo.data.BoloSettings
import com.shahidul.bolo.data.DiagDelivery
import com.shahidul.bolo.data.DiagError
import com.shahidul.bolo.data.DiagnosticsEntry
import com.shahidul.bolo.data.DiagnosticsStore

/** Extracted diagnostic classification & fallback chain helpers to keep DictationPipeline concise. */
internal object PipelineSupport {

    fun classifyError(message: String): DiagError {
        val m = message.lowercase()
        return when {
            m.contains("429") -> DiagError.HTTP_429
            m.contains("503") -> DiagError.HTTP_503
            m.contains("400") || m.contains("404") -> DiagError.HTTP_400
            m.contains("timed out") || m.contains("timeout") -> DiagError.TIMEOUT
            m.contains("eof") || m.contains("connection interrupted") -> DiagError.STALE_EOF
            m.contains("no internet") || m.contains("dns") || m.contains("network error") -> DiagError.NO_INTERNET
            m.contains("cancel") -> DiagError.CANCELLED
            m.contains("api key") -> DiagError.NO_API_KEY
            m.contains("audio") || m.contains("compress") -> DiagError.AUDIO_INVALID
            else -> DiagError.UNKNOWN
        }
    }

    fun recordDiagnostics(
        settings: BoloSettings,
        segmentCount: Int,
        audioDurationMs: Long,
        audioBytes: Long,
        audioPrepMs: Long,
        stage1Ms: Long,
        stage2Ms: Long,
        totalMs: Long,
        error: DiagError,
        delivery: DiagDelivery,
        stage1Model: String = "",
        stage2Model: String = "",
        stage1Http: Int? = null,
        stage2Http: Int? = null,
    ) {
        DiagnosticsStore.record(
            DiagnosticsEntry(
                timestampMs = System.currentTimeMillis(),
                modeId = settings.activeModeId,
                segmentCount = segmentCount,
                audioDurationMs = audioDurationMs,
                audioBytes = audioBytes,
                audioPrepMs = audioPrepMs,
                stage1Ms = stage1Ms,
                stage2Ms = stage2Ms,
                totalMs = totalMs,
                stage1Http = stage1Http,
                stage2Http = stage2Http,
                error = error,
                delivery = delivery,
                stage1Model = stage1Model,
                stage2Model = stage2Model,
            )
        )
    }
}
