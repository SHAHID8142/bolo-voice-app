package com.shahidul.bolo.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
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

private val StudioObsidianTop = Color(0xFF1F252A)
private val StudioObsidianBottom = Color(0xFF121619)
private val StudioAlabasterTop = Color(0xFFFCFBF8)
private val StudioAlabasterBottom = Color(0xFFF1EFE9)
private val StudioAlabasterInk = Color(0xFFF7F6F2)
private val StudioObsidianInk = Color(0xFF14181B)
private val StudioVermilionActive = Color(0xFFE03E22)
private val StudioVermilionSpark = Color(0xFFE84528)

/**
 * Bespoke Bolo Concept 1 ("Acoustic Studio Pulse — Bindu Spark") geometric emblem.
 * 5 precision-sculpted rising soundwave bars paired with an Acoustic Vermilion bindu spark dot.
 */
@Composable
fun BoloStudioEmblem(
    barColor: Color,
    sparkColor: Color = StudioVermilionSpark,
    showSparkHalo: Boolean = true,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val barWidth = w * 0.088f
        val radius = CornerRadius(barWidth / 2f, barWidth / 2f)
        val step = w * 0.156f
        val startX = w * 0.055f
        val heightFractions = floatArrayOf(0.22f, 0.40f, 0.58f, 0.75f, 0.90f)
        val centerY = h * 0.50f

        for (i in heightFractions.indices) {
            val barH = h * heightFractions[i]
            val x = startX + (i * step)
            drawRoundRect(
                color = barColor,
                topLeft = Offset(x, centerY - barH / 2f),
                size = Size(barWidth, barH),
                cornerRadius = radius,
            )
        }

        // Exact launcher-icon harmonic spacing between bar 5 and the Acoustic Vermilion Bindu Spark
        val sparkCenter = Offset(w * 0.910f, h * 0.235f)
        val sparkRadius = w * 0.086f
        if (showSparkHalo) {
            drawCircle(
                color = sparkColor.copy(alpha = 0.24f),
                radius = sparkRadius * 1.58f,
                center = sparkCenter,
            )
        }
        drawCircle(
            color = sparkColor,
            radius = sparkRadius,
            center = sparkCenter,
        )
    }
}

/**
 * Tactile Floating Voice Orb (Direction A + Concept 1 Acoustic Studio Pulse).
 * Morphs seamlessly from a precision studio orb into a vivid Acoustic Vermilion active waveform capsule.
 */
