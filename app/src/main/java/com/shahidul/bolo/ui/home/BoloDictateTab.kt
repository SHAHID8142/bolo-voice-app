package com.shahidul.bolo.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.shahidul.bolo.R
import com.shahidul.bolo.data.db.DictationHistoryEntity
import com.shahidul.bolo.session.DictationPhase
import com.shahidul.bolo.session.DictationSessionState
import com.shahidul.bolo.session.DictationStateMachine
import com.shahidul.bolo.ui.components.BoloModeCatalog
import com.shahidul.bolo.ui.components.ConnectedSegmentedPill
import com.shahidul.bolo.ui.components.OutputLanguage
import com.shahidul.bolo.ui.components.RecordingControlBar
import com.shahidul.bolo.ui.components.expressiveSlabShape
import com.shahidul.bolo.ui.theme.BoloRadius
import com.shahidul.bolo.ui.theme.BoloSpacing
import com.shahidul.bolo.ui.theme.BoloStatusColors
import com.shahidul.bolo.ui.theme.BoloTranscriptStyle
import com.shahidul.bolo.ui.theme.LocalBoloDarkTheme

/**
 * Focused Home Studio (D-19):
 * 1. Missing-key prompt (only when unconfigured) or queued-offline notice
 * 2. Unified Studio Record / Active Recording Control slot (zero overlay overlap inside Bolo)
 * 3. Compact Mode + Output Language preset strip
 * 4. Latest Dictation Result card (Final / Original, Copy, Share, Re-roll)
 * 5. Recent History preview (top 3 saved entries + shortcut to History Search)
 */
