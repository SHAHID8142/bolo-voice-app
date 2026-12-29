package com.shahidul.bolo.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.shahidul.bolo.R
import com.shahidul.bolo.data.CustomModeSpec
import com.shahidul.bolo.session.BoloSessionHolder
import com.shahidul.bolo.session.DictationPhase
import com.shahidul.bolo.session.DictationSessionState
import com.shahidul.bolo.session.DictationStateMachine
import com.shahidul.bolo.ui.components.BoloModeCatalog
import com.shahidul.bolo.ui.components.OutputLanguage
import com.shahidul.bolo.ui.components.RecordingControlBar
import com.shahidul.bolo.ui.theme.BoloRadius
import com.shahidul.bolo.ui.theme.BoloSpacing
import com.shahidul.bolo.ui.theme.BoloStatusColors
import com.shahidul.bolo.ui.theme.LocalBoloDarkTheme

@Composable
internal fun StudioBottomDock(
    slabBg: Color,
    hasMicPerm: Boolean,
    session: DictationSessionState,
    activeModeId: String,
    activeModeLabel: String,
    outputLanguage: OutputLanguage,
    onStartInAppRecording: () -> Unit,
    onEditClipboardInApp: () -> Unit,
    onCancelClipboardEdit: () -> Unit,
    onStopRecording: () -> Unit,
    onUndoSegment: () -> Unit,
    onDiscardSession: () -> Unit,
    onSendSegments: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val isDark = LocalBoloDarkTheme.current
    val effectiveLang = BoloModeCatalog.effectiveOutputLanguage(activeModeId, outputLanguage)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp, bottom = 10.dp),
        verticalArrangement = Arrangement.spacedBy(BoloSpacing.Small),
    ) {
        val clipContext = session.pendingClipboardContext
        if (!clipContext.isNullOrBlank()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(BoloRadius.Inner),
                color = scheme.secondaryContainer,
            ) {
                Row(
                    modifier = Modifier.padding(start = 12.dp, top = 4.dp, bottom = 4.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Refining: ${clipContext.replace('\n', ' ')}",
                        style = MaterialTheme.typography.labelMedium,
                        color = scheme.onSecondaryContainer,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(
                        onClick = onCancelClipboardEdit,
                        modifier = Modifier.heightIn(min = BoloSpacing.MinTouchTarget),
                    ) {
                        Text("Cancel")
                    }
                }
            }
        }

        if (session.isRecording || session.phase == DictationPhase.PREPARING_SEND || session.segmentCount > 0) {
            if (!session.isRecording && session.phase != DictationPhase.PREPARING_SEND && session.segmentCount > 0) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(BoloSpacing.Small),
                ) {
                    OutlinedButton(
                        onClick = onStartInAppRecording,
                        shape = RoundedCornerShape(BoloRadius.Pill),
                        modifier = Modifier.weight(1f).heightIn(min = BoloSpacing.MinTouchTarget),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_ms_mic),
                            contentDescription = null,
                            modifier = Modifier.padding(end = 6.dp).size(18.dp),
                        )
                        Text("Add Segment")
                    }
                    OutlinedButton(
                        onClick = onDiscardSession,
                        shape = RoundedCornerShape(BoloRadius.Pill),
                        modifier = Modifier.heightIn(min = BoloSpacing.MinTouchTarget),
                    ) {
                        Text("Discard")
                    }
                }
            }

            RecordingControlBar(
                timerText = DictationStateMachine.formatDuration(session.totalDurationMs),
                segmentCount = session.segmentCount,
                activeModeLabel = activeModeLabel,
                outputLanguage = effectiveLang,
                isSending = session.phase == DictationPhase.PREPARING_SEND,
                isLimitWarning = session.isWarningActive,
                isRecording = session.isRecording,
                liveWaveBars = session.liveWaveBars,
                liveMetricsFlow = BoloSessionHolder.stateMachine.liveMetrics,
                storedDurationMs = session.storedDurationMs,
                onUndo = onUndoSegment,
                onStop = { if (session.isRecording) onStopRecording() else onDiscardSession() },
                onSend = onSendSegments,
            )
        } else {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(BoloRadius.SheetLarge),
                color = slabBg,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(BoloSpacing.Small),
                ) {
                    val micBg = if (isDark) {
                        BoloStatusColors.AcousticVermilionDark
                    } else {
                        BoloStatusColors.AcousticVermilionLight
                    }
                    Button(
                        onClick = onStartInAppRecording,
                        shape = RoundedCornerShape(BoloRadius.Pill),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (hasMicPerm) micBg else scheme.primary,
                            contentColor = scheme.onPrimary,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 56.dp),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_ms_mic),
                            contentDescription = null,
                            modifier = Modifier.padding(end = 8.dp).size(20.dp),
                        )
                        Text(
                            text = if (hasMicPerm) "Tap to Speak" else "Enable Mic",
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }
                    OutlinedButton(
                        onClick = onEditClipboardInApp,
                        shape = RoundedCornerShape(BoloRadius.Pill),
                        modifier = Modifier.heightIn(min = 56.dp),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_ms_content_paste),
                            contentDescription = null,
                            modifier = Modifier.padding(end = 6.dp).size(18.dp),
                        )
                        Text("Edit Clip")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MoreModesBottomSheet(
    activeModeId: String,
    customModes: List<CustomModeSpec>,
    onSelectMode: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 520.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(BoloSpacing.Small),
        ) {
            Text(
                text = "More modes",
                style = MaterialTheme.typography.titleLarge,
                color = scheme.onSurface,
            )
            Text(
                text = "Priority modes stay pinned above; extra and custom modes remain ready anytime.",
                style = MaterialTheme.typography.bodyMedium,
                color = scheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(4.dp))
            BoloModeCatalog.extraModes.forEach { mode ->
                val selected = mode.id == activeModeId
                Surface(
                    onClick = {
                        onSelectMode(mode.id)
                        onDismiss()
                    },
                    shape = RoundedCornerShape(BoloRadius.Inner),
                    color = if (selected) scheme.primaryContainer else scheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(
                            painter = painterResource(mode.iconRes),
                            contentDescription = null,
                            tint = if (selected) scheme.onPrimaryContainer else scheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = mode.label,
                                style = MaterialTheme.typography.titleSmall,
                                color = if (selected) scheme.onPrimaryContainer else scheme.onSurface,
                            )
                            Text(
                                text = mode.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (selected) scheme.onPrimaryContainer else scheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
            if (customModes.isNotEmpty()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Custom modes",
                    style = MaterialTheme.typography.labelMedium,
                    color = scheme.onSurfaceVariant,
                )
                customModes.forEach { custom ->
                    val selected = custom.id == activeModeId
                    Surface(
                        onClick = {
                            onSelectMode(custom.id)
                            onDismiss()
                        },
                        shape = RoundedCornerShape(BoloRadius.Inner),
                        color = if (selected) scheme.primaryContainer else scheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = custom.label,
                                style = MaterialTheme.typography.titleSmall,
                                color = if (selected) scheme.onPrimaryContainer else scheme.onSurface,
                            )
                            Text(
                                text = custom.instruction,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (selected) scheme.onPrimaryContainer else scheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}
