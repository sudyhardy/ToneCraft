package com.example.tonecraft.ai

import com.example.tonecraft.BuildConfig
import com.example.tonecraft.data.RewriteOutcome
import com.example.tonecraft.data.RewriteRequest
import com.example.tonecraft.data.RewriteResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.UUID
import java.util.concurrent.TimeUnit

/**
 * Live xAI Grok backend (OpenAI-compatible chat completions).
 *
 * POST https://api.x.ai/v1/chat/completions
 * Auth: Bearer XAI_API_KEY
 *
 * Get a key: https://console.x.ai/
 * Default model: grok-3-mini (fast / lower cost). Override with XAI_MODEL / GROK_MODEL.
 */
class LiveGrokAiService(
    private val apiKey: String = BuildConfig.XAI_API_KEY.trim(),
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .callTimeout(75, TimeUnit.SECONDS)
        .build(),
    private val model: String = BuildConfig.XAI_MODEL.trim().ifBlank { DEFAULT_MODEL }
) : AiRewriterService {

    override suspend fun rewrite(request: RewriteRequest): RewriteOutcome = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) {
            return@withContext RewriteOutcome.Error(
                message = "API key required. Add XAI_API_KEY to local.properties (console.x.ai), then Rebuild.",
                isRetryable = false
            )
        }

        try {
            val prompt = PromptBuilder.build(request)
            var lastError: RewriteOutcome.Error? = null

            for (candidateModel in modelCandidates(model)) {
                when (val result = execute(candidateModel, prompt)) {
                    is HttpTry.Ok -> return@withContext successFrom(request, result.text)
                    is HttpTry.Err -> {
                        lastError = result.outcome
                        if (result.httpCode in STOP_CODES) {
                            return@withContext decorate(result.outcome)
                        }
                        if (!isModelUnavailable(result.httpCode, result.outcome.message)) {
                            return@withContext decorate(result.outcome)
                        }
                    }
                }
            }

            decorate(
                lastError ?: RewriteOutcome.Error(
                    message = "Grok request failed. Check network or API key.",
                    isRetryable = true
                )
            )
        } catch (_: IOException) {
            RewriteOutcome.Error(
                message = "You appear to be offline. Check your connection and retry.",
                isRetryable = true
            )
        } catch (t: Throwable) {
            RewriteOutcome.Error(
                message = t.message ?: "Unexpected AI error.",
                isRetryable = true
            )
        }
    }

    private fun modelCandidates(preferred: String): List<String> {
        val ordered = linkedSetOf<String>()
        preferred.trim().takeIf { it.isNotBlank() }?.let { ordered += it }
        FALLBACK_MODELS.forEach { ordered += it }
        return ordered.toList().take(2)
    }

    private fun execute(modelName: String, prompt: String): HttpTry {
        val body = JSONObject()
            .put("model", modelName)
            .put(
                "messages",
                JSONArray()
                    .put(
                        JSONObject()
                            .put("role", "system")
                            .put(
                                "content",
                                "You are ToneCraft. Rewrite messages only. Return only the rewritten text."
                            )
                    )
                    .put(
                        JSONObject()
                            .put("role", "user")
                            .put("content", prompt)
                    )
            )
            .put("temperature", 0.4)
            .put("max_tokens", 512)
            .toString()
            .toByteArray(Charsets.UTF_8)
            .toRequestBody(JSON_MEDIA)

        val request = Request.Builder()
            .url(CHAT_URL)
            .post(body)
            .header("Authorization", "Bearer $apiKey")
            .header("Accept", "application/json")
            .header("Content-Type", "application/json; charset=utf-8")
            .build()

        client.newCall(request).execute().use { response ->
            val raw = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                return HttpTry.Err(
                    httpCode = response.code,
                    outcome = RewriteOutcome.Error(
                        message = friendlyHttpError(response.code, raw, modelName),
                        isRetryable = response.code in RETRYABLE_CODES
                    )
                )
            }
            val text = parseChatText(raw)
            if (text.isBlank()) {
                return HttpTry.Err(
                    httpCode = response.code,
                    outcome = RewriteOutcome.Error(
                        message = "Empty response from Grok ($modelName). Please retry.",
                        isRetryable = true
                    )
                )
            }
            return HttpTry.Ok(text)
        }
    }

    private fun isModelUnavailable(code: Int, message: String): Boolean {
        if (code == 404) return true
        val lower = message.lowercase()
        return lower.contains("model") && (
            lower.contains("not found") ||
                lower.contains("does not exist") ||
                lower.contains("invalid") ||
                lower.contains("unknown")
            )
    }

    private fun decorate(err: RewriteOutcome.Error): RewriteOutcome.Error {
        if (err.message.contains("keyLen=")) return err
        return RewriteOutcome.Error(
            message = "${err.message} [model=$model keyLen=${apiKey.length}]",
            isRetryable = err.isRetryable
        )
    }

    private fun successFrom(request: RewriteRequest, text: String): RewriteOutcome {
        return RewriteOutcome.Success(
            RewriteResult(
                id = UUID.randomUUID().toString(),
                originalText = request.originalText,
                rewrittenText = text.trim(),
                tone = request.tone,
                lengthLevel = request.lengthLevel,
                createdAtMillis = System.currentTimeMillis()
            )
        )
    }

    private fun parseChatText(raw: String): String {
        val root = runCatching { JSONObject(raw) }.getOrNull() ?: return ""
        val choices = root.optJSONArray("choices") ?: return ""
        if (choices.length() == 0) return ""
        val first = choices.optJSONObject(0) ?: return ""
        val message = first.optJSONObject("message") ?: return ""
        val content = message.opt("content")
        return when (content) {
            is String -> content.trim()
            is JSONArray -> buildString {
                for (i in 0 until content.length()) {
                    val part = content.optJSONObject(i) ?: continue
                    val text = part.optString("text").ifBlank {
                        part.optString("content")
                    }.trim()
                    if (text.isNotBlank()) {
                        if (isNotEmpty()) append('\n')
                        append(text)
                    }
                }
            }.trim()
            else -> message.optString("content", "").trim()
        }
    }

    private fun friendlyHttpError(code: Int, raw: String, modelName: String): String {
        val apiMessage = extractApiMessage(raw)
        val suffix = if (apiMessage.isNotBlank()) " $apiMessage" else ""
        return when (code) {
            400 -> "Grok rejected the request (400).$suffix ($modelName)"
            401, 403 -> "Grok rejected the API key. Get a key at console.x.ai, set XAI_API_KEY in local.properties, then Rebuild.$suffix"
            404 -> "Grok model not found (404). Try XAI_MODEL=grok-3-mini or grok-2-1212.$suffix"
            429 -> "Grok rate limit hit. Wait a minute and retry once.$suffix"
            else -> "Grok request failed ($code).$suffix ($modelName)"
        }
    }

    private fun extractApiMessage(raw: String): String {
        if (raw.isBlank()) return ""
        val root = runCatching { JSONObject(raw) }.getOrNull()
            ?: return raw.trim().replace("\n", " ").take(180)

        val error = root.optJSONObject("error")
        if (error != null) {
            val message = error.optString("message").trim()
            if (message.isNotBlank()) return message
            val type = error.optString("type").trim()
            if (type.isNotBlank()) return type
        }

        root.optString("message").trim().takeIf { it.isNotBlank() }?.let { return it }
        return raw.trim().replace("\n", " ").take(180)
    }

    private sealed class HttpTry {
        data class Ok(val text: String) : HttpTry()
        data class Err(val httpCode: Int, val outcome: RewriteOutcome.Error) : HttpTry()
    }

    companion object {
        /** Fast / lower-cost default on xAI. */
        const val DEFAULT_MODEL = "grok-3-mini"

        private val FALLBACK_MODELS = listOf(
            "grok-3-mini",
            "grok-3",
            "grok-2-1212"
        )

        private const val CHAT_URL = "https://api.x.ai/v1/chat/completions"
        private val JSON_MEDIA = "application/json; charset=utf-8".toMediaType()
        private val RETRYABLE_CODES = setOf(408, 409, 425, 429, 500, 502, 503, 504)
        private val STOP_CODES = setOf(401, 403, 429)
    }
}
