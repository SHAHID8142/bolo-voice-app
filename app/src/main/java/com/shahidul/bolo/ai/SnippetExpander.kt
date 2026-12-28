package com.shahidul.bolo.ai

import java.util.regex.Pattern

data class VoiceSnippetRule(
    val id: Long = 0L,
    val triggerPhrase: String,
    val expansionText: String,
)

/**
 * Deterministic voice macro / snippet expander (Chunk 4).
 * Replaces spoken trigger phrases (case-insensitive on ASCII triggers, boundary-aware on spaces/punctuation)
 * without calling an extra LLM roundtrip.
 */
object SnippetExpander {
    fun expand(input: String, snippets: List<VoiceSnippetRule>): String {
        if (input.isBlank() || snippets.isEmpty()) return input
        var output = input
        // Longest trigger first so "my work email" wins over "my email".
        val sorted = snippets
            .filter { it.triggerPhrase.isNotBlank() && it.expansionText.isNotBlank() }
            .sortedByDescending { it.triggerPhrase.trim().length }

        for (snippet in sorted) {
            val trigger = snippet.triggerPhrase.trim()
            val quoted = Pattern.quote(trigger)
            val pattern = if (trigger.all { it.code < 128 }) {
                Pattern.compile("(?<![\\p{L}\\p{N}_])$quoted(?![\\p{L}\\p{N}_])", Pattern.CASE_INSENSITIVE)
            } else {
                Pattern.compile("(?<=^|[\\s,.;:!?()\"'\\u0964])$quoted(?=$|[\\s,.;:!?()\"'\\u0964])")
            }
            output = pattern.matcher(output).replaceAll(java.util.regex.Matcher.quoteReplacement(snippet.expansionText))
        }
        return output
    }
}
