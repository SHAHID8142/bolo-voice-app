package com.shahidul.bolo.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.shahidul.bolo.R
import com.shahidul.bolo.ui.theme.BoloRadius
import com.shahidul.bolo.ui.theme.BoloSpacing
import com.shahidul.bolo.ui.theme.BoloTimerStyle

/**
 * Segment recording & send control bar.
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
    onUndo: () -> Unit,
    onStop: () -> Unit,
    onSend: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(BoloRadius.Sheet),
        color = scheme.surfaceContainerLow,
        border = BorderStroke(
            width = 1.dp,
            color = if (isLimitWarning) scheme.tertiary else scheme.outlineVariant,
        ),
        shadowElevation = 3.dp,
    ) {
        Column(
            modifier = Modifier.padding(BoloSpacing.Large),
            verticalArrangement = Arrangement.spacedBy(BoloSpacing.Medium),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(BoloSpacing.Medium),
                ) {
                    WaveformBars(
                        color = if (isLimitWarning) scheme.tertiary else scheme.primary,
                        barHeights = listOf(8, 16, 24, 14, 20, 10, 18, 12),
                    )
                    Column {
                        Text(
                            text = if (isLimitWarning) "$timerText \u2022 1 min left" else timerText,
                            style = BoloTimerStyle,
                            color = if (isLimitWarning) scheme.tertiary else scheme.onSurface,
                        )
                        Text(
                            text = "$segmentCount segments stored on device",
                            style = MaterialTheme.typography.labelSmall,
                            color = scheme.onSurfaceVariant,
                        )
                    }
                }
                Text(
                    text = "$activeModeLabel \u2022 ${outputLanguage.shortLabel}",
                    style = MaterialTheme.typography.labelMedium,
                    color = scheme.primary,
                )
            }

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
                        .semantics { contentDescription = "Undo last segment" },
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_ms_undo),
                        contentDescription = null,
                        tint = scheme.onSurfaceVariant,
                    )
                }
                IconButton(
                    onClick = onStop,
                    enabled = !isSending,
                    modifier = Modifier
                        .size(BoloSpacing.MinTouchTarget)
                        .semantics { contentDescription = "Stop recording" },
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_ms_stop),
                        contentDescription = null,
                        tint = scheme.onSurfaceVariant,
                    )
                }
                Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.End) {
                    Button(
                        onClick = onSend,
                        enabled = !isSending,
                        shape = RoundedCornerShape(BoloRadius.Pill),
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = scheme.primary,
                            contentColor = scheme.onPrimary,
                            disabledContainerColor = scheme.primary.copy(alpha = 0.85f),
                            disabledContentColor = scheme.onPrimary,
                        ),
                        modifier = Modifier
                            .heightIn(min = BoloSpacing.MinTouchTarget)
                            .widthIn(min = 128.dp),
                    ) {
                        if (isSending) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = scheme.onPrimary,
                                trackColor = androidx.compose.ui.graphics.Color.Transparent,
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
