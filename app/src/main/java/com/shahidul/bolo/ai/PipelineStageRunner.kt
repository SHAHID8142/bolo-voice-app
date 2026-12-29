package com.shahidul.bolo.ai

import com.shahidul.bolo.data.BoloSettings
import com.shahidul.bolo.data.CustomModeSpec
import com.shahidul.bolo.data.CustomVocabAndModesStore
import com.shahidul.bolo.data.QuotaMeterStore
import com.shahidul.bolo.data.StoredApiKey
import com.shahidul.bolo.ui.components.BoloModeCatalog
import com.shahidul.bolo.ui.components.OutputLanguage

internal sealed interface Stage1Outcome {
    data class Success(val transcript: String, val modelUsed: String, val keyUsed: StoredApiKey) : Stage1Outcome
    data class Failed(val message: String) : Stage1Outcome
}

/**
 * Executes Stage 1 audio transcription and Stage 2 Flash refinement across configured keys
 * and fallback models, recording quota attempts and expanding voice snippets.
 */
internal class PipelineStageRunner(
    private val client: GeminiRestClient,
    private val quotaStore: QuotaMeterStore,
    private val vocabModesStore: CustomVocabAndModesStore,
    private val copyToClipboard: (String) -> Unit,
) {
    suspend fun runStage1Chain(
        base64Audio: String,
        mimeType: String,
        keys: List<StoredApiKey>,
        settings: BoloSettings,
        customVocab: List<String>,
    ): Stage1Outcome {
        val attempts = buildList {
            keys.forEach { add(settings.stage1Model to it) }
            if (!settings.stage2Model.equals(settings.stage1Model, ignoreCase = true)) {
                keys.forEach { add(settings.stage2Model to it) }
            }
        }
        var lastError = "Transcription failed."
        for ((model, key) in attempts) {
            val result = callStage1Once(
                model = model,
                key = key,
                base64Audio = base64Audio,
                mimeType = mimeType,
                customVocab = customVocab,
                verbatim = settings.activeModeId == "raw",
                isTranscribe = model.contains("transcribe", ignoreCase = true),
            )
            when (result) {
                is GeminiCallResult.Success -> return Stage1Outcome.Success(result.text, model, key)
                is GeminiCallResult.NetworkFailure -> {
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
            val isKeyIssue = first is GeminiCallResult.BadRequest && first.message.contains("API key", ignoreCase = true)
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

    suspend fun completeStage2AndDeliver(
        rawTranscript: String,
        stage1Model: String,
        stage1KeyLabel: String,
        stage1ElapsedMs: Long,
        keys: List<StoredApiKey>,
        settings: BoloSettings,
        customVocab: List<String>,
        snippets: List<VoiceSnippetRule>,
        clipboardContext: String?,
        durationMs: Long,
        segmentCount: Int,
        startAllMs: Long,
    ): DictationDeliveryResult {
        val customMode: CustomModeSpec? = vocabModesStore.findCustomMode(settings.activeModeId)
        val modeLabel = customMode?.label
            ?: BoloModeCatalog.all.find { it.id == settings.activeModeId }?.label
            ?: "Everyday"
        val effectiveLanguage = BoloModeCatalog.effectiveOutputLanguage(settings.activeModeId, settings.outputLanguage)

        val skipStage2 = clipboardContext.isNullOrBlank() &&
            settings.activeModeId == "raw" &&
            settings.instantRawOneStep &&
            effectiveLanguage == OutputLanguage.AUTO

        if (skipStage2) {
            val expanded = SnippetExpander.expand(rawTranscript, snippets)
            copyToClipboard(expanded)
            return DictationDeliveryResult(
                rawTranscript = rawTranscript,
                finalText = expanded,
                modeId = settings.activeModeId,
                modeLabel = modeLabel,
                outputLanguage = effectiveLanguage,
                tone = settings.tone,
                stage1Model = stage1Model,
                stage1KeyLabel = stage1KeyLabel,
                stage2Model = null,
                stage2KeyLabel = null,
                stage2Status = Stage2Status.SKIPPED_INSTANT_RAW,
                totalElapsedMs = (System.currentTimeMillis() - startAllMs).coerceAtLeast(1L),
                durationMs = durationMs,
                segmentCount = segmentCount,
                stage1ElapsedMs = stage1ElapsedMs,
                stage2ElapsedMs = 0L,
            )
        }

        val stage2Models = DictationPipeline.stage2FallbackChain(settings.stage2Model)
        var hardOffline = false
        val s2Start = System.currentTimeMillis()
        for (stage2Model in stage2Models) {
            for (key in keys) {
                val res = callStage2Once(stage2Model, key, rawTranscript, settings, customMode, customVocab, clipboardContext)
                if (res is GeminiCallResult.Success) {
                    val s2Elapsed = (System.currentTimeMillis() - s2Start).coerceAtLeast(1L)
                    val expanded = PromitoBanglaPostProcessor.processIfBangla(SnippetExpander.expand(res.text, snippets))
                    copyToClipboard(expanded)
                    return DictationDeliveryResult(
                        rawTranscript = rawTranscript,
                        finalText = expanded,
                        modeId = settings.activeModeId,
                        modeLabel = if (!clipboardContext.isNullOrBlank()) "Edit Clipboard" else modeLabel,
                        outputLanguage = effectiveLanguage,
                        tone = settings.tone,
                        stage1Model = stage1Model,
                        stage1KeyLabel = stage1KeyLabel,
                        stage2Model = stage2Model,
                        stage2KeyLabel = key.label,
                        stage2Status = Stage2Status.APPLIED,
                        totalElapsedMs = (System.currentTimeMillis() - startAllMs).coerceAtLeast(1L),
                        durationMs = durationMs,
                        segmentCount = segmentCount,
                        isClipboardEdit = !clipboardContext.isNullOrBlank(),
                        stage1ElapsedMs = stage1ElapsedMs,
                        stage2ElapsedMs = s2Elapsed,
                    )
                }
                if (res is GeminiCallResult.NetworkFailure && !res.isTimeout) {
                    hardOffline = true
                    break
                }
            }
            if (hardOffline) break
        }

        val expandedFallback = SnippetExpander.expand(rawTranscript, snippets)
        copyToClipboard(expandedFallback)
        return DictationDeliveryResult(
            rawTranscript = rawTranscript,
            finalText = expandedFallback,
            modeId = settings.activeModeId,
            modeLabel = modeLabel,
            outputLanguage = effectiveLanguage,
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
            stage1ElapsedMs = stage1ElapsedMs,
            stage2ElapsedMs = 0L,
        )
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
        if (code != null) quotaStore.recordAttempt(key.id, key.label, model, stage, code)
    }

    companion object {
        private const val STAGE1_TIMEOUT_MS = 90_000
        const val STAGE2_TIMEOUT_MS = 15_000
    }
}
