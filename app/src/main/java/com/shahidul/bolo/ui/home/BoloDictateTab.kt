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
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.shahidul.bolo.R
import com.shahidul.bolo.session.DictationPhase
import com.shahidul.bolo.session.DictationSessionState
import com.shahidul.bolo.session.DictationStateMachine
import com.shahidul.bolo.ui.components.BoloModeCatalog
import com.shahidul.bolo.ui.components.ConnectedSegmentedPill
import com.shahidul.bolo.ui.components.OutputLanguage
import com.shahidul.bolo.ui.components.RecordingControlBar
import com.shahidul.bolo.ui.theme.BoloRadius
import com.shahidul.bolo.ui.theme.BoloSpacing

@Composable
internal fun DictateTabContent(
    slabBg: Color,
    overlayRunning: Boolean,
    hasOverlayPerm: Boolean,
    hasMicPerm: Boolean,
    hasApiKey: Boolean,
    session: DictationSessionState,
    activeModeId: String,
    activeModeLabel: String,
    outputLanguage: OutputLanguage,
    onToggleOverlay: () -> Unit,
    onStartInAppRecording: () -> Unit,
    onEditClipboardInApp: () -> Unit,
    onOpenApiSetup: () -> Unit,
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
                        text = "Encrypted on device with Tink + Keystore. Needed to transcribe & polish.",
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

    // Hero Floating Voice Orb control surface
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(BoloRadius.SheetLarge),
        color = slabBg,
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(BoloSpacing.Large),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Floating Voice Orb",
                    style = MaterialTheme.typography.titleLarge,
                    color = scheme.onSurface,
                )
                Text(
                    text = if (overlayRunning) {
                        "Tap for Quick Ball. Hold to record a segment. Slide up to lock, slide inward to cancel."
                    } else if (!hasOverlayPerm) {
                        "Allow Display over other apps to float Bolo over WhatsApp and dev tools, or record directly below."
                    } else {
                        "Turn on the floating orb to dictate over any app on your phone."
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
                    onClick = onToggleOverlay,
                    shape = RoundedCornerShape(BoloRadius.Pill),
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (overlayRunning) scheme.secondaryContainer else scheme.primary,
                        contentColor = if (overlayRunning) scheme.onSecondaryContainer else scheme.onPrimary,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = BoloSpacing.MinTouchTarget),
                ) {
                    Icon(
                        painter = painterResource(
                            if (overlayRunning) R.drawable.ic_ms_visibility_off else R.drawable.ic_ms_layers
                        ),
                        contentDescription = null,
                        modifier = Modifier
                            .padding(end = 8.dp)
                            .size(18.dp),
                    )
                    Text(
                        text = if (overlayRunning) "Stop Orb" else "Enable Floating Orb",
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }
    }

    // In-app accessible fallback / hands-free recording card (works even if overlay permission declined)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(BoloRadius.SlabOuter),
        color = slabBg,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = if (session.isRecording) "Recording (${session.activeMicSource})" else "In-app capture",
                    style = MaterialTheme.typography.titleMedium,
                    color = scheme.onSurface,
                )
                Text(
                    text = if (!hasMicPerm) {
                        "Tap Record to allow Microphone permission."
                    } else {
                        "Works without overlay \u2022 16\u00A0kHz crash-safe segments"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onSurfaceVariant,
                )
            }
            OutlinedButton(
                onClick = if (session.isRecording) onStopRecording else onStartInAppRecording,
                shape = RoundedCornerShape(BoloRadius.Pill),
                modifier = Modifier.heightIn(min = BoloSpacing.MinTouchTarget),
            ) {
                Icon(
                    painter = painterResource(if (session.isRecording) R.drawable.ic_ms_stop else R.drawable.ic_ms_mic),
                    contentDescription = null,
                    modifier = Modifier
                        .padding(end = 6.dp)
                        .size(18.dp),
                )
                Text(text = if (session.isRecording) "Stop" else "Record")
            }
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

    // 1-tap Quick Preset strip + Edit Clipboard action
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Quick dictation preset",
                    style = MaterialTheme.typography.labelMedium,
                    color = scheme.onSurfaceVariant,
                )
                OutlinedButton(
                    onClick = onEditClipboardInApp,
                    shape = RoundedCornerShape(BoloRadius.Pill),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    modifier = Modifier.heightIn(min = BoloSpacing.MinTouchTarget),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_ms_content_paste),
                        contentDescription = null,
                        modifier = Modifier.padding(end = 5.dp).size(15.dp),
                    )
                    Text("Edit Clipboard", style = MaterialTheme.typography.labelMedium)
                }
            }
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
            ConnectedSegmentedPill(
                items = OutputLanguage.entries.map { it.fullLabel },
                selectedIndex = OutputLanguage.entries.indexOf(outputLanguage),
                onSelect = { onSelectLanguage(OutputLanguage.entries[it]) },
                compact = true,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }

    // Live Segment Control Bar whenever recording or segments exist
    if (session.isRecording || session.segmentCount > 0 || session.phase == DictationPhase.PREPARING_SEND) {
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
    }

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
}
