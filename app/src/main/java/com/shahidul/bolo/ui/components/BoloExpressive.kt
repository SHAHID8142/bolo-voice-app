package com.shahidul.bolo.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.shahidul.bolo.ui.theme.BoloMotion
import com.shahidul.bolo.ui.theme.BoloRadius
import com.shahidul.bolo.ui.theme.BoloSpacing
import com.shahidul.bolo.ui.theme.LocalBoloDarkTheme

/**
 * Android 16 Material 3 Expressive grouped slab geometry:
 * outer edges are generously rounded (24dp) while interior seams tighten cleanly (6dp).
 */
fun expressiveSlabShape(index: Int, count: Int): RoundedCornerShape {
    val outer = BoloRadius.SlabOuter
    val inner = BoloRadius.SlabInner
    return when {
        count <= 1 -> RoundedCornerShape(outer)
        index == 0 -> RoundedCornerShape(topStart = outer, topEnd = outer, bottomStart = inner, bottomEnd = inner)
        index == count - 1 -> RoundedCornerShape(topStart = inner, topEnd = inner, bottomStart = outer, bottomEnd = outer)
        else -> RoundedCornerShape(inner)
    }
}

/**
 * Borderless connected segmented pill track (replaces wireframe bordered chip rows).
 */
@Composable
fun ConnectedSegmentedPill(
    items: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    usePrimaryActive: Boolean = false,
    trackColor: Color? = null,
) {
    val scheme = MaterialTheme.colorScheme
    val isDark = LocalBoloDarkTheme.current
    val resolvedTrack = trackColor ?: if (isDark) scheme.surfaceContainerLowest else scheme.surfaceContainerHigh
    val minHeight = if (compact) 36.dp else BoloSpacing.MinTouchTarget
    val thumbBg = when {
        usePrimaryActive -> scheme.primary
        isDark -> scheme.surfaceContainerHighest
        else -> scheme.surfaceContainerLowest
    }
    val thumbFg = if (usePrimaryActive) scheme.onPrimary else scheme.onSurface

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(BoloRadius.Pill),
        color = resolvedTrack,
    ) {
        Row(
            modifier = Modifier.padding(4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            items.forEachIndexed { index, label ->
                val selected = index == selectedIndex
                val bg by animateColorAsState(
                    targetValue = if (selected) thumbBg else Color.Transparent,
                    animationSpec = BoloMotion.crispSpring(),
                    label = "segBg",
                )
                val fg by animateColorAsState(
                    targetValue = if (selected) thumbFg else scheme.onSurfaceVariant,
                    animationSpec = BoloMotion.crispSpring(),
                    label = "segFg",
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = minHeight)
                        .clip(RoundedCornerShape(BoloRadius.Pill))
                        .background(bg)
                        .clickable { onSelect(index) }
                        .padding(horizontal = if (compact) 10.dp else 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label,
                        style = if (compact) MaterialTheme.typography.labelSmall else MaterialTheme.typography.labelMedium,
                        color = fg,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

val BoloDefaultWaveformEnvelope = listOf(5, 11, 17, 23, 14, 27, 20, 12, 25, 18, 13, 9, 15, 7)

/**
 * Signature 14-bar tapered acoustic voice envelope for Bolo's active orb and control bar.
 */
@Composable
fun AcousticWaveform(
    color: Color,
    barHeights: List<Int> = BoloDefaultWaveformEnvelope,
    barWidth: Dp = 2.5.dp,
    gap: Dp = 2.5.dp,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(gap),
    ) {
        barHeights.forEach { heightDp ->
            Box(
                modifier = Modifier
                    .width(barWidth)
                    .height(heightDp.dp)
                    .clip(RoundedCornerShape(BoloRadius.Pill))
                    .background(color),
            )
        }
    }
}
