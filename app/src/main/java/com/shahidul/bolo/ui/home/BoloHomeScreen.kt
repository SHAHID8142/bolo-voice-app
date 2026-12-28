package com.shahidul.bolo.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.unit.dp
import com.shahidul.bolo.data.BoloSettings
import com.shahidul.bolo.data.CustomModeSpec
import com.shahidul.bolo.data.DailyQuotaSnapshot
import com.shahidul.bolo.data.StoredApiKey
import com.shahidul.bolo.session.DictationSessionState
import com.shahidul.bolo.ui.components.BoloModeCatalog
import com.shahidul.bolo.ui.components.BoloStudioEmblem
import com.shahidul.bolo.ui.components.BoloTone
import com.shahidul.bolo.ui.components.ConnectedSegmentedPill
import com.shahidul.bolo.ui.components.ManualModesStudio
import com.shahidul.bolo.ui.components.OutputLanguage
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
    overlayRunning: Boolean,
    onToggleOverlay: () -> Unit,
    onStartInAppRecording: () -> Unit,
    onEditClipboardInApp: () -> Unit,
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
    onOpenAccessibilitySettings: () -> Unit,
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
    onDismissNotices: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val isDark = LocalBoloDarkTheme.current
    var showOriginalSample by rememberSaveable { mutableStateOf(false) }

    val activeModeLabel = customModes.find { it.id == settings.activeModeId }?.label
        ?: BoloModeCatalog.all.find { it.id == settings.activeModeId }?.label
        ?: "Polish"
    val slabBg = if (isDark) scheme.surfaceContainer else scheme.surfaceContainerLowest

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = scheme.background,
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = BoloSpacing.Large, vertical = BoloSpacing.Medium),
            verticalArrangement = Arrangement.spacedBy(BoloSpacing.Large),
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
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
                Surface(
                    shape = RoundedCornerShape(BoloRadius.Pill),
                    color = badgeBg,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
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
            }

            ConnectedSegmentedPill(
                items = listOf("Dictate", "Modes", "Setup"),
                selectedIndex = selectedTab.coerceIn(0, 2),
                onSelect = onSelectTab,
                usePrimaryActive = true,
                modifier = Modifier.fillMaxWidth(),
            )

            when (selectedTab) {
                0 -> DictateTabContent(
                    slabBg = slabBg,
                    overlayRunning = overlayRunning,
                    hasOverlayPerm = permissions.hasOverlay,
                    hasMicPerm = permissions.hasMic,
                    hasApiKey = apiKeys.isNotEmpty(),
                    session = session,
                    activeModeId = settings.activeModeId,
                    activeModeLabel = activeModeLabel,
                    outputLanguage = settings.outputLanguage,
                    onToggleOverlay = onToggleOverlay,
                    onStartInAppRecording = onStartInAppRecording,
                    onEditClipboardInApp = onEditClipboardInApp,
                    onOpenApiSetup = { onSelectTab(2) },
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

                1 -> ManualModesStudio(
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
                    onOpenAccessibilitySettings = onOpenAccessibilitySettings,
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
                )
            }

            Spacer(modifier = Modifier.height(BoloSpacing.XLarge))
        }
    }
}
