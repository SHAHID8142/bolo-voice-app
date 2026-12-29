package com.shahidul.bolo.overlay

import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.content.res.Configuration
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.VibratorManager
import android.provider.Settings
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.Toast
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.unit.dp
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.shahidul.bolo.MainActivity
import com.shahidul.bolo.ai.DeliveryMessageFormatter
import com.shahidul.bolo.session.BoloSessionHolder
import com.shahidul.bolo.session.DictationPhase
import com.shahidul.bolo.session.DictationStateMachine
import com.shahidul.bolo.session.LiveAudioMetrics
import com.shahidul.bolo.ui.components.FloatingVoiceOrb
import com.shahidul.bolo.ui.components.OrbStatusRing
import com.shahidul.bolo.ui.components.OrbUiState
import com.shahidul.bolo.ui.components.RecordingFinishAction
import com.shahidul.bolo.ui.theme.BoloTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

/**
 * Persistent Android 16 specialUse overlay service hosting Bolo's single movable Floating Voice Orb,
 * edge-tuck handle, and orb-anchored Quick Ball menu (Contract S1–S5, S8, S15; D-20, D-21).
 */
class OverlayKeepAliveService : Service() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var windowManager: WindowManager
    private val lifecycleOwner = OverlayLifecycleOwner()

    private var orbHost: FrameLayout? = null
    private var orbParams: WindowManager.LayoutParams? = null
    private var menuHost: FrameLayout? = null
    private var isDraggingOrb = false
    private var lastMenuOutsideDismissMs = 0L
    private var lastPhaseObserved = DictationPhase.IDLE
    private val orbIdleDimmed = MutableStateFlow(false)
    private val orbTucked = MutableStateFlow(false)
    private val orbStatusRing = MutableStateFlow(OrbStatusRing.NONE)
    private var doneFlashJob: Job? = null
    private var idleDimJob: Job? = null
    private var isScreenInteractive = true
    private var lastExclusionKey: Triple<Int, Int, Boolean>? = null

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == Intent.ACTION_SCREEN_OFF) { isScreenInteractive = false; syncOverlayVisibility() }
            else if (intent?.action == Intent.ACTION_SCREEN_ON) { isScreenInteractive = true; syncOverlayVisibility() }
        }
    }

    override fun onCreate() {
        super.onCreate()
        BoloSessionHolder.init(this)
        BoloNotifications.ensureChannels(this)
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        isScreenInteractive = (getSystemService(POWER_SERVICE) as? PowerManager)?.isInteractive ?: true
        val filter = IntentFilter(Intent.ACTION_SCREEN_OFF).apply { addAction(Intent.ACTION_SCREEN_ON) }
        ContextCompat.registerReceiver(this, screenReceiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        lifecycleOwner.onCreate()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP || !Settings.canDrawOverlays(this)) {
            BoloSessionHolder.prefs.setOverlayDesired(false)
            stopSelf()
            return START_NOT_STICKY
        }
        val fgsType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
        } else 0
        val started = runCatching {
            ServiceCompat.startForeground(
                this, BoloNotifications.ID_OVERLAY_IDLE, BoloNotifications.buildOverlayIdleNotification(this), fgsType,
            )
            true
        }.getOrDefault(false)
        if (!started) { stopSelf(); return START_NOT_STICKY }
        if (orbHost == null) {
            attachOrbWindow()
            observeSessionForSingleOrb()
            observeForegroundVisibility()
            syncOverlayVisibility()
            BoloSessionHolder.setOverlayRunning(true)
            BoloSessionHolder.prefs.setOverlayDesired(true)
            BoloQuickSettingsTileService.requestSync(this)
        }
        return START_STICKY
    }

    private fun attachOrbWindow() {
        val prefs = BoloSessionHolder.prefs.settings.value
        val bounds = OverlayWindowGeometry.safeBounds(this, windowManager)
        val orbSizePx = (64 * resources.displayMetrics.density).toInt()
        val startX = if (prefs.dockedRight) bounds.right - orbSizePx else bounds.left
        val startY = (bounds.top + ((bounds.height() - orbSizePx) * prefs.yFraction)).toInt()
            .coerceIn(bounds.top, (bounds.bottom - orbSizePx).coerceAtLeast(bounds.top))

        val params = OverlayWindowGeometry.orbParams(startX, startY)
        orbParams = params

        val composeView = ComposeView(this).apply {
            clipChildren = false
            clipToPadding = false
            setViewTreeLifecycleOwner(lifecycleOwner)
            setViewTreeSavedStateRegistryOwner(lifecycleOwner)
            setContent {
                val settings by BoloSessionHolder.prefs.settings.collectAsState()
                val session by BoloSessionHolder.stateMachine.state.collectAsState()
                val dimmed by orbIdleDimmed.collectAsState()
                val tucked by orbTucked.collectAsState()
                val statusRing by orbStatusRing.collectAsState()
                val orbUiState = when {
                    session.isSlideCancelArmed -> OrbUiState.SLIDE_CANCEL_ACTIVE
                    session.phase == DictationPhase.PREPARING_SEND -> OrbUiState.SENDING
                    session.isWarningActive && session.isRecording -> OrbUiState.LIMIT_WARNING
                    session.phase == DictationPhase.RECORDING_LOCKED -> OrbUiState.SLIDE_LOCK_ACTIVE
                    session.phase == DictationPhase.RECORDING_HELD -> OrbUiState.RECORDING_HELD
                    session.phase == DictationPhase.SEGMENTS_READY || session.phase == DictationPhase.LIMIT_REACHED ->
                        OrbUiState.SEGMENTS_READY
                    else -> OrbUiState.IDLE
                }
                val isRecordingOrb = orbUiState == OrbUiState.RECORDING_HELD ||
                    orbUiState == OrbUiState.SLIDE_LOCK_ACTIVE ||
                    orbUiState == OrbUiState.LIMIT_WARNING
                val liveAudio by if (isRecordingOrb) {
                    BoloSessionHolder.stateMachine.liveMetrics.collectAsState()
                } else {
                    remember { mutableStateOf(LiveAudioMetrics()) }
                }
                val displayMs = session.storedDurationMs + if (isRecordingOrb) liveAudio.activeClipDurationMs else 0L
                BoloTheme(themeMode = settings.themeMode, dynamicColor = settings.dynamicColor) {
                    FloatingVoiceOrb(
                        state = orbUiState,
                        timerText = DictationStateMachine.formatDuration(displayMs),
                        segmentCount = session.segmentCount,
                        dockedRight = settings.dockedRight,
                        liveWaveBars = if (isRecordingOrb) liveAudio.waveBars else session.liveWaveBars,
                        dimmed = dimmed,
                        tucked = tucked,
                        statusRing = statusRing,
                        modifier = Modifier.padding(start = 22.dp, end = 20.dp, top = 18.dp, bottom = 28.dp),
                    )
                }
            }
        }

        val touchController = OrbTouchController(
            context = this,
            isDockedRight = { BoloSessionHolder.prefs.settings.value.dockedRight },
            onTapMenu = {
                val wasTucked = orbTucked.value
                wakeOrbAndScheduleDim()
                val phase = BoloSessionHolder.stateMachine.state.value.phase
                when {
                    phase == DictationPhase.RECORDING_LOCKED -> MicRecordingService.stopAndSave(this)
                    phase == DictationPhase.PREPARING_SEND -> Unit
                    wasTucked -> Unit // First tap on tucked handle wakes full orb smoothly
                    else -> toggleQuickBallMenu()
                }
            },
            onDragMove = { dx, dy ->
                wakeOrbAndScheduleDim()
                isDraggingOrb = true
                dismissQuickBallMenu()
                OrbServiceHelpers.moveAndSavePosition(this, windowManager, orbHost, orbParams, dx, dy)
            },
            onDragRelease = {
                isDraggingOrb = false
                OrbServiceHelpers.snapAndPersist(this, windowManager, orbHost, orbParams) { dockRight, yFrac ->
                    BoloSessionHolder.prefs.setOrbPosition(dockRight, yFrac)
                }
                scheduleIdleDim()
            },
            onHoldStart = {
                wakeOrbAndScheduleDim()
                dismissQuickBallMenu()
                if (!MicRecordingService.startRecording(this, locked = false)) showMicRequiredToast()
            },
            onSlideCueChange = { cancelArmed, lockArmed ->
                serviceScope.launch { BoloSessionHolder.stateMachine.setSlideCues(cancelArmed, lockArmed) }
            },
            onSlideLockCommit = { MicRecordingService.lockHandsFree(this) },
            onHoldRelease = { cancelled ->
                if (cancelled) MicRecordingService.cancel(this) else MicRecordingService.stopAndSave(this)
            },
        )

        val host = OrbTouchHost(this, touchController).apply {
            setViewTreeLifecycleOwner(lifecycleOwner)
            setViewTreeSavedStateRegistryOwner(lifecycleOwner)
            addView(
                composeView,
                FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.WRAP_CONTENT,
                    FrameLayout.LayoutParams.WRAP_CONTENT,
                ),
            )
            addOnLayoutChangeListener { v, _, _, _, _, _, _, _, _ ->
                val dockRight = BoloSessionHolder.prefs.settings.value.dockedRight
                if (v.width > 0 && v.height > 0) {
                    val key = Triple(v.width, v.height, dockRight)
                    if (key != lastExclusionKey) {
                        lastExclusionKey = key
                        val exPx = (OrbTuckPolicy.GESTURE_EXCLUSION_DP * resources.displayMetrics.density).toInt()
                        val rect = OrbTuckPolicy.computeGestureExclusionRect(
                            viewWidth = v.width,
                            viewHeight = v.height,
                            dockedRight = dockRight,
                            exclusionPx = exPx,
                        )
                        ViewCompat.setSystemGestureExclusionRects(v, listOf(rect))
                    }
                }
                if (!isDraggingOrb) {
                    OrbServiceHelpers.snapHorizontally(
                        this@OverlayKeepAliveService,
                        windowManager,
                        v as FrameLayout,
                        orbParams,
                        BoloSessionHolder.prefs.settings.value,
                    )
                }
            }
        }

        val added = runCatching { windowManager.addView(host, params); true }.getOrDefault(false)
        if (!added) {
            BoloSessionHolder.prefs.setOverlayDesired(false)
            stopSelf()
            return
        }
        orbHost = host
    }

    private fun observeSessionForSingleOrb() {
        serviceScope.launch {
            BoloSessionHolder.stateMachine.state.collect { session ->
                val prev = lastPhaseObserved
                val cur = session.phase
                lastPhaseObserved = cur

                if (doneFlashJob?.isActive != true) {
                    orbStatusRing.value = when {
                        cur == DictationPhase.PREPARING_SEND -> OrbStatusRing.UPLOADING
                        session.errorNotice != null -> OrbStatusRing.ERROR
                        session.statusNotice?.contains("History queue") == true -> OrbStatusRing.QUEUED_OFFLINE
                        else -> OrbStatusRing.NONE
                    }
                }
                if (prev == DictationPhase.PREPARING_SEND && cur != DictationPhase.PREPARING_SEND && session.errorNotice == null) {
                    flashDoneRing()
                }

                if (OrbTuckPolicy.isActive(cur)) {
                    orbIdleDimmed.value = false
                    orbTucked.value = false
                    idleDimJob?.cancel()
                } else {
                    scheduleIdleDim()
                }

                val finishedRecording = prev == DictationPhase.RECORDING_HELD || prev == DictationPhase.RECORDING_LOCKED
                if (finishedRecording &&
                    cur == DictationPhase.SEGMENTS_READY &&
                    !BoloSessionHolder.appInForeground.value &&
                    BoloSessionHolder.prefs.settings.value.finishAction == RecordingFinishAction.AUTO_OPEN_MENU
                ) {
                    openQuickBallMenuIfClosed()
                }
            }
        }
    }

    private fun observeForegroundVisibility() {
        serviceScope.launch {
            BoloSessionHolder.appInForeground.collect { syncOverlayVisibility() }
        }
    }

    private fun flashDoneRing() {
        doneFlashJob?.cancel()
        orbStatusRing.value = OrbStatusRing.DONE
        runCatching {
            val vm = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
            vm.defaultVibrator.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK))
        }
        doneFlashJob = serviceScope.launch {
            delay(DONE_FLASH_MS)
            orbStatusRing.value = OrbStatusRing.NONE
        }
    }

    /**
     * Central visibility + Compose lifecycle gate: whenever inside Bolo, in fullscreen landscape,
     * or phone screen is OFF, hide overlay and suspend Compose frame clock cleanly (0% standby drain).
     */
    private fun syncOverlayVisibility(config: Configuration = resources.configuration) {
        if (!Settings.canDrawOverlays(this)) {
            BoloSessionHolder.prefs.setOverlayDesired(false)
            stopSelf()
            return
        }
        val landscapeHidden = OrbTuckPolicy.shouldHideInFullscreenLandscape(
            orientation = config.orientation,
            hideInFullscreen = BoloSessionHolder.prefs.settings.value.hideInFullscreen,
        )
        val visible = isScreenInteractive && !BoloSessionHolder.appInForeground.value && !landscapeHidden
        if (!visible) {
            dismissQuickBallMenu()
            orbHost?.visibility = View.GONE
            idleDimJob?.cancel()
            lifecycleOwner.setActive(false)
        } else {
            lifecycleOwner.setActive(true)
            orbHost?.visibility = View.VISIBLE
            wakeOrbAndScheduleDim()
        }
    }

    private fun wakeOrbAndScheduleDim() {
        orbIdleDimmed.value = false
        orbTucked.value = false
        scheduleIdleDim()
    }

    private fun scheduleIdleDim() {
        if (!isScreenInteractive || BoloSessionHolder.appInForeground.value) return
        if (orbIdleDimmed.value && orbTucked.value) return
        idleDimJob?.cancel()
        idleDimJob = serviceScope.launch {
            delay(OrbTuckPolicy.IDLE_TUCK_DELAY_MS)
            val s = BoloSessionHolder.stateMachine.state.value
            val quickBallOpen = menuHost != null
            if (!s.isRecording && s.segmentCount == 0 && !quickBallOpen) {
                orbIdleDimmed.value = true
            }
            if (OrbTuckPolicy.shouldTuck(s.phase, quickBallOpen)) {
                orbTucked.value = true
            }
        }
    }

    private fun toggleQuickBallMenu() {
        if (menuHost != null) dismissQuickBallMenu() else openQuickBallMenuIfClosed()
    }

    private fun openQuickBallMenuIfClosed() {
        if (menuHost != null || BoloSessionHolder.appInForeground.value || !isScreenInteractive) return
        if (SystemClock.uptimeMillis() - lastMenuOutsideDismissMs < 250L) return
        orbTucked.value = false
        menuHost = OrbServiceHelpers.attachQuickBallWindow(
            context = this,
            windowManager = windowManager,
            lifecycleOwner = lifecycleOwner,
            orbHost = orbHost,
            orbParams = orbParams,
            onOutsideDismiss = { ts ->
                lastMenuOutsideDismissMs = ts
                dismissQuickBallMenu()
            },
            onAction = { handleQuickBallAction(it) },
        )
    }

    private fun handleQuickBallAction(action: String) {
        dismissQuickBallMenu()
        when (action) {
            "stop_locked" -> MicRecordingService.stopAndSave(this)
            "send" -> sendActiveSegments()
            "undo" -> serviceScope.launch { BoloSessionHolder.stateMachine.undoLastSegment() }
            "discard" -> serviceScope.launch { BoloSessionHolder.stateMachine.discardSession() }
            "quick" -> if (!MicRecordingService.startRecording(this, locked = true, quickMode = true)) showMicRequiredToast()
            "tap_toggle" -> if (!MicRecordingService.startRecording(this, locked = true, quickMode = false)) showMicRequiredToast()
            "edit_clipboard" -> {
                val clip = BoloSessionHolder.pipeline.readClipboardText()
                if (clip.isNullOrBlank()) {
                    Toast.makeText(this, "Clipboard is empty \u2014 copy text first.", Toast.LENGTH_SHORT).show()
                } else {
                    serviceScope.launch {
                        BoloSessionHolder.stateMachine.armClipboardEdit(clip)
                        if (!MicRecordingService.startRecording(this@OverlayKeepAliveService, locked = true, quickMode = false)) {
                            showMicRequiredToast()
                        }
                    }
                }
            }
            "more_modes" -> launchMainActivity(MainActivity.TAB_MODES)
            "history" -> launchMainActivity(MainActivity.TAB_HISTORY)
            "settings" -> launchMainActivity(MainActivity.TAB_SETUP)
            "hide" -> {
                BoloSessionHolder.prefs.setOverlayDesired(false)
                stopSelf()
            }
        }
    }

    private fun sendActiveSegments() {
        BoloSessionHolder.launchSend(BoloSessionHolder.prefs.settings.value) { res ->
            val st = BoloSessionHolder.stateMachine.state.value
            val msg = if (res == null && st.statusNotice?.contains("History queue") == true) {
                st.statusNotice
            } else {
                DeliveryMessageFormatter.formatToast(res, st.errorNotice)
            }
            Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
        }
    }

    private fun showMicRequiredToast() =
        Toast.makeText(this, "Microphone permission is required. Open Setup in Bolo.", Toast.LENGTH_SHORT).show()

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        syncOverlayVisibility(newConfig)
        val params = orbParams ?: return
        val view = orbHost ?: return
        val prefs = BoloSessionHolder.prefs.settings.value
        OverlayWindowGeometry.reflowForConfig(this, windowManager, view, params, prefs.dockedRight, prefs.yFraction)
    }

    private fun launchMainActivity(tab: Int) = startActivity(
        Intent(this, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            .putExtra(MainActivity.EXTRA_INITIAL_TAB, tab),
    )

    private fun dismissQuickBallMenu() {
        menuHost?.let { runCatching { windowManager.removeView(it) } }
        menuHost = null
    }

    override fun onDestroy() {
        runCatching { unregisterReceiver(screenReceiver) }
        dismissQuickBallMenu()
        orbHost?.let { runCatching { windowManager.removeView(it) } }
        orbHost = null
        lifecycleOwner.onDestroy()
        BoloSessionHolder.setOverlayRunning(false)
        BoloQuickSettingsTileService.requestSync(this)
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val ACTION_START = "com.shahidul.bolo.OVERLAY_START"
        const val ACTION_STOP = "com.shahidul.bolo.OVERLAY_STOP"
        private const val DONE_FLASH_MS = 1_400L

        fun start(context: Context) = ContextCompat.startForegroundService(
            context, Intent(context, OverlayKeepAliveService::class.java).setAction(ACTION_START),
        )

        fun stop(context: Context) = context.startService(
            Intent(context, OverlayKeepAliveService::class.java).setAction(ACTION_STOP),
        )
    }
}
