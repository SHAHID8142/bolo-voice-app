package com.shahidul.bolo.ai

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

sealed interface GeminiCallResult {
    data class Success(val text: String, val elapsedMs: Long) : GeminiCallResult
    data class QuotaOrAuthFailure(val httpCode: Int, val message: String) : GeminiCallResult
    data class ServerFailure(val httpCode: Int, val message: String) : GeminiCallResult
    data class BadRequest(val httpCode: Int, val message: String) : GeminiCallResult
    data class NetworkFailure(
        val message: String,
        val isTimeout: Boolean = false,
        val retryable: Boolean = false,
    ) : GeminiCallResult
}

/**
 * Minimal direct HTTPS client for Gemini REST generateContent (Contract §4).
 * Security floor: API keys travel strictly via the x-goog-api-key header, NEVER in URL query params or logs.
 */
class GeminiRestClient {

    suspend fun generateContent(
        modelId: String,
        apiKey: String,
        jsonPayload: String,
        timeoutMs: Int,
    ): GeminiCallResult {
        val cleanModel = modelId.trim().removePrefix("models/")
        val encodedModel = URLEncoder.encode(cleanModel, "UTF-8")
        return postJson(
            endpoint = "$BASE_MODELS_URL/$encodedModel:generateContent",
            apiKey = apiKey,
            jsonPayload = jsonPayload,
            timeoutMs = timeoutMs,
            extraHeaders = emptyMap(),
        )
    }

    /**
     * Calls Gemini Interactions API (`POST /v1beta/interactions`), required for `gemini-transcribe-1`
     * `transcription_config` & `custom_vocabulary` (verified ai.google.dev 2026-12-28).
     */
    suspend fun createInteraction(
        apiKey: String,
        jsonPayload: String,
        timeoutMs: Int,
    ): GeminiCallResult = postJson(
        endpoint = INTERACTIONS_URL,
        apiKey = apiKey,
        jsonPayload = jsonPayload,
        timeoutMs = timeoutMs,
        extraHeaders = mapOf("Api-Revision" to INTERACTIONS_API_REVISION),
    )

    /**
     * T03: silent retry wrapper. Stale HTTP/2 `EOFException`, socket timeouts, transient IO and
     * 5xx are retried up to twice with 500 ms -> 1500 ms backoff. 429/403 rotate the API key in the
     * caller instead of retrying the same key.
     */
    private suspend fun postJson(
        endpoint: String,
        apiKey: String,
        jsonPayload: String,
        timeoutMs: Int,
        extraHeaders: Map<String, String>,
    ): GeminiCallResult = withContext(Dispatchers.IO) {
        var attempt = 0
        var last: GeminiCallResult = GeminiCallResult.NetworkFailure("Request did not start.")
        while (attempt <= NetworkRetryPolicy.MAX_RETRIES) {
            last = postJsonOnce(endpoint, apiKey, jsonPayload, timeoutMs, extraHeaders)
            if (!isSilentlyRetryable(last) || attempt == NetworkRetryPolicy.MAX_RETRIES) break
            delay(NetworkRetryPolicy.backoffMs(attempt))
            attempt++
        }
        last
    }

    private fun isSilentlyRetryable(result: GeminiCallResult): Boolean = when (result) {
        is GeminiCallResult.ServerFailure -> NetworkRetryPolicy.shouldRetryHttp(result.httpCode)
        is GeminiCallResult.NetworkFailure -> result.retryable
        else -> false
    }

    private suspend fun postJsonOnce(
        endpoint: String,
        apiKey: String,
        jsonPayload: String,
        timeoutMs: Int,
        extraHeaders: Map<String, String>,
    ): GeminiCallResult = withContext(Dispatchers.IO) {
        val startMs = System.currentTimeMillis()
        val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            // T02: long-audio timeouts. connect 20 s, read bounded by the caller's budget (90 s for
            // Stage 1 long audio), so a full call stays under the 120 s ceiling without a short
            // per-send timeout killing a healthy upload.
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = timeoutMs.coerceAtLeast(MIN_READ_TIMEOUT_MS)
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
            setRequestProperty("Accept", "application/json")
            // Contract §4: header-only auth, never ?key= in URL
            setRequestProperty("x-goog-api-key", apiKey.trim())
            setRequestProperty("Connection", "keep-alive")
            extraHeaders.forEach { (k, v) -> setRequestProperty(k, v) }
        }

