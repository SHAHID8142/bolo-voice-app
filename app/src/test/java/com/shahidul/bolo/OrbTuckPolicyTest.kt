package com.shahidul.bolo

import android.content.res.Configuration
import com.shahidul.bolo.overlay.OrbTuckPolicy
import com.shahidul.bolo.session.DictationPhase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** T14/T15: Edge handle tuck rules, edge-centered gesture exclusion, and landscape auto-hide. */
class OrbTuckPolicyTest {

    @Test
    fun tucksOnlyWhenNotRecordingOrSendingAndMenuClosed() {
        assertTrue(OrbTuckPolicy.shouldTuck(DictationPhase.IDLE, quickBallOpen = false))
        assertTrue(OrbTuckPolicy.shouldTuck(DictationPhase.SEGMENTS_READY, quickBallOpen = false))
        assertFalse(OrbTuckPolicy.shouldTuck(DictationPhase.IDLE, quickBallOpen = true))
        assertFalse(OrbTuckPolicy.shouldTuck(DictationPhase.RECORDING_HELD, quickBallOpen = false))
        assertFalse(OrbTuckPolicy.shouldTuck(DictationPhase.RECORDING_LOCKED, quickBallOpen = false))
        assertFalse(OrbTuckPolicy.shouldTuck(DictationPhase.PREPARING_SEND, quickBallOpen = false))
    }

    @Test
    fun gestureExclusionRectAnchorsOnDockedEdgeAndCentersVertically() {
        val rightRect = OrbTuckPolicy.computeGestureExclusionBox(
            viewWidth = 140,
            viewHeight = 200,
            dockedRight = true,
            exclusionPx = 96,
        )
        assertEquals(44, rightRect.left)
        assertEquals(140, rightRect.right)
        assertEquals(52, rightRect.top)
        assertEquals(148, rightRect.bottom)

        val leftRect = OrbTuckPolicy.computeGestureExclusionBox(
            viewWidth = 140,
            viewHeight = 200,
            dockedRight = false,
            exclusionPx = 96,
        )
        assertEquals(0, leftRect.left)
        assertEquals(96, leftRect.right)
        assertEquals(52, leftRect.top)
        assertEquals(148, leftRect.bottom)
    }

    @Test
    fun hidesOnlyInLandscapeWhenSettingEnabled() {
        assertTrue(OrbTuckPolicy.shouldHideInFullscreenLandscape(Configuration.ORIENTATION_LANDSCAPE, true))
        assertFalse(OrbTuckPolicy.shouldHideInFullscreenLandscape(Configuration.ORIENTATION_PORTRAIT, true))
        assertFalse(OrbTuckPolicy.shouldHideInFullscreenLandscape(Configuration.ORIENTATION_LANDSCAPE, false))
    }
}
