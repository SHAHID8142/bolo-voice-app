package com.shahidul.bolo.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.shahidul.bolo.R
import com.shahidul.bolo.session.DictationStateMachine
import com.shahidul.bolo.session.LiveAudioMetrics
import com.shahidul.bolo.ui.theme.BoloRadius
import com.shahidul.bolo.ui.theme.BoloSpacing
import com.shahidul.bolo.ui.theme.BoloStatusColors
import com.shahidul.bolo.ui.theme.BoloTimerLargeStyle
import com.shahidul.bolo.ui.theme.LocalBoloDarkTheme
import kotlinx.coroutines.flow.StateFlow

/**
 * Segment recording & send control bar (Direction A: borderless tonal studio panel + Acoustic Vermilion envelope).
 * Keeps Send button width locked during loading to avoid layout shifts (button-rules rule 4).
 */
@Composable
fun RecordingControlBar(
    timerText: String,
    segmentCount: Int,
    activeModeLabel: String,
    outputLanguage: OutputLanguage,
    isSending: Boolean,
    isLimitWarning: Boolean = false,
    isRecording: Boolean = false,
    liveWaveBars: List<Int> = listOf(6, 14, 22, 10, 28, 18, 12, 26, 20, 14, 24, 16, 10, 18, 12, 6, 14, 8),
    liveMetricsFlow: StateFlow<LiveAudioMetrics>? = null,
    storedDurationMs: Long = 0L,
    onUndo: () -> Unit,
    onStop: () -> Unit,
    onSend: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val isDark = LocalBoloDarkTheme.current
    val panelBg = if (isDark) scheme.surfaceContainer else scheme.surfaceContainerLowest
    val waveAccent = when {
        isLimitWarning -> if (isDark) BoloStatusColors.WarnAmberDark else BoloStatusColors.WarnAmberLight
        else -> if (isDark) BoloStatusColors.AcousticVermilionDark else BoloStatusColors.AcousticVermilionLight
    }

    val barShape = RoundedCornerShape(BoloRadius.SheetLarge)
    // Decouple static GPU shadow layer from the 10 Hz leaf timer/waveform updates to avoid
    // full-card shadow re-rasterization and jank during recording.
    Box(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .boloFloatingShadow(shape = barShape, isDark = isDark, elevated = true),
        )
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = barShape,
            color = panelBg,
            shadowElevation = 0.dp,
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(BoloSpacing.Large),
            ) {
                LiveRecordingHeaderAndWave(
                    fallbackTimerText = timerText,
                    fallbackWaveBars = liveWaveBars,
                    liveMetricsFlow = liveMetricsFlow,
                    storedDurationMs = storedDurationMs,
                    segmentCount = segmentCount,
                    activeModeLabel = activeModeLabel,
                    outputLanguage = outputLanguage,
                    isLimitWarning = isLimitWarning,
                    isRecording = isRecording,
                    waveAccent = waveAccent,
                )

                Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(BoloSpacing.Small),
            ) {
                IconButton(
                    onClick = onUndo,
                    enabled = !isSending,
                    modifier = Modifier
                        .size(BoloSpacing.MinTouchTarget)
                        .clip(CircleShape)
                        .background(scheme.surfaceContainerHigh)
                        .semantics { contentDescription = "Undo last segment" },
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_ms_undo),
                        contentDescription = null,
                        tint = scheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }
                IconButton(
                    onClick = onStop,
                    enabled = !isSending,
                    modifier = Modifier
                        .size(BoloSpacing.MinTouchTarget)
                        .clip(CircleShape)
                        .background(scheme.surfaceContainerHigh)
                        .semantics { contentDescription = "Stop recording" },
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_ms_stop),
                        contentDescription = null,
                        tint = scheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.End) {
                    Button(
                        onClick = onSend,
                        enabled = !isSending,
                        shape = RoundedCornerShape(BoloRadius.Pill),
                        contentPadding = PaddingValues(horizontal = 24.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = scheme.primary,
                            contentColor = scheme.onPrimary,
                            disabledContainerColor = scheme.primary.copy(alpha = 0.85f),
                            disabledContentColor = scheme.onPrimary,
                        ),
                        modifier = Modifier
                            .heightIn(min = BoloSpacing.MinTouchTarget)
                            .widthIn(min = 132.dp),
                    ) {
                        if (isSending) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = scheme.onPrimary,
                                trackColor = Color.Transparent,
                            )
                        } else {
                            Icon(
                                painter = painterResource(R.drawable.ic_ms_send),
                                contentDescription = null,
                                modifier = Modifier
                                    .padding(end = 8.dp)
                                    .size(18.dp),
                            )
                            Text(
                                text = "Send",
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                    }
                }
            }
        }
    }
    }
}

@Composable
private fun LiveRecordingHeaderAndWave(
    fallbackTimerText: String,
    fallbackWaveBars: List<Int>,
    liveMetricsFlow: StateFlow<LiveAudioMetrics>?,
    storedDurationMs: Long,
    segmentCount: Int,
    activeModeLabel: String,
    outputLanguage: OutputLanguage,
    isLimitWarning: Boolean,
    isRecording: Boolean,
    waveAccent: Color,
) {
    val scheme = MaterialTheme.colorScheme
    val metricsState = if (isRecording && liveMetricsFlow != null) {
        liveMetricsFlow.collectAsState()
    } else {
        null
    }
    val displayTimer = if (metricsState != null) {
        DictationStateMachine.formatDuration(storedDurationMs + metricsState.value.activeClipDurationMs)
    } else {
        fallbackTimerText
    }
    val waveBars = metricsState?.value?.waveBars ?: fallbackWaveBars

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = if (isLimitWarning) "$displayTimer \u2022 1 min left" else displayTimer,
                style = BoloTimerLargeStyle,
                color = if (isLimitWarning) waveAccent else scheme.onSurface,
            )
            val subtitleText = when {
                isRecording && segmentCount == 0 -> "Recording clip 1 on device"
                isRecording -> "Recording clip ${segmentCount + 1} \u2022 $segmentCount saved"
                segmentCount == 1 -> "1 segment on device"
                else -> "$segmentCount segments on device"
            }
            Text(
                text = subtitleText,
                style = MaterialTheme.typography.labelSmall,
                color = scheme.onSurfaceVariant,
            )
        }
        Surface(
            shape = RoundedCornerShape(BoloRadius.Pill),
            color = scheme.secondaryContainer,
        ) {
            Text(
                text = "$activeModeLabel \u2022 ${outputLanguage.shortLabel}",
                style = MaterialTheme.typography.labelSmall,
                color = scheme.onSecondaryContainer,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            )
        }
    }

    AcousticWaveform(
        color = waveAccent,
        barHeights = waveBars,
        barWidth = 3.dp,
        gap = 4.dp,
        modifier = Modifier.fillMaxWidth(),
    )
}