@Composable
fun FloatingVoiceOrb(
    state: OrbUiState,
    timerText: String = "0:18",
    segmentCount: Int = 3,
    dockedRight: Boolean = true,
    liveWaveBars: List<Int> = BoloDefaultWaveformEnvelope,
    dimmed: Boolean = false,
    tucked: Boolean = false,
    statusRing: OrbStatusRing = OrbStatusRing.NONE,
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
            OrbUiState.IDLE -> if (isDark) StudioObsidianBottom else StudioAlabasterTop
            OrbUiState.RECORDING_HELD -> StudioVermilionActive
            OrbUiState.SLIDE_LOCK_ACTIVE -> StudioObsidianTop
            OrbUiState.SLIDE_CANCEL_ACTIVE -> vermilionContainer
            OrbUiState.SEGMENTS_READY -> if (isDark) StudioObsidianTop else StudioAlabasterTop
            OrbUiState.SENDING -> if (isDark) StudioObsidianTop else StudioAlabasterTop
            OrbUiState.LIMIT_WARNING -> amberContainer
        },
        animationSpec = BoloMotion.calmSpring(),
        label = "orbContainer",
    )

    val contentColor = when (state) {
        OrbUiState.IDLE -> if (isDark) StudioAlabasterInk else StudioObsidianInk
        OrbUiState.RECORDING_HELD -> Color.White
        OrbUiState.SLIDE_LOCK_ACTIVE -> StudioAlabasterInk
        OrbUiState.SLIDE_CANCEL_ACTIVE -> vermilion
        OrbUiState.SEGMENTS_READY -> if (isDark) StudioAlabasterInk else StudioObsidianInk
        OrbUiState.SENDING -> if (isDark) StudioAlabasterInk else StudioObsidianInk
        OrbUiState.LIMIT_WARNING -> amber
    }

    when (state) {
        OrbUiState.IDLE -> {
            val orbBrush = if (isDark) {
                Brush.verticalGradient(listOf(StudioObsidianTop, StudioObsidianBottom))
            } else {
                Brush.verticalGradient(listOf(StudioAlabasterTop, StudioAlabasterBottom))
            }
            val rimColor = if (isDark) {
                Color.White.copy(alpha = 0.16f)
            } else {
                StudioObsidianInk.copy(alpha = 0.14f)
            }

            // T14: tucked edge handle sits at ~48% alpha and shrinks to a compact handle.
            val restAlpha by animateFloatAsState(
                targetValue = when {
                    tucked -> com.shahidul.bolo.overlay.OrbTuckPolicy.TUCKED_ALPHA
                    dimmed -> 0.78f
                    else -> 1f
                },
                animationSpec = BoloMotion.calmSpring(),
                label = "orbRestAlpha",
            )
            val orbDiameter by androidx.compose.animation.core.animateDpAsState(
                targetValue = if (tucked) 42.dp else 58.dp,
                animationSpec = BoloMotion.calmSpring(),
                label = "orbTuckDiameter",
            )
            // Apply dimmed alpha OUTSIDE caller bleed padding so HWUI/Skia allocates any offscreen
            // SaveLayer around the full shadow bleed rather than clipping to the 58dp circle box.
            Box(
                modifier = if (restAlpha < 0.999f) {
                    Modifier.graphicsLayer { alpha = restAlpha }
                } else {
                    Modifier
                },
            ) {
                if (statusRing != OrbStatusRing.NONE) {
                    OrbStatusRingCanvas(
                        ring = statusRing,
                        diameter = orbDiameter + 10.dp,
                        modifier = Modifier.align(Alignment.Center),
                    )
                }
                Box {
                    Box(
                        modifier = modifier
                            .size(orbDiameter)
                            .boloFloatingShadow(shape = CircleShape, isDark = isDark)
                            .clip(CircleShape)
                            .background(orbBrush)
                            .border(1.dp, rimColor, CircleShape)
                            .semantics { contentDescription = "Bolo voice button. Tap for menu, hold to record." },
                        contentAlignment = Alignment.Center,
                    ) {
                        BoloStudioEmblem(
                            barColor = if (isDark) StudioAlabasterInk else StudioObsidianInk,
                            sparkColor = if (isDark) StudioVermilionSpark else BoloStatusColors.AcousticVermilionLight,
                            showSparkHalo = !tucked,
                            modifier = Modifier.size(if (tucked) 22.dp else 30.dp),
                        )
                    }
                    // T14: a subtle accent dot stays visible while tucked when segments are pending.
                    if (tucked && segmentCount > 0) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(StudioVermilionSpark),
                        )
                    }
                }
            }
        }

        OrbUiState.SEGMENTS_READY -> {
            val pillShape = RoundedCornerShape(BoloRadius.Capsule)
            Surface(
                modifier = modifier
                    .height(BoloSpacing.MinTouchTarget)
                    .boloFloatingShadow(shape = pillShape, isDark = isDark)
                    .semantics {
                        contentDescription = "$timerText recorded across $segmentCount segments"
                    },
                shape = pillShape,
                color = containerColor,
                border = BorderStroke(
                    1.dp,
                    if (isDark) Color.White.copy(alpha = 0.12f) else StudioObsidianInk.copy(alpha = 0.10f),
                ),
                shadowElevation = 0.dp,
            ) {
                Row(
                    modifier = Modifier.padding(start = 14.dp, end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    BoloStudioEmblem(
                        barColor = contentColor,
                        sparkColor = StudioVermilionSpark,
                        showSparkHalo = false,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = timerText,
                        style = BoloTimerStyle,
                        color = contentColor,
                    )
                    Surface(
                        shape = RoundedCornerShape(BoloRadius.Pill),
                        color = if (isDark) Color.White.copy(alpha = 0.10f) else scheme.surfaceContainerHigh,
                    ) {
                        Text(
                            text = "$segmentCount seg",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isDark) StudioAlabasterInk.copy(alpha = 0.85f) else scheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        )
                    }
                }
            }
        }

        OrbUiState.SENDING -> {
            val pillShape = RoundedCornerShape(BoloRadius.Capsule)
            Surface(
                modifier = modifier
                    .height(BoloSpacing.MinTouchTarget)
                    .boloFloatingShadow(shape = pillShape, isDark = isDark)
                    .semantics { contentDescription = "Sending dictation to Gemini" },
                shape = pillShape,
                color = containerColor,
                border = BorderStroke(
                    1.dp,
                    if (isDark) Color.White.copy(alpha = 0.12f) else StudioObsidianInk.copy(alpha = 0.10f),
                ),
                shadowElevation = 0.dp,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = StudioVermilionSpark,
                        trackColor = Color.Transparent,
                    )
                    Text(
                        text = "Sending...",
                        style = MaterialTheme.typography.labelLarge,
                        color = contentColor,
                    )
                }
            }
        }

        else -> {
            val activeWaveColor = when (state) {
                OrbUiState.RECORDING_HELD -> Color.White
                OrbUiState.SLIDE_LOCK_ACTIVE -> StudioAlabasterInk
                OrbUiState.SLIDE_CANCEL_ACTIVE -> vermilion
                else -> amber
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
                val activePillShape = RoundedCornerShape(BoloRadius.Capsule)
                Surface(
                    modifier = Modifier
                        .height(58.dp)
                        .boloFloatingShadow(shape = activePillShape, isDark = isDark, elevated = true),
                    shape = activePillShape,
                    color = containerColor,
                    border = if (state == OrbUiState.SLIDE_LOCK_ACTIVE) {
                        BorderStroke(1.dp, StudioVermilionSpark.copy(alpha = 0.55f))
                    } else {
                        null
                    },
                    shadowElevation = 0.dp,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        when (state) {
                            OrbUiState.RECORDING_HELD -> {
                                Box(
                                    modifier = Modifier
                                        .size(9.dp)
                                        .clip(CircleShape)
                                        .background(Color.White),
                                )
                            }
                            OrbUiState.SLIDE_LOCK_ACTIVE -> {
                                Box(
                                    modifier = Modifier
                                        .size(26.dp)
                                        .clip(CircleShape)
                                        .background(StudioVermilionActive),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_ms_lock),
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(14.dp),
                                    )
                                }
                            }
                            else -> {
                                val iconRes = if (state == OrbUiState.SLIDE_CANCEL_ACTIVE) {
                                    R.drawable.ic_ms_close
                                } else {
                                    R.drawable.ic_ms_warning
                                }
                                Icon(
                                    painter = painterResource(iconRes),
                                    contentDescription = null,
                                    tint = activeWaveColor,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }

                        if (state == OrbUiState.SLIDE_CANCEL_ACTIVE) {
                            Text(
                                text = "Release to cancel",
                                style = MaterialTheme.typography.labelLarge,
                                color = contentColor,
                            )
                        } else {
                            AcousticWaveform(
                                color = activeWaveColor,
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

/** T15: calm status ring around the orb (upload, refine, done, queued, error). */
@Composable
private fun OrbStatusRingCanvas(
    ring: OrbStatusRing,
    diameter: androidx.compose.ui.unit.Dp,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val ringColor = when (ring) {
        OrbStatusRing.UPLOADING, OrbStatusRing.REFINING -> scheme.primary
        OrbStatusRing.DONE -> if (LocalBoloDarkTheme.current) {
            com.shahidul.bolo.ui.theme.BoloStatusColors.SuccessDark
        } else {
            com.shahidul.bolo.ui.theme.BoloStatusColors.SuccessLight
        }
        OrbStatusRing.QUEUED_OFFLINE -> scheme.tertiary
        OrbStatusRing.ERROR -> scheme.error
        OrbStatusRing.NONE -> Color.Transparent
    }
    val ringAlpha by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (ring == OrbStatusRing.DONE) 0.95f else 0.65f,
        animationSpec = BoloMotion.calmSpring(),
        label = "orbStatusRingAlpha",
    )
    Canvas(modifier = modifier.size(diameter)) {
        val stroke = 2.5.dp.toPx()
        drawCircle(
            color = ringColor.copy(alpha = ringAlpha),
            radius = size.minDimension / 2f - stroke / 2f,
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = stroke),
        )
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
        color = if (highlighted) StudioVermilionActive else scheme.surfaceContainerHigh,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = if (highlighted) Color.White else scheme.onSurfaceVariant,
                modifier = Modifier.size(13.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (highlighted) Color.White else scheme.onSurfaceVariant,
            )
        }
    }
}
