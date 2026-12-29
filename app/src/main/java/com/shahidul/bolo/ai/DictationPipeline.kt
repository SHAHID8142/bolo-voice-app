package com.shahidul.bolo.ai

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.util.Base64
import com.shahidul.bolo.audio.SegmentAudioValidator
import com.shahidul.bolo.audio.StoredSegment
import com.shahidul.bolo.data.ApiKeyVault
import com.shahidul.bolo.data.BoloSettings
import com.shahidul.bolo.data.CustomVocabAndModesStore
import com.shahidul.bolo.data.DiagDelivery
import com.shahidul.bolo.data.DiagError
import com.shahidul.bolo.data.QuotaMeterStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Orchestrates Bolo's 2-stage Gemini pipeline + automatic fallback chain (Contract §4, PLAN §4.2):
 * 1. Validate closed PCM segments & compress contiguous uncached runs -> Ogg/Opus (~24 kbps)
 * 2. Stage 1 STT (with silent backoff retries, HTTP 429 key failover & bounded 120s deadline)
 * 3. Stage 2 text-only Flash (thinkingBudget: 0) with immediate Stage 1 fallback on 503/timeout/429
 * 4. Promito Bangla post-process + Voice Snippets + Clipboard output (files wiped by caller after DB commit).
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
    private val runner = PipelineStageRunner(client, quotaStore, vocabModesStore, ::copyToClipboard)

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

        val parts = java.util.TreeMap<Int, String>()
        usableSegments.forEach { seg ->
            cachedTranscripts[seg.filePath]?.takeIf { it.isNotBlank() }?.let { parts[seg.index] = it }
        }

        // Split uncached segments into contiguous runs separated by cached segments so chronological order holds.
        val uncachedRuns = SegmentTranscriptCache.groupContiguousUncachedRuns(usableSegments, parts.keys)
        val startAllMs = System.currentTimeMillis()
        val encodedRuns = ArrayList<Pair<Int, EncodedAudioAsset>>(uncachedRuns.size)

        try {
            uncachedRuns.forEachIndexed { runIdx, runSegments ->
                val runAsset = withContext(Dispatchers.IO) {
                    runCatching { encoder.encodeSegments("${sessionId}_r$runIdx", runSegments) }
                }.getOrElse { err ->
                    return PipelineOutcome.FailedRetryable(
                        message = "Could not compress audio: ${err.message ?: "codec error"}",
                        keepSegmentsOnDisk = true,
                    )
                }
                if (runAsset.sizeBytes > MAX_INLINE_AUDIO_BYTES) {
                    runCatching { runAsset.file.delete() }
                    return PipelineOutcome.FailedRetryable(
                        message = "Audio exceeds Gemini's 20 MB inline limit. Split into shorter sessions.",
                        keepSegmentsOnDisk = true,
                    )
                }
                encodedRuns.add(runSegments.first().index to runAsset)
            }

            val audioPrepMs = (System.currentTimeMillis() - startAllMs).coerceAtLeast(0L)
            val audioDurationMs = usableSegments.sumOf { it.durationMs }
            val audioBytes = encodedRuns.sumOf { it.second.sizeBytes }

            return coroutineScope {
                val snippetsDeferred = async(Dispatchers.IO) {
                    runCatching { snippetProvider() }.getOrDefault(emptyList())
                }
                val customVocab = vocabModesStore.vocab.value
                var s1Elapsed = 0L
                var stage1ModelUsed = settings.stage1Model
                var stage1KeyLabel = keys.first().label

                for ((startIndex, asset) in encodedRuns) {
                    val base64Audio = withContext(Dispatchers.IO) {
                        Base64.encodeToString(asset.file.readBytes(), Base64.NO_WRAP)
                    }
                    val s1Start = System.currentTimeMillis()
                    val stage1 = withTimeoutOrNull(TOTAL_STAGE1_BUDGET_MS) {
                        runner.runStage1Chain(
                            base64Audio = base64Audio,
                            mimeType = asset.mimeType,
                            keys = keys,
                            settings = settings,
                            customVocab = customVocab,
                        )
                    } ?: Stage1Outcome.Failed("Request timed out after ${TOTAL_STAGE1_BUDGET_MS / 1000}s.")
                    s1Elapsed += (System.currentTimeMillis() - s1Start).coerceAtLeast(1L)

                    when (stage1) {
                        is Stage1Outcome.Failed -> {
                            snippetsDeferred.cancel()
                            PipelineSupport.recordDiagnostics(
                                settings = settings,
                                segmentCount = usableSegments.size,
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
                            parts[startIndex] = stage1.transcript
                            stage1ModelUsed = stage1.modelUsed
                            stage1KeyLabel = stage1.keyUsed.label
                        }
                    }
                }

                val rawTranscript = parts.values.joinToString(" ").trim()
                val preloadedSnippets = snippetsDeferred.await()
                val delivered = runner.completeStage2AndDeliver(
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
                    segmentCount = usableSegments.size,
                    startAllMs = startAllMs,
                )
                PipelineSupport.recordDiagnostics(
                    settings = settings,
                    segmentCount = usableSegments.size,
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
            encodedRuns.forEach { (_, asset) -> runCatching { asset.file.delete() } }
        }
    }

    /** Background Stage 1 for a finished >= 8s segment while the user records further segments. */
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
            val outcome = runner.runStage1Chain(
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
        val delivered = runner.completeStage2AndDeliver(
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
        private const val TOTAL_STAGE1_BUDGET_MS = 120_000L
        const val STAGE2_TIMEOUT_MS = PipelineStageRunner.STAGE2_TIMEOUT_MS
        private const val MAX_INLINE_AUDIO_BYTES = 19L * 1024L * 1024L

        fun classifyError(message: String): DiagError = PipelineSupport.classifyError(message)

        fun stage2FallbackChain(primaryModel: String): List<String> =
            listOf(primaryModel.trim(), "gemini-3.5-flash-lite", "gemini-3.5-flash")
                .filter { it.isNotBlank() }
                .distinct()
    }
}
