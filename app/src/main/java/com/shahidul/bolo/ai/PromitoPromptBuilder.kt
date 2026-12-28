package com.shahidul.bolo.ai

import com.shahidul.bolo.data.CustomModeSpec
import com.shahidul.bolo.data.CustomVocabAndModesStore
import com.shahidul.bolo.ui.components.BoloTone
import com.shahidul.bolo.ui.components.OutputLanguage
import org.json.JSONArray
import org.json.JSONObject

/**
 * Pure-Kotlin prompt and JSON payload builder for Bolo's 2-stage Gemini pipeline (Contract §4):
 * - Stage 1: gemini-transcribe-1 (or Flash audio fallback) with custom_vocabulary
 * - Stage 2: Text-only Flash (thinkingBudget: 0) enforcing Promito Bangla, Output Language, Tone,
 *            Manual Modes, Spoken Instruction Override, and Edit/Reply Clipboard.
 */
object PromitoPromptBuilder {

    /**
     * Official Gemini Interactions API payload for gemini-transcribe-1 (`POST /v1beta/interactions`,
     * verified against ai.google.dev 2026-12-28). Supports up to 1,000 custom_vocabulary terms and
     * `mode: {"type": "smart" | "verbatim"}`.
     */
    fun buildStage1InteractionPayload(
        modelId: String,
        audioBase64: String,
        mimeType: String,
        customVocab: List<String>,
        verbatimMode: Boolean,
        includeTranscriptionConfig: Boolean = true,
    ): String {
        val body = JSONObject()
            .put("model", modelId.trim().removePrefix("models/"))
            .put(
                "input",
                JSONArray().put(
                    JSONObject()
                        .put("type", "audio")
                        .put("mime_type", mimeType)
                        .put("data", audioBase64)
                )
            )

        if (includeTranscriptionConfig) {
            val tCfg = JSONObject()
                .put("mode", JSONObject().put("type", if (verbatimMode) "verbatim" else "smart"))
            val terms = customVocab.take(CustomVocabAndModesStore.MAX_VOCAB_TERMS)
            if (terms.isNotEmpty()) {
                val arr = JSONArray()
                terms.forEach { arr.put(it) }
                tCfg.put("custom_vocabulary", arr)
            }
            body.put("generation_config", JSONObject().put("transcription_config", tCfg))
        }
        return body.toString()
    }

    /**
     * Standard generateContent audio payload for Gemini Flash audio fallback (`thinkingBudget: 0`,
     * verified on `:generateContent` — does not emit `transcription_config` since that field lives on `/v1beta/interactions`).
     */
    fun buildStage1AudioPayload(
        audioBase64: String,
        mimeType: String,
        customVocab: List<String>,
        includeThinkingBudgetZero: Boolean,
    ): String {
        val priorityTerms = customVocab.take(CustomVocabAndModesStore.STAGE1_PRIORITY_BIAS_CAP)
        val vocabHint = if (priorityTerms.isNotEmpty()) {
            " Preserve exact spelling of these terms if spoken: ${priorityTerms.joinToString(", ")}."
        } else {
            ""
        }
        val promptText = "Transcribe this audio accurately in the exact language(s) spoken " +
            "(Bangla, English, or mixed Banglish). Do not translate or summarize.$vocabHint"

        val parts = JSONArray()
            .put(
                JSONObject().put(
                    "inline_data",
                    JSONObject()
                        .put("mime_type", mimeType)
                        .put("data", audioBase64)
                )
            )
            .put(JSONObject().put("text", promptText))

        val body = JSONObject().put(
            "contents",
            JSONArray().put(
                JSONObject()
                    .put("role", "user")
                    .put("parts", parts)
            )
        )

        val genConfig = JSONObject()
        if (includeThinkingBudgetZero) {
            genConfig.put("thinkingConfig", JSONObject().put("thinkingBudget", 0))
            genConfig.put("temperature", 0.1)
        }
        if (genConfig.length() > 0) {
            body.put("generationConfig", genConfig)
        }
        return body.toString()
    }

    fun buildStage2TextPayload(
        rawTranscript: String,
        modeId: String,
        customMode: CustomModeSpec?,
        outputLanguage: OutputLanguage,
        tone: BoloTone,
        customVocab: List<String>,
        spokenInstructionEnabled: Boolean,
        clipboardContext: String? = null,
        includeThinkingBudgetZero: Boolean = true,
    ): String {
        val systemPrompt = buildStage2SystemInstruction(
            modeId = modeId,
            customMode = customMode,
            outputLanguage = outputLanguage,
            tone = tone,
            customVocab = customVocab,
            spokenInstructionEnabled = spokenInstructionEnabled,
            hasClipboardContext = !clipboardContext.isNullOrBlank(),
        )

        val userText = if (!clipboardContext.isNullOrBlank()) {
            val clipped = clipboardContext.trim().take(MAX_CLIPBOARD_CONTEXT_CHARS)
            "<copied_text>\n$clipped\n</copied_text>\n\n<voice_instruction>\n${rawTranscript.trim()}\n</voice_instruction>"
        } else {
            "<transcript>\n${rawTranscript.trim()}\n</transcript>"
        }

        val genConfig = JSONObject().put("temperature", 0.2)
        if (includeThinkingBudgetZero) {
            genConfig.put("thinkingConfig", JSONObject().put("thinkingBudget", 0))
        }

        return JSONObject()
            .put(
                "system_instruction",
                JSONObject().put("parts", JSONArray().put(JSONObject().put("text", systemPrompt)))
            )
            .put(
                "contents",
                JSONArray().put(
                    JSONObject()
                        .put("role", "user")
                        .put("parts", JSONArray().put(JSONObject().put("text", userText)))
                )
            )
            .put("generationConfig", genConfig)
            .toString()
    }

