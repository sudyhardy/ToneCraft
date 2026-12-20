package com.example.tonecraft.ai

import com.example.tonecraft.data.LengthLevel
import com.example.tonecraft.data.RewriteRequest
import com.example.tonecraft.data.Tone

/**
 * Builds structured tone + length prompts. Pure Kotlin — unit-test friendly.
 */
object PromptBuilder {

    fun build(request: RewriteRequest): String {
        val toneInstruction = toneInstruction(request.tone)
        val lengthInstruction = lengthInstruction(request.lengthLevel)
        return buildString {
            appendLine("You are ToneCraft, a careful writing assistant.")
            appendLine("Rewrite the user's message with these constraints:")
            appendLine("- Tone: $toneInstruction")
            appendLine("- Length: $lengthInstruction")
            appendLine("- Keep the original meaning.")
            appendLine("- Do not add greetings or explanations outside the rewrite.")
            appendLine("- Return only the rewritten message text.")
            appendLine()
            appendLine("Original message:")
            append(request.originalText.trim())
        }
    }

    fun toneInstruction(tone: Tone): String = when (tone) {
        Tone.PROFESSIONAL -> "professional and polished business tone"
        Tone.FRIENDLY -> "warm and friendly conversational tone"
        Tone.CONCISE -> "concise and direct wording"
        Tone.POLITE_DECLINE -> "polite decline that stays respectful and clear"
    }

    fun lengthInstruction(level: LengthLevel): String = when (level) {
        LengthLevel.SHORTER -> "make it shorter and tighter"
        LengthLevel.BALANCED -> "keep a balanced length"
        LengthLevel.DETAILED -> "make it more detailed and complete"
    }

    /** Keywords expected in unit tests for each tone/length combo. */
    fun expectedKeywords(request: RewriteRequest): List<String> = listOf(
        request.tone.promptKeyword.split(" ").first(),
        request.lengthLevel.promptKeyword.split(" ").first()
    )
}
