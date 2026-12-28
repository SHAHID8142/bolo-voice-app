package com.shahidul.bolo

import com.shahidul.bolo.ai.PromitoBanglaPostProcessor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** T12: deterministic Promito Bangla post-processing. */
class PromitoBanglaPostProcessorTest {

    @Test
    fun asciiPeriodAfterBanglaSentenceBecomesDari() {
        assertEquals(
            "আজ আমি অফিসে যাচ্ছি। তুমি কেমন আছো?",
            PromitoBanglaPostProcessor.process("আজ আমি অফিসে যাচ্ছি. তুমি কেমন আছো?"),
        )
        // Sentence-final period at the very end of the text.
        assertEquals(
            "এটি একটি পরীক্ষা।",
            PromitoBanglaPostProcessor.process("এটি একটি পরীক্ষা."),
        )
    }

    @Test
    fun decimalsAreNeverTouched() {
        val out = PromitoBanglaPostProcessor.process("দাম ৩.১৪ এবং 3.14 দুটোই থাকবে.")
        assertTrue(out.contains("৩.১৪"))
        assertTrue(out.contains("3.14"))
        assertFalse(out.contains("৩।১৪"))
        assertFalse(out.contains("3।14"))
    }

    @Test
    fun versionsUrlsAndFileNamesAreNeverTouched() {
        val text = "নতুন v0.5 আসছে, দেখো https://example.com/a.html এবং ফাইল Main.kt খোলো."
        val out = PromitoBanglaPostProcessor.process(text)
        assertTrue(out.contains("v0.5"))
        assertTrue(out.contains("https://example.com/a.html"))
        assertTrue(out.contains("Main.kt"))
        // Only the Bangla sentence ending became a dari.
        assertTrue(out.endsWith("।"))
    }

    @Test
    fun englishAbbreviationsAndSentencesStayIntact() {
        val out = PromitoBanglaPostProcessor.process("Use e.g. this file. Then check Main.kt.")
        assertEquals("Use e.g. this file. Then check Main.kt.", out)
    }

    @Test
    fun punctuationSpacingIsNormalised() {
        assertEquals(
            "হ্যাঁ, এটা ঠিক। তুমি কি যাবে? যাও!",
            PromitoBanglaPostProcessor.process("হ্যাঁ , এটা ঠিক । তুমি কি যাবে ? যাও !"),
        )
    }

    @Test
    fun gluedPunctuationGetsASingleSpaceAfter() {
        assertEquals(
            "হ্যাঁ, এটা ঠিক। তুমি কি যাবে?",
            PromitoBanglaPostProcessor.process("হ্যাঁ,এটা ঠিক।তুমি কি যাবে?"),
        )
    }

    @Test
    fun redundantSpacesAndBlankLinesAreCollapsed() {
        val out = PromitoBanglaPostProcessor.process("প্রথম লাইন।   \n\n\n\n  দ্বিতীয় লাইন।")
        assertTrue(out.contains("\n\n"))
        assertFalse(out.contains("\n\n\n"))
        assertFalse(out.contains("  "))
    }

    @Test
    fun thousandsSeparatorsAreNotBroken() {
        val out = PromitoBanglaPostProcessor.process("দাম 1,000 টাকা।")
        assertTrue(out.contains("1,000"))
    }

    @Test
    fun pureEnglishTextIsReturnedUnchanged() {
        val english = "This is plain English. Nothing to change here, really."
        assertEquals(english, PromitoBanglaPostProcessor.processIfBangla(english))
        assertFalse(PromitoBanglaPostProcessor.containsBangla(english))
    }

    @Test
    fun banglishOutputStillGetsDariOnlyAfterBangla() {
        val out = PromitoBanglaPostProcessor.processIfBangla("Ami bhalo achi. Tumi kemon acho?")
        // Banglish is Latin script, so no dari is invented.
        assertEquals("Ami bhalo achi. Tumi kemon acho?", out)
    }
}
