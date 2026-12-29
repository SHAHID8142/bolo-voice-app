package com.shahidul.bolo.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.shahidul.bolo.R
import com.shahidul.bolo.ai.Stage2Status
import com.shahidul.bolo.data.CustomModeSpec
import com.shahidul.bolo.data.db.DictationHistoryEntity
import com.shahidul.bolo.session.DictationSessionState
import com.shahidul.bolo.session.DictationStateMachine
import com.shahidul.bolo.ui.components.BoloTone
import com.shahidul.bolo.ui.components.OutputLanguage
import com.shahidul.bolo.ui.theme.BoloRadius
import com.shahidul.bolo.ui.theme.BoloSpacing
import com.shahidul.bolo.ui.theme.BoloStatusColors
import com.shahidul.bolo.ui.theme.LocalBoloDarkTheme
import java.util.Locale

/**
 * T16 Bolo Studio workspace:
 * - Priority 3-mode selector (`Everyday | Prompt | Compose`) + `More` modal sheet
 * - Scrollable chat-style dictation feed (Copy, Refine by Voice, Switch Mode, Final/Original)
 * - Thumb-zone bottom Mic dock (Refining banner + Recording bar only when active/buffered)
 */
@Composable
internal fun DictateTabContent(
    slabBg: Color,
    hasMicPerm: Boolean,
    hasApiKey: Boolean,
    session: DictationSessionState,
    recentHistory: List<DictationHistoryEntity>,
    pendingQueueCount: Int,
    customModes: List<CustomModeSpec>,
    activeModeId: String,
    activeModeLabel: String,
    outputLanguage: OutputLanguage,
    activeTone: BoloTone,
    reprocessingEntryId: Long?,
    onStartInAppRecording: () -> Unit,
    onEditClipboardInApp: () -> Unit,
    onCancelClipboardEdit: () -> Unit,
    onRefineEntry: (String) -> Unit,
    onReprocessHistoryEntry: (DictationHistoryEntity, String, OutputLanguage, BoloTone) -> Unit,
    onToggleHistoryPin: (Long, Boolean) -> Unit,
    onDeleteHistoryEntry: (Long) -> Unit,
    onOpenApiSetup: () -> Unit,
    onOpenHistory: () -> Unit,
    onStopRecording: () -> Unit,
    onUndoSegment: () -> Unit,
    onDiscardSession: () -> Unit,
    onSendSegments: () -> Unit,
    onRerollLastResult: () -> Unit,
    onCopyText: (String) -> Unit,
    onShareText: (String) -> Unit,
    onSelectMode: (String) -> Unit,
    onSelectLanguage: (OutputLanguage) -> Unit,
    onDismissNotices: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val isDark = LocalBoloDarkTheme.current
    var showMoreModes by remember { mutableStateOf(false) }
    var switchModeEntry by remember { mutableStateOf<DictationHistoryEntity?>(null) }

    val studioItems = remember(session.lastResult, recentHistory) {
        buildList {
            val live = session.lastResult
            val topHistory = recentHistory.firstOrNull()
            val liveAlreadyInHistory = live != null && topHistory != null &&
                topHistory.finalText == live.finalText &&
                topHistory.rawTranscript == live.rawTranscript
            if (live != null && !liveAlreadyInHistory) {
                val sec = String.format(Locale.US, "%.1fs", live.totalElapsedMs / 1000.0)
                add(
                    StudioCardModel(
                        key = "live_${live.hashCode()}",
                        rawTranscript = live.rawTranscript,
                        finalText = live.finalText,
                        modeLabel = live.modeLabel,
                        languageLabel = live.outputLanguage.shortLabel,
                        metaLabel = sec,
                        isFallback = live.stage2Status == Stage2Status.FALLBACK_STAGE1_ONLY,
                        isLiveSession = true,
                        historyEntity = null,
                    )
                )
            }
            recentHistory.take(10).forEach { entry ->
                val rel = formatRelativeTime(entry.createdAtMs)
                val dur = DictationStateMachine.formatDuration(entry.durationMs)
                add(
                    StudioCardModel(
                        key = "h_${entry.id}",
                        rawTranscript = entry.rawTranscript,
                        finalText = entry.finalText,
                        modeLabel = entry.modeLabel,
                        languageLabel = shortLanguageCode(entry.outputLanguage),
                        metaLabel = "$rel \u2022 $dur",
                        isFallback = entry.stage2Status == Stage2Status.FALLBACK_STAGE1_ONLY.name,
                        isLiveSession = false,
                        historyEntity = entry,
                    )
                )
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = BoloSpacing.Large),
    ) {
        if (!hasApiKey) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = BoloSpacing.Small),
                shape = RoundedCornerShape(BoloRadius.Inner),
                color = if (isDark) BoloStatusColors.WarnAmberContainerDark else BoloStatusColors.WarnAmberContainerLight,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    val accent = if (isDark) BoloStatusColors.WarnAmberDark else BoloStatusColors.WarnAmberLight
                    Text(
                        text = "Add a Gemini API key in Setup to start.",
                        style = MaterialTheme.typography.labelMedium,
                        color = accent,
                        modifier = Modifier.weight(1f).padding(end = 8.dp),
                    )
                    Button(
                        onClick = onOpenApiSetup,
                        shape = RoundedCornerShape(BoloRadius.Pill),
                        modifier = Modifier.heightIn(min = 40.dp),
                    ) { Text("Setup") }
                }
            }
        } else if (pendingQueueCount > 0) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = BoloSpacing.Small),
                shape = RoundedCornerShape(BoloRadius.Inner),
                color = if (isDark) BoloStatusColors.WarnAmberContainerDark else BoloStatusColors.WarnAmberContainerLight,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    val accent = if (isDark) BoloStatusColors.WarnAmberDark else BoloStatusColors.WarnAmberLight
                    Text(
                        text = "$pendingQueueCount offline item(s) waiting to send",
                        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                        color = accent,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(
                        onClick = onOpenHistory,
                        modifier = Modifier.heightIn(min = 40.dp),
                    ) { Text("Queue") }
                }
            }
        }

        val banner = session.errorNotice ?: session.statusNotice
        if (!banner.isNullOrBlank()) {
            val isErr = session.errorNotice != null
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = BoloSpacing.Small),
                shape = RoundedCornerShape(BoloRadius.Inner),
                color = if (isErr) scheme.errorContainer else scheme.surfaceContainerHigh,
            ) {
                Row(
                    modifier = Modifier.padding(start = 12.dp, top = 4.dp, bottom = 4.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = banner,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isErr) scheme.onErrorContainer else scheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(
                        onClick = onDismissNotices,
                        modifier = Modifier.size(BoloSpacing.MinTouchTarget),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_ms_close),
                            contentDescription = "Dismiss",
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }

        StudioModeSelectorBar(
            slabBg = slabBg,
            activeModeId = activeModeId,
            activeModeLabel = activeModeLabel,
            outputLanguage = outputLanguage,
            onSelectMode = onSelectMode,
            onSelectLanguage = onSelectLanguage,
            onOpenMoreModes = { showMoreModes = true },
        )

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(BoloSpacing.Medium),
            contentPadding = PaddingValues(top = BoloSpacing.Medium, bottom = BoloSpacing.Small),
        ) {
            if (studioItems.isEmpty()) {
                item(key = "studio_empty") {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(BoloRadius.SlabOuter),
                        color = slabBg,
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            verticalArrangement = Arrangement.spacedBy(BoloSpacing.Small),
                        ) {
                            Text(
                                text = "Ready when you speak",
                                style = MaterialTheme.typography.titleMedium,
                                color = scheme.onSurface,
                            )
                            Text(
                                text = "Tap Speak below for Bangla or English dictation, or use the Floating Orb inside WhatsApp, Telegram, or docs.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = scheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            } else {
                items(studioItems, key = { it.key }) { card ->
                    StudioFeedCard(
                        slabBg = slabBg,
                        item = card,
                        onCopy = onCopyText,
                        onRefine = onRefineEntry,
                        onSwitchMode = { entity -> switchModeEntry = entity },
                        onRerollLive = onRerollLastResult,
                        onShare = onShareText,
                    )
                }
                item(key = "studio_history_link") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        TextButton(
                            onClick = onOpenHistory,
                            modifier = Modifier.heightIn(min = BoloSpacing.MinTouchTarget),
                        ) {
                            Text("Search all history")
                        }
                    }
                }
            }
        }

        StudioBottomDock(
            slabBg = slabBg,
            hasMicPerm = hasMicPerm,
            session = session,
            activeModeId = activeModeId,
            activeModeLabel = activeModeLabel,
            outputLanguage = outputLanguage,
            onStartInAppRecording = onStartInAppRecording,
            onEditClipboardInApp = onEditClipboardInApp,
            onCancelClipboardEdit = onCancelClipboardEdit,
            onStopRecording = onStopRecording,
            onUndoSegment = onUndoSegment,
            onDiscardSession = onDiscardSession,
            onSendSegments = onSendSegments,
        )
    }

    if (showMoreModes) {
        MoreModesBottomSheet(
            activeModeId = activeModeId,
            customModes = customModes,
            onSelectMode = onSelectMode,
            onDismiss = { showMoreModes = false },
        )
    }

    switchModeEntry?.let { entry ->
        HistoryDetailSheet(
            entry = entry,
            customModes = customModes,
            defaultLanguage = outputLanguage,
            defaultTone = activeTone,
            isReprocessing = reprocessingEntryId == entry.id,
            onDismiss = { switchModeEntry = null },
            onCopy = onCopyText,
            onShare = onShareText,
            onTogglePin = { onToggleHistoryPin(entry.id, !entry.isPinned) },
            onDelete = {
                switchModeEntry = null
                onDeleteHistoryEntry(entry.id)
            },
            onReprocess = { modeId, lang, tone ->
                onReprocessHistoryEntry(entry, modeId, lang, tone)
                switchModeEntry = null
            },
        )
    }
}
