package com.shahidul.bolo

import com.shahidul.bolo.ai.GeminiRestClient
import com.shahidul.bolo.ai.PromitoPromptBuilder
import com.shahidul.bolo.data.CustomModeSpec
import com.shahidul.bolo.data.QuotaMeterStore
import com.shahidul.bolo.data.StoredApiKey
import com.shahidul.bolo.data.maskApiKey
import com.shahidul.bolo.ui.components.BoloTone
import com.shahidul.bolo.ui.components.OutputLanguage
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class GeminiPipelineTest {

    @Test
    fun stage1InteractionPayloadMatchesOfficialSchemaAndSupports1000Vocab() {
        val vocab1100 = (1..1100).map { "Term$it" }
        val json = PromitoPromptBuilder.buildStage1InteractionPayload(
            modelId = "gemini-transcribe-1",
            audioBase64 = "T2dnUw==",
            mimeType = "audio/ogg",
            customVocab = vocab1100,
            verbatimMode = false,
            includeTranscriptionConfig = true,
        )
        val root = JSONObject(json)
        assertEquals("gemini-transcribe-1", root.getString("model"))
        val audioInput = root.getJSONArray("input").getJSONObject(0)
        assertEquals("audio", audioInput.getString("type"))
        assertEquals("audio/ogg", audioInput.getString("mime_type"))
        assertEquals("T2dnUw==", audioInput.getString("data"))

        val tCfg = root.getJSONObject("generation_config").getJSONObject("transcription_config")
        assertEquals("smart", tCfg.getJSONObject("mode").getString("type"))
        assertEquals(1000, tCfg.getJSONArray("custom_vocabulary").length())

        val flashFallback = JSONObject(
            PromitoPromptBuilder.buildStage1AudioPayload(
                audioBase64 = "T2dnUw==",
                mimeType = "audio/ogg",
                customVocab = vocab1100,
                includeThinkingBudgetZero = true,
            )
        )
        val flashGen = flashFallback.getJSONObject("generationConfig")
        assertFalse(flashGen.has("transcription_config"))
        assertEquals(0, flashGen.getJSONObject("thinkingConfig").getInt("thinkingBudget"))
    }

    @Test
    fun stage2PayloadEnforcesPromitoBanglaTranslateModesAndThinkingBudgetZero() {
        val json = PromitoPromptBuilder.buildStage2TextPayload(
            rawTranscript = "আজকে মুকিম অ্যাপে প্রচন্ড ভালো কাজ হইছে.",
            modeId = "article",
            customMode = null,
            outputLanguage = OutputLanguage.ENGLISH,
            tone = BoloTone.FORMAL,
            customVocab = listOf("MUQIME", "SADS", "ChatGPT"),
            spokenInstructionEnabled = true,
            clipboardContext = null,
            includeThinkingBudgetZero = true,
        )
        val root = JSONObject(json)
        val sys = root.getJSONObject("system_instruction")
            .getJSONArray("parts").getJSONObject(0).getString("text")

        assertTrue(sys.contains("প্রমিত"))
        assertTrue(sys.contains("।"))
        assertTrue(sys.contains("Translate and polish the full meaning into fluent, natural English"))
        assertTrue(sys.contains("Formal"))
        assertTrue(sys.contains("Article mode"))
        assertTrue(sys.contains("MUQIME, SADS, ChatGPT"))

        val thinkingBudget = root.getJSONObject("generationConfig")
            .getJSONObject("thinkingConfig").getInt("thinkingBudget")
        assertEquals(0, thinkingBudget)
    }

    @Test
    fun stage2SupportsCustomModeAndEditClipboardWithLengthCap() {
        val hugeClip = "A".repeat(12_000)
        val custom = CustomModeSpec("custom_1", "Client Brief", "Rewrite as a concise 3-bullet client update.")
        val json = PromitoPromptBuilder.buildStage2TextPayload(
            rawTranscript = "Reply politely and ask for feedback.",
            modeId = custom.id,
            customMode = custom,
            outputLanguage = OutputLanguage.BANGLA,
            tone = BoloTone.NEUTRAL,
            customVocab = emptyList(),
            spokenInstructionEnabled = false,
            clipboardContext = hugeClip,
            includeThinkingBudgetZero = true,
        )
        val root = JSONObject(json)
        val userText = root.getJSONArray("contents").getJSONObject(0)
            .getJSONArray("parts").getJSONObject(0).getString("text")
        assertTrue(userText.contains("<copied_text>"))
        assertTrue(userText.contains("<voice_instruction>"))
        // 8000 char clip cap keeps payload bounded
        assertTrue(userText.length < 8_300)
    }

    @Test
    fun redTeamResponseExtractorStripsThoughtPartsAndParsesInteractionsSteps() {
        val responseJson = """
            {
              "candidates": [
                {
                  "content": {
                    "parts": [
                      { "thought": true, "text": "Internal chain of thought that must never reach clipboard." },
                      { "text": "আজকে MUQIME অ্যাপে নতুন কাজ শুরু করলাম।" }
                    ]
                  }
                }
              ]
            }
        """.trimIndent()
        assertEquals("আজকে MUQIME অ্যাপে নতুন কাজ শুরু করলাম।", GeminiRestClient.extractCandidateText(responseJson))

        val stepsJson = """
            {
              "status": "completed",
              "steps": [
                { "type": "thought", "signature": "sig" },
                { "type": "model_output", "content": [{ "type": "text", "text": "SADS এবং MUQIME ঠিকমতো এসেছে।" }] }
              ]
            }
        """.trimIndent()
        assertEquals("SADS এবং MUQIME ঠিকমতো এসেছে।", GeminiRestClient.extractCandidateText(stepsJson))

        val arrayErrorJson = """[{"error":{"code":400,"message":"API key not valid."}}]"""
        assertEquals("API key not valid.", GeminiRestClient.extractErrorMessage(arrayErrorJson))

        assertNull(GeminiRestClient.extractCandidateText("{\"candidates\":[]}"))
        assertNull(GeminiRestClient.extractCandidateText("not-json"))
    }

    @Test
    fun redTeamApiKeyMaskingNeverExposesPlaintextInToString() {
        val fakeKey = "AIzaSyFakeKeyForUnitTestOnly1234567890"
        val stored = StoredApiKey("id1", "Primary", fakeKey, 1000L)
        assertEquals("AIza\u2022\u2022\u2022\u20227890", maskApiKey(fakeKey))
        assertFalse(stored.toString().contains(fakeKey))
        assertTrue(stored.toString().contains("AIza\u2022\u2022\u2022\u20227890"))
    }

    @Test
    fun quotaMeterUsesPacificTimeMidnightBoundary() {
        // 2026-12-28 07:59:59 UTC == 2026-12-27 23:59:59 PST (America/Los_Angeles UTC-8)
        assertEquals("2026-12-27", QuotaMeterStore.currentPtDate(Instant.parse("2026-12-28T07:59:59Z")))
        // 2026-12-28 08:00:01 UTC == 2026-12-28 00:00:01 PST
        assertEquals("2026-12-28", QuotaMeterStore.currentPtDate(Instant.parse("2026-12-28T08:00:01Z")))
    }

    @Test
    fun stage2CoversAllModesAndBanglaTargetTranslation() {
        val modes = listOf("raw", "polish", "prompt", "article", "email", "summary", "dev_feedback", "social")
        modes.forEach { modeId ->
            val sys = PromitoPromptBuilder.buildStage2SystemInstruction(
                modeId = modeId,
                customMode = null,
                outputLanguage = OutputLanguage.BANGLA,
                tone = BoloTone.NEUTRAL,
                customVocab = emptyList(),
                spokenInstructionEnabled = true,
                hasClipboardContext = false,
            )
            assertTrue("Missing Promito Bangla rule in mode $modeId", sys.contains("প্রমিত"))
            assertTrue("Missing Cholito translation instruction in mode $modeId", sys.contains("চলিত রীতি"))
        }
    }
}
