package com.shahidul.bolo.session

import android.content.Context
import com.shahidul.bolo.ai.DictationDeliveryResult
import com.shahidul.bolo.ai.DictationPipeline
import com.shahidul.bolo.ai.GeminiRestClient
import com.shahidul.bolo.ai.OpusAudioEncoder
import com.shahidul.bolo.ai.PipelineOutcome
import com.shahidul.bolo.audio.SegmentDiskStore
import com.shahidul.bolo.data.ApiKeyVault
import com.shahidul.bolo.data.BoloSettings
import com.shahidul.bolo.data.CustomVocabAndModesStore
import com.shahidul.bolo.data.OverlayPrefs
import com.shahidul.bolo.data.QuotaMeterStore
import com.shahidul.bolo.data.db.BoloDatabase
import com.shahidul.bolo.data.db.DictationHistoryEntity
import com.shahidul.bolo.data.db.HistoryRepository
import com.shahidul.bolo.overlay.BoloNotifications
import com.shahidul.bolo.overlay.SendKeepAliveService
import com.shahidul.bolo.ui.components.BoloModeCatalog
import com.shahidul.bolo.ui.components.BoloTone
import com.shahidul.bolo.ui.components.OutputLanguage
import com.shahidul.bolo.updater.BoloUpdateController
import com.shahidul.bolo.updater.DailyUpdateCheckWorker
import com.shahidul.bolo.worker.OfflineQueueRetryWorker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Single process-wide holder shared across MainActivity, OverlayKeepAliveService,
 * MicRecordingService, BoloQuickSettingsTileService, and OfflineQueueRetryWorker.
 */
object BoloSessionHolder {
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private lateinit var appContext: Context
    lateinit var prefs: OverlayPrefs
        private set
    lateinit var diskStore: SegmentDiskStore
        private set
    lateinit var stateMachine: DictationStateMachine
        private set

    private val updaterLazy = lazy { BoloUpdateController(appContext) }
    val updater: BoloUpdateController get() = updaterLazy.value

    val database: BoloDatabase by lazy { BoloDatabase.getInstance(appContext) }
    val historyRepo: HistoryRepository by lazy { HistoryRepository(database) }
    val keyVault: ApiKeyVault by lazy { ApiKeyVault(appContext) }
    val quotaStore: QuotaMeterStore by lazy { QuotaMeterStore(appContext) }
    val vocabModesStore: CustomVocabAndModesStore by lazy { CustomVocabAndModesStore(appContext) }
    val geminiClient: GeminiRestClient by lazy { GeminiRestClient() }

    /** T11: background pre-transcription cache for long (>= 8 s) segments. */
    val segmentTranscripts = com.shahidul.bolo.ai.SegmentTranscriptCache()
    val pipeline: DictationPipeline by lazy {
        DictationPipeline(
            context = appContext,
            encoder = OpusAudioEncoder(appContext.cacheDir, diskStore),
            keyVault = keyVault,
            quotaStore = quotaStore,
            vocabModesStore = vocabModesStore,
            client = geminiClient,
            snippetProvider = { historyRepo.getSnippetRulesOnce() },
        )
    }

    fun appContextOrNull(): Context? = if (::appContext.isInitialized) appContext else null

    fun refreshInstallPermissionIfReady() {
        if (updaterLazy.isInitialized()) {
            updaterLazy.value.refreshInstallPermission()
        }
    }

    private val _overlayRunning = MutableStateFlow(false)
    val overlayRunning: StateFlow<Boolean> = _overlayRunning.asStateFlow()

    private val _appInForeground = MutableStateFlow(false)
    val appInForeground: StateFlow<Boolean> = _appInForeground.asStateFlow()

    @Volatile private var initialized = false

    fun init(context: Context) {
        if (initialized) return
        synchronized(this) {
            if (initialized) return
            val appCtx = context.applicationContext
            appContext = appCtx
            prefs = OverlayPrefs(appCtx)
            diskStore = SegmentDiskStore(appCtx.filesDir)
            stateMachine = DictationStateMachine(diskStore)
            stateMachine.onSegmentInvalidated = { path -> segmentTranscripts.invalidate(path) }
            initialized = true
            // Offload disk recovery, diagnostics init, history retention pruning, & WorkManager
            appScope.launch {
                com.shahidul.bolo.data.DiagnosticsStore.init(appCtx)
                BoloNotifications.ensureChannels(appCtx)
                stateMachine.restoreFromDisk()
                historyRepo.pruneExpired(prefs.settings.value.retentionDays)
                DailyUpdateCheckWorker.schedule(appCtx)
                val pending = historyRepo.getPendingSessionsOnce()
                if (pending.any { OfflineQueueRetryWorker.isErrorRetryableInBackground(it.lastError) }) {
                    OfflineQueueRetryWorker.enqueue(appCtx)
                }
            }
        }
    }

    private val _sending = MutableStateFlow(false)
    val sending: StateFlow<Boolean> = _sending.asStateFlow()

    @Volatile private var activeSendJob: Job? = null

    /**
     * T02: the only supported way to trigger a Send.
     *
     * The upload runs on the process-wide `SupervisorJob` scope under a `specialUse` foreground
     * keep-alive, so collapsing the orb, leaving MainActivity, or stopping MicRecordingService can
     * never cancel an in-flight send (the previous 2-10 s cancellation bug).
     */
    fun launchSend(
        settings: BoloSettings = prefs.settings.value,
        onFinished: (DictationDeliveryResult?) -> Unit = {},
    ): Job {
        activeSendJob?.takeIf { it.isActive }?.let { return it }
        if (stateMachine.state.value.segments.isEmpty()) {
            return appScope.launch { withContext(Dispatchers.Main.immediate) { onFinished(null) } }
        }
        SendKeepAliveService.start(appContext)
        _sending.value = true
        val job = appScope.launch {
            try {
                val result = sendActiveSession(settings)
                withContext(Dispatchers.Main.immediate) { onFinished(result) }
            } finally {
                activeSendJob = null
                _sending.value = false
                SendKeepAliveService.stop(appContext)
            }
        }
        activeSendJob = job
        return job
    }

