package com.example.tonecraft.ai

import com.example.tonecraft.data.LengthLevel
import com.example.tonecraft.data.RewriteOutcome
import com.example.tonecraft.data.RewriteRequest
import com.example.tonecraft.data.RewriteResult
import com.example.tonecraft.data.Tone
import kotlinx.coroutines.delay
import java.util.UUID

/**
 * Deterministic offline rewriter for demos and Espresso tests.
 */
class FakeRewriterService(
    private val delayMs: Long = 400L,
    private val forceErrorOnce: Boolean = false
) : AiRewriterService {

    @Volatile
    private var errorConsumed = false

    var shouldFail: Boolean = forceErrorOnce

    override suspend fun rewrite(request: RewriteRequest): RewriteOutcome {
        delay(delayMs)
        if (shouldFail && !errorConsumed) {
            errorConsumed = true
            shouldFail = false
            return RewriteOutcome.Error("Simulated offline error. Please retry.", isRetryable = true)
        }
        val rewritten = rewriteText(request.originalText, request.tone, request.lengthLevel)
        return RewriteOutcome.Success(
            RewriteResult(
                id = UUID.randomUUID().toString(),
                originalText = request.originalText,
                rewrittenText = rewritten,
                tone = request.tone,
                lengthLevel = request.lengthLevel,
                createdAtMillis = System.currentTimeMillis()
            )
        )
    }

    companion object {
        fun rewriteText(original: String, tone: Tone, length: LengthLevel): String {
            val cleaned = original.trim().replace(Regex("\\s+"), " ")
            val base = when (tone) {
                Tone.PROFESSIONAL -> professional(cleaned)
                Tone.FRIENDLY -> friendly(cleaned)
                Tone.CONCISE -> concise(cleaned)
                Tone.POLITE_DECLINE -> politeDecline(cleaned)
            }
            return when (length) {
                LengthLevel.SHORTER -> shorten(base)
                LengthLevel.BALANCED -> base
                LengthLevel.DETAILED -> elaborate(base, tone)
            }
        }

        private fun professional(text: String): String {
            val lower = text.lowercase()
            return when {
                lower.contains("cant come") || lower.contains("can't come") ||
                    lower.contains("unable") || lower.contains("won't make") ->
                    "I regret that I am unable to make it tomorrow. Please accept my apologies for any inconvenience."
                lower.contains("sorry") && lower.contains("late") ->
                    "I apologize for the delayed update. Here is the latest status for your review."
                lower.contains("need") || lower.contains("ask") || lower.contains("can you") ->
                    "I would appreciate your assistance with the following request at your earliest convenience: $text"
                else ->
                    "Thank you for your message. $text I look forward to your response."
            }
        }

        private fun friendly(text: String): String {
            val lower = text.lowercase()
            return when {
                lower.contains("cant come") || lower.contains("can't come") ->
                    "Hey! Just a heads-up — I can't make it tomorrow. Sorry about that, and thanks for understanding!"
                lower.contains("late") ->
                    "Hey! Sorry this update is a bit late — here's where things stand."
                else ->
                    "Hey! $text Thanks so much!"
            }
        }

        private fun concise(text: String): String {
            val lower = text.lowercase()
            return when {
                lower.contains("cant come") || lower.contains("can't come") ||
                    lower.contains("unable") ->
                    "I am unable to make it tomorrow."
                lower.contains("late") ->
                    "Sorry for the late update. Status enclosed."
                else ->
                    text.trim().replace(Regex("(?i)\\b(hey|hi|hello|please|just|really)\\b"), "")
                        .replace(Regex("\\s+"), " ")
                        .trim()
                        .ifBlank { text.trim() }
            }
        }

        private fun politeDecline(text: String): String {
            val lower = text.lowercase()
            return when {
                lower.contains("cant") || lower.contains("can't") || lower.contains("won't") ||
                    lower.contains("unable") || lower.contains("decline") || lower.contains("no") ->
                    "Thank you for thinking of me. Unfortunately I am unable to make it, but I truly appreciate the invitation."
                else ->
                    "I appreciate you reaching out. Unfortunately I must decline at this time: $text"
            }
        }

        private fun shorten(text: String): String {
            val sentence = text.split(Regex("(?<=[.!?])\\s+")).firstOrNull()?.trim().orEmpty()
            return sentence.ifBlank { text }.let {
                if (it.endsWith(".") || it.endsWith("!") || it.endsWith("?")) it else "$it."
            }
        }

        private fun elaborate(text: String, tone: Tone): String {
            val closer = when (tone) {
                Tone.PROFESSIONAL -> " Please let me know if you need any further details."
                Tone.FRIENDLY -> " Happy to chat more if helpful!"
                Tone.CONCISE -> " Happy to clarify if needed."
                Tone.POLITE_DECLINE -> " Wishing you every success, and thank you again for understanding."
            }
            return text.trim().trimEnd('.', '!', '?') + "." + closer
        }
    }
}
