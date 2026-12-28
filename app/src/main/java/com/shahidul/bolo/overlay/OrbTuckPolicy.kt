package com.shahidul.bolo.overlay

import com.shahidul.bolo.session.DictationPhase

/**
 * T14: pure rules for the orb's three-state idle behaviour
 * (`Tucked` <-> `Awake` <-> `Active`).
 *
 *  - `Active`   : recording, sending, or any pending segment. Never tucks.
 *  - `Awake`    : idle but recently touched, or the Quick Ball menu is open.
 *  - `Tucked`   : idle for [IDLE_TUCK_DELAY_MS], so the orb slides half off its snapped edge.
 */
object OrbTuckPolicy {

    const val IDLE_TUCK_DELAY_MS = 3_500L

    /** Opacity of the tucked edge handle (~45-50 %). */
    const val TUCKED_ALPHA = 0.48f

    /** Fraction of the orb that stays on screen once tucked. */
    const val VISIBLE_FRACTION = 0.5f

    /** Narrow Android 16 gesture exclusion band so side-back still works beside the orb. */
    const val GESTURE_EXCLUSION_DP = 48

    fun isActive(phase: DictationPhase, segmentCount: Int): Boolean =
        phase == DictationPhase.RECORDING_HELD ||
            phase == DictationPhase.RECORDING_LOCKED ||
            phase == DictationPhase.PREPARING_SEND ||
            segmentCount > 0

    /** True when the orb should be in the Tucked state. */
    fun shouldTuck(phase: DictationPhase, segmentCount: Int, quickBallOpen: Boolean): Boolean =
        !isActive(phase, segmentCount) && !quickBallOpen

    /**
     * Width in px of the window while tucked: only the visible half of the orb plus the shadow
     * bleed is touchable, so taps beside it fall straight through to the app underneath.
     */
    fun tuckedWindowWidthPx(orbDiameterPx: Int, bleedPx: Int): Int {
        val visible = (orbDiameterPx * VISIBLE_FRACTION).toInt().coerceAtLeast(1)
        return (visible + bleedPx / 2).coerceAtLeast(1)
    }

    /** X offset that leaves the orb half off the snapped screen edge. */
    fun tuckedX(dockedRight: Boolean, boundsLeft: Int, boundsRight: Int, visibleWidthPx: Int): Int =
        if (dockedRight) boundsRight - visibleWidthPx else boundsLeft

    /** T15: fullscreen landscape videos/games hide the orb until the device returns to portrait. */
    fun shouldHideInFullscreenLandscape(orientation: Int, hideInFullscreen: Boolean): Boolean =
        hideInFullscreen && orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
}
