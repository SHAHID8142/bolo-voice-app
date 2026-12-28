package com.shahidul.bolo

import com.shahidul.bolo.overlay.OrbTuckPolicy
import com.shahidul.bolo.session.DictationPhase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** T14: orb edge auto-tuck rules. */
class OrbTuckPolicyTest {

    @Test
    fun tucksOnlyAfterThreeAndAHalfSecondsOfTrueIdle() {
        assertEquals(3_500L, OrbTuckPolicy.IDLE_TUCK_DELAY_MS)
        assertTrue(OrbTuckPolicy.shouldTuck(DictationPhase.IDLE, 0, quickBallOpen = false))
    }

    @Test
    fun neverTucksWhileActiveOrHoldingSegments() {
        assertFalse(OrbTuckPolicy.shouldTuck(DictationPhase.IDLE, 2, quickBallOpen = false))
        assertFalse(OrbTuckPolicy.shouldTuck(DictationPhase.RECORDING_HELD, 0, quickBallOpen = false))
        assertFalse(OrbTuckPolicy.shouldTuck(DictationPhase.RECORDING_LOCKED, 0, quickBallOpen = false))
        assertFalse(OrbTuckPolicy.shouldTuck(DictationPhase.PREPARING_SEND, 0, quickBallOpen = false))
    }

    @Test
    fun openQuickBallMenuKeepsTheOrbAwake() {
        assertFalse(OrbTuckPolicy.shouldTuck(DictationPhase.IDLE, 0, quickBallOpen = true))
    }

    @Test
    fun activeStateCoversRecordingSendingAndPendingSegments() {
        assertTrue(OrbTuckPolicy.isActive(DictationPhase.RECORDING_HELD, 0))
        assertTrue(OrbTuckPolicy.isActive(DictationPhase.PREPARING_SEND, 0))
        assertTrue(OrbTuckPolicy.isActive(DictationPhase.SEGMENTS_READY, 1))
        assertFalse(OrbTuckPolicy.isActive(DictationPhase.IDLE, 0))
    }

    @Test
    fun tuckedWindowKeepsOnlyHalfTheOrbTouchable() {
        val orb = 145 // 58dp @ 2.5x density
        val bleed = 105
        val width = OrbTuckPolicy.tuckedWindowWidthPx(orb, bleed)
        // Visible half (72) + half the bleed (52) = 124, well under the full 58dp+bleed window.
        assertEquals(124, width)
        assertTrue(width < orb + bleed)
        assertTrue(OrbTuckPolicy.TUCKED_ALPHA in 0.45f..0.50f)
    }

    @Test
    fun fullscreenLandscapeAutoHideHonoursTheSetting() {
        assertTrue(
            OrbTuckPolicy.shouldHideInFullscreenLandscape(
                android.content.res.Configuration.ORIENTATION_LANDSCAPE, hideInFullscreen = true
            )
        )
        assertFalse(
            OrbTuckPolicy.shouldHideInFullscreenLandscape(
                android.content.res.Configuration.ORIENTATION_PORTRAIT, hideInFullscreen = true
            )
        )
        assertFalse(
            OrbTuckPolicy.shouldHideInFullscreenLandscape(
                android.content.res.Configuration.ORIENTATION_LANDSCAPE, hideInFullscreen = false
            )
        )
    }

    @Test
    fun tuckedPositionSnapsToTheDockedEdge() {
        // Docked right -> left edge of the window sits at boundsRight - visibleWidth.
        assertEquals(1080 - 70, OrbTuckPolicy.tuckedX(true, boundsLeft = 0, boundsRight = 1080, visibleWidthPx = 70))
        // Docked left -> window starts at the left bound.
        assertEquals(0, OrbTuckPolicy.tuckedX(false, boundsLeft = 0, boundsRight = 1080, visibleWidthPx = 70))
    }
}
