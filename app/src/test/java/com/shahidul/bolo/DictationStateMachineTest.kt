package com.shahidul.bolo

import com.shahidul.bolo.audio.SegmentDiskStore
import com.shahidul.bolo.session.DictationPhase
import com.shahidul.bolo.session.DictationStateMachine
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class DictationStateMachineTest {
    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun shortOrSilentClipIsDiscardedWithoutSaving_S6() = runTest {
        val store = SegmentDiskStore(tempFolder.root)
        val sm = DictationStateMachine(store)

        val f1 = sm.beginSegment(locked = false)!!
        f1.writeBytes(ByteArray(128) { 1 })
        sm.finishSegment(f1.absolutePath, durationMs = 200L, peakRms = 0.5f, cancelled = false)

        assertEquals(DictationPhase.IDLE, sm.state.value.phase)
        assertEquals(0, sm.state.value.segmentCount)
        assertFalse(f1.exists())

        val f2 = sm.beginSegment(locked = false)!!
        f2.writeBytes(ByteArray(128) { 0 })
        sm.finishSegment(f2.absolutePath, durationMs = 1_500L, peakRms = 0.001f, cancelled = false)

        assertEquals(DictationPhase.IDLE, sm.state.value.phase)
        assertEquals(0, sm.state.value.segmentCount)
        assertFalse(f2.exists())
    }

    @Test
    fun multiSegmentUndoAndCrashRecoverySurviveRestart_S9() = runTest {
        val store = SegmentDiskStore(tempFolder.root)
        val sm = DictationStateMachine(store)

        repeat(2) { idx ->
            val f = sm.beginSegment(locked = false)!!
            f.writeBytes(ByteArray(3200) { (idx + 1).toByte() })
            sm.finishSegment(f.absolutePath, durationMs = 1_200L, peakRms = 0.35f, cancelled = false)
        }
        assertEquals(2, sm.state.value.segmentCount)
        assertEquals(DictationPhase.SEGMENTS_READY, sm.state.value.phase)

        // Simulate app restart / process death recovery
        val smRestored = DictationStateMachine(store)
        smRestored.restoreFromDisk()
        assertEquals(2, smRestored.state.value.segmentCount)
        assertEquals(2_400L, smRestored.state.value.storedDurationMs)

        // Undo back to 1, then 0 -> IDLE
        smRestored.undoLastSegment()
        assertEquals(1, smRestored.state.value.segmentCount)
        smRestored.undoLastSegment()
        assertEquals(0, smRestored.state.value.segmentCount)
        assertEquals(DictationPhase.IDLE, smRestored.state.value.phase)
    }

    @Test
    fun warningAtNineMinAndAutoStopCapAtTenMin_S10() = runTest {
        val store = SegmentDiskStore(tempFolder.root)
        val sm = DictationStateMachine(store)

        val f1 = sm.beginSegment(locked = true)!!
        f1.writeBytes(ByteArray(6400) { 2 })
        val warnResult = sm.updateLiveMetrics(0.4f, DictationStateMachine.WARN_DURATION_MS, "Phone mic")
        assertEquals(DictationStateMachine.LimitTickResult.WARN_TRIGGERED, warnResult)
        assertTrue(sm.state.value.isWarningActive)

        val capResult = sm.updateLiveMetrics(0.4f, DictationStateMachine.MAX_DURATION_MS, "Phone mic")
        assertEquals(DictationStateMachine.LimitTickResult.CAP_REACHED, capResult)

        sm.finishSegment(f1.absolutePath, durationMs = DictationStateMachine.MAX_DURATION_MS, peakRms = 0.4f, cancelled = false)
        assertEquals(DictationPhase.LIMIT_REACHED, sm.state.value.phase)
        assertEquals(1, sm.state.value.segmentCount)

        // Cannot start another segment once 10:00 cap is hit
        assertNull(sm.beginSegment(locked = false))
    }

    @Test
    fun prepareBundleJoinsValidWavAndClearsPending_S7() = runTest {
        val store = SegmentDiskStore(tempFolder.root)
        val sm = DictationStateMachine(store)

        val f1 = sm.beginSegment(locked = false)!!
        f1.writeBytes(ByteArray(1000) { 7 })
        sm.finishSegment(f1.absolutePath, durationMs = 1_000L, peakRms = 0.5f, cancelled = false)

        val f2 = sm.beginSegment(locked = false)!!
        f2.writeBytes(ByteArray(2000) { 9 })
        sm.finishSegment(f2.absolutePath, durationMs = 2_000L, peakRms = 0.5f, cancelled = false)

        val bundle = sm.prepareBundleForSend()
        assertNotNull(bundle)
        assertEquals(44L + 3000L, bundle!!.totalBytes)
        assertEquals(2, bundle.segmentCount)
        assertEquals(3_000L, bundle.totalDurationMs)
        assertEquals(DictationPhase.IDLE, sm.state.value.phase)
        assertNull(store.restorePendingSession())
    }

    @Test
    fun clipboardEditArmsAndClearsOnDiscard() = runTest {
        val store = SegmentDiskStore(tempFolder.root)
        val sm = DictationStateMachine(store)

        sm.armClipboardEdit("Hello team, meeting moved to 4 PM.")
        assertEquals("Hello team, meeting moved to 4 PM.", sm.state.value.pendingClipboardContext)

        val f = sm.beginSegment(locked = true)!!
        f.writeBytes(ByteArray(3200) { 3 })
        sm.finishSegment(f.absolutePath, durationMs = 900L, peakRms = 0.4f, cancelled = false)
        assertEquals("Hello team, meeting moved to 4 PM.", sm.state.value.pendingClipboardContext)

        sm.discardSession()
        assertNull(sm.state.value.pendingClipboardContext)
        assertEquals(DictationPhase.IDLE, sm.state.value.phase)
    }

    @Test
    fun moveSessionToOutboxPreservesAudioAndFreesActiveSlot() = runTest {
        val store = SegmentDiskStore(tempFolder.root)
        val sm = DictationStateMachine(store)

        val f = sm.beginSegment(locked = true)!!
        f.writeBytes(ByteArray(2400) { 5 })
        sm.finishSegment(f.absolutePath, durationMs = 1_100L, peakRms = 0.45f, cancelled = false)
        val sid = sm.state.value.sessionId!!
        val segs = sm.state.value.segments

        val moved = store.moveSessionToOutbox(sid, segs)
        assertEquals(1, moved.size)
        assertTrue(java.io.File(moved[0].filePath).exists())
        assertFalse(f.exists())
        assertNull(store.restorePendingSession())

        store.deleteOutboxSession(sid)
        assertFalse(java.io.File(moved[0].filePath).exists())
    }

    @Test
    fun autoSendOnFinishTriggersImmediateSendWhenValidClipCompletes() = runTest {
        val store = SegmentDiskStore(tempFolder.root)
        val sm = DictationStateMachine(store)

        val f = sm.beginSegment(locked = false, quickMode = false)!!
        f.writeBytes(ByteArray(3200) { 4 })
        val shouldAutoSend = sm.finishSegment(
            filePath = f.absolutePath,
            durationMs = 1_500L,
            peakRms = 0.45f,
            cancelled = false,
            autoSendOnFinish = true,
        )
        assertTrue(shouldAutoSend)
        assertEquals(DictationPhase.SEGMENTS_READY, sm.state.value.phase)
    }
}
