package com.shahidul.bolo.ai

import com.shahidul.bolo.data.CustomModeSpec
import com.shahidul.bolo.data.CustomVocabAndModesStore
import com.shahidul.bolo.ui.components.BoloModeCatalog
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
        // T10: tightened for lower token count and faster Stage 2.
        appendLine("Output ONLY the final ready-to-paste text. No preamble, no explanation, no code fences.")
        appendLine("Bangla orthography: follow Bangla Academy Promito Bananriti (বাংলা একাডেমি প্রমিত বানানরীতি). End Bangla sentences with dari (।), never ASCII (.). Use natural Cholito (চলিত রীতি), never archaic Sadhu. Fix phonetic spellings (প্রচণ্ড, তৈরি, কী/কি). Keep English brands, code and technical terms in Latin.")
        // T13: Prompt Agent always answers in English, whatever the Output Language chip says.
        val effectiveLanguage = if (modeId == BoloModeCatalog.PROMPT_AGENT_ID) {
            OutputLanguage.ENGLISH
        } else {
            outputLanguage
        }
        append("Output language: ")
        when (effectiveLanguage) {
            OutputLanguage.AUTO ->
                appendLine("keep the speaker's mix — Bangla as Promito Bangla, English as English, Banglish stays natural.")
            OutputLanguage.ENGLISH ->
                appendLine("Translate and polish the full meaning into fluent, natural English.")
            OutputLanguage.BANGLA ->
                appendLine("Translate and polish the full meaning into natural Promito Bangla with proper । punctuation.")
        }
        appendLine("Tone: ${tone.label} — ${toneGuidance(tone)}.")
        if (hasClipboardContext) {
            appendLine("Task: apply the <voice_instruction> to <copied_text> (rewrite, polish, translate, or reply as instructed).")
        } else {
            appendLine(modeGuidance(modeId, customMode, spokenInstructionEnabled))
        }
        if (customVocab.isNotEmpty()) {
            appendLine("Custom vocabulary (exact spelling): ${customVocab.take(200).joinToString(", ")}")
        }
        append("Faithfulness: never invent facts, numbers, names or promises.")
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
            BoloModeCatalog.EVERYDAY_ID ->
                "Everyday mode: natural, flowing Bangla, English or Banglish exactly as a real person would type it in a chat or social post. Remove fillers, stutters and false starts; fix spelling and punctuation; keep the speaker's authentic human tone. No headings, no bullet lists."
            BoloModeCatalog.PROMPT_AGENT_ID -> buildString {
                append("Prompt Agent mode: always produce a precise, structured English prompt for an AI or coding agent (Claude, ChatGPT, Gemini, Cursor). ")
                append("Detect the intent and use exactly one skeleton: ")
                append("Bug Fix -> Problem / Current Behavior / Expected Behavior / Constraints / Requested Output. ")
                append("Feature or Build -> Goal / Context / Requirements / Constraints / Deliverable. ")
                append("Planning or General -> Objective / Context / Key Requirements / Output Format. ")
                append("Apply the speaker's self-corrections and keep only the final intent. ")
                append("Never add filler such as 'Act as a world-class engineer', and never invent facts, libraries or requirements.")
            }
            BoloModeCatalog.BANGLA_COMPOSE_ID ->
                "Bangla Compose mode: long-form Bangla writing in strict Bangla Academy Promito Bananriti, with accurate punctuation (। , ? ! — quotes) and clean paragraphs or short subheadings where they help. Never invent facts or details."
            "raw" -> "- Raw mode: Keep the speaker's exact words and sentence order with minimal edits; fix only Promito Bangla spelling, punctuation (।), and custom vocabulary casing."
            "polish" -> buildString {
                append("Polish mode: drop fillers, stutters and false starts; tighten grammar and punctuation, stay 100% faithful.")
                if (spokenInstructionEnabled) {
                    append(" Spoken instruction override: if the speaker opens with a formatting directive, follow it and remove the framing phrase.")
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
