package com.shahidul.bolo.ai

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.util.Base64
import com.shahidul.bolo.accessibility.AutoPasteReport
import com.shahidul.bolo.accessibility.BoloPasteAccessibilityService
import com.shahidul.bolo.accessibility.PasteOutcome
import com.shahidul.bolo.audio.StoredSegment
import com.shahidul.bolo.data.ApiKeyVault
import com.shahidul.bolo.data.BoloSettings
import com.shahidul.bolo.data.CustomModeSpec
import com.shahidul.bolo.data.CustomVocabAndModesStore
import com.shahidul.bolo.data.QuotaMeterStore
import com.shahidul.bolo.data.StoredApiKey
import com.shahidul.bolo.ui.components.BoloModeCatalog
import com.shahidul.bolo.ui.components.BoloTone
import com.shahidul.bolo.ui.components.OutputLanguage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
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
    val pasteOutcome: PasteOutcome = PasteOutcome.OWN_APP_SKIPPED,
    val targetPackage: String? = null,
)

object DeliveryMessageFormatter {
    fun formatToast(result: DictationDeliveryResult?, fallbackError: String?): String {
        if (result == null) return fallbackError ?: "Could not send audio."
        return when (result.pasteOutcome) {
            PasteOutcome.PASTED_AT_CURSOR -> "Pasted at cursor (also on clipboard)."
            PasteOutcome.PASSWORD_BLOCKED -> "Password field blocked — copied to clipboard only."
            PasteOutcome.SERVICE_AUTO_DISABLED ->
                "Auto-paste was turned off by system — copied to clipboard. Re-enable in Bolo."
            else -> "Copied to clipboard — paste it."
        }
    }

    fun formatStatusNotice(result: DictationDeliveryResult): String {
        val sec = String.format(Locale.US, "%.1fs", result.totalElapsedMs / 1000.0)
        return when (result.pasteOutcome) {
            PasteOutcome.PASTED_AT_CURSOR -> "Pasted at cursor ($sec) — also kept on clipboard."
            PasteOutcome.PASSWORD_BLOCKED ->
                "Password/PIN field protected ($sec) — auto-paste blocked; copied to clipboard only."
            PasteOutcome.SERVICE_AUTO_DISABLED ->
                "Copied to clipboard ($sec). Auto-paste was turned off by system — tap Setup to re-enable."
            else -> when (result.stage2Status) {
                Stage2Status.FALLBACK_STAGE1_ONLY ->
                    "Copied Stage 1 transcript ($sec). Flash was busy — tap Re-roll to polish."
                Stage2Status.SKIPPED_INSTANT_RAW -> "Copied raw transcript to clipboard ($sec)."
                Stage2Status.APPLIED -> "Copied to clipboard ($sec)."
            }
        }
    }
}

sealed interface PipelineOutcome {
    data class Delivered(val result: DictationDeliveryResult) : PipelineOutcome
    data class FailedRetryable(val message: String, val keepSegmentsOnDisk: Boolean) : PipelineOutcome
}

/**
 * Orchestrates Bolo's 2-stage Gemini pipeline + automatic fallback chain (Contract §4, PLAN §4.2):
 * 1. Compress PCM segments -> 16 kHz mono Ogg/Opus (~24 kbps)
 * 2. Stage 1 fallback chain (advances ONLY on 429/403/5xx; NEVER rotates keys on offline/network errors)
 * 3. Stage 2 text-only Flash (thinkingBudget: 0) with immediate Stage 1 fallback on 503/timeout/429
 * 4. Copy final text to clipboard + wipe temporary encoded audio file immediately.
 */
