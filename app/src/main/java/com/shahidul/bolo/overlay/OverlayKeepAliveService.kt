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
import com.shahidul.bolo.session.BoloSessionHolder
import com.shahidul.bolo.session.DictationPhase
import com.shahidul.bolo.session.DictationStateMachine
import com.shahidul.bolo.ui.components.BoloModeCatalog
import com.shahidul.bolo.ui.components.FloatingVoiceOrb
import com.shahidul.bolo.ui.components.OrbUiState
import com.shahidul.bolo.ui.components.QuickBallMenu
import com.shahidul.bolo.ui.components.RecordingControlBar
import com.shahidul.bolo.ui.theme.BoloTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/**
 * Persistent Android 16 specialUse overlay service hosting Bolo's Floating Voice Orb,
 * Quick Ball menu, and Segment Control Bar (Contract S1–S5, S8, S15).
 */
class OverlayKeepAliveService : Service() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var windowManager: WindowManager
    private val lifecycleOwner = OverlayLifecycleOwner()

    private var orbHost: FrameLayout? = null
    private var orbParams: WindowManager.LayoutParams? = null
    private var menuHost: FrameLayout? = null
    private var barView: ComposeView? = null
    private var isDraggingOrb = false
    private var lastMenuOutsideDismissMs = 0L
    private val orbIdleDimmed = MutableStateFlow(false)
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
            observeSessionForControlBar()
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
            setViewTreeLifecycleOwner(lifecycleOwner)
            setViewTreeSavedStateRegistryOwner(lifecycleOwner)
            setContent {
                val settings by BoloSessionHolder.prefs.settings.collectAsState()
                val session by BoloSessionHolder.stateMachine.state.collectAsState()
                val dimmed by orbIdleDimmed.collectAsState()
                val orbUiState = when {
                    session.isSlideCancelArmed -> OrbUiState.SLIDE_CANCEL_ACTIVE
                    session.isWarningActive && session.isRecording -> OrbUiState.LIMIT_WARNING
                    session.phase == DictationPhase.RECORDING_LOCKED -> OrbUiState.SLIDE_LOCK_ACTIVE
                    session.phase == DictationPhase.RECORDING_HELD -> OrbUiState.RECORDING_HELD
                    session.phase == DictationPhase.SEGMENTS_READY ||
                        session.phase == DictationPhase.LIMIT_REACHED -> OrbUiState.SEGMENTS_READY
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
                        // Generous unclipped shadow bleed inside WRAP_CONTENT WindowManager overlay
                        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 22.dp),
                    )
                }
            }
        }

        val touchController = OrbTouchController(
            context = this,
            isDockedRight = { BoloSessionHolder.prefs.settings.value.dockedRight },
            onTapMenu = {
                wakeOrbAndScheduleDim()
                if (BoloSessionHolder.stateMachine.state.value.phase == DictationPhase.RECORDING_LOCKED) {
                    MicRecordingService.stopAndSave(this)
                } else {
                    toggleQuickBallMenu()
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
                serviceScope.launch {
                    BoloSessionHolder.stateMachine.setSlideCues(cancelArmed, lockArmed)
                }
            },
            onSlideLockCommit = { MicRecordingService.lockHandsFree(this) },
            onHoldRelease = { cancelled ->
                if (cancelled) MicRecordingService.cancel(this) else MicRecordingService.stopAndSave(this)
            },
        )

        // Wrap ComposeView so parent FrameLayout deterministically intercepts all touch events
        // before AndroidComposeView can swallow them (fixes Android 16 overlay tap/drag/hold).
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
            // Contract S3: reserve system-gesture back exclusion zone (<=200dp vertical) around docked orb
            addOnLayoutChangeListener { v, _, _, _, _, _, _, _, _ ->
                val maxExclusionPx = (196 * resources.displayMetrics.density).toInt()
                val h = v.height.coerceAtMost(maxExclusionPx)
                if (v.width > 0 && h > 0) {
                    ViewCompat.setSystemGestureExclusionRects(v, listOf(Rect(0, 0, v.width, h)))
                }
                if (!isDraggingOrb) {
                    snapOrbHorizontallyIfDocked()
                }
            }
        }

        orbHost = host
        windowManager.addView(host, params)
    }

    private fun observeSessionForControlBar() {
        serviceScope.launch {
            BoloSessionHolder.stateMachine.state
                .map { session ->
                    session.phase == DictationPhase.RECORDING_LOCKED ||
                        session.phase == DictationPhase.SEGMENTS_READY ||
                        session.phase == DictationPhase.LIMIT_REACHED ||
                        session.phase == DictationPhase.PREPARING_SEND
                }
                .distinctUntilChanged()
                .collect { needsBar ->
                    if (needsBar) showControlBar() else dismissControlBar()
                }
        }
    }

    /**
     * Auto-hides the floating orb while Bolo's own app UI is active and idle so it never blocks
     * Setup/Modes/Dictate buttons; reappears instantaneously when switching to another app.
     */
    private fun observeForegroundVisibility() {
        serviceScope.launch {
            val activeSessionFlow = BoloSessionHolder.stateMachine.state
                .map { it.isRecording || it.segmentCount > 0 }
                .distinctUntilChanged()
            combine(BoloSessionHolder.appInForeground, activeSessionFlow) { inApp, hasActiveSession ->
                inApp && !hasActiveSession
            }
                .distinctUntilChanged()
                .collect { shouldHideForOwnApp ->
                    if (shouldHideForOwnApp) {
                        dismissQuickBallMenu()
                        orbHost?.visibility = View.GONE
                    } else {
                        orbHost?.visibility = View.VISIBLE
                        wakeOrbAndScheduleDim()
                    }
                }
        }
    }

    private fun wakeOrbAndScheduleDim() {
        orbIdleDimmed.value = false
        scheduleIdleDim()
    }

    private fun scheduleIdleDim() {
        idleDimJob?.cancel()
        idleDimJob = serviceScope.launch {
            delay(IDLE_DIM_DELAY_MS)
            val s = BoloSessionHolder.stateMachine.state.value
            if (!s.isRecording && s.segmentCount == 0 && menuHost == null) {
                orbIdleDimmed.value = true
            }
        }
    }

    private fun toggleQuickBallMenu() {
        if (menuHost != null) {
            dismissQuickBallMenu()
            return
        }
        // Prevent orb tap from immediately re-opening a menu that was just closed by ACTION_OUTSIDE
        if (SystemClock.uptimeMillis() - lastMenuOutsideDismissMs < 250L) {
            return
        }
        val params = OverlayWindowGeometry.quickBallParams(this)

        val composeView = ComposeView(this).apply {
            setViewTreeLifecycleOwner(lifecycleOwner)
            setViewTreeSavedStateRegistryOwner(lifecycleOwner)
            setContent {
                val settings by BoloSessionHolder.prefs.settings.collectAsState()
                BoloTheme(themeMode = settings.themeMode, dynamicColor = settings.dynamicColor) {
                    QuickBallMenu(
                        activeModeId = settings.activeModeId,
                        outputLanguage = settings.outputLanguage,
                        onSelectMode = { BoloSessionHolder.prefs.setActiveMode(it) },
                        onSelectLanguage = { BoloSessionHolder.prefs.setOutputLanguage(it) },
                        onActionClick = { action -> handleQuickBallAction(action) },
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
            "history" -> launchMainActivity(MainActivity.TAB_HOME)
            "settings" -> launchMainActivity(MainActivity.TAB_SETUP)
            "hide" -> {
                BoloSessionHolder.prefs.setOverlayDesired(false)
                stopSelf()
            }
        }
    }

    private fun showMicRequiredToast() =
        showToast("Microphone permission is required. Open Setup in Bolo.")

    private fun showControlBar() {
        if (barView != null) return
        val params = OverlayWindowGeometry.controlBarParams(this)

        val view = ComposeView(this).apply {
            setViewTreeLifecycleOwner(lifecycleOwner)
            setViewTreeSavedStateRegistryOwner(lifecycleOwner)
            setContent {
                val settings by BoloSessionHolder.prefs.settings.collectAsState()
                val session by BoloSessionHolder.stateMachine.state.collectAsState()
                val customModes by BoloSessionHolder.vocabModesStore.customModes.collectAsState()
                val modeLabel = customModes.find { it.id == settings.activeModeId }?.label
                    ?: BoloModeCatalog.all.find { it.id == settings.activeModeId }?.label
                    ?: "Polish"
                BoloTheme(themeMode = settings.themeMode, dynamicColor = settings.dynamicColor) {
                    RecordingControlBar(
                        timerText = DictationStateMachine.formatDuration(session.totalDurationMs),
                        segmentCount = session.segmentCount,
                        activeModeLabel = modeLabel,
                        outputLanguage = settings.outputLanguage,
                        isSending = session.phase == DictationPhase.PREPARING_SEND,
                        isLimitWarning = session.isWarningActive,
                        isRecording = session.isRecording,
                        liveWaveBars = session.liveWaveBars,
                        onUndo = { serviceScope.launch { BoloSessionHolder.stateMachine.undoLastSegment() } },
                        onStop = {
                            if (session.isRecording) {
                                MicRecordingService.stopAndSave(this@OverlayKeepAliveService)
                            } else {
                                serviceScope.launch { BoloSessionHolder.stateMachine.discardSession() }
                            }
                        },
                        onSend = { sendFromControlBar(session.isRecording) },
                        modifier = Modifier.padding(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 18.dp),
                    )
                }
            }
        }
        barView = view
        windowManager.addView(view, params)
    }

    private fun sendFromControlBar(currentlyRecording: Boolean) {
        if (currentlyRecording) {
            MicRecordingService.stopAndSave(this)
            return
        }
        serviceScope.launch {
            val res = BoloSessionHolder.stateMachine.sendWithPipeline(
                BoloSessionHolder.pipeline,
                BoloSessionHolder.prefs.settings.value,
            )
            val msg = if (res != null) {
                "Copied to clipboard \u2014 paste it."
            } else {
                BoloSessionHolder.stateMachine.state.value.errorNotice ?: "Could not send audio."
            }
            showToast(msg)
        }
    }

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
        // Contract S5: restore normalized (edge, yFraction) safely on rotation/split-screen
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

    private fun dismissControlBar() {
        barView?.let { runCatching { windowManager.removeView(it) } }
        barView = null
    }

    override fun onDestroy() {
        dismissQuickBallMenu()
        dismissControlBar()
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

        fun start(context: Context) = ContextCompat.startForegroundService(
            context,
            Intent(context, OverlayKeepAliveService::class.java).setAction(ACTION_START),
        )

        fun stop(context: Context) = context.startService(
            Intent(context, OverlayKeepAliveService::class.java).setAction(ACTION_STOP),
        )
    }
}
