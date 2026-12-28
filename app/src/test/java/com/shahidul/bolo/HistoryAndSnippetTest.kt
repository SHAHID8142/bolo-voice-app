package com.shahidul.bolo

import com.shahidul.bolo.ai.DictationPipeline
import com.shahidul.bolo.ai.SnippetExpander
import com.shahidul.bolo.ai.VoiceSnippetRule
import com.shahidul.bolo.data.BoloSettings
import com.shahidul.bolo.data.db.HistoryRepository
import com.shahidul.bolo.ui.components.RecordingFinishAction
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HistoryAndSnippetTest {

    @Test
    fun snippetExpanderSubstitutesEnglishAndBanglaTriggersSafely() {
        val rules = listOf(
            VoiceSnippetRule(1L, "my email", "shahidul@example.com"),
            VoiceSnippetRule(2L, "my work email", "work.shahidul@company.io"),
            VoiceSnippetRule(3L, "আমার ঠিকানা", "বনানী, ঢাকা ১২১৩"),
        )
        val input = "Send to my work email or my email, এবং ডেলিভারি হবে আমার ঠিকানা।"
        val out = SnippetExpander.expand(input, rules)
        assertEquals(
            "Send to work.shahidul@company.io or shahidul@example.com, এবং ডেলিভারি হবে বনানী, ঢাকা ১২১৩।",
            out,
        )
    }

    @Test
    fun snippetExpanderHandlesDollarAndBackslashReplacementWithoutCrash() {
        val rules = listOf(
            VoiceSnippetRule(1L, "price tag", "$100 \\ net"),
        )
        val out = SnippetExpander.expand("Final price tag today.", rules)
        assertEquals("Final $100 \\ net today.", out)
    }

    @Test
    fun snippetExpanderRespectsWordBoundaries() {
        val rules = listOf(
            VoiceSnippetRule(1L, "sig", "Best regards, Shahidul"),
        )
        val out = SnippetExpander.expand("Signal received. sig", rules)
        assertEquals("Signal received. Best regards, Shahidul", out)
    }

    @Test
    fun stage2FallbackChainIncludesBackupFlashModelsWithoutDuplicates() {
        assertEquals(
            listOf("gemini-3.5-flash-lite", "gemini-3.5-flash"),
            DictationPipeline.stage2FallbackChain(BoloSettings.DEFAULT_STAGE2_MODEL),
        )
        assertEquals(
            listOf("gemini-3.8-flash", "gemini-3.5-flash-lite", "gemini-3.5-flash"),
            DictationPipeline.stage2FallbackChain("gemini-3.8-flash"),
        )
        assertEquals(
            listOf("gemini-3.5-flash", "gemini-3.5-flash-lite"),
            DictationPipeline.stage2FallbackChain("gemini-3.5-flash"),
        )
        assertEquals(RecordingFinishAction.READY_PILL, BoloSettings().finishAction)
        assertTrue(HistoryRepository.SOURCE_OFFLINE_QUEUE == "OFFLINE_QUEUE")
    }
}