class DictationPipeline(
    private val context: Context,
    private val encoder: OpusAudioEncoder,
    private val keyVault: ApiKeyVault,
    private val quotaStore: QuotaMeterStore,
    private val vocabModesStore: CustomVocabAndModesStore,
    private val client: GeminiRestClient = GeminiRestClient(),
) {
    suspend fun processSegments(
        sessionId: String,
        segments: List<StoredSegment>,
        settings: BoloSettings,
        clipboardContext: String? = null,
    ): PipelineOutcome {
        val keys = keyVault.currentKeys()
        if (keys.isEmpty()) {
            return PipelineOutcome.FailedRetryable(
                message = "Add a Gemini API key in Setup before sending audio. Your recording stays saved on device.",
                keepSegmentsOnDisk = true,
            )
        }

        val startAllMs = System.currentTimeMillis()
        val encoded = withContext(Dispatchers.IO) {
            runCatching { encoder.encodeSegments(sessionId, segments) }
        }.getOrElse { err ->
            return PipelineOutcome.FailedRetryable(
                message = "Could not compress audio: ${err.message ?: "codec error"}",
                keepSegmentsOnDisk = true,
            )
        }

        try {
            if (encoded.sizeBytes > MAX_INLINE_AUDIO_BYTES) {
                return PipelineOutcome.FailedRetryable(
                    message = "Audio exceeds Gemini's 20 MB inline limit. Split into shorter sessions.",
                    keepSegmentsOnDisk = true,
                )
            }

            val base64Audio = withContext(Dispatchers.IO) {
                Base64.encodeToString(encoded.file.readBytes(), Base64.NO_WRAP)
            }
            val customVocab = vocabModesStore.vocab.value
            val stage1 = runStage1Chain(
                base64Audio = base64Audio,
                mimeType = encoded.mimeType,
                keys = keys,
                settings = settings,
                customVocab = customVocab,
            )

            return when (stage1) {
                is Stage1Outcome.Failed -> PipelineOutcome.FailedRetryable(
                    message = stage1.message,
                    keepSegmentsOnDisk = true,
                )
                is Stage1Outcome.Success -> {
                    val delivered = completeStage2AndDeliver(
                        rawTranscript = stage1.transcript,
                        stage1Model = stage1.modelUsed,
                        stage1KeyLabel = stage1.keyUsed.label,
                        keys = keys,
                        settings = settings,
                        customVocab = customVocab,
                        clipboardContext = clipboardContext,
                        durationMs = encoded.totalDurationMs,
                        segmentCount = segments.size,
                        startAllMs = startAllMs,
                    )
                    PipelineOutcome.Delivered(delivered)
                }
            }
        } finally {
            // Contract §2.2: wipe temporary encoded audio immediately after pipeline finishes
            runCatching { encoded.file.delete() }
        }
    }

    /**
     * 1-tap Re-roll: re-runs Stage 2 ONLY (text-only Flash, ~1-2s, zero audio upload)
     * in a new Mode, Output Language, or Tone (D-14).
     */
    suspend fun rerollText(
        previous: DictationDeliveryResult,
        settings: BoloSettings,
    ): PipelineOutcome {
        val keys = keyVault.currentKeys()
        if (keys.isEmpty()) {
            return PipelineOutcome.FailedRetryable("Add a Gemini API key in Setup first.", keepSegmentsOnDisk = false)
        }
        val startAllMs = System.currentTimeMillis()
        val delivered = completeStage2AndDeliver(
            rawTranscript = previous.rawTranscript,
            stage1Model = previous.stage1Model,
            stage1KeyLabel = previous.stage1KeyLabel,
            keys = keys,
            settings = settings,
            customVocab = vocabModesStore.vocab.value,
            clipboardContext = null,
            durationMs = previous.durationMs,
            segmentCount = previous.segmentCount,
            startAllMs = startAllMs,
            allowAutoPaste = false,
        )
        return PipelineOutcome.Delivered(delivered)
    }

    private sealed interface Stage1Outcome {
        data class Success(val transcript: String, val modelUsed: String, val keyUsed: StoredApiKey) : Stage1Outcome
        data class Failed(val message: String) : Stage1Outcome
    }

    private suspend fun runStage1Chain(
        base64Audio: String,
        mimeType: String,
        keys: List<StoredApiKey>,
        settings: BoloSettings,
        customVocab: List<String>,
    ): Stage1Outcome {
        // PLAN §4.2 fallback order: Stage 1 model across all keys -> Stage 2 Flash audio fallback across all keys
        val attempts = buildList {
            keys.forEach { add(settings.stage1Model to it) }
            if (!settings.stage2Model.equals(settings.stage1Model, ignoreCase = true)) {
                keys.forEach { add(settings.stage2Model to it) }
            }
        }

        var lastError = "Transcription failed."
        for ((model, key) in attempts) {
            val isTranscribe = model.contains("transcribe", ignoreCase = true)
            val result = callStage1Once(
                model = model,
                key = key,
                base64Audio = base64Audio,
                mimeType = mimeType,
                customVocab = customVocab,
                verbatim = settings.activeModeId == "raw",
                isTranscribe = isTranscribe,
            )
            when (result) {
                is GeminiCallResult.Success -> return Stage1Outcome.Success(result.text, model, key)
                is GeminiCallResult.NetworkFailure -> {
                    // PLAN §4.2: NEVER rotate keys on offline/network failure — keep segments on disk
                    return Stage1Outcome.Failed(
                        "${result.message} Your segments are saved safely on device — tap Send when back online."
                    )
                }
                is GeminiCallResult.QuotaOrAuthFailure -> lastError = result.message
                is GeminiCallResult.ServerFailure -> lastError = result.message
                is GeminiCallResult.BadRequest -> lastError = result.message
            }
        }
        return Stage1Outcome.Failed("$lastError Your segments remain saved on device.")
    }

    private suspend fun callStage1Once(
        model: String,
        key: StoredApiKey,
        base64Audio: String,
        mimeType: String,
        customVocab: List<String>,
        verbatim: Boolean,
        isTranscribe: Boolean,
    ): GeminiCallResult {
        if (isTranscribe) {
            val interactionPayload = PromitoPromptBuilder.buildStage1InteractionPayload(
                modelId = model,
                audioBase64 = base64Audio,
                mimeType = mimeType,
                customVocab = customVocab,
                verbatimMode = verbatim,
                includeTranscriptionConfig = true,
            )
            val first = client.createInteraction(key.apiKey, interactionPayload, STAGE1_TIMEOUT_MS)
            recordQuota(key, model, stage = 1, result = first)

            val isKeyIssue = first is GeminiCallResult.BadRequest &&
                first.message.contains("API key", ignoreCase = true)
            if (first is GeminiCallResult.BadRequest && !isKeyIssue) {
                val fallbackPayload = PromitoPromptBuilder.buildStage1AudioPayload(
                    audioBase64 = base64Audio,
                    mimeType = mimeType,
                    customVocab = customVocab,
                    includeThinkingBudgetZero = false,
                )
                val retry = client.generateContent(model, key.apiKey, fallbackPayload, STAGE1_TIMEOUT_MS)
                recordQuota(key, model, stage = 1, result = retry)
                return retry
            }
            return first
        }

        val payload = PromitoPromptBuilder.buildStage1AudioPayload(
            audioBase64 = base64Audio,
            mimeType = mimeType,
            customVocab = customVocab,
            includeThinkingBudgetZero = true,
        )
        val first = client.generateContent(model, key.apiKey, payload, STAGE1_TIMEOUT_MS)
        recordQuota(key, model, stage = 1, result = first)

        if (first is GeminiCallResult.BadRequest && first.message.contains("thinking", ignoreCase = true)) {
            val fallbackPayload = PromitoPromptBuilder.buildStage1AudioPayload(
                audioBase64 = base64Audio,
                mimeType = mimeType,
                customVocab = customVocab,
                includeThinkingBudgetZero = false,
            )
            val retry = client.generateContent(model, key.apiKey, fallbackPayload, STAGE1_TIMEOUT_MS)
            recordQuota(key, model, stage = 1, result = retry)
            return retry
        }
        return first
    }

    private suspend fun completeStage2AndDeliver(
        rawTranscript: String,
        stage1Model: String,
        stage1KeyLabel: String,
        keys: List<StoredApiKey>,
        settings: BoloSettings,
        customVocab: List<String>,
        clipboardContext: String?,
        durationMs: Long,
        segmentCount: Int,
        startAllMs: Long,
        allowAutoPaste: Boolean = true,
    ): DictationDeliveryResult {
        val customMode: CustomModeSpec? = vocabModesStore.findCustomMode(settings.activeModeId)
        val modeLabel = customMode?.label
            ?: BoloModeCatalog.all.find { it.id == settings.activeModeId }?.label
            ?: "Polish"

        val skipStage2 = clipboardContext.isNullOrBlank() &&
            settings.activeModeId == "raw" &&
            settings.instantRawOneStep &&
            settings.outputLanguage == OutputLanguage.AUTO

        if (skipStage2) {
            val report = deliverText(rawTranscript, settings.accessibilityWasEnabled, allowAutoPaste)
            return DictationDeliveryResult(
                rawTranscript = rawTranscript,
                finalText = rawTranscript,
                modeId = settings.activeModeId,
                modeLabel = modeLabel,
                outputLanguage = settings.outputLanguage,
                tone = settings.tone,
                stage1Model = stage1Model,
                stage1KeyLabel = stage1KeyLabel,
                stage2Model = null,
                stage2KeyLabel = null,
                stage2Status = Stage2Status.SKIPPED_INSTANT_RAW,
                totalElapsedMs = (System.currentTimeMillis() - startAllMs).coerceAtLeast(1L),
                durationMs = durationMs,
                segmentCount = segmentCount,
                pasteOutcome = report.outcome,
                targetPackage = report.targetPackage,
            )
        }

        // Run Stage 2 text-only Flash across configured keys; graceful fallback to Stage 1 if busy/429
        for (key in keys) {
            val res = callStage2Once(
                model = settings.stage2Model,
                key = key,
                rawTranscript = rawTranscript,
                settings = settings,
                customMode = customMode,
                customVocab = customVocab,
                clipboardContext = clipboardContext,
            )
            if (res is GeminiCallResult.Success) {
                val report = deliverText(res.text, settings.accessibilityWasEnabled, allowAutoPaste)
                return DictationDeliveryResult(
                    rawTranscript = rawTranscript,
                    finalText = res.text,
                    modeId = settings.activeModeId,
                    modeLabel = if (!clipboardContext.isNullOrBlank()) "Edit Clipboard" else modeLabel,
                    outputLanguage = settings.outputLanguage,
                    tone = settings.tone,
                    stage1Model = stage1Model,
                    stage1KeyLabel = stage1KeyLabel,
                    stage2Model = settings.stage2Model,
                    stage2KeyLabel = key.label,
                    stage2Status = Stage2Status.APPLIED,
                    totalElapsedMs = (System.currentTimeMillis() - startAllMs).coerceAtLeast(1L),
                    durationMs = durationMs,
                    segmentCount = segmentCount,
                    isClipboardEdit = !clipboardContext.isNullOrBlank(),
                    pasteOutcome = report.outcome,
                    targetPackage = report.targetPackage,
                )
            }
            if (res is GeminiCallResult.NetworkFailure) break
        }

        // Contract §4: Stage 2 failed/timed out -> immediately deliver Stage 1 transcript (zero lost speech!)
        val report = deliverText(rawTranscript, settings.accessibilityWasEnabled, allowAutoPaste)
        return DictationDeliveryResult(
            rawTranscript = rawTranscript,
            finalText = rawTranscript,
            modeId = settings.activeModeId,
            modeLabel = modeLabel,
            outputLanguage = settings.outputLanguage,
            tone = settings.tone,
            stage1Model = stage1Model,
            stage1KeyLabel = stage1KeyLabel,
            stage2Model = settings.stage2Model,
            stage2KeyLabel = null,
            stage2Status = Stage2Status.FALLBACK_STAGE1_ONLY,
            totalElapsedMs = (System.currentTimeMillis() - startAllMs).coerceAtLeast(1L),
            durationMs = durationMs,
            segmentCount = segmentCount,
            isClipboardEdit = !clipboardContext.isNullOrBlank(),
            pasteOutcome = report.outcome,
            targetPackage = report.targetPackage,
        )
    }

    /**
     * Always copies text to ClipboardManager first (Contract §5 retention), then attempts cursor-safe
     * ACTION_PASTE via AccessibilityService when allowed.
     */
    private suspend fun deliverText(
        text: String,
        accessibilityWasEnabled: Boolean,
        allowAutoPaste: Boolean,
    ): AutoPasteReport {
        copyToClipboard(text)
        if (!allowAutoPaste) return AutoPasteReport(PasteOutcome.OWN_APP_SKIPPED)
        delay(35L)
        return withContext(Dispatchers.Main.immediate) {
            BoloPasteAccessibilityService.attemptPasteAtCursor(context, accessibilityWasEnabled)
        }
    }

    private suspend fun callStage2Once(
        model: String,
        key: StoredApiKey,
        rawTranscript: String,
        settings: BoloSettings,
        customMode: CustomModeSpec?,
        customVocab: List<String>,
        clipboardContext: String?,
    ): GeminiCallResult {
        val payload = PromitoPromptBuilder.buildStage2TextPayload(
            rawTranscript = rawTranscript,
            modeId = settings.activeModeId,
            customMode = customMode,
            outputLanguage = settings.outputLanguage,
            tone = settings.tone,
            customVocab = customVocab,
            spokenInstructionEnabled = settings.spokenInstructionEnabled,
            clipboardContext = clipboardContext,
            includeThinkingBudgetZero = true,
        )
        val first = client.generateContent(model, key.apiKey, payload, STAGE2_TIMEOUT_MS)
        recordQuota(key, model, stage = 2, result = first)

        if (first is GeminiCallResult.BadRequest && first.message.contains("thinking", ignoreCase = true)) {
            val retryPayload = PromitoPromptBuilder.buildStage2TextPayload(
                rawTranscript = rawTranscript,
                modeId = settings.activeModeId,
                customMode = customMode,
                outputLanguage = settings.outputLanguage,
                tone = settings.tone,
                customVocab = customVocab,
                spokenInstructionEnabled = settings.spokenInstructionEnabled,
                clipboardContext = clipboardContext,
                includeThinkingBudgetZero = false,
            )
            val retry = client.generateContent(model, key.apiKey, retryPayload, STAGE2_TIMEOUT_MS)
            recordQuota(key, model, stage = 2, result = retry)
            return retry
        }
        return first
    }

    private fun recordQuota(key: StoredApiKey, model: String, stage: Int, result: GeminiCallResult) {
        val code = when (result) {
            is GeminiCallResult.Success -> 200
            is GeminiCallResult.QuotaOrAuthFailure -> result.httpCode
            is GeminiCallResult.ServerFailure -> result.httpCode
            is GeminiCallResult.BadRequest -> result.httpCode
            is GeminiCallResult.NetworkFailure -> null
        }
        if (code != null) {
            quotaStore.recordAttempt(key.id, key.label, model, stage, code)
        }
    }

    fun readClipboardText(): String? {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val clip = cm.primaryClip ?: return null
        if (clip.itemCount <= 0) return null
        return clip.getItemAt(0).coerceToText(context)?.toString()?.trim()?.takeIf { it.isNotEmpty() }
    }

    fun copyToClipboard(text: String) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText("Bolo dictation", text))
    }

    companion object {
        private const val STAGE1_TIMEOUT_MS = 30_000
        private const val STAGE2_TIMEOUT_MS = 15_000
        private const val MAX_INLINE_AUDIO_BYTES = 19L * 1024L * 1024L
    }
}
