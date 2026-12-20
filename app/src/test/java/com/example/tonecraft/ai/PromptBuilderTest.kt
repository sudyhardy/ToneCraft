package com.example.tonecraft.ai

import com.example.tonecraft.data.LengthLevel
import com.example.tonecraft.data.RewriteRequest
import com.example.tonecraft.data.Tone
import org.junit.Assert.assertTrue
import org.junit.Test

class PromptBuilderTest {

    @Test
    fun professionalBalancedIncludesKeywords() {
        val request = RewriteRequest("hello there", Tone.PROFESSIONAL, LengthLevel.BALANCED)
        val prompt = PromptBuilder.build(request)
        assertTrue(prompt.contains("professional", ignoreCase = true))
        assertTrue(prompt.contains("balanced", ignoreCase = true))
        assertTrue(prompt.contains("hello there"))
        assertTrue(prompt.contains("Return only the rewritten message text"))
    }

    @Test
    fun eachToneHasDistinctInstruction() {
        Tone.entries.forEach { tone ->
            val instruction = PromptBuilder.toneInstruction(tone)
            assertTrue(instruction.isNotBlank())
            assertTrue(
                instruction.contains(tone.promptKeyword.split(" ").first(), ignoreCase = true)
            )
        }
    }

    @Test
    fun eachLengthHasDistinctInstruction() {
        LengthLevel.entries.forEach { level ->
            val instruction = PromptBuilder.lengthInstruction(level)
            assertTrue(instruction.isNotBlank())
            assertTrue(
                instruction.contains(level.promptKeyword.split(" ").first(), ignoreCase = true)
            )
        }
    }

    @Test
    fun politeDeclineShorterPrompt() {
        val request = RewriteRequest(
            originalText = "nope can't make it",
            tone = Tone.POLITE_DECLINE,
            lengthLevel = LengthLevel.SHORTER
        )
        val prompt = PromptBuilder.build(request)
        assertTrue(prompt.contains("polite", ignoreCase = true))
        assertTrue(prompt.contains("shorter", ignoreCase = true))
    }
}
