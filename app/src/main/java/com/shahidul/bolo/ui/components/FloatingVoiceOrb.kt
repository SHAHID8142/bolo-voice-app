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
 * Tactile Floating Voice Orb (Direction A: Expressive Acoustic Studio).
 * Morphs from a sculpted edge-snapped orb into a 14-bar Acoustic Vermilion recording capsule.
 */
@Composable
fun FloatingVoiceOrb(
    state: OrbUiState,
    timerText: String = "0:18",
    segmentCount: Int = 3,
    dockedRight: Boolean = true,
    liveWaveBars: List<Int> = BoloDefaultWaveformEnvelope,
    modifier: Modifier = Modifier,
) {
    val isDark = LocalBoloDarkTheme.current
    val scheme = MaterialTheme.colorScheme
    val vermilion = if (isDark) BoloStatusColors.AcousticVermilionDark else BoloStatusColors.AcousticVermilionLight
    val vermilionContainer = if (isDark) BoloStatusColors.AcousticVermilionContainerDark else BoloStatusColors.AcousticVermilionContainerLight
    val amber = if (isDark) BoloStatusColors.WarnAmberDark else BoloStatusColors.WarnAmberLight
    val amberContainer = if (isDark) BoloStatusColors.WarnAmberContainerDark else BoloStatusColors.WarnAmberContainerLight

    val containerColor by animateColorAsState(
        targetValue = when (state) {
            OrbUiState.IDLE -> if (isDark) scheme.surfaceContainerHigh else scheme.surfaceContainerLowest
            OrbUiState.RECORDING_HELD -> if (isDark) scheme.surfaceContainerHigh else scheme.surfaceContainerLowest
            OrbUiState.SLIDE_LOCK_ACTIVE -> scheme.primary
            OrbUiState.SLIDE_CANCEL_ACTIVE -> vermilionContainer
            OrbUiState.SEGMENTS_READY -> if (isDark) scheme.surfaceContainerHigh else scheme.surfaceContainerLowest
            OrbUiState.LIMIT_WARNING -> amberContainer
        },
        animationSpec = BoloMotion.calmSpring(),
        label = "orbContainer",
    )

    val contentColor = when (state) {
        OrbUiState.IDLE -> scheme.onSurface
        OrbUiState.RECORDING_HELD -> scheme.onSurface
        OrbUiState.SLIDE_LOCK_ACTIVE -> scheme.onPrimary
        OrbUiState.SLIDE_CANCEL_ACTIVE -> vermilion
        OrbUiState.SEGMENTS_READY -> scheme.onSurface
        OrbUiState.LIMIT_WARNING -> amber
    }

    when (state) {
        OrbUiState.IDLE -> {
            Surface(
                modifier = modifier
                    .size(58.dp)
                    .semantics { contentDescription = "Bolo voice button. Tap for menu, hold to record." },
                shape = CircleShape,
                color = containerColor,
                // Subtle edge hairline only on the floating overlay orb so it separates cleanly over arbitrary wallpapers
                border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = if (isDark) 0.55f else 0.75f)),
                shadowElevation = 6.dp,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(scheme.surfaceContainerHigh),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_ms_mic),
                            contentDescription = null,
                            tint = scheme.primary,
                            modifier = Modifier.size(22.dp),
                        )
                    }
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
                shadowElevation = 6.dp,
            ) {
                Row(
                    modifier = Modifier.padding(start = 16.dp, end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(vermilion),
                    )
                    Text(
                        text = timerText,
                        style = BoloTimerStyle,
                        color = contentColor,
                    )
                    Surface(
                        shape = RoundedCornerShape(BoloRadius.Pill),
                        color = scheme.surfaceContainerHigh,
                    ) {
                        Text(
                            text = "$segmentCount seg",
                            style = MaterialTheme.typography.labelSmall,
                            color = scheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        )
                    }
                }
            }
        }

        else -> {
            val activeAccent = when (state) {
                OrbUiState.SLIDE_CANCEL_ACTIVE -> vermilion
                OrbUiState.LIMIT_WARNING -> amber
                OrbUiState.SLIDE_LOCK_ACTIVE -> scheme.onPrimary
                else -> vermilion
            }
            Column(
                modifier = modifier,
                horizontalAlignment = if (dockedRight) Alignment.End else Alignment.Start,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (state == OrbUiState.RECORDING_HELD || state == OrbUiState.SLIDE_LOCK_ACTIVE) {
                    CuePill(
                        iconRes = R.drawable.ic_ms_lock,
                        label = if (state == OrbUiState.SLIDE_LOCK_ACTIVE) "Locked" else "Slide up to lock",
                        highlighted = state == OrbUiState.SLIDE_LOCK_ACTIVE,
                    )
                }
                Surface(
                    modifier = Modifier.height(58.dp),
                    shape = RoundedCornerShape(BoloRadius.Capsule),
                    color = containerColor,
                    shadowElevation = 8.dp,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        if (state == OrbUiState.RECORDING_HELD) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(vermilion),
                            )
                        } else {
                            val iconRes = when (state) {
                                OrbUiState.SLIDE_CANCEL_ACTIVE -> R.drawable.ic_ms_close
                                OrbUiState.SLIDE_LOCK_ACTIVE -> R.drawable.ic_ms_lock
                                else -> R.drawable.ic_ms_warning
                            }
                            Icon(
                                painter = painterResource(iconRes),
                                contentDescription = null,
                                tint = activeAccent,
                                modifier = Modifier.size(20.dp),
                            )
                        }

                        if (state == OrbUiState.SLIDE_CANCEL_ACTIVE) {
                            Text(
                                text = "Release to cancel",
                                style = MaterialTheme.typography.labelLarge,
                                color = contentColor,
                            )
                        } else {
                            AcousticWaveform(
                                color = activeAccent,
                                barHeights = liveWaveBars.map { (it * 0.85f).toInt().coerceAtLeast(4) },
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
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = if (highlighted) scheme.onPrimaryContainer else scheme.onSurfaceVariant,
                modifier = Modifier.size(13.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (highlighted) scheme.onPrimaryContainer else scheme.onSurfaceVariant,
            )
        }
    }
}
