package com.shahidul.bolo.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.shahidul.bolo.MainActivity
import com.shahidul.bolo.R
import com.shahidul.bolo.data.BoloSettings
import com.shahidul.bolo.data.CustomModeSpec
import com.shahidul.bolo.data.DailyQuotaSnapshot
import com.shahidul.bolo.data.StoredApiKey
import com.shahidul.bolo.data.db.DictationHistoryEntity
import com.shahidul.bolo.data.db.PendingSessionEntity
import com.shahidul.bolo.data.db.VoiceSnippetEntity
import com.shahidul.bolo.session.DictationSessionState
import com.shahidul.bolo.ui.components.BoloModeCatalog
import com.shahidul.bolo.ui.components.BoloStudioEmblem
import com.shahidul.bolo.ui.components.BoloTone
import com.shahidul.bolo.ui.components.ManualModesStudio
import com.shahidul.bolo.ui.components.OutputLanguage
import com.shahidul.bolo.ui.components.RecordingFinishAction
import com.shahidul.bolo.ui.theme.BoloRadius
import com.shahidul.bolo.ui.theme.BoloSpacing
import com.shahidul.bolo.ui.theme.BoloStatusColors
import com.shahidul.bolo.ui.theme.BoloThemeMode
import com.shahidul.bolo.ui.theme.LocalBoloDarkTheme
import com.shahidul.bolo.updater.UpdateUiState