    fun buildStage2SystemInstruction(
        modeId: String,
        customMode: CustomModeSpec?,
        outputLanguage: OutputLanguage,
        tone: BoloTone,
        customVocab: List<String>,
        spokenInstructionEnabled: Boolean,
        hasClipboardContext: Boolean,
    ): String = buildString {
        appendLine("You are Bolo's precision Bangla-English writing engine. Output ONLY the final ready-to-paste text — zero preamble, zero explanation, zero markdown code fences.")
        appendLine()
        appendLine("MANDATORY BANGLA ORTHOGRAPHY (Promito Bangla):")
        appendLine("- Whenever writing Bangla, strictly follow Bangla Academy Promito Bananriti (বাংলা একাডেমি প্রমিত বানানরীতি).")
        appendLine("- Always use Bangla dari (।) to end Bangla sentences — NEVER ASCII periods (.) in Bangla prose.")
        appendLine("- Use natural contemporary Cholito Bangla (চলিত রীতি), never archaic Sadhu forms.")
        appendLine("- Fix phonetic or non-standard spellings (e.g., প্রচণ্ড not প্রচন্ড, তৈরি not তৈরী, সঠিক কী/কি distinction).")
        appendLine("- Keep English brand names, software terms, and technical identifiers in exact Latin spelling unless explicitly asked to transliterate.")
        appendLine()
        appendLine("OUTPUT LANGUAGE:")
        when (outputLanguage) {
            OutputLanguage.AUTO ->
                appendLine("- Keep the speaker's natural language(s): Bangla stays Promito Bangla, English stays English, mixed Banglish stays naturally mixed.")
            OutputLanguage.ENGLISH ->
                appendLine("- Translate and polish the full meaning into fluent, natural English in one step.")
            OutputLanguage.BANGLA ->
                appendLine("- Translate and polish the full meaning into natural, fluent Promito Bangla (চলিত রীতি with proper । punctuation) in one step.")
        }
        appendLine()
        appendLine("TONE: ${tone.label} (${toneGuidance(tone)})")
        appendLine()
        if (hasClipboardContext) {
            appendLine("TASK (EDIT / REPLY CLIPBOARD):")
            appendLine("- Apply the speaker's <voice_instruction> to <copied_text> (rewrite, polish, translate, or draft a reply as instructed). Never invent unstated facts.")
        } else {
            appendLine("MODE RULES:")
            appendLine(modeGuidance(modeId, customMode, spokenInstructionEnabled))
        }
        if (customVocab.isNotEmpty()) {
            val vocabSlice = customVocab.take(200).joinToString(", ")
            appendLine()
            appendLine("CUSTOM VOCABULARY (fix phonetic mishearings to these exact spellings): $vocabSlice")
        }
        appendLine()
        appendLine("STRICT FAITHFULNESS: Never invent facts, numbers, names, or promises not present in the input.")
    }.trim()

    private fun toneGuidance(tone: BoloTone): String = when (tone) {
        BoloTone.CASUAL -> "warm, conversational, friendly, and concise"
        BoloTone.NEUTRAL -> "clear, direct, balanced everyday professional"
        BoloTone.FORMAL -> "polished, respectful, executive, and well-structured"
    }

    private fun modeGuidance(
        modeId: String,
        customMode: CustomModeSpec?,
        spokenInstructionEnabled: Boolean,
    ): String {
        if (customMode != null) {
            return "- Custom mode '${customMode.label}': ${customMode.instruction}"
        }
        return when (modeId) {
            "raw" -> "- Raw mode: Keep the speaker's exact words and sentence order with minimal edits; fix only Promito Bangla spelling, punctuation (।), and custom vocabulary casing."
            "polish" -> buildString {
                append("- Polish mode: Remove fillers, stutters, and false starts; tighten grammar and punctuation while staying 100% faithful to the meaning.")
                if (spokenInstructionEnabled) {
                    append("\n- Spoken instruction override: If the speaker begins with an explicit formatting directive (e.g., 'rewrite this as a prompt', 'এটি ইমেইল হিসেবে লিখে দাও'), follow that directive and remove the framing phrase from the final output.")
                }
            }
            "prompt" -> "- Prompt mode: Rewrite into a clear, structured, actionable AI prompt (goal, key constraints, expected output) using only the speaker's real requirements."
            "article" -> "- Article mode: Format as a clean, readable editorial draft with a concise title and well-paced paragraphs."
            "email" -> "- Message & Email mode: Format as a ready-to-send message or email with clear opening, concise body, and appropriate closing."
            "summary" -> "- Summary & Bullets mode: Distill into crisp, scannable bullet points capturing every key point and action item."
            "dev_feedback" -> "- Dev Feedback mode: Structure into clear engineering notes (Issue / Detail / Expected fix), preserving exact code identifiers, product names, and technical terms."
            "social" -> "- Social Post mode: Shape into an engaging, concise social media post with clean rhythm and zero emoji or hashtag spam."
            else -> "- Polish mode: Clean up fillers and tighten clarity while preserving exact meaning."
        }
    }

    const val MAX_CLIPBOARD_CONTEXT_CHARS = 8_000
}
