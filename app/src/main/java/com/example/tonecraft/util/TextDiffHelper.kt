package com.example.tonecraft.util

import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.BackgroundColorSpan
import android.text.style.ForegroundColorSpan

/**
 * Word-level diff spans for the "Highlight Changes" toggle.
 * Core algorithm is pure; span coloring needs Android text APIs.
 */
object TextDiffHelper {

    data class DiffRange(val start: Int, val end: Int)

    /**
     * Returns character ranges in [rewritten] that differ from [original]
     * using a simple word-level LCS-inspired mark of non-matching tokens.
     */
    fun changedRanges(original: String, rewritten: String): List<DiffRange> {
        if (original == rewritten) return emptyList()
        if (rewritten.isEmpty()) return emptyList()

        val originalWords = tokenize(original)
        val rewrittenTokens = tokenizeWithRanges(rewritten)
        val originalSet = originalWords.map { it.lowercase() }.toSet()

        val ranges = mutableListOf<DiffRange>()
        for (token in rewrittenTokens) {
            if (token.text.isBlank()) continue
            val normalized = token.text.lowercase().trim('"', '\'', ',', '.', '!', '?', ';', ':')
            if (normalized.isEmpty()) continue
            if (normalized !in originalSet) {
                ranges += DiffRange(token.start, token.end)
            }
        }
        return mergeRanges(ranges)
    }

    fun highlightChanges(
        original: String,
        rewritten: String,
        highlightBgColor: Int,
        highlightFgColor: Int
    ): CharSequence {
        val ranges = changedRanges(original, rewritten)
        if (ranges.isEmpty()) return rewritten

        val builder = SpannableStringBuilder(rewritten)
        for (range in ranges) {
            if (range.start < 0 || range.end > builder.length || range.start >= range.end) continue
            builder.setSpan(
                BackgroundColorSpan(highlightBgColor),
                range.start,
                range.end,
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
            )
            builder.setSpan(
                ForegroundColorSpan(highlightFgColor),
                range.start,
                range.end,
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
            )
        }
        return builder
    }

    private data class Token(val text: String, val start: Int, val end: Int)

    private fun tokenize(text: String): List<String> =
        text.split(Regex("\\s+")).filter { it.isNotBlank() }

    private fun tokenizeWithRanges(text: String): List<Token> {
        val result = mutableListOf<Token>()
        val regex = Regex("\\S+")
        for (match in regex.findAll(text)) {
            result += Token(match.value, match.range.first, match.range.last + 1)
        }
        return result
    }

    private fun mergeRanges(ranges: List<DiffRange>): List<DiffRange> {
        if (ranges.isEmpty()) return emptyList()
        val sorted = ranges.sortedBy { it.start }
        val merged = mutableListOf<DiffRange>()
        var current = sorted.first()
        for (i in 1 until sorted.size) {
            val next = sorted[i]
            if (next.start <= current.end + 1) {
                current = DiffRange(current.start, maxOf(current.end, next.end))
            } else {
                merged += current
                current = next
            }
        }
        merged += current
        return merged
    }
}