        var hadTransportError = false
        try {
            val payloadBytes = jsonPayload.toByteArray(Charsets.UTF_8)
            conn.setFixedLengthStreamingMode(payloadBytes.size)
            conn.outputStream.use { out ->
                out.write(payloadBytes)
                out.flush()
            }

            val code = conn.responseCode
            val elapsed = (System.currentTimeMillis() - startMs).coerceAtLeast(1L)
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val responseText = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()

            return@withContext when (code) {
                in 200..299 -> {
                    val extracted = extractCandidateText(responseText)
                    if (extracted.isNullOrBlank()) {
                        GeminiCallResult.ServerFailure(code, "Gemini returned an empty response.")
                    } else {
                        GeminiCallResult.Success(extracted, elapsed)
                    }
                }
                401, 403, 429 -> {
                    val apiMsg = extractErrorMessage(responseText)
                    val readable = when (code) {
                        429 -> "Quota exhausted (HTTP 429). $apiMsg"
                        else -> "API key rejected (HTTP $code). $apiMsg"
                    }.trim()
                    GeminiCallResult.QuotaOrAuthFailure(code, readable)
                }
                400, 404 -> {
                    val apiMsg = extractErrorMessage(responseText)
                    GeminiCallResult.BadRequest(code, "Model/request error (HTTP $code): $apiMsg")
                }
                in 500..599 -> {
                    val apiMsg = extractErrorMessage(responseText)
                    GeminiCallResult.ServerFailure(code, "Gemini temporarily busy (HTTP $code). $apiMsg".trim())
                }
                else -> {
                    GeminiCallResult.ServerFailure(code, "Unexpected HTTP $code from Gemini.")
                }
            }
        } catch (timeout: java.net.SocketTimeoutException) {
            hadTransportError = true
            GeminiCallResult.NetworkFailure(
                message = "Request timed out after ${timeoutMs / 1000}s — try mobile data or another Flash model.",
                isTimeout = true,
                retryable = true,
            )
        } catch (host: java.net.UnknownHostException) {
            hadTransportError = true
            GeminiCallResult.NetworkFailure("No internet connection (DNS unreachable).", retryable = false)
        } catch (io: IOException) {
            hadTransportError = true
            GeminiCallResult.NetworkFailure(
                message = "Network error: ${io.message ?: "connection interrupted"}",
                retryable = NetworkRetryPolicy.shouldRetryTransport(io),
            )
        } finally {
            // Only close the underlying socket on transport exceptions; clean stream closure
            // keeps the TLS 1.3 connection pooled for immediate Stage 2 reuse (~500ms saved).
            if (hadTransportError) {
                conn.disconnect()
            }
        }
    }

    suspend fun testApiKey(apiKey: String, modelId: String): GeminiCallResult {
        val payload = JSONObject()
            .put(
                "contents",
                JSONArray().put(
                    JSONObject()
                        .put("role", "user")
                        .put("parts", JSONArray().put(JSONObject().put("text", "Reply with OK.")))
                )
            )
            .put(
                "generationConfig",
                JSONObject()
                    .put("maxOutputTokens", 8)
                    .put("thinkingConfig", JSONObject().put("thinkingBudget", 0))
            )
            .toString()

        val first = generateContent(modelId, apiKey, payload, timeoutMs = KEY_TEST_TIMEOUT_MS)
        if (first is GeminiCallResult.BadRequest && first.message.contains("thinking", ignoreCase = true)) {
            val retryPayload = JSONObject()
                .put(
                    "contents",
                    JSONArray().put(
                        JSONObject()
                            .put("role", "user")
                            .put("parts", JSONArray().put(JSONObject().put("text", "Reply with OK.")))
                    )
                )
                .put("generationConfig", JSONObject().put("maxOutputTokens", 8))
                .toString()
            return generateContent(modelId, apiKey, retryPayload, timeoutMs = KEY_TEST_TIMEOUT_MS)
        }
        return first
    }

    companion object {
        private const val KEY_TEST_TIMEOUT_MS = 25_000
        private const val CONNECT_TIMEOUT_MS = 20_000
        private const val MIN_READ_TIMEOUT_MS = 15_000
        private const val PRE_WARM_TIMEOUT_MS = 6_000
        const val PRE_WARM_COOLDOWN_MS = 180_000L

        @Volatile
        private var lastPrewarmAtMs: Long = 0L

        fun shouldPreWarm(nowMs: Long, lastPrewarmMs: Long): Boolean =
            lastPrewarmMs == 0L || (nowMs - lastPrewarmMs) >= PRE_WARM_COOLDOWN_MS

        /**
         * T10: failure-safe DNS + TLS pre-warm throttled to at most once every 3 minutes so
         * back-to-back clips do not wake cellular/Wi-Fi radios redundantly. Never carries a key.
         */
        fun preWarm() {
            val now = System.currentTimeMillis()
            if (!shouldPreWarm(now, lastPrewarmAtMs)) return
            lastPrewarmAtMs = now
            runCatching {
                val conn = URL(BASE_MODELS_URL).openConnection() as HttpURLConnection
                conn.requestMethod = "HEAD"
                conn.connectTimeout = PRE_WARM_TIMEOUT_MS
                conn.readTimeout = PRE_WARM_TIMEOUT_MS
                conn.connect()
                runCatching { conn.inputStream.close() }
                conn.disconnect()
            }
        }
        private const val BASE_MODELS_URL = "https://generativelanguage.googleapis.com/v1beta/models"
        private const val INTERACTIONS_URL = "https://generativelanguage.googleapis.com/v1beta/interactions"
        private const val INTERACTIONS_API_REVISION = "2026-05-20"

        /**
         * Extracts visible answer text from generateContent (`candidates`) OR Interactions API
         * (`steps` / `outputs`) responses while excluding internal thought blocks (`thought: true`).
         */
        fun extractCandidateText(jsonBody: String): String? {
            val root = runCatching { JSONObject(jsonBody) }.getOrNull() ?: return null

            // 1. Standard generateContent response
            root.optJSONArray("candidates")?.let { candidates ->
                val parts = candidates.optJSONObject(0)
                    ?.optJSONObject("content")
                    ?.optJSONArray("parts")
                if (parts != null) {
                    val sb = StringBuilder()
                    for (i in 0 until parts.length()) {
                        val p = parts.optJSONObject(i) ?: continue
                        if (p.optBoolean("thought", false)) continue
                        val txt = p.optString("text", "")
                        if (txt.isNotEmpty()) sb.append(txt)
                    }
                    sb.toString().trim().takeIf { it.isNotEmpty() }?.let { return it }
                }
            }

            // 2. Interactions API `steps[]` format (2026-05-20+ revision)
            root.optJSONArray("steps")?.let { steps ->
                val sb = StringBuilder()
                for (i in 0 until steps.length()) {
                    val step = steps.optJSONObject(i) ?: continue
                    val stepType = step.optString("type", "")
                    if (stepType == "thought") continue
                    if (stepType.isEmpty() || stepType == "model_output") {
                        val content = step.optJSONArray("content") ?: continue
                        for (j in 0 until content.length()) {
                            val block = content.optJSONObject(j) ?: continue
                            if (block.optString("type", "text") == "text") {
                                val txt = block.optString("text", "")
                                if (txt.isNotEmpty()) sb.append(txt)
                            }
                        }
                    }
                }
                sb.toString().trim().takeIf { it.isNotEmpty() }?.let { return it }
            }

            // 3. Interactions API `outputs[]` format (unversioned fallback)
            root.optJSONArray("outputs")?.let { outputs ->
                val sb = StringBuilder()
                for (i in 0 until outputs.length()) {
                    val out = outputs.optJSONObject(i) ?: continue
                    val outType = out.optString("type", "")
                    if (outType == "thought") continue
                    if (outType.isEmpty() || outType == "text") {
                        val txt = out.optString("text", "")
                        if (txt.isNotEmpty()) sb.append(txt)
                    }
                }
                sb.toString().trim().takeIf { it.isNotEmpty() }?.let { return it }
            }

            return null
        }

        fun extractErrorMessage(jsonBody: String): String {
            val trimmed = jsonBody.trim()
            val obj = when {
                trimmed.startsWith("[") -> runCatching { JSONArray(trimmed).optJSONObject(0) }.getOrNull()
                trimmed.startsWith("{") -> runCatching { JSONObject(trimmed) }.getOrNull()
                else -> null
            } ?: return ""
            return obj.optJSONObject("error")?.optString("message", "").orEmpty().take(160)
        }
    }
}
