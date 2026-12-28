package com.shahidul.bolo.overlay

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.content.res.Configuration
import android.graphics.Rect
import android.os.IBinder
import android.os.SystemClock
import android.provider.Settings
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.Toast
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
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
import com.shahidul.bolo.ui.components.FloatingVoiceOrb
import com.shahidul.bolo.ui.components.OrbStatusRing
import com.shahidul.bolo.ui.components.OrbUiState
import com.shahidul.bolo.ui.components.QuickBallMenu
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
 * Persistent Android 16 specialUse overlay service hosting Bolo's single movable Floating Voice Orb
 * and orb-anchored Quick Ball menu (Contract S1–S5, S8, S15; D-20 removes bottom overlay bar).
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

    override fun onCreate() {
        super.onCreate()
        BoloSessionHolder.init(this)
        BoloNotifications.ensureChannels(this)
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        lifecycleOwner.onCreate()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            BoloSessionHolder.prefs.setOverlayDesired(false)
            stopSelf()
            return START_NOT_STICKY
        }

        if (!Settings.canDrawOverlays(this)) {
            BoloSessionHolder.prefs.setOverlayDesired(false)
            stopSelf()
            return START_NOT_STICKY
        }

        runCatching {
            ServiceCompat.startForeground(
                this,
                BoloNotifications.ID_OVERLAY_IDLE,
                BoloNotifications.buildOverlayIdleNotification(this),
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE,
            )
        }.onFailure {
            stopSelf()
            return START_NOT_STICKY
        }

        if (orbHost == null) {
            lifecycleOwner.onResume()
            attachOrbWindow()
            observeSessionForSingleOrb()
            observeForegroundVisibility()
            scheduleIdleDim()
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
                BoloTheme(themeMode = settings.themeMode, dynamicColor = settings.dynamicColor) {
                    FloatingVoiceOrb(
                        state = orbUiState,
                        timerText = DictationStateMachine.formatDuration(session.totalDurationMs),
                        segmentCount = session.segmentCount,
                        dockedRight = settings.dockedRight,
                        liveWaveBars = session.liveWaveBars,
                        dimmed = dimmed,
                        tucked = tucked,
                        statusRing = statusRing,
                        // 20-28dp bleed keeps outer dimmed graphicsLayer unclipped around dropShadow
                        modifier = Modifier.padding(start = 22.dp, end = 20.dp, top = 18.dp, bottom = 28.dp),
                    )
                }
            }
        }

        val touchController = OrbTouchController(
            context = this,
            isDockedRight = { BoloSessionHolder.prefs.settings.value.dockedRight },
            onTapMenu = {
                wakeOrbAndScheduleDim()
                val phase = BoloSessionHolder.stateMachine.state.value.phase
                when (phase) {
                    DictationPhase.RECORDING_LOCKED -> MicRecordingService.stopAndSave(this)
                    DictationPhase.PREPARING_SEND -> Unit
                    else -> toggleQuickBallMenu()
                }
            },
            onDragMove = { dx, dy ->
                wakeOrbAndScheduleDim()
                isDraggingOrb = true
                dismissQuickBallMenu()
                moveOrbBy(dx, dy)
            },
            onDragRelease = {
                isDraggingOrb = false
                snapAndSaveOrbEdge()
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
                // T14: narrow ~48dp exclusion band so the Android 16 side-back gesture still works
                // beside the orb, tucked or awake.
                val exclusionPx = (OrbTuckPolicy.GESTURE_EXCLUSION_DP * resources.displayMetrics.density).toInt()
                val h = v.height.coerceAtMost(exclusionPx)
                val w = v.width.coerceAtMost(exclusionPx)
                if (w > 0 && h > 0) {
                    ViewCompat.setSystemGestureExclusionRects(v, listOf(Rect(0, 0, w, h)))
                }
                if (!isDraggingOrb) {
                    snapOrbHorizontallyIfDocked()
                }
            }
        }

        orbHost = host
        windowManager.addView(host, params)
    }

    /**
     * Drives single-orb dimming/waking and RecordingFinishAction.AUTO_OPEN_MENU without any
     * bottom overlay window over other apps (D-20).
     */
    private fun observeSessionForSingleOrb() {
        serviceScope.launch {
            BoloSessionHolder.stateMachine.state.collect { session ->
                val prev = lastPhaseObserved
                val cur = session.phase
                lastPhaseObserved = cur

                // T15: calm status ring — uploading, queued offline or error.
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

                val isBusy = session.isRecording || session.segmentCount > 0 || cur == DictationPhase.PREPARING_SEND
                if (isBusy) {
                    orbIdleDimmed.value = false
                    applyTuck(false)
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

    /**
     * Strictly hides the floating orb & Quick Ball whenever Bolo's own UI is in foreground (D-19).
     */
    private fun observeForegroundVisibility() {
        serviceScope.launch {
            BoloSessionHolder.appInForeground.collect { inApp ->
                if (inApp) {
                    dismissQuickBallMenu()
                    orbHost?.visibility = View.GONE
                } else {
                    orbHost?.visibility = View.VISIBLE
                    wakeOrbAndScheduleDim()
                }
            }
        }
    }

    /** T15: brief Done confirmation ring plus a subtle haptic tick. */
    private fun flashDoneRing() {
        doneFlashJob?.cancel()
        orbStatusRing.value = OrbStatusRing.DONE
        runCatching {
            val vm = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as android.os.VibratorManager
            vm.defaultVibrator.vibrate(
                android.os.VibrationEffect.createPredefined(android.os.VibrationEffect.EFFECT_CLICK)
            )
        }
        doneFlashJob = serviceScope.launch {
            delay(DONE_FLASH_MS)
            orbStatusRing.value = OrbStatusRing.NONE
        }
    }

    /** T15: hide the orb during fullscreen landscape playback and restore it afterwards. */
    private fun applyFullscreenLandscapeVisibility(config: Configuration = resources.configuration) {
        val hide = OrbTuckPolicy.shouldHideInFullscreenLandscape(
            orientation = config.orientation,
            hideInFullscreen = BoloSessionHolder.prefs.settings.value.hideInFullscreen,
        )
        if (hide) {
            dismissQuickBallMenu()
            orbHost?.visibility = View.GONE
        } else if (!BoloSessionHolder.appInForeground.value) {
            orbHost?.visibility = View.VISIBLE
        }
    }

    private fun wakeOrbAndScheduleDim() {
        orbIdleDimmed.value = false
        applyTuck(false)
        scheduleIdleDim()
    }

    private fun scheduleIdleDim() {
        idleDimJob?.cancel()
        idleDimJob = serviceScope.launch {
            delay(IDLE_DIM_DELAY_MS)
            val s = BoloSessionHolder.stateMachine.state.value
            val quickBallOpen = menuHost != null
            if (!s.isRecording && s.segmentCount == 0 && !quickBallOpen) {
                orbIdleDimmed.value = true
            }
            // T14: after 3.5 s of true idle the orb tucks half off its snapped edge.
            if (OrbTuckPolicy.shouldTuck(s.phase, s.segmentCount, quickBallOpen)) {
                applyTuck(true)
            }
        }
    }

    /**
     * T14: slides the orb half off its snapped edge and shrinks the window's touchable width so
     * taps beside the tucked handle fall straight through to the app underneath.
     */
    private fun applyTuck(tucked: Boolean) {
        if (orbTucked.value == tucked) return
        orbTucked.value = tucked
        val host = orbHost ?: return
        val params = orbParams ?: return
        val dm = resources.displayMetrics
        val orbPx = (58 * dm.density).toInt()
        val bleedPx = (42 * dm.density).toInt()
        val bounds = OverlayWindowGeometry.safeBounds(this, windowManager)
        val dockedRight = BoloSessionHolder.prefs.settings.value.dockedRight
        if (tucked) {
            val tuckedWidth = OrbTuckPolicy.tuckedWindowWidthPx(orbPx, bleedPx)
            params.width = tuckedWidth
            params.x = OrbTuckPolicy.tuckedX(dockedRight, bounds.left, bounds.right, tuckedWidth)
        } else {
            params.width = WindowManager.LayoutParams.WRAP_CONTENT
            params.x = if (dockedRight) bounds.right - (orbPx + bleedPx) else bounds.left
        }
        runCatching { windowManager.updateViewLayout(host, params) }
        if (!tucked) snapOrbHorizontallyIfDocked()
    }

    private fun toggleQuickBallMenu() {
        if (menuHost != null) {
            dismissQuickBallMenu()
            return
        }
        openQuickBallMenuIfClosed()
    }

    private fun openQuickBallMenuIfClosed() {
        if (menuHost != null || BoloSessionHolder.appInForeground.value) return
        if (SystemClock.uptimeMillis() - lastMenuOutsideDismissMs < 250L) return
        // T14: an open Quick Ball menu always keeps the orb awake.
        applyTuck(false)

        val params = OverlayWindowGeometry.quickBallParams(
            context = this,
            windowManager = windowManager,
            orbTopPx = orbParams?.y ?: 0,
            orbHeightPx = orbHost?.height ?: 0,
            orbYFraction = BoloSessionHolder.prefs.settings.value.yFraction,
        )

        val composeView = ComposeView(this).apply {
            setViewTreeLifecycleOwner(lifecycleOwner)
            setViewTreeSavedStateRegistryOwner(lifecycleOwner)
            setContent {
                val settings by BoloSessionHolder.prefs.settings.collectAsState()
                val session by BoloSessionHolder.stateMachine.state.collectAsState()
                BoloTheme(themeMode = settings.themeMode, dynamicColor = settings.dynamicColor) {
                    QuickBallMenu(
                        activeModeId = settings.activeModeId,
                        outputLanguage = settings.outputLanguage,
                        onSelectMode = { BoloSessionHolder.prefs.setActiveMode(it) },
                        onSelectLanguage = { BoloSessionHolder.prefs.setOutputLanguage(it) },
                        onActionClick = { action -> handleQuickBallAction(action) },
                        segmentCount = session.segmentCount,
                        pendingTimerText = DictationStateMachine.formatDuration(session.totalDurationMs),
                        isRecordingLocked = session.phase == DictationPhase.RECORDING_LOCKED,
                        isSending = session.phase == DictationPhase.PREPARING_SEND,
                        modifier = Modifier.padding(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 18.dp),
                    )
                }
            }
        }
        val host = OutsideDismissHost(this) {
            lastMenuOutsideDismissMs = SystemClock.uptimeMillis()
            dismissQuickBallMenu()
        }.apply {
            setViewTreeLifecycleOwner(lifecycleOwner)
            setViewTreeSavedStateRegistryOwner(lifecycleOwner)
            addView(
                composeView,
                FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.WRAP_CONTENT,
                ),
            )
        }
        menuHost = host
        windowManager.addView(host, params)
    }

    private fun showToast(msg: String) =
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()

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
                    showToast("Clipboard is empty \u2014 copy text first.")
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
        // T02: kept off serviceScope so an overlay restart cannot cancel an in-flight upload.
        BoloSessionHolder.launchSend(BoloSessionHolder.prefs.settings.value) { res ->
            val state = BoloSessionHolder.stateMachine.state.value
            val notice = state.statusNotice
            val msg = if (res == null && notice != null && notice.contains("History queue")) {
                notice
            } else {
                DeliveryMessageFormatter.formatToast(res, state.errorNotice)
            }
            showToast(msg)
        }
    }

    private fun showMicRequiredToast() =
        showToast("Microphone permission is required. Open Setup in Bolo.")

    private fun moveOrbBy(dx: Float, dy: Float) {
        val params = orbParams ?: return
        val view = orbHost ?: return
        OverlayWindowGeometry.moveClamped(this, windowManager, view, params, dx, dy)
    }

    private fun snapAndSaveOrbEdge() {
        val params = orbParams ?: return
        val view = orbHost ?: return
        val (dockRight, yFraction) = OverlayWindowGeometry.snapAndComputePosition(this, windowManager, view, params)
        BoloSessionHolder.prefs.setOrbPosition(dockRight, yFraction)
    }

    private fun snapOrbHorizontallyIfDocked() {
        val params = orbParams ?: return
        val view = orbHost ?: return
        OverlayWindowGeometry.snapHorizontally(
            this,
            windowManager,
            view,
            params,
            BoloSessionHolder.prefs.settings.value.dockedRight,
        )
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        // T15: honour fullscreen landscape auto-hide before reflowing geometry.
        applyFullscreenLandscapeVisibility(newConfig)
        val params = orbParams ?: return
        val view = orbHost ?: return
        val prefs = BoloSessionHolder.prefs.settings.value
        OverlayWindowGeometry.reflowForConfig(this, windowManager, view, params, prefs.dockedRight, prefs.yFraction)
    }

    private fun launchMainActivity(tab: Int) {
        val i = Intent(this, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            .putExtra(MainActivity.EXTRA_INITIAL_TAB, tab)
        startActivity(i)
    }

    private fun dismissQuickBallMenu() {
        menuHost?.let { runCatching { windowManager.removeView(it) } }
        menuHost = null
    }

    override fun onDestroy() {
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
        private const val IDLE_DIM_DELAY_MS = 3_500L
        private const val DONE_FLASH_MS = 1_400L

        fun start(context: Context) = ContextCompat.startForegroundService(
            context,
            Intent(context, OverlayKeepAliveService::class.java).setAction(ACTION_START),
        )

        fun stop(context: Context) = context.startService(
            Intent(context, OverlayKeepAliveService::class.java).setAction(ACTION_STOP),
        )
    }
}
