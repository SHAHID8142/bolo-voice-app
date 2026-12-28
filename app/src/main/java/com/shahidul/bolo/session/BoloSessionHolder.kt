package com.shahidul.bolo.session

import android.content.Context
import com.shahidul.bolo.ai.DictationPipeline
import com.shahidul.bolo.ai.GeminiRestClient
import com.shahidul.bolo.ai.OpusAudioEncoder
import com.shahidul.bolo.audio.SegmentDiskStore
import com.shahidul.bolo.data.ApiKeyVault
import com.shahidul.bolo.data.CustomVocabAndModesStore
import com.shahidul.bolo.data.OverlayPrefs
import com.shahidul.bolo.data.QuotaMeterStore
import com.shahidul.bolo.overlay.BoloNotifications
import com.shahidul.bolo.updater.BoloUpdateController
import com.shahidul.bolo.updater.DailyUpdateCheckWorker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Single process-wide holder shared across MainActivity, OverlayKeepAliveService,
 * MicRecordingService, and BoloQuickSettingsTileService.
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
        )
    }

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
            // Run disk recovery, notification channel creation, and WorkManager SQLite init off the main thread
            appScope.launch {
                BoloNotifications.ensureChannels(appCtx)
                stateMachine.restoreFromDisk()
                DailyUpdateCheckWorker.schedule(appCtx)
            }
        }
    }

    fun setOverlayRunning(running: Boolean) {
        _overlayRunning.value = running
    }

    fun setAppInForeground(inForeground: Boolean) {
        _appInForeground.value = inForeground
    }
}
