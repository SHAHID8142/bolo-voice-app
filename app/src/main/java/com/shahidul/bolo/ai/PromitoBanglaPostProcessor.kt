package com.shahidul.bolo.ai

/**
 * T12: deterministic, rule-based clean-up of Stage 2 output.
 *
 * Fixes the mechanical things a language model still gets wrong in Bangla prose without ever
 * touching meaning:
 *  - ASCII `.` that ends a Bangla sentence becomes a Bangla dari `।`
 *  - punctuation spacing is normalised (no space before `। , ? !`, one space after)
 *  - redundant spaces and excessive blank lines are collapsed
 *
 * Hard guarantees: decimals (`3.14`), versions (`v0.5`), URLs, file names (`Main.kt`) and English
 * abbreviations are never rewritten, because a `.` is only converted when the character before it
 * is Bangla script and it is immediately followed by whitespace or end-of-text.
 */
object PromitoBanglaPostProcessor {

    private val MULTI_SPACE = Regex("[ \\t]{2,}")
    private val SPACE_BEFORE_PUNCT = Regex("\\s+([।,?!])")
    private val SPACE_AROUND_NEWLINE = Regex("[ \\t]*\\n[ \\t]*")
    private val EXCESS_BLANK_LINES = Regex("\\n{3,}")

    /** Dari plus ASCII , ? ! when they are glued to the following word (never digits). */
    private val GLUED_AFTER_DARI = Regex("([।])(?=[^\\s।,?!\\)\\]”’])")
    private val GLUED_AFTER_ASCII = Regex("([,?!])(?=[^\\s,?!\\)\\]\\d])")

    fun process(text: String): String {
        if (text.isBlank()) return text
        var out = replaceBanglaSentencePeriods(text)
        out = SPACE_BEFORE_PUNCT.replace(out, "$1")
        out = SPACE_AROUND_NEWLINE.replace(out, "\n")
        out = MULTI_SPACE.replace(out, " ")
        out = GLUED_AFTER_DARI.replace(out, "$1 ")
        out = GLUED_AFTER_ASCII.replace(out, "$1 ")
        out = EXCESS_BLANK_LINES.replace(out, "\n\n")
        return out.trim()
    }

    /** Applies the processor only when the text actually contains Bangla script. */
    fun processIfBangla(text: String): String =
        if (containsBangla(text)) process(text) else text

    fun containsBangla(text: String): Boolean = text.any { isBangla(it) }

    private fun replaceBanglaSentencePeriods(text: String): String {
        val sb = StringBuilder(text.length)
        var i = 0
        while (i < text.length) {
            val c = text[i]
            if (c == '.') {
                val prev = lastNonSpace(text, i)
                val next = text.getOrNull(i + 1)
                val atBoundary = next == null || next.isWhitespace()
                if (prev != null && isBangla(prev) && atBoundary) {
                    sb.append('।')
                    i++
                    continue
                }
            }
            sb.append(c)
            i++
        }
        return sb.toString()
    }

    private fun lastNonSpace(text: String, index: Int): Char? {
        var i = index - 1
        while (i >= 0) {
            if (!text[i].isWhitespace()) return text[i]
            i--
        }
        return null
    }

    private fun isBangla(c: Char): Boolean = c in '\u0980'..'\u09FF'
}
