package com.shahidul.bolo.session

import android.content.Context
import com.shahidul.bolo.audio.SegmentDiskStore
import com.shahidul.bolo.data.OverlayPrefs
import com.shahidul.bolo.updater.BoloUpdateController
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
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    lateinit var prefs: OverlayPrefs
        private set
    lateinit var diskStore: SegmentDiskStore
        private set
    lateinit var stateMachine: DictationStateMachine
        private set
    lateinit var updater: BoloUpdateController
        private set

    private val _overlayRunning = MutableStateFlow(false)
    val overlayRunning: StateFlow<Boolean> = _overlayRunning.asStateFlow()

    @Volatile private var initialized = false

    fun init(context: Context) {
        if (initialized) return
        synchronized(this) {
            if (initialized) return
            val appCtx = context.applicationContext
            prefs = OverlayPrefs(appCtx)
            diskStore = SegmentDiskStore(appCtx.filesDir)
            stateMachine = DictationStateMachine(diskStore)
            updater = BoloUpdateController(appCtx)
            initialized = true
            appScope.launch { stateMachine.restoreFromDisk() }
        }
    }

    fun setOverlayRunning(running: Boolean) {
        _overlayRunning.value = running
    }
}