    /**
     * T11 + ZT-07: kicks off background Stage 1 for a finished segment that is at least 8 s long.
     * Checks job ownership before writing cache and releases job reference in finally so Undo/Cancel
     * can never be raced by a late network completion.
     */
    fun preTranscribeLongSegment(filePath: String, durationMs: Long) {
        if (!segmentTranscripts.shouldPreTranscribe(durationMs)) return
        if (segmentTranscripts.has(filePath)) return
        val segment = stateMachine.state.value.segments.lastOrNull { it.filePath == filePath } ?: return
        val settings = prefs.settings.value
        lateinit var job: Job
        job = appScope.launch(start = kotlinx.coroutines.CoroutineStart.LAZY) {
            try {
                val text = runCatching { pipeline.transcribeSingleSegment(segment, settings) }.getOrNull()
                if (!text.isNullOrBlank() && segmentTranscripts.isJobTracked(filePath, job)) {
                    segmentTranscripts.put(filePath, text)
                }
            } finally {
                segmentTranscripts.releaseJob(filePath, job)
            }
        }
        segmentTranscripts.attachJob(filePath, job)
        job.start()
    }

    suspend fun sendActiveSession(settings: BoloSettings = prefs.settings.value): DictationDeliveryResult? {
        val cached = segmentTranscripts.awaitInFlightAndSnapshot()
        return stateMachine.sendWithPipeline(
            pipeline = pipeline,
            settings = settings,
            cachedTranscripts = cached,
            onDelivered = { res ->
                historyRepo.recordDelivery(res)
                // T11: the session is done — drop every cached background transcript.
                segmentTranscripts.clear()
            },
            onQueueOffline = { sessionId, createdAtMs, segments, clipboardCtx, errorMsg ->
                if (keyVault.currentKeys().isEmpty()) {
                    false
                } else {
                    val moved = diskStore.moveSessionToOutbox(sessionId, segments)
                    if (moved.isEmpty()) {
                        false
                    } else {
                        val modeLabel = vocabModesStore.findCustomMode(settings.activeModeId)?.label
                            ?: BoloModeCatalog.all.find { it.id == settings.activeModeId }?.label
                            ?: "Polish"
                        // T09: mark the attempt as queued in the local diagnostics ring buffer.
                        com.shahidul.bolo.data.DiagnosticsStore.record(
                            com.shahidul.bolo.data.DiagnosticsEntry(
                                timestampMs = System.currentTimeMillis(),
                                modeId = settings.activeModeId,
                                segmentCount = moved.size,
                                audioDurationMs = moved.sumOf { it.durationMs },
                                audioBytes = 0L,
                                audioPrepMs = 0L,
                                stage1Ms = 0L,
                                stage2Ms = 0L,
                                totalMs = 0L,
                                stage1Http = null,
                                stage2Http = null,
                                error = com.shahidul.bolo.ai.DictationPipeline.classifyError(errorMsg),
                                delivery = com.shahidul.bolo.data.DiagDelivery.QUEUED_OFFLINE,
                            )
                        )
                        historyRepo.saveQueuedSession(
                            sessionId = sessionId,
                            createdAtMs = createdAtMs,
                            segments = moved,
                            settings = settings,
                            modeLabel = modeLabel,
                            clipboardContext = clipboardCtx,
                            errorMessage = errorMsg,
                        )
                        OfflineQueueRetryWorker.enqueue(appContext)
                        true
                    }
                }
            },
        )
    }

    suspend fun rerollLastSession(settings: BoloSettings = prefs.settings.value): DictationDeliveryResult? {
        return stateMachine.rerollLastResult(
            pipeline = pipeline,
            settings = settings,
            onDelivered = { res ->
                historyRepo.recordDelivery(res, HistoryRepository.SOURCE_REPROCESS)
            },
        )
    }

    suspend fun reprocessHistoryEntry(
        entry: DictationHistoryEntity,
        modeId: String,
        outputLanguage: OutputLanguage,
        tone: BoloTone,
    ): PipelineOutcome {
        val base = prefs.settings.value
        val customSettings = base.copy(
            activeModeId = modeId,
            outputLanguage = outputLanguage,
            tone = tone,
        )
        val outcome = pipeline.reprocessRawTranscript(
            rawTranscript = entry.rawTranscript,
            stage1Model = entry.stage1Model,
            stage1KeyLabel = entry.stage1KeyLabel,
            durationMs = entry.durationMs,
            segmentCount = entry.segmentCount,
            settings = customSettings,
        )
        if (outcome is PipelineOutcome.Delivered) {
            historyRepo.recordDelivery(outcome.result, HistoryRepository.SOURCE_REPROCESS)
        }
        return outcome
    }

    /** T10: non-blocking, failure-safe Gemini host pre-warm fired when recording begins. */
    fun prewarmGeminiConnection() {
        appScope.launch { runCatching { GeminiRestClient.preWarm() } }
    }

    fun setOverlayRunning(running: Boolean) {
        _overlayRunning.value = running
    }

    fun setAppInForeground(inForeground: Boolean) {
        _appInForeground.value = inForeground
    }
}
