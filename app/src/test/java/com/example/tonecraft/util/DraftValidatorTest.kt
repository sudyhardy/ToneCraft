package com.example.tonecraft.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DraftValidatorTest {

    @Test
    fun rejectsNullAndBlank() {
        assertFalse(DraftValidator.validate(null).isValid)
        assertFalse(DraftValidator.validate("").isValid)
        assertFalse(DraftValidator.validate("   ").isValid)
        assertEquals(
            "Write at least a few words to rewrite",
            DraftValidator.validate("  ").errorMessage
        )
    }

    @Test
    fun rejectsTooShort() {
        val result = DraftValidator.validate("hi")
        assertFalse(result.isValid)
    }

    @Test
    fun trimsValidInput() {
        val result = DraftValidator.validate("  hello world  ")
        assertTrue(result.isValid)
        assertEquals("hello world", result.trimmedText)
    }

    @Test
    fun enforcesMaxLength() {
        val tooLong = "a".repeat(DraftValidator.MAX_CHARS + 1)
        val result = DraftValidator.validate(tooLong)
        assertFalse(result.isValid)
        assertTrue(result.errorMessage!!.contains("1000"))
    }

    @Test
    fun marksNearLimit() {
        val near = "a".repeat(DraftValidator.SOFT_WARN_CHARS)
        val result = DraftValidator.validate(near)
        assertTrue(result.isValid)
        assertTrue(result.isNearLimit)
    }

    @Test
    fun characterCount() {
        assertEquals(0, DraftValidator.characterCount(null))
        assertEquals(5, DraftValidator.characterCount("hello"))
    }
}
