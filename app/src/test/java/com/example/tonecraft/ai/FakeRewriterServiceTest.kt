package com.example.tonecraft.ai

import com.example.tonecraft.data.LengthLevel
import com.example.tonecraft.data.RewriteOutcome
import com.example.tonecraft.data.RewriteRequest
import com.example.tonecraft.data.Tone
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertTrue
import org.junit.Test

class FakeRewriterServiceTest {

    @Test
    fun politeDeclineContainsUnableToMakeIt() = runTest {
        val service = FakeRewriterService(delayMs = 0)
        val outcome = service.rewrite(
            RewriteRequest(
                originalText = "hey i cant come tomorrow sorry",
                tone = Tone.POLITE_DECLINE,
                lengthLevel = LengthLevel.BALANCED
            )
        )
        assertTrue(outcome is RewriteOutcome.Success)
        val text = (outcome as RewriteOutcome.Success).result.rewrittenText
        assertTrue(text.contains("unable to make it", ignoreCase = true))
    }

    @Test
    fun forceErrorThenRecover() = runTest {
        val service = FakeRewriterService(delayMs = 0, forceErrorOnce = true)
        service.shouldFail = true
        val first = service.rewrite(
            RewriteRequest("hello world", Tone.CONCISE, LengthLevel.SHORTER)
        )
        assertTrue(first is RewriteOutcome.Error)
        val second = service.rewrite(
            RewriteRequest("hello world", Tone.CONCISE, LengthLevel.SHORTER)
        )
        assertTrue(second is RewriteOutcome.Success)
    }
}
