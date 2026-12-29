package com.shahidul.bolo.overlay

import android.content.Context
import android.os.SystemClock
import android.view.WindowManager
import android.widget.FrameLayout
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.unit.dp
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.shahidul.bolo.data.BoloSettings
import com.shahidul.bolo.session.BoloSessionHolder
import com.shahidul.bolo.session.DictationPhase
import com.shahidul.bolo.session.DictationStateMachine
import com.shahidul.bolo.session.LiveAudioMetrics
import com.shahidul.bolo.ui.components.QuickBallMenu
import com.shahidul.bolo.ui.theme.BoloTheme

/** Extracted WindowManager positioning and Quick Ball window builder helpers from OverlayKeepAliveService. */
internal object OrbServiceHelpers {

    fun moveAndSavePosition(
        context: Context,
        windowManager: WindowManager,
        host: FrameLayout?,
        params: WindowManager.LayoutParams?,
        dx: Float,
        dy: Float,
    ) {
        if (host == null || params == null) return
        OverlayWindowGeometry.moveClamped(context, windowManager, host, params, dx, dy)
    }

    fun snapAndPersist(
        context: Context,
        windowManager: WindowManager,
        host: FrameLayout?,
        params: WindowManager.LayoutParams?,
        onSaved: (dockRight: Boolean, yFraction: Float) -> Unit,
    ) {
        if (host == null || params == null) return
        val (dockRight, yFraction) = OverlayWindowGeometry.snapAndComputePosition(
            context,
            windowManager,
            host,
            params,
        )
        onSaved(dockRight, yFraction)
    }

    fun snapHorizontally(
        context: Context,
        windowManager: WindowManager,
        host: FrameLayout?,
        params: WindowManager.LayoutParams?,
        settings: BoloSettings,
    ) {
        if (host == null || params == null) return
        OverlayWindowGeometry.snapHorizontally(
            context,
            windowManager,
            host,
            params,
            settings.dockedRight,
        )
    }

    fun attachQuickBallWindow(
        context: Context,
        windowManager: WindowManager,
        lifecycleOwner: OverlayLifecycleOwner,
        orbHost: FrameLayout?,
        orbParams: WindowManager.LayoutParams?,
        onOutsideDismiss: (dismissTimeMs: Long) -> Unit,
        onAction: (String) -> Unit,
    ): FrameLayout? {
        val params = OverlayWindowGeometry.quickBallParams(
            context = context,
            windowManager = windowManager,
            orbTopPx = orbParams?.y ?: 0,
            orbHeightPx = orbHost?.height ?: 0,
            orbYFraction = BoloSessionHolder.prefs.settings.value.yFraction,
        )
        val composeView = ComposeView(context).apply {
            setViewTreeLifecycleOwner(lifecycleOwner)
            setViewTreeSavedStateRegistryOwner(lifecycleOwner)
            setContent {
                val settings by BoloSessionHolder.prefs.settings.collectAsState()
                val session by BoloSessionHolder.stateMachine.state.collectAsState()
                val liveAudio by if (session.isRecording) {
                    BoloSessionHolder.stateMachine.liveMetrics.collectAsState()
                } else {
                    remember { mutableStateOf(LiveAudioMetrics()) }
                }
                val menuTimerMs = session.storedDurationMs + if (session.isRecording) liveAudio.activeClipDurationMs else 0L
                BoloTheme(themeMode = settings.themeMode, dynamicColor = settings.dynamicColor) {
                    QuickBallMenu(
                        activeModeId = settings.activeModeId,
                        outputLanguage = settings.outputLanguage,
                        onSelectMode = { BoloSessionHolder.prefs.setActiveMode(it) },
                        onSelectLanguage = { BoloSessionHolder.prefs.setOutputLanguage(it) },
                        onActionClick = onAction,
                        segmentCount = session.segmentCount,
                        pendingTimerText = DictationStateMachine.formatDuration(menuTimerMs),
                        isRecordingLocked = session.phase == DictationPhase.RECORDING_LOCKED,
                        isSending = session.phase == DictationPhase.PREPARING_SEND,
                        modifier = Modifier.padding(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 18.dp),
                    )
                }
            }
        }
        val host = OutsideDismissHost(context) {
            onOutsideDismiss(SystemClock.uptimeMillis())
        }.apply {
            setViewTreeLifecycleOwner(lifecycleOwner)
            setViewTreeSavedStateRegistryOwner(lifecycleOwner)
            addView(composeView, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT))
        }
        return runCatching {
            windowManager.addView(host, params)
            host
        }.getOrNull()
    }
}
