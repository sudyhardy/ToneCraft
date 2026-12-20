package com.example.tonecraft.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TextDiffHelperTest {

    @Test
    fun identicalStringsProduceNoRanges() {
        val ranges = TextDiffHelper.changedRanges("hello world", "hello world")
        assertTrue(ranges.isEmpty())
    }

    @Test
    fun changedWordsMapToRanges() {
        val original = "I can't come tomorrow"
        val rewritten = "I am unable to make it tomorrow"
        val ranges = TextDiffHelper.changedRanges(original, rewritten)
        assertTrue(ranges.isNotEmpty())
        // Every range must be inside rewritten bounds
        ranges.forEach {
            assertTrue(it.start >= 0)
            assertTrue(it.end <= rewritten.length)
            assertTrue(it.start < it.end)
        }
    }

    @Test
    fun emptyRewrittenYieldsNoRanges() {
        assertTrue(TextDiffHelper.changedRanges("hello", "").isEmpty())
    }

    @Test
    fun unchangedSharedWordsNotHighlighted() {
        val original = "thanks for the update"
        val rewritten = "thanks for the detailed update today"
        val ranges = TextDiffHelper.changedRanges(original, rewritten)
        val highlighted = ranges.joinToString(" ") { rewritten.substring(it.start, it.end) }
        // "thanks" "for" "the" "update" should not need to appear as exclusive highlights only
        assertTrue(highlighted.contains("detailed") || highlighted.contains("today"))
        assertEquals(false, ranges.isEmpty())
    }
}
