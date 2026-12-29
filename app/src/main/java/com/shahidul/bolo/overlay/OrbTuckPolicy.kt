package com.shahidul.bolo.overlay

import android.content.res.Configuration
import android.graphics.Rect
import com.shahidul.bolo.session.DictationPhase

data class EdgeRect(val left: Int, val top: Int, val right: Int, val bottom: Int) {
    fun toAndroidRect(): Rect = Rect(left, top, right, bottom)
}

/**
 * T14 / T15 / D-21: Pure state and geometry rules for Bolo's edge-tucking orb handle,
 * Android 16 system-gesture exclusion rects, and fullscreen landscape auto-hide.
 */
object OrbTuckPolicy {

    const val IDLE_TUCK_DELAY_MS = 3_500L

    /** Translucent resting handle alpha (~58% keeps Bolo mark recognizable without blocking apps). */
    const val TUCKED_ALPHA = 0.58f

    /** Narrow Android 16 side-back exclusion height around the orb center. */
    const val GESTURE_EXCLUSION_DP = 48

    fun isActive(phase: DictationPhase): Boolean =
        phase == DictationPhase.RECORDING_HELD ||
            phase == DictationPhase.RECORDING_LOCKED ||
            phase == DictationPhase.PREPARING_SEND

    /**
     * Tucks after idle even when segments are buffered (unless actively recording/sending or menu open),
     * showing a vermilion segment-count badge right on the edge tab handle.
     */
    fun shouldTuck(phase: DictationPhase, quickBallOpen: Boolean): Boolean =
        !isActive(phase) && !quickBallOpen

    /**
     * Pure JVM-testable geometry for a compact edge-centered exclusion rect inside
     * [viewWidth] x [viewHeight] on the docked edge so Android 16 side-back stays free elsewhere.
     */
    fun computeGestureExclusionBox(
        viewWidth: Int,
        viewHeight: Int,
        dockedRight: Boolean,
        exclusionPx: Int,
    ): EdgeRect {
        val w = exclusionPx.coerceIn(1, viewWidth.coerceAtLeast(1))
        val h = exclusionPx.coerceIn(1, viewHeight.coerceAtLeast(1))
        val top = ((viewHeight - h) / 2).coerceAtLeast(0)
        val bottom = (top + h).coerceAtMost(viewHeight)
        return if (dockedRight) {
            EdgeRect((viewWidth - w).coerceAtLeast(0), top, viewWidth, bottom)
        } else {
            EdgeRect(0, top, w, bottom)
        }
    }

    fun computeGestureExclusionRect(
        viewWidth: Int,
        viewHeight: Int,
        dockedRight: Boolean,
        exclusionPx: Int,
    ): Rect = computeGestureExclusionBox(viewWidth, viewHeight, dockedRight, exclusionPx).toAndroidRect()

    /** T15: fullscreen landscape videos/games hide the orb until the device returns to portrait. */
    fun shouldHideInFullscreenLandscape(orientation: Int, hideInFullscreen: Boolean): Boolean =
        hideInFullscreen && orientation == Configuration.ORIENTATION_LANDSCAPE
}
