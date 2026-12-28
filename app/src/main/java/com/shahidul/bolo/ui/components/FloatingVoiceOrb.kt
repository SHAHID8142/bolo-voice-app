package com.shahidul.bolo.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.shahidul.bolo.ui.theme.BoloMotion
import com.shahidul.bolo.ui.theme.BoloRadius
import com.shahidul.bolo.ui.theme.BoloSpacing
import com.shahidul.bolo.ui.theme.BoloStatusColors
import com.shahidul.bolo.ui.theme.BoloTimerStyle
import com.shahidul.bolo.ui.theme.LocalBoloDarkTheme

/**
 * Tactile floating voice orb that morphs cleanly into a recording capsule.
 * Supports left-edge or right-edge docking with dynamic inward cancel cues (Contract S2).
 */
@Composable
fun FloatingVoiceOrb(
    state: OrbUiState,
    timerText: String = "0:18",
    segmentCount: Int = 3,
    dockedRight: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val isDark = LocalBoloDarkTheme.current
    val scheme = MaterialTheme.colorScheme

    val containerColor by animateColorAsState(
        targetValue = when (state) {
            OrbUiState.IDLE -> scheme.surfaceContainerHigh.copy(alpha = 0.92f)
            OrbUiState.RECORDING_HELD -> scheme.primaryContainer
            OrbUiState.SLIDE_LOCK_ACTIVE -> scheme.primary
            OrbUiState.SLIDE_CANCEL_ACTIVE -> scheme.errorContainer
            OrbUiState.SEGMENTS_READY -> scheme.secondaryContainer
            OrbUiState.LIMIT_WARNING -> if (isDark) {
                BoloStatusColors.WarnAmberContainerDark
            } else {
                BoloStatusColors.WarnAmberContainerLight
            }
        },
        animationSpec = BoloMotion.calmSpring(),
        label = "orbContainer",
    )

    val contentColor = when (state) {
        OrbUiState.IDLE -> scheme.onSurface
        OrbUiState.RECORDING_HELD -> scheme.onPrimaryContainer
        OrbUiState.SLIDE_LOCK_ACTIVE -> scheme.onPrimary
        OrbUiState.SLIDE_CANCEL_ACTIVE -> scheme.onErrorContainer
        OrbUiState.SEGMENTS_READY -> scheme.onSecondaryContainer
        OrbUiState.LIMIT_WARNING -> if (isDark) {
            BoloStatusColors.WarnAmberDark
        } else {
            BoloStatusColors.WarnAmberLight
        }
    }

    val borderStroke = BorderStroke(
        width = 1.dp,
        color = when (state) {
            OrbUiState.SLIDE_CANCEL_ACTIVE -> scheme.error.copy(alpha = 0.55f)
            OrbUiState.LIMIT_WARNING -> contentColor.copy(alpha = 0.55f)
            else -> scheme.outlineVariant.copy(alpha = 0.85f)
        },
    )

    when (state) {
        OrbUiState.IDLE -> {
            Surface(
                modifier = modifier
                    .size(56.dp)
                    .semantics { contentDescription = "Bolo voice button. Tap for menu, hold to record." },
                shape = CircleShape,
                color = containerColor,
                border = borderStroke,
                tonalElevation = 2.dp,
                shadowElevation = 4.dp,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        painter = painterResource(R.drawable.ic_ms_mic),
                        contentDescription = null,
                        tint = scheme.primary,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }
        }

        OrbUiState.SEGMENTS_READY -> {
            Surface(
                modifier = modifier
                    .height(BoloSpacing.MinTouchTarget)
                    .semantics {
                        contentDescription = "$timerText recorded across $segmentCount segments"
                    },
                shape = RoundedCornerShape(BoloRadius.Capsule),
                color = containerColor,
                border = borderStroke,
                shadowElevation = 4.dp,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = BoloSpacing.Large),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(BoloSpacing.Small),
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(scheme.primary),
                    )
                    Text(
                        text = "$timerText \u2022 $segmentCount",
                        style = BoloTimerStyle,
                        color = contentColor,
                    )
                }
            }
        }

        else -> {
            val activeAccent = when (state) {
                OrbUiState.SLIDE_CANCEL_ACTIVE -> scheme.error
                OrbUiState.LIMIT_WARNING -> contentColor
                OrbUiState.SLIDE_LOCK_ACTIVE -> scheme.onPrimary
                else -> if (isDark) BoloStatusColors.RecordActiveDark else BoloStatusColors.RecordActiveLight
            }
            Column(
                modifier = modifier,
                horizontalAlignment = if (dockedRight) Alignment.End else Alignment.Start,
                verticalArrangement = Arrangement.spacedBy(BoloSpacing.Small),
            ) {
                if (state == OrbUiState.RECORDING_HELD || state == OrbUiState.SLIDE_LOCK_ACTIVE) {
                    CuePill(
                        iconRes = R.drawable.ic_ms_lock,
                        label = if (state == OrbUiState.SLIDE_LOCK_ACTIVE) "Locked" else "Slide up to lock",
                        highlighted = state == OrbUiState.SLIDE_LOCK_ACTIVE,
                    )
                }
                Surface(
                    modifier = Modifier.height(56.dp),
                    shape = RoundedCornerShape(BoloRadius.Capsule),
                    color = containerColor,
                    border = borderStroke,
                    shadowElevation = 6.dp,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = BoloSpacing.Large),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(BoloSpacing.Medium),
                    ) {
                        val iconRes = when (state) {
                            OrbUiState.SLIDE_CANCEL_ACTIVE -> R.drawable.ic_ms_close
                            OrbUiState.SLIDE_LOCK_ACTIVE -> R.drawable.ic_ms_lock
                            OrbUiState.LIMIT_WARNING -> R.drawable.ic_ms_warning
                            else -> R.drawable.ic_ms_mic
                        }
                        Icon(
                            painter = painterResource(iconRes),
                            contentDescription = null,
                            tint = activeAccent,
                            modifier = Modifier.size(20.dp),
                        )
                        if (state == OrbUiState.SLIDE_CANCEL_ACTIVE) {
                            Text(
                                text = "Release to cancel",
                                style = MaterialTheme.typography.labelLarge,
                                color = contentColor,
                            )
                        } else {
                            WaveformBars(
                                color = activeAccent,
                                barHeights = listOf(8, 16, 22, 12, 18, 10),
                            )
                            Text(
                                text = if (state == OrbUiState.LIMIT_WARNING) "9:00 / 10:00" else timerText,
                                style = BoloTimerStyle,
                                color = contentColor,
                            )
                        }
                    }
                }
                if (state == OrbUiState.RECORDING_HELD) {
                    CuePill(
                        iconRes = R.drawable.ic_ms_close,
                        label = if (dockedRight) "Slide left to cancel" else "Slide right to cancel",
                        highlighted = false,
                    )
                }
            }
        }
    }
}

@Composable
private fun CuePill(
    iconRes: Int,
    label: String,
    highlighted: Boolean,
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(BoloRadius.Pill),
        color = if (highlighted) scheme.primaryContainer else scheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = 0.7f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = BoloSpacing.Medium, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = if (highlighted) scheme.primary else scheme.onSurfaceVariant,
                modifier = Modifier.size(14.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (highlighted) scheme.onPrimaryContainer else scheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
fun WaveformBars(
    color: Color,
    barHeights: List<Int>,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        barHeights.forEach { heightDp ->
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(heightDp.dp)
                    .clip(RoundedCornerShape(BoloRadius.Pill))
                    .background(color),
            )
        }
    }
}
