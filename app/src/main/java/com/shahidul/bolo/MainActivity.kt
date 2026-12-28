package com.shahidul.bolo

import android.Manifest
import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.shahidul.bolo.overlay.MicRecordingService
import com.shahidul.bolo.overlay.OverlayKeepAliveService
import com.shahidul.bolo.session.BoloSessionHolder
import com.shahidul.bolo.ui.home.BoloHomeScreen
import com.shahidul.bolo.ui.home.PermissionHelpers
import com.shahidul.bolo.ui.theme.BoloTheme
import com.shahidul.bolo.ui.theme.BoloThemeMode
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val initialTabState = mutableIntStateOf(TAB_HOME)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        BoloSessionHolder.init(this)
        handleIntentTab(intent)

        setContent {
            val settings by BoloSessionHolder.prefs.settings.collectAsState()
            val session by BoloSessionHolder.stateMachine.state.collectAsState()
            val updateState by BoloSessionHolder.updater.state.collectAsState()
            val overlayRunning by BoloSessionHolder.overlayRunning.collectAsState()
            val scope = rememberCoroutineScope()

            var selectedTab by rememberSaveable { mutableIntStateOf(initialTabState.intValue) }
            LaunchedEffect(initialTabState.intValue) { selectedTab = initialTabState.intValue }

            var permissions by remember { mutableStateOf(PermissionHelpers.readSnapshot(this)) }
            val lifecycleOwner = LocalLifecycleOwner.current
            DisposableEffect(lifecycleOwner) {
                val obs = LifecycleEventObserver { _, event ->
                    when (event) {
                        Lifecycle.Event.ON_RESUME -> {
                            BoloSessionHolder.setAppInForeground(true)
                            permissions = PermissionHelpers.readSnapshot(this@MainActivity)
                            BoloSessionHolder.refreshInstallPermissionIfReady()
                        }
                        Lifecycle.Event.ON_PAUSE -> {
                            BoloSessionHolder.setAppInForeground(false)
                        }
                        else -> Unit
                    }
                }
                lifecycleOwner.lifecycle.addObserver(obs)
                onDispose {
                    BoloSessionHolder.setAppInForeground(false)
                    lifecycleOwner.lifecycle.removeObserver(obs)
                }
            }

            val runtimePermLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.RequestPermission(),
            ) {
                permissions = PermissionHelpers.readSnapshot(this@MainActivity)
            }

            val systemDark = isSystemInDarkTheme()
            val useDark = when (settings.themeMode) {
                BoloThemeMode.SYSTEM -> systemDark
                BoloThemeMode.LIGHT -> false
                BoloThemeMode.DARK -> true
            }

            LaunchedEffect(useDark) {
                enableEdgeToEdge(
                    statusBarStyle = if (useDark) {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    },
                    navigationBarStyle = if (useDark) {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    },
                )
            }

            BoloTheme(
                themeMode = settings.themeMode,
                dynamicColor = settings.dynamicColor,
            ) {
                BoloHomeScreen(
                    selectedTab = selectedTab,
                    onSelectTab = { selectedTab = it },
                    settings = settings,
                    session = session,
                    permissions = permissions,
                    updateState = updateState,
                    overlayRunning = overlayRunning,
                    onToggleOverlay = {
                        if (overlayRunning) {
                            OverlayKeepAliveService.stop(this)
                        } else if (!permissions.hasOverlay) {
                            selectedTab = TAB_SETUP
                            PermissionHelpers.openOverlaySettings(this)
                        } else {
                            OverlayKeepAliveService.start(this)
                        }
                    },
                    onStartInAppRecording = {
                        if (!permissions.hasMic) {
                            runtimePermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        } else {
                            MicRecordingService.startRecording(this, locked = true, quickMode = false)
                        }
                    },
                    onStopRecording = { MicRecordingService.stopAndSave(this) },
                    onUndoSegment = { scope.launch { BoloSessionHolder.stateMachine.undoLastSegment() } },
                    onDiscardSession = { scope.launch { BoloSessionHolder.stateMachine.discardSession() } },
                    onSendSegments = {
                        scope.launch {
                            if (session.isRecording) {
                                MicRecordingService.stopAndSave(this@MainActivity)
                            } else {
                                BoloSessionHolder.stateMachine.prepareBundleForSend()
                            }
                        }
                    },
                    onSelectMode = { BoloSessionHolder.prefs.setActiveMode(it) },
                    onSelectLanguage = { BoloSessionHolder.prefs.setOutputLanguage(it) },
                    onSelectTone = { BoloSessionHolder.prefs.setTone(it) },
                    onSelectTheme = { BoloSessionHolder.prefs.setThemeMode(it) },
                    onToggleDynamicColor = { BoloSessionHolder.prefs.setDynamicColor(it) },
                    onToggleHideFullscreen = { BoloSessionHolder.prefs.setHideInFullscreen(it) },
                    onPermissionRowClick = { rowIndex ->
                        when (rowIndex) {
                            0 -> runtimePermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            1 -> PermissionHelpers.openOverlaySettings(this)
                            2 -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                runtimePermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                            3 -> runtimePermLauncher.launch(Manifest.permission.BLUETOOTH_CONNECT)
                            4 -> PermissionHelpers.openBatteryAndAutoLaunchSettings(this)
                        }
                    },
                    onCheckUpdates = { BoloSessionHolder.updater.checkNow() },
                    onDownloadUpdate = { BoloSessionHolder.updater.downloadAndVerify() },
                    onInstallUpdate = { BoloSessionHolder.updater.installOrRequestPermission() },
                    onDismissNotices = { BoloSessionHolder.stateMachine.clearNotices() },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntentTab(intent)
    }

    private fun handleIntentTab(intent: Intent?) {
        if (intent != null && intent.hasExtra(EXTRA_INITIAL_TAB)) {
            initialTabState.intValue = intent.getIntExtra(EXTRA_INITIAL_TAB, TAB_HOME).coerceIn(0, 2)
        }
    }

    companion object {
        const val EXTRA_INITIAL_TAB = "extra_initial_tab"
        const val TAB_HOME = 0
        const val TAB_MODES = 1
        const val TAB_SETUP = 2
    }
}