@Composable
internal fun DictateTabContent(
    slabBg: Color,
    hasMicPerm: Boolean,
    hasApiKey: Boolean,
    session: DictationSessionState,
    recentHistory: List<DictationHistoryEntity>,
    pendingQueueCount: Int,
    activeModeId: String,
    activeModeLabel: String,
    outputLanguage: OutputLanguage,
    onStartInAppRecording: () -> Unit,
    onEditClipboardInApp: () -> Unit,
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
    onRefineEntry: (String) -> Unit = {},
) {
    val scheme = MaterialTheme.colorScheme
    val isDark = LocalBoloDarkTheme.current

    if (!hasApiKey) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(BoloRadius.SlabOuter),
            color = scheme.secondaryContainer,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                    Text(
                        text = "Add Gemini API key",
                        style = MaterialTheme.typography.titleMedium,
                        color = scheme.onSecondaryContainer,
                    )
                    Text(
                        text = "Required for Bangla/English transcription. Stored Tink-encrypted on device.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = scheme.onSecondaryContainer.copy(alpha = 0.85f),
                    )
                }
                Button(
                    onClick = onOpenApiSetup,
                    shape = RoundedCornerShape(BoloRadius.Pill),
                    modifier = Modifier.heightIn(min = BoloSpacing.MinTouchTarget),
                ) {
                    Text("Setup")
                }
            }
        }
    }

    if (pendingQueueCount > 0) {
        val warnBg = if (isDark) BoloStatusColors.WarnAmberContainerDark else BoloStatusColors.WarnAmberContainerLight
        val warnFg = if (isDark) BoloStatusColors.WarnAmberDark else BoloStatusColors.WarnAmberLight
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(BoloRadius.SlabOuter),
            color = warnBg,
            onClick = onOpenHistory,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "$pendingQueueCount offline dictation(s) queued",
                        style = MaterialTheme.typography.titleMedium,
                        color = warnFg,
                    )
                    Text(
                        text = "Saved safely on phone. Tap to view or retry in History.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = scheme.onSurface,
                    )
                }
                Text(
                    text = "View",
                    style = MaterialTheme.typography.labelLarge,
                    color = warnFg,
                )
            }
        }
    }

    // Unified Studio Recording Card (idle OR active in-place control bar)
    val hasActiveCapture = session.isRecording ||
        session.segmentCount > 0 ||
        session.phase == DictationPhase.PREPARING_SEND

    if (hasActiveCapture) {
        RecordingControlBar(
            timerText = DictationStateMachine.formatDuration(session.totalDurationMs),
            segmentCount = session.segmentCount,
            activeModeLabel = activeModeLabel,
            outputLanguage = outputLanguage,
            isSending = session.phase == DictationPhase.PREPARING_SEND,
            isLimitWarning = session.isWarningActive,
            isRecording = session.isRecording,
            liveWaveBars = session.liveWaveBars,
            onUndo = onUndoSegment,
            onStop = if (session.isRecording) onStopRecording else onDiscardSession,
            onSend = onSendSegments,
        )
    } else {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(BoloRadius.SheetLarge),
            color = slabBg,
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(BoloSpacing.Medium),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Voice Studio",
                        style = MaterialTheme.typography.titleLarge,
                        color = scheme.onSurface,
                    )
                    Text(
                        text = if (!hasMicPerm) {
                            "Allow Microphone access to speak directly in Bolo."
                        } else {
                            "Speak in Bangla, English, or Banglish \u2022 16\u00A0kHz crash-safe segments"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = scheme.onSurfaceVariant,
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(BoloSpacing.Small),
                ) {
                    Button(
                        onClick = onStartInAppRecording,
                        shape = RoundedCornerShape(BoloRadius.Pill),
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 52.dp),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_ms_mic),
                            contentDescription = null,
                            modifier = Modifier
                                .padding(end = 8.dp)
                                .size(20.dp),
                        )
                        Text(
                            text = if (hasMicPerm) "Tap to Speak" else "Allow Mic",
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }

                    OutlinedButton(
                        onClick = onEditClipboardInApp,
                        shape = RoundedCornerShape(BoloRadius.Pill),
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        modifier = Modifier.heightIn(min = 52.dp),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_ms_content_paste),
                            contentDescription = null,
                            modifier = Modifier
                                .padding(end = 6.dp)
                                .size(18.dp),
                        )
                        Text("Edit Clip", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }

    // Inline error / status notice right below active studio
    session.errorNotice?.let { err ->
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(BoloRadius.Inner),
            color = scheme.errorContainer,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = err,
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onErrorContainer,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onDismissNotices) {
                    Icon(
                        painter = painterResource(R.drawable.ic_ms_close),
                        contentDescription = "Dismiss error",
                        tint = scheme.onErrorContainer,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }

    session.statusNotice?.let { note ->
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(BoloRadius.Inner),
            color = scheme.surfaceContainerHigh,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = note,
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                if (session.isStaleSession && session.segmentCount > 0) {
                    OutlinedButton(
                        onClick = onDiscardSession,
                        shape = RoundedCornerShape(BoloRadius.Pill),
                    ) {
                        Text("Discard")
                    }
                } else {
                    IconButton(onClick = onDismissNotices) {
                        Icon(
                            painter = painterResource(R.drawable.ic_ms_close),
                            contentDescription = "Dismiss notice",
                            tint = scheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
    }

    // Compact Quick Preset Strip (Mode + Output Language)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(BoloRadius.SlabOuter),
        color = slabBg,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(BoloSpacing.Small),
        ) {
            Text(
                text = "Quick dictation preset",
                style = MaterialTheme.typography.labelMedium,
                color = scheme.onSurfaceVariant,
            )
            val pinnedModes = BoloModeCatalog.pinnedDefaults
            val pinnedIdx = pinnedModes.indexOfFirst { it.id == activeModeId }
            ConnectedSegmentedPill(
                items = pinnedModes.map { it.label },
                selectedIndex = pinnedIdx,
                onSelect = { onSelectMode(pinnedModes[it].id) },
                usePrimaryActive = true,
                compact = true,
                modifier = Modifier.fillMaxWidth(),
            )
            // T16: every extra mode stays reachable under a compact More trigger.
            var showMoreModes by remember { mutableStateOf(false) }
            val extras = BoloModeCatalog.extraModes
            val extraSelected = extras.firstOrNull { it.id == activeModeId }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = extraSelected?.let { "More: ${it.label}" } ?: "More modes",
                    style = MaterialTheme.typography.labelSmall,
                    color = scheme.onSurfaceVariant,
                )
                TextButton(
                    onClick = { showMoreModes = !showMoreModes },
                    modifier = Modifier.heightIn(min = BoloSpacing.MinTouchTarget),
                ) {
                    Text(if (showMoreModes) "Hide" else "More")
                }
            }
            if (showMoreModes) {
                Column(verticalArrangement = Arrangement.spacedBy(BoloSpacing.Small)) {
                    extras.chunked(3).forEach { rowModes ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(BoloSpacing.Small),
                        ) {
                            rowModes.forEach { mode ->
                                val selected = mode.id == activeModeId
                                Surface(
                                    onClick = {
                                        onSelectMode(mode.id)
                                        showMoreModes = false
                                    },
                                    shape = RoundedCornerShape(BoloRadius.Pill),
                                    color = if (selected) scheme.primary else scheme.surfaceContainerHigh,
                                    modifier = Modifier.weight(1f).heightIn(min = BoloSpacing.MinTouchTarget),
                                ) {
                                    Text(
                                        text = mode.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) scheme.onPrimary else scheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
            ConnectedSegmentedPill(
                items = OutputLanguage.entries.map { it.fullLabel },
                selectedIndex = OutputLanguage.entries.indexOf(outputLanguage),
                onSelect = { onSelectLanguage(OutputLanguage.entries[it]) },
                compact = true,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }

    // Latest live Promito Bangla / Translated Dictation Result Card (D-14)
    session.lastResult?.let { latest ->
        DictationResultCard(
            result = latest,
            isRerolling = session.isRerolling,
            onCopy = onCopyText,
            onShare = onShareText,
            onReroll = onRerollLastResult,
        )
    }

    // Recent History preview + direct Search shortcut
    Column(verticalArrangement = Arrangement.spacedBy(BoloSpacing.Small)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "Recent history",
                style = MaterialTheme.typography.labelMedium,
                color = scheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp),
            )
            TextButton(onClick = onOpenHistory) {
                Text("Search & History")
            }
        }

        if (recentHistory.isEmpty()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(BoloRadius.SlabOuter),
                color = slabBg,
            ) {
                Text(
                    text = "Saved locally on this phone (Room SQLite \u2022 30+ days \u2022 Zero cloud backup).",
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onSurfaceVariant,
                    modifier = Modifier.padding(16.dp),
                )
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(BoloSpacing.SlabGap)) {
                recentHistory.forEachIndexed { idx, entry ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = expressiveSlabShape(idx, recentHistory.size),
                        color = slabBg,
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(BoloSpacing.Small),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${entry.modeLabel} \u2022 ${entry.outputLanguage}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = scheme.onSurfaceVariant,
                                )
                                Text(
                                    text = entry.finalText,
                                    style = BoloTranscriptStyle,
                                    color = scheme.onSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            // T16: compact per-card actions - Copy + Refine by Voice.
                            IconButton(
                                onClick = { onCopyText(entry.finalText) },
                                modifier = Modifier.size(BoloSpacing.MinTouchTarget),
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_ms_content_copy),
                                    contentDescription = "Copy entry",
                                    tint = scheme.primary,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            IconButton(
                                onClick = { onRefineEntry(entry.finalText) },
                                modifier = Modifier.size(BoloSpacing.MinTouchTarget),
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_ms_tune),
                                    contentDescription = "Refine by voice",
                                    tint = scheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
