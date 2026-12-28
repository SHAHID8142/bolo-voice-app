package com.shahidul.bolo

import com.shahidul.bolo.ai.PromitoPromptBuilder
import com.shahidul.bolo.ui.components.BoloModeCatalog
import com.shahidul.bolo.ui.components.BoloTone
import com.shahidul.bolo.ui.components.OutputLanguage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** T13: three priority modes, Prompt Agent forces English, extras stay under More. */
class PriorityModesTest {

    private fun systemPrompt(
        modeId: String,
        language: OutputLanguage = OutputLanguage.AUTO,
    ) = PromitoPromptBuilder.buildStage2SystemInstruction(
        modeId = modeId,
        customMode = null,
        outputLanguage = language,
        tone = BoloTone.NEUTRAL,
        customVocab = emptyList(),
        spokenInstructionEnabled = true,
        hasClipboardContext = false,
    )

    @Test
    fun exactlyThreePriorityModesArePinnedByDefault() {
        val pinned = BoloModeCatalog.pinnedDefaults
        assertEquals(3, pinned.size)
        assertEquals(
            listOf("everyday", "prompt_agent", "bangla_compose"),
            pinned.map { it.id },
        )
        assertEquals(
            listOf("Everyday", "Prompt Agent", "Bangla Compose"),
            pinned.map { it.label },
        )
    }

    @Test
    fun allExistingExtraModesRemainAvailableUnderMore() {
        val extraIds = BoloModeCatalog.extraModes.map { it.id }
        listOf("raw", "polish", "prompt", "article", "email", "summary", "dev_feedback", "social")
            .forEach { assertTrue("Missing extra mode $it", it in extraIds) }
        assertEquals(3 + 8, BoloModeCatalog.all.size)
    }

    @Test
    fun promptAgentAlwaysEnforcesEnglishOutputEvenWhenBanglaIsSelected() {
        listOf(OutputLanguage.AUTO, OutputLanguage.BANGLA, OutputLanguage.ENGLISH).forEach { lang ->
            val sys = systemPrompt("prompt_agent", lang)
            assertTrue(
                "Prompt Agent must request English for $lang",
                sys.contains("Translate and polish the full meaning into fluent, natural English"),
            )
            assertFalse(
                "Prompt Agent must never request a Bangla translation for $lang",
                sys.contains("into natural Promito Bangla with proper"),
            )
        }
    }

    @Test
    fun promptAgentProvidesIntentSkeletonsAndStripsSelfCorrections() {
        val sys = systemPrompt("prompt_agent")
        assertTrue(sys.contains("Bug Fix -> Problem / Current Behavior / Expected Behavior / Constraints / Requested Output"))
        assertTrue(sys.contains("Feature or Build -> Goal / Context / Requirements / Constraints / Deliverable"))
        assertTrue(sys.contains("Planning or General -> Objective / Context / Key Requirements / Output Format"))
        assertTrue(sys.contains("self-corrections"))
        assertTrue(sys.contains("never invent facts"))
        // The only mention of that phrasing is the explicit prohibition.
        assertTrue(sys.contains("Never add filler"))
    }

    @Test
    fun everydayModeKeepsNaturalHumanToneWithoutLists() {
        val sys = systemPrompt("everyday")
        assertTrue(sys.contains("Everyday mode"))
        assertTrue(sys.contains("authentic human tone"))
        assertTrue(sys.contains("No headings, no bullet lists"))
    }

    @Test
    fun banglaComposeModeRequiresPromitoBanglaAndLongForm() {
        val sys = systemPrompt("bangla_compose")
        assertTrue(sys.contains("Bangla Compose mode"))
        assertTrue(sys.contains("Promito Bananriti"))
        assertTrue(sys.contains("long-form Bangla"))
        assertTrue(sys.contains("।"))
    }

    @Test
    fun extraModesKeepTheirPreviousGuidance() {
        assertTrue(systemPrompt("raw").contains("Raw mode"))
        assertTrue(systemPrompt("polish").contains("Polish mode"))
        assertTrue(systemPrompt("article").contains("Article mode"))
        assertTrue(systemPrompt("email").contains("Message & Email mode"))
        assertTrue(systemPrompt("summary").contains("Summary & Bullets mode"))
        assertTrue(systemPrompt("dev_feedback").contains("Dev Feedback mode"))
        assertTrue(systemPrompt("social").contains("Social Post mode"))
        assertTrue(systemPrompt("prompt").contains("Prompt mode"))
    }
}