@Composable
fun BoloHomeScreen(
    selectedTab: Int,
    onSelectTab: (Int) -> Unit,
    settings: BoloSettings,
    session: DictationSessionState,
    permissions: Chunk1PermissionSnapshot,
    updateState: UpdateUiState,
    apiKeys: List<StoredApiKey>,
    testingKeyId: String?,
    keyTestResults: Map<String, Pair<Boolean, String>>,
    quota: DailyQuotaSnapshot,
    vocab: List<String>,
    customModes: List<CustomModeSpec>,
    historyEntries: List<DictationHistoryEntity>,
    recentHistory: List<DictationHistoryEntity>,
    pendingQueue: List<PendingSessionEntity>,
    snippets: List<VoiceSnippetEntity>,
    historySearchQuery: String,
    retryingSessionId: String?,
    reprocessingEntryId: Long?,
    overlayRunning: Boolean,
    onToggleOverlay: () -> Unit,
    onStartInAppRecording: () -> Unit,
    onEditClipboardInApp: () -> Unit,
    onRefineEntry: (String) -> Unit,
    onStopRecording: () -> Unit,
    onUndoSegment: () -> Unit,
    onDiscardSession: () -> Unit,
    onSendSegments: () -> Unit,
    onRerollLastResult: () -> Unit,
    onCopyText: (String) -> Unit,
    onShareText: (String) -> Unit,
    onSelectMode: (String) -> Unit,
    onCreateCustomMode: (label: String, instruction: String) -> Unit,
    onDeleteCustomMode: (id: String) -> Unit,
    onSelectLanguage: (OutputLanguage) -> Unit,
    onSelectTone: (BoloTone) -> Unit,
    onSelectTheme: (BoloThemeMode) -> Unit,
    onToggleDynamicColor: (Boolean) -> Unit,
    onToggleHideFullscreen: (Boolean) -> Unit,
    onPermissionRowClick: (Int) -> Unit,
    onOpenAppInfo: () -> Unit,
    onCheckUpdates: () -> Unit,
    onDownloadUpdate: () -> Unit,
    onInstallUpdate: () -> Unit,
    onAddApiKey: (label: String, key: String) -> Unit,
    onRemoveApiKey: (id: String) -> Unit,
    onMoveApiKey: (id: String, delta: Int) -> Unit,
    onTestApiKey: (StoredApiKey) -> Unit,
    onAddVocabTerms: (String) -> Unit,
    onRemoveVocabTerm: (String) -> Unit,
    onSaveModels: (stage1: String, stage2: String) -> Unit,
    onToggleInstantRaw: (Boolean) -> Unit,
    onToggleSpokenInstructions: (Boolean) -> Unit,
    onSelectRetentionDays: (Int) -> Unit,
    onSelectFinishAction: (RecordingFinishAction) -> Unit,
    onHistorySearchQueryChange: (String) -> Unit,
    onRetryQueuedSession: (String) -> Unit,
    onDiscardQueuedSession: (String) -> Unit,
    onToggleHistoryPin: (Long, Boolean) -> Unit,
    onDeleteHistoryEntry: (Long) -> Unit,
    onReprocessHistoryEntry: (DictationHistoryEntity, String, OutputLanguage, BoloTone) -> Unit,
    onAddSnippet: (String, String) -> Unit,
    onDeleteSnippet: (Long) -> Unit,
    onDismissNotices: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val isDark = LocalBoloDarkTheme.current
    var showOriginalSample by rememberSaveable { mutableStateOf(false) }

    val activeModeLabel = customModes.find { it.id == settings.activeModeId }?.label
        ?: BoloModeCatalog.all.find { it.id == settings.activeModeId }?.label
        ?: "Polish"
    val slabBg = if (isDark) scheme.surfaceContainer else scheme.surfaceContainerLowest

    val navItems = listOf(
        Triple(MainActivity.TAB_HOME, "Home", R.drawable.ic_ms_mic),
        Triple(MainActivity.TAB_HISTORY, "History", R.drawable.ic_ms_history),
        Triple(MainActivity.TAB_MODES, "Modes", R.drawable.ic_ms_tune),
        Triple(MainActivity.TAB_SETUP, "Setup", R.drawable.ic_ms_settings),
    )

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = scheme.background,
        bottomBar = {
            NavigationBar(containerColor = scheme.surfaceContainer) {
                navItems.forEach { (tabIdx, label, iconRes) ->
                    NavigationBarItem(
                        selected = selectedTab == tabIdx,
                        onClick = { onSelectTab(tabIdx) },
                        icon = {
                            if (tabIdx == MainActivity.TAB_HISTORY && pendingQueue.isNotEmpty()) {
                                BadgedBox(badge = { Badge { Text("${pendingQueue.size}") } }) {
                                    Icon(
                                        painter = painterResource(iconRes),
                                        contentDescription = label,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                            } else {
                                Icon(
                                    painter = painterResource(iconRes),
                                    contentDescription = label,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        },
                        label = { Text(label) },
                    )
                }
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            // Compact persistent app bar with clickable 1-tap Floating Orb pill
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = BoloSpacing.Large, vertical = BoloSpacing.Medium),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Surface(
                        modifier = Modifier.size(40.dp),
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFF14181B),
                        border = BorderStroke(
                            0.75.dp,
                            Color.White.copy(alpha = if (isDark) 0.16f else 0.08f),
                        ),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            BoloStudioEmblem(
                                barColor = Color(0xFFF7F6F2),
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                    Column {
                        Text(
                            text = "Bolo",
                            style = MaterialTheme.typography.headlineMedium,
                            color = scheme.onBackground,
                        )
                        Text(
                            text = "$activeModeLabel \u2022 ${settings.outputLanguage.fullLabel}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = scheme.onSurfaceVariant,
                        )
                    }
                }

                val badgeBg = if (overlayRunning) {
                    if (isDark) BoloStatusColors.SuccessContainerDark else BoloStatusColors.SuccessContainerLight
                } else {
                    scheme.surfaceContainerHigh
                }
                val badgeFg = if (overlayRunning) {
                    if (isDark) BoloStatusColors.SuccessDark else BoloStatusColors.SuccessLight
                } else {
                    scheme.onSurfaceVariant
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(BoloRadius.Pill),
                        color = badgeBg,
                        modifier = Modifier
                            .heightIn(min = 40.dp)
                            .clip(RoundedCornerShape(BoloRadius.Pill))
                            .clickable(onClick = onToggleOverlay),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(badgeFg),
                            )
                            Text(
                                text = if (overlayRunning) "Orb Active" else "Orb Off",
                                style = MaterialTheme.typography.labelSmall,
                                color = badgeFg,
                            )
                        }
                    }
                    // T16: History and Settings shortcuts in the minimal top bar.
                    IconButton(
                        onClick = { onSelectTab(MainActivity.TAB_HISTORY) },
                        modifier = Modifier.size(BoloSpacing.MinTouchTarget),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_ms_history),
                            contentDescription = "History",
                            tint = scheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    IconButton(
                        onClick = { onSelectTab(MainActivity.TAB_SETUP) },
                        modifier = Modifier.size(BoloSpacing.MinTouchTarget),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_ms_settings),
                            contentDescription = "Settings",
                            tint = scheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            }

            when (selectedTab) {
                MainActivity.TAB_HISTORY -> {
                    Box(modifier = Modifier.weight(1f)) {
                        HistoryTabContent(
                            slabBg = slabBg,
                            entries = historyEntries,
                            pendingQueue = pendingQueue,
                            searchQuery = historySearchQuery,
                            onSearchQueryChange = onHistorySearchQueryChange,
                            retentionDays = settings.retentionDays,
                            retryingSessionId = retryingSessionId,
                            reprocessingEntryId = reprocessingEntryId,
                            customModes = customModes,
                            activeModeId = settings.activeModeId,
                            activeLanguage = settings.outputLanguage,
                            activeTone = settings.tone,
                            onRetryQueuedSession = onRetryQueuedSession,
                            onDiscardQueuedSession = onDiscardQueuedSession,
                            onTogglePin = onToggleHistoryPin,
                            onDeleteEntry = onDeleteHistoryEntry,
                            onCopyText = onCopyText,
                            onShareText = onShareText,
                            onReprocessEntry = onReprocessHistoryEntry,
                            onStartDictating = { onSelectTab(MainActivity.TAB_HOME) },
                        )
                    }
                }

                else -> {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = BoloSpacing.Large),
                        verticalArrangement = Arrangement.spacedBy(BoloSpacing.Large),
                    ) {
                        when (selectedTab) {
                            MainActivity.TAB_HOME -> DictateTabContent(
                                slabBg = slabBg,
                                hasMicPerm = permissions.hasMic,
                                hasApiKey = apiKeys.isNotEmpty(),
                                session = session,
                                recentHistory = recentHistory,
                                pendingQueueCount = pendingQueue.size,
                                activeModeId = settings.activeModeId,
                                activeModeLabel = activeModeLabel,
                                outputLanguage = settings.outputLanguage,
                                onStartInAppRecording = onStartInAppRecording,
                                onEditClipboardInApp = onEditClipboardInApp,
                                onRefineEntry = onRefineEntry,
                                onOpenApiSetup = { onSelectTab(MainActivity.TAB_SETUP) },
                                onOpenHistory = { onSelectTab(MainActivity.TAB_HISTORY) },
                                onStopRecording = onStopRecording,
                                onUndoSegment = onUndoSegment,
                                onDiscardSession = onDiscardSession,
                                onSendSegments = onSendSegments,
                                onRerollLastResult = onRerollLastResult,
                                onCopyText = onCopyText,
                                onShareText = onShareText,
                                onSelectMode = onSelectMode,
                                onSelectLanguage = onSelectLanguage,
                                onDismissNotices = onDismissNotices,
                            )

                            MainActivity.TAB_MODES -> {
                                ManualModesStudio(
                                    selectedModeId = settings.activeModeId,
                                    outputLanguage = settings.outputLanguage,
                                    selectedTone = settings.tone,
                                    showOriginalTranscript = showOriginalSample,
                                    onSelectMode = onSelectMode,
                                    onSelectLanguage = onSelectLanguage,
                                    onSelectTone = onSelectTone,
                                    onToggleOriginal = { showOriginalSample = it },
                                    customModes = customModes,
                                    liveResult = session.lastResult,
                                    onCreateCustomMode = onCreateCustomMode,
                                    onDeleteCustomMode = onDeleteCustomMode,
                                    onCopyResult = onCopyText,
                                    onRerollResult = onRerollLastResult,
                                )
                                VoiceSnippetsSection(
                                    slabBg = slabBg,
                                    snippets = snippets,
                                    onAddSnippet = onAddSnippet,
                                    onDeleteSnippet = onDeleteSnippet,
                                )
                            }

                            else -> SetupTabContent(
                                slabBg = slabBg,
                                settings = settings,
                                permissions = permissions,
                                updateState = updateState,
                                apiKeys = apiKeys,
                                testingKeyId = testingKeyId,
                                keyTestResults = keyTestResults,
                                quota = quota,
                                vocab = vocab,
                                onPermissionRowClick = onPermissionRowClick,
                                onOpenAppInfo = onOpenAppInfo,
                                onSelectTheme = onSelectTheme,
                                onToggleDynamicColor = onToggleDynamicColor,
                                onToggleHideFullscreen = onToggleHideFullscreen,
                                onCheckUpdates = onCheckUpdates,
                                onDownloadUpdate = onDownloadUpdate,
                                onInstallUpdate = onInstallUpdate,
                                onAddApiKey = onAddApiKey,
                                onRemoveApiKey = onRemoveApiKey,
                                onMoveApiKey = onMoveApiKey,
                                onTestApiKey = onTestApiKey,
                                onAddVocabTerms = onAddVocabTerms,
                                onRemoveVocabTerm = onRemoveVocabTerm,
                                onSaveModels = onSaveModels,
                                onToggleInstantRaw = onToggleInstantRaw,
                                onToggleSpokenInstructions = onToggleSpokenInstructions,
                                onSelectRetentionDays = onSelectRetentionDays,
                                onSelectFinishAction = onSelectFinishAction,
                            )
                        }

                        Spacer(modifier = Modifier.height(BoloSpacing.XLarge))
                    }
                }
            }
        }
    }
}
