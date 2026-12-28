package com.shahidul.bolo.ai

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.util.Base64
import com.shahidul.bolo.audio.SegmentAudioValidator
import com.shahidul.bolo.audio.StoredSegment
import com.shahidul.bolo.data.ApiKeyVault
import com.shahidul.bolo.data.BoloSettings
import com.shahidul.bolo.data.CustomModeSpec
import com.shahidul.bolo.data.CustomVocabAndModesStore
import com.shahidul.bolo.data.DiagDelivery
import com.shahidul.bolo.data.DiagError
import com.shahidul.bolo.data.DiagnosticsEntry
import com.shahidul.bolo.data.DiagnosticsStore
import com.shahidul.bolo.data.QuotaMeterStore
import com.shahidul.bolo.data.StoredApiKey
import com.shahidul.bolo.ui.components.BoloModeCatalog
import com.shahidul.bolo.ui.components.BoloTone
import com.shahidul.bolo.ui.components.OutputLanguage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext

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
    private val snippetProvider: suspend () -> List<VoiceSnippetRule> = { emptyList() },
) {
    suspend fun processSegments(
        sessionId: String,
        segments: List<StoredSegment>,
        settings: BoloSettings,
        clipboardContext: String? = null,
        cachedTranscripts: Map<String, String> = emptyMap(),
    ): PipelineOutcome {
        val keys = keyVault.currentKeys()
        if (keys.isEmpty()) {
            return PipelineOutcome.FailedRetryable(
                message = "Add a Gemini API key in Setup before sending audio. Your recording stays saved on device.",
                keepSegmentsOnDisk = true,
            )
        }

        // T04: validate every segment is closed, readable and above the 300 ms minimum before upload.
        val validation = withContext(Dispatchers.IO) { SegmentAudioValidator.validate(segments) }
        if (!validation.isValid) {
            return PipelineOutcome.FailedRetryable(
                message = buildString {
                    append(if (validation.rejected.isEmpty()) "No audio was captured." else validation.rejectionSummary())
                    append(" Record that part again.")
                },
                keepSegmentsOnDisk = false,
            )
        }
        val usableSegments = validation.validSegments.sortedBy { it.index }

        // T11: reuse transcripts already produced by background pre-transcription and only
        // transcribe the segments that are still uncached.
        val cachedParts: Map<Int, String> = usableSegments
            .mapNotNull { seg ->
                cachedTranscripts[seg.filePath]?.takeIf { it.isNotBlank() }?.let { seg.index to it }
            }
            .toMap()
        val uncached = usableSegments.filter { it.index !in cachedParts }

        val startAllMs = System.currentTimeMillis()
        val prepStartMs = startAllMs
        val encoded: EncodedAudioAsset? = if (uncached.isEmpty()) {
            null
        } else {
            withContext(Dispatchers.IO) {
                runCatching { encoder.encodeSegments(sessionId, uncached) }
            }.getOrElse { err ->
                return PipelineOutcome.FailedRetryable(
                    message = "Could not compress audio: ${err.message ?: "codec error"}",
                    keepSegmentsOnDisk = true,
                )
            }
        }

        try {
            if (encoded != null && encoded.sizeBytes > MAX_INLINE_AUDIO_BYTES) {
                return PipelineOutcome.FailedRetryable(
                    message = "Audio exceeds Gemini's 20 MB inline limit. Split into shorter sessions.",
                    keepSegmentsOnDisk = true,
                )
            }

            val segments = usableSegments
            // T04: local segment files are deleted only by the caller AFTER the transcript is
            // committed to Room (DictationStateMachine.sendWithPipeline -> store.clearSession).
            val audioPrepMs = (System.currentTimeMillis() - prepStartMs).coerceAtLeast(0L)
            val audioDurationMs = segments.sumOf { it.durationMs }
            val audioBytes = encoded?.sizeBytes ?: 0L
            return coroutineScope {
                val snippetsDeferred = async(Dispatchers.IO) {
                    runCatching { snippetProvider() }.getOrDefault(emptyList())
                }
                val customVocab = vocabModesStore.vocab.value
                val parts = java.util.TreeMap<Int, String>()
                cachedParts.forEach { (index, text) -> parts[index] = text }

                var s1Elapsed = 0L
                var stage1ModelUsed = settings.stage1Model
                var stage1KeyLabel = keys.first().label

                if (encoded != null) {
                    val base64Audio = withContext(Dispatchers.IO) {
                        Base64.encodeToString(encoded.file.readBytes(), Base64.NO_WRAP)
                    }
                    val s1Start = System.currentTimeMillis()
                    val stage1 = runStage1Chain(
                        base64Audio = base64Audio,
                        mimeType = encoded.mimeType,
                        keys = keys,
                        settings = settings,
                        customVocab = customVocab,
                    )
                    s1Elapsed = (System.currentTimeMillis() - s1Start).coerceAtLeast(1L)

                    when (stage1) {
                        is Stage1Outcome.Failed -> {
                            snippetsDeferred.cancel()
                            countDiagnostics(
                                settings = settings,
                                segmentCount = segments.size,
                                audioDurationMs = audioDurationMs,
                                audioBytes = audioBytes,
                                audioPrepMs = audioPrepMs,
                                stage1Ms = s1Elapsed,
                                stage2Ms = 0L,
                                totalMs = (System.currentTimeMillis() - startAllMs).coerceAtLeast(1L),
                                error = classifyError(stage1.message),
                                delivery = DiagDelivery.FAILED,
                                stage1Model = settings.stage1Model,
                            )
                            return@coroutineScope PipelineOutcome.FailedRetryable(
                                message = stage1.message,
                                keepSegmentsOnDisk = true,
                            )
                        }
                        is Stage1Outcome.Success -> {
                            parts[uncached.first().index] = stage1.transcript
                            stage1ModelUsed = stage1.modelUsed
                            stage1KeyLabel = stage1.keyUsed.label
                        }
                    }
                }

                // T11: merged in exact segment order — cached parts plus the fresh batch.
                val rawTranscript = parts.values.joinToString(" ").trim()

                val preloadedSnippets = snippetsDeferred.await()
                val delivered = completeStage2AndDeliver(
                    rawTranscript = rawTranscript,
                    stage1Model = stage1ModelUsed,
                    stage1KeyLabel = stage1KeyLabel,
                    stage1ElapsedMs = s1Elapsed,
                    keys = keys,
                    settings = settings,
                    customVocab = customVocab,
                    snippets = preloadedSnippets,
                    clipboardContext = clipboardContext,
                    durationMs = audioDurationMs,
                    segmentCount = segments.size,
                    startAllMs = startAllMs,
                )
                countDiagnostics(
                    settings = settings,
                    segmentCount = segments.size,
                    audioDurationMs = audioDurationMs,
                    audioBytes = audioBytes,
                    audioPrepMs = audioPrepMs,
                    stage1Ms = s1Elapsed,
                    stage2Ms = delivered.stage2ElapsedMs,
                    totalMs = delivered.totalElapsedMs,
                    error = DiagError.NONE,
                    delivery = DiagDelivery.COPIED_TO_CLIPBOARD,
                    stage1Model = stage1ModelUsed,
                    stage2Model = delivered.stage2Model.orEmpty(),
                    stage1Http = 200,
                    stage2Http = if (delivered.stage2Model != null) 200 else null,
                )
                PipelineOutcome.Delivered(delivered)
            }
        } finally {
            // Contract §2.2: wipe temporary encoded audio immediately after pipeline finishes
            runCatching { encoded?.file?.delete() }
        }
    }

    /**
     * T11: transcribes one finished long segment on its own, for background pre-transcription
     * while the user keeps dictating. Returns null on any failure so Send can retry normally.
     */
    suspend fun transcribeSingleSegment(segment: StoredSegment, settings: BoloSettings): String? {
        val keys = keyVault.currentKeys()
        if (keys.isEmpty()) return null
        val asset = withContext(Dispatchers.IO) {
            runCatching { encoder.encodeSegments("pre_${segment.filePath.hashCode()}", listOf(segment)) }
        }.getOrNull() ?: return null
        return try {
            val base64Audio = withContext(Dispatchers.IO) {
                Base64.encodeToString(asset.file.readBytes(), Base64.NO_WRAP)
            }
            val outcome = runStage1Chain(
                base64Audio = base64Audio,
                mimeType = asset.mimeType,
                keys = keys,
                settings = settings,
                customVocab = vocabModesStore.vocab.value,
            )
            (outcome as? Stage1Outcome.Success)?.transcript?.takeIf { it.isNotBlank() }
        } finally {
            runCatching { asset.file.delete() }
        }
    }

    /**
     * 1-tap Re-roll / Re-process: re-runs Stage 2 ONLY (text-only Flash, ~1-2s, zero audio upload)
     * in a new Mode, Output Language, or Tone (D-14, Chunk 4 History re-process).
     */
    suspend fun rerollText(
        previous: DictationDeliveryResult,
        settings: BoloSettings,
    ): PipelineOutcome = reprocessRawTranscript(
        rawTranscript = previous.rawTranscript,
        stage1Model = previous.stage1Model,
        stage1KeyLabel = previous.stage1KeyLabel,
        durationMs = previous.durationMs,
        segmentCount = previous.segmentCount,
        settings = settings,
    )

    suspend fun reprocessRawTranscript(
        rawTranscript: String,
        stage1Model: String,
        stage1KeyLabel: String,
        durationMs: Long,
        segmentCount: Int,
        settings: BoloSettings,
    ): PipelineOutcome {
        val keys = keyVault.currentKeys()
        if (keys.isEmpty()) {
            return PipelineOutcome.FailedRetryable("Add a Gemini API key in Setup first.", keepSegmentsOnDisk = false)
        }
        val startAllMs = System.currentTimeMillis()
        val preloadedSnippets = runCatching { snippetProvider() }.getOrDefault(emptyList())
        val delivered = completeStage2AndDeliver(
            rawTranscript = rawTranscript,
            stage1Model = stage1Model,
            stage1KeyLabel = stage1KeyLabel,
            stage1ElapsedMs = 0L,
            keys = keys,
            settings = settings,
            customVocab = vocabModesStore.vocab.value,
            snippets = preloadedSnippets,
            clipboardContext = null,
            durationMs = durationMs,
            segmentCount = segmentCount,
            startAllMs = startAllMs,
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
            ?: "Polish"

        val skipStage2 = clipboardContext.isNullOrBlank() &&
            settings.activeModeId == "raw" &&
            settings.instantRawOneStep &&
            settings.outputLanguage == OutputLanguage.AUTO

        if (skipStage2) {
            val expanded = SnippetExpander.expand(rawTranscript, snippets)
            copyToClipboard(expanded)
            return DictationDeliveryResult(
                rawTranscript = rawTranscript,
                finalText = expanded,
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
                stage1ElapsedMs = stage1ElapsedMs,
                stage2ElapsedMs = 0L,
            )
        }

        // Run Stage 2 text-only Flash across configured model + low-latency backup models
        val stage2Models = stage2FallbackChain(settings.stage2Model)
        var hardOffline = false
        val s2Start = System.currentTimeMillis()
        for (stage2Model in stage2Models) {
            for (key in keys) {
                val res = callStage2Once(
                    model = stage2Model,
                    key = key,
                    rawTranscript = rawTranscript,
                    settings = settings,
                    customMode = customMode,
                    customVocab = customVocab,
                    clipboardContext = clipboardContext,
                )
                if (res is GeminiCallResult.Success) {
                    val s2Elapsed = (System.currentTimeMillis() - s2Start).coerceAtLeast(1L)
                    // T12: deterministic Promito Bangla clean-up after Stage 2.
                    val expanded = PromitoBanglaPostProcessor.processIfBangla(
                        SnippetExpander.expand(res.text, snippets)
                    )
                    copyToClipboard(expanded)
                    return DictationDeliveryResult(
                        rawTranscript = rawTranscript,
                        finalText = expanded,
                        modeId = settings.activeModeId,
                        modeLabel = if (!clipboardContext.isNullOrBlank()) "Edit Clipboard" else modeLabel,
                        outputLanguage = settings.outputLanguage,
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

        // Contract §4: Stage 2 failed/timed out -> immediately deliver Stage 1 transcript (zero lost speech!)
        val expandedFallback = SnippetExpander.expand(rawTranscript, snippets)
        copyToClipboard(expandedFallback)
        return DictationDeliveryResult(
            rawTranscript = rawTranscript,
            finalText = expandedFallback,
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

    private fun countDiagnostics(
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
        // T02/T03: long-audio Stage 1 read budget (90 s) + ~15 s Stage 2 budget, both inside the
        // 120 s per-call ceiling. Never shorten the full Send below 60 s.
        private const val STAGE1_TIMEOUT_MS = 90_000
        const val STAGE2_TIMEOUT_MS = 15_000
        private const val MAX_INLINE_AUDIO_BYTES = 19L * 1024L * 1024L

        /** Maps a user-facing failure message onto a coarse diagnostic error class. */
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

        fun stage2FallbackChain(primaryModel: String): List<String> =
            listOf(primaryModel.trim(), "gemini-3.5-flash-lite", "gemini-3.5-flash")
                .filter { it.isNotBlank() }
                .distinct()
    }
}
