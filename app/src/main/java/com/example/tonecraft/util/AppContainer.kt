package com.example.tonecraft.util

import android.content.Context
import com.example.tonecraft.BuildConfig
import com.example.tonecraft.ai.AiRewriterService
import com.example.tonecraft.ai.FakeRewriterService
import com.example.tonecraft.ai.LiveGrokAiService
import com.example.tonecraft.data.HistoryStore

/**
 * Simple manual dependency holder. Tests swap [rewriterService] for fakes.
 *
 * Production uses xAI Grok ([LiveGrokAiService]). Offline
 * [FakeRewriterService] is tests-only via [resetForTests].
 */
object AppContainer {

    @Volatile
    private var appContext: Context? = null

    @Volatile
    var rewriterService: AiRewriterService = LiveGrokAiService()

    @Volatile
    private var historyStoreInstance: HistoryStore? = null

    /** True when a non-blank xAI / Grok key was baked into BuildConfig. */
    fun hasLiveApiKey(): Boolean = BuildConfig.HAS_XAI_API_KEY

    fun init(context: Context) {
        appContext = context.applicationContext
        if (historyStoreInstance == null) {
            historyStoreInstance = HistoryStore(context.applicationContext)
        }
        // Production path is always live AI (key required at rewrite time).
        if (rewriterService is FakeRewriterService) {
            // Keep test fakes if instrumentation already swapped the service.
            return
        }
        rewriterService = LiveGrokAiService()
    }

    val historyStore: HistoryStore
        get() = historyStoreInstance
            ?: HistoryStore(
                appContext
                    ?: throw IllegalStateException("AppContainer.init() must be called first")
            ).also { historyStoreInstance = it }

    fun resetForTests(context: Context, service: AiRewriterService = FakeRewriterService(delayMs = 50L)) {
        appContext = context.applicationContext
        rewriterService = service
        historyStoreInstance = HistoryStore(context.applicationContext).also { it.clear() }
    }
}
