package com.shahidul.bolo

import android.Manifest
import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.widget.Toast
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
import com.shahidul.bolo.ai.GeminiCallResult
import com.shahidul.bolo.ai.PipelineOutcome
import com.shahidul.bolo.overlay.MicRecordingService
import com.shahidul.bolo.overlay.OverlayKeepAliveService
import com.shahidul.bolo.session.BoloSessionHolder
import com.shahidul.bolo.ui.home.BoloHomeScreen
import com.shahidul.bolo.ui.home.PermissionHelpers
import com.shahidul.bolo.ui.theme.BoloTheme
import com.shahidul.bolo.ui.theme.BoloThemeMode
import com.shahidul.bolo.worker.OfflineQueueRetryWorker
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val initialTabState = mutableIntStateOf(TAB_HOME)
    private val initialTabNonce = mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        BoloSessionHolder.init(this)
        handleIntentTab(intent)

        setContent {
            val settings by BoloSessionHolder.prefs.settings.collectAsState()
            val session by BoloSessionHolder.stateMachine.state.collectAsState()
            val updateState by BoloSessionHolder.updater.state.collectAsState()
            val apiKeys by BoloSessionHolder.keyVault.keys.collectAsState()
            val quota by BoloSessionHolder.quotaStore.snapshot.collectAsState()
            val vocab by BoloSessionHolder.vocabModesStore.vocab.collectAsState()
            val customModes by BoloSessionHolder.vocabModesStore.customModes.collectAsState()
            val overlayRunning by BoloSessionHolder.overlayRunning.collectAsState()
            val scope = rememberCoroutineScope()

            var historySearchQuery by rememberSaveable { mutableStateOf("") }
            val historyFlow = remember(historySearchQuery) {
                BoloSessionHolder.historyRepo.searchHistory(historySearchQuery)
            }
            val historyEntries by historyFlow.collectAsState(initial = emptyList())
            val recentHistoryFlow = remember { BoloSessionHolder.historyRepo.observeRecentHistory(10) }
            val recentHistory by recentHistoryFlow.collectAsState(initial = emptyList())
            val pendingQueueFlow = remember { BoloSessionHolder.historyRepo.observePendingQueue() }
            val pendingQueue by pendingQueueFlow.collectAsState(initial = emptyList())
            val snippetsFlow = remember { BoloSessionHolder.historyRepo.observeSnippets() }
            val snippets by snippetsFlow.collectAsState(initial = emptyList())

            var testingKeyId by remember { mutableStateOf<String?>(null) }
            var keyTestResults by remember { mutableStateOf<Map<String, Pair<Boolean, String>>>(emptyMap()) }
            var retryingSessionId by remember { mutableStateOf<String?>(null) }
            var reprocessingEntryId by remember { mutableStateOf<Long?>(null) }

            var selectedTab by rememberSaveable { mutableIntStateOf(initialTabState.intValue) }
            LaunchedEffect(initialTabNonce.intValue) {
                if (initialTabNonce.intValue > 0) selectedTab = initialTabState.intValue
            }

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
                    apiKeys = apiKeys,
                    testingKeyId = testingKeyId,
                    keyTestResults = keyTestResults,
                    quota = quota,
                    vocab = vocab,
                    customModes = customModes,
                    historyEntries = historyEntries,
                    recentHistory = recentHistory,
                    pendingQueue = pendingQueue,
                    snippets = snippets,
                    historySearchQuery = historySearchQuery,
                    retryingSessionId = retryingSessionId,
                    reprocessingEntryId = reprocessingEntryId,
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
                    onEditClipboardInApp = {
                        val clip = BoloSessionHolder.pipeline.readClipboardText()
                        if (clip.isNullOrBlank()) {
                            Toast.makeText(this, "Clipboard is empty — copy text first.", Toast.LENGTH_SHORT).show()
                        } else if (!permissions.hasMic) {
                            runtimePermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        } else {
                            scope.launch {
                                BoloSessionHolder.stateMachine.armClipboardEdit(clip)
                                MicRecordingService.startRecording(this@MainActivity, locked = true, quickMode = false)
                            }
                        }
                    },
                    onCancelClipboardEdit = {
                        scope.launch { BoloSessionHolder.stateMachine.clearClipboardEdit() }
                    },
                    // T16: Refine by Voice — use a history card's text as the Edit Clipboard context.
                    onRefineEntry = { entryText ->
                        if (!permissions.hasMic) {
                            runtimePermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        } else {
                            scope.launch {
                                BoloSessionHolder.stateMachine.armClipboardEdit(entryText)
                                MicRecordingService.startRecording(this@MainActivity, locked = true, quickMode = false)
                            }
                        }
                    },
                    onStopRecording = { MicRecordingService.stopAndSave(this) },
                    onUndoSegment = { scope.launch { BoloSessionHolder.stateMachine.undoLastSegment() } },
                    onDiscardSession = { scope.launch { BoloSessionHolder.stateMachine.discardSession() } },
                    onSendSegments = {
                        if (session.isRecording) {
                            MicRecordingService.stopAndSave(this@MainActivity)
                        } else {
                            // T02: process-wide SupervisorJob + FGS keep-alive, never the composable scope.
                            BoloSessionHolder.launchSend(settings)
                        }
                    },
                    onRerollLastResult = {
                        scope.launch { BoloSessionHolder.rerollLastSession(settings) }
                    },
                    onCopyText = { text ->
                        BoloSessionHolder.pipeline.copyToClipboard(text)
                        Toast.makeText(this, "Copied to clipboard.", Toast.LENGTH_SHORT).show()
                    },
                    onShareText = { text ->
                        val sendIntent = Intent(Intent.ACTION_SEND)
                            .setType("text/plain")
                            .putExtra(Intent.EXTRA_TEXT, text)
                        startActivity(Intent.createChooser(sendIntent, "Share Bolo text"))
                    },
                    onSelectMode = { BoloSessionHolder.prefs.setActiveMode(it) },
                    onCreateCustomMode = { label, instr ->
                        val created = BoloSessionHolder.vocabModesStore.addOrUpdateCustomMode(label, instr)
                        if (created != null) {
                            BoloSessionHolder.prefs.setActiveMode(created.id)
                            Toast.makeText(this, "Saved mode '${created.label}'.", Toast.LENGTH_SHORT).show()
                        }
                    },
                    onDeleteCustomMode = { id ->
                        BoloSessionHolder.vocabModesStore.deleteCustomMode(id)
                        if (settings.activeModeId == id) BoloSessionHolder.prefs.setActiveMode("polish")
                    },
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
                    onOpenAppInfo = { PermissionHelpers.openAppInfo(this) },
                    onCheckUpdates = { BoloSessionHolder.updater.checkNow() },
                    onDownloadUpdate = { BoloSessionHolder.updater.downloadAndVerify() },
                    onInstallUpdate = { BoloSessionHolder.updater.installOrRequestPermission() },
                    onAddApiKey = { label, key ->
                        scope.launch {
                            if (BoloSessionHolder.keyVault.addKey(label, key)) {
                                Toast.makeText(this@MainActivity, "Key encrypted and saved.", Toast.LENGTH_SHORT).show()
                            }
                        }
                    },
                    onRemoveApiKey = { id -> scope.launch { BoloSessionHolder.keyVault.removeKey(id) } },
                    onMoveApiKey = { id, delta -> scope.launch { BoloSessionHolder.keyVault.moveKey(id, delta) } },
                    onTestApiKey = { stored ->
                        if (testingKeyId == null) {
                            testingKeyId = stored.id
                            scope.launch {
                                val res = BoloSessionHolder.geminiClient.testApiKey(stored.apiKey, settings.stage2Model)
                                val pair = when (res) {
                                    is GeminiCallResult.Success -> true to "Connected in ${res.elapsedMs}ms (${settings.stage2Model})"
                                    is GeminiCallResult.QuotaOrAuthFailure -> false to res.message
                                    is GeminiCallResult.BadRequest -> false to res.message
                                    is GeminiCallResult.ServerFailure -> false to res.message
                                    is GeminiCallResult.NetworkFailure -> false to res.message
                                }
                                keyTestResults = keyTestResults + (stored.id to pair)
                                testingKeyId = null
                            }
                        }
                    },
                    onAddVocabTerms = { terms ->
                        val added = BoloSessionHolder.vocabModesStore.addVocabTerms(terms)
                        if (added > 0) Toast.makeText(this, "Added $added term(s).", Toast.LENGTH_SHORT).show()
                    },
                    onRemoveVocabTerm = { term -> BoloSessionHolder.vocabModesStore.removeVocabTerm(term) },
                    onSaveModels = { s1, s2 ->
                        BoloSessionHolder.prefs.setStage1Model(s1)
                        BoloSessionHolder.prefs.setStage2Model(s2)
                        Toast.makeText(this, "Saved AI model IDs.", Toast.LENGTH_SHORT).show()
                    },
                    onToggleInstantRaw = { BoloSessionHolder.prefs.setInstantRawOneStep(it) },
                    onToggleSpokenInstructions = { BoloSessionHolder.prefs.setSpokenInstructionEnabled(it) },
                    onSelectRetentionDays = { days ->
                        BoloSessionHolder.prefs.setRetentionDays(days)
                        scope.launch { BoloSessionHolder.historyRepo.pruneExpired(days) }
                    },
                    onSelectFinishAction = { BoloSessionHolder.prefs.setFinishAction(it) },
                    onHistorySearchQueryChange = { historySearchQuery = it },
                    onRetryQueuedSession = { sessionId ->
                        if (retryingSessionId == null) {
                            retryingSessionId = sessionId
                            scope.launch {
                                val ok = OfflineQueueRetryWorker.processQueuedSession(sessionId)
                                retryingSessionId = null
                                Toast.makeText(
                                    this@MainActivity,
                                    if (ok) "Queued dictation delivered & copied." else "Still unable to send — saved safely.",
                                    Toast.LENGTH_SHORT,
                                ).show()
                            }
                        }
                    },
                    onRetryAllQueued = {
                        if (retryingSessionId == null && pendingQueue.isNotEmpty()) {
                            scope.launch {
                                var sentCount = 0
                                val snapshot = pendingQueue.toList()
                                for (item in snapshot) {
                                    retryingSessionId = item.sessionId
                                    if (OfflineQueueRetryWorker.processQueuedSession(item.sessionId)) {
                                        sentCount++
                                    }
                                }
                                retryingSessionId = null
                                val msg = if (sentCount == snapshot.size) {
                                    "Delivered all $sentCount queued item(s)."
                                } else {
                                    "Delivered $sentCount/${snapshot.size}; remaining items stay queued."
                                }
                                Toast.makeText(this@MainActivity, msg, Toast.LENGTH_SHORT).show()
                            }
                        }
                    },
                    onDiscardQueuedSession = { sessionId ->
                        scope.launch {
                            BoloSessionHolder.historyRepo.removeQueuedSession(sessionId)
                            BoloSessionHolder.diskStore.deleteOutboxSession(sessionId)
                            Toast.makeText(this@MainActivity, "Discarded queued recording.", Toast.LENGTH_SHORT).show()
                        }
                    },
                    onToggleHistoryPin = { id, pinned ->
                        scope.launch { BoloSessionHolder.historyRepo.setPinned(id, pinned) }
                    },
                    onDeleteHistoryEntry = { id ->
                        scope.launch { BoloSessionHolder.historyRepo.deleteHistoryEntry(id) }
                    },
                    onReprocessHistoryEntry = { entry, modeId, lang, tone ->
                        if (reprocessingEntryId == null) {
                            reprocessingEntryId = entry.id
                            scope.launch {
                                val out = BoloSessionHolder.reprocessHistoryEntry(entry, modeId, lang, tone)
                                reprocessingEntryId = null
                                val msg = when (out) {
                                    is PipelineOutcome.Delivered -> "Re-processed (${out.result.modeLabel}) & copied."
                                    is PipelineOutcome.FailedRetryable -> out.message
                                }
                                Toast.makeText(this@MainActivity, msg, Toast.LENGTH_SHORT).show()
                            }
                        }
                    },
                    onAddSnippet = { trigger, expansion ->
                        scope.launch {
                            if (BoloSessionHolder.historyRepo.addSnippet(trigger, expansion) != null) {
                                Toast.makeText(this@MainActivity, "Saved voice snippet.", Toast.LENGTH_SHORT).show()
                            }
                        }
                    },
                    onDeleteSnippet = { id ->
                        scope.launch { BoloSessionHolder.historyRepo.deleteSnippet(id) }
                    },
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
            initialTabState.intValue = intent.getIntExtra(EXTRA_INITIAL_TAB, TAB_HOME).coerceIn(0, 3)
            initialTabNonce.intValue += 1
        }
    }

    companion object {
        const val EXTRA_INITIAL_TAB = "extra_initial_tab"
        const val TAB_HOME = 0
        const val TAB_HISTORY = 1
        const val TAB_MODES = 2
        const val TAB_SETUP = 3
    }
}
