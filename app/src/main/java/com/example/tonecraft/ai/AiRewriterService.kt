package com.example.tonecraft.ai

import com.example.tonecraft.data.RewriteOutcome
import com.example.tonecraft.data.RewriteRequest

/**
 * Boundary between UI and AI provider. Production uses [LiveGrokAiService]
 * (xAI Grok). Tests and offline demos use [FakeRewriterService].
 */
interface AiRewriterService {
    suspend fun rewrite(request: RewriteRequest): RewriteOutcome
}
