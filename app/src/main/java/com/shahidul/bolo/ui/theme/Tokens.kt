package com.shahidul.bolo.ui.theme

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

object BoloSpacing {
    val SlabGap: Dp = 3.dp
    val XSmall: Dp = 4.dp
    val Small: Dp = 8.dp
    val Medium: Dp = 12.dp
    val Large: Dp = 16.dp
    val XLarge: Dp = 24.dp
    val XXLarge: Dp = 32.dp
    val MinTouchTarget: Dp = 48.dp
}

// Android 16 Expressive concentric & grouped slab corner geometry
object BoloRadius {
    val SlabInner: Dp = 6.dp
    val SlabOuter: Dp = 24.dp
    val Chip: Dp = 12.dp
    val Inner: Dp = 16.dp
    val Sheet: Dp = 24.dp
    val SheetLarge: Dp = 28.dp
    val Capsule: Dp = 32.dp
    val Pill: Dp = 999.dp
}

object BoloMotion {
    fun <T> calmSpring() = spring<T>(
        dampingRatio = 0.82f,
        stiffness = Spring.StiffnessMediumLow,
    )

    fun <T> crispSpring() = spring<T>(
        dampingRatio = 0.88f,
        stiffness = Spring.StiffnessMedium,
    )
}
