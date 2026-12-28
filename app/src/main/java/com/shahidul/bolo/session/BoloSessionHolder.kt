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
import com.shahidul.bolo.ui.components.BoloModeCatalog
import com.shahidul.bolo.ui.components.BoloTone
import com.shahidul.bolo.ui.components.OutputLanguage
import com.shahidul.bolo.updater.BoloUpdateController
import com.shahidul.bolo.updater.DailyUpdateCheckWorker
import com.shahidul.bolo.worker.OfflineQueueRetryWorker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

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
            initialized = true
            // Offload disk recovery, history retention pruning, notification channels & WorkManager init
            appScope.launch {
                BoloNotifications.ensureChannels(appCtx)
                stateMachine.restoreFromDisk()
                historyRepo.pruneExpired(prefs.settings.value.retentionDays)
                DailyUpdateCheckWorker.schedule(appCtx)
                if (historyRepo.getPendingSessionsOnce().isNotEmpty()) {
                    OfflineQueueRetryWorker.enqueue(appCtx)
                }
            }
        }
    }

    suspend fun sendActiveSession(settings: BoloSettings = prefs.settings.value): DictationDeliveryResult? {
        return stateMachine.sendWithPipeline(
            pipeline = pipeline,
            settings = settings,
            onDelivered = { res ->
                historyRepo.recordDelivery(res)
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

    fun setOverlayRunning(running: Boolean) {
        _overlayRunning.value = running
    }

    fun setAppInForeground(inForeground: Boolean) {
        _appInForeground.value = inForeground
    }
}
