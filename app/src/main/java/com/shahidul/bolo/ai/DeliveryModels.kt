package com.shahidul.bolo.ai

import com.shahidul.bolo.ui.components.BoloTone
import com.shahidul.bolo.ui.components.OutputLanguage
import java.util.Locale

enum class Stage2Status { APPLIED, SKIPPED_INSTANT_RAW, FALLBACK_STAGE1_ONLY }

data class DictationDeliveryResult(
    val rawTranscript: String,
    val finalText: String,
    val modeId: String,
    val modeLabel: String,
    val outputLanguage: OutputLanguage,
    val tone: BoloTone,
    val stage1Model: String,
    val stage1KeyLabel: String,
    val stage2Model: String?,
    val stage2KeyLabel: String?,
    val stage2Status: Stage2Status,
    val totalElapsedMs: Long,
    val durationMs: Long,
    val segmentCount: Int,
    val isClipboardEdit: Boolean = false,
    val stage1ElapsedMs: Long = 0L,
    val stage2ElapsedMs: Long = 0L,
)

object DeliveryMessageFormatter {
    fun formatToast(result: DictationDeliveryResult?, fallbackError: String?): String =
        if (result != null) {
            val sec = String.format(Locale.US, "%.1fs", result.totalElapsedMs / 1000.0)
            "Copied to clipboard ($sec)."
        } else {
            fallbackError ?: "Could not send audio."
        }

    fun formatStatusNotice(result: DictationDeliveryResult): String {
        val sec = String.format(Locale.US, "%.1fs", result.totalElapsedMs / 1000.0)
        return when (result.stage2Status) {
            Stage2Status.FALLBACK_STAGE1_ONLY ->
                "Copied Stage 1 transcript ($sec). Flash was busy \u2014 tap Re-roll to polish."
            Stage2Status.SKIPPED_INSTANT_RAW -> "Copied raw transcript ($sec)."
            Stage2Status.APPLIED -> {
                if (result.stage1ElapsedMs > 0L && result.stage2ElapsedMs > 0L) {
                    val s1 = String.format(Locale.US, "%.1fs", result.stage1ElapsedMs / 1000.0)
                    val s2 = String.format(Locale.US, "%.1fs", result.stage2ElapsedMs / 1000.0)
                    "Copied ($sec \u2022 STT $s1 + Polish $s2)."
                } else {
                    "Copied to clipboard ($sec)."
                }
            }
        }
    }
}

sealed interface PipelineOutcome {
    data class Delivered(val result: DictationDeliveryResult) : PipelineOutcome
    data class FailedRetryable(val message: String, val keepSegmentsOnDisk: Boolean) : PipelineOutcome
}
