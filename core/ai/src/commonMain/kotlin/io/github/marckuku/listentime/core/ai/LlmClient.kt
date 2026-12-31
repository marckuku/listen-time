package io.github.marckuku.listentime.core.ai

import io.github.marckuku.listentime.core.platform.ConcurrentMap
import io.github.marckuku.listentime.core.platform.HttpRequestSpec
import io.github.marckuku.listentime.core.platform.PlatformHttpClient
import io.github.marckuku.listentime.core.platform.PlatformHttpException
import io.github.marckuku.listentime.core.platform.createPlatformHttpClient
import io.github.marckuku.listentime.core.platform.monotonicNanos
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put

@Serializable
data class LlmMessage(
    val role: String,
    val content: String,
    val imageUrls: List<String> = emptyList(),
)

/** Connection test outcome including whether the model still emitted reasoning/thinking output. */
data class LlmTestResult(
    val latencyMs: Long,
    val thinkingDetected: Boolean? = null,
    val reasoningTokens: Int? = null,
)

/**
 * Minimal protocol-agnostic LLM interface supporting OpenAI-compatible and Anthropic Messages APIs.
 */
interface LlmClient {
    suspend fun chat(
        messages: List<LlmMessage>,
        jsonMode: Boolean = true,
        maxTokens: Int? = null,
        temperature: Double? = 0.2,
        configOverride: AiConfig? = null,
    ): Result<String>

    suspend fun listModels(configOverride: AiConfig? = null): Result<List<String>>

    suspend fun testConnection(configOverride: AiConfig? = null): Result<LlmTestResult>

    fun clearThinkingCache() {}
}

class OpenAiCompatClient(
    private val settings: AiSettingsStore,
    private val http: PlatformHttpClient = createPlatformHttpClient(),
) : LlmClient {
    private val json = Json {
        ignoreUnknownKeys = true
    }

    override suspend fun chat(
        messages: List<LlmMessage>,
        jsonMode: Boolean,
        maxTokens: Int?,
        temperature: Double?,
        configOverride: AiConfig?,
    ): Result<String> = chatWithOutcome(messages, jsonMode, maxTokens, temperature, configOverride).map { it.text }

    private suspend fun chatWithOutcome(
        messages: List<LlmMessage>,
        jsonMode: Boolean,
        maxTokens: Int?,
        temperature: Double?,
        configOverride: AiConfig?,
    ): Result<ChatOutcome> = withContext(Dispatchers.IO) {
        val cfg = configOverride ?: settings.config.value
        if (!cfg.isConfigured) {
            return@withContext Result.failure(IllegalStateException("AI service is not configured"))
        }
        try {
            when (cfg.provider) {
                AiProviderType.OpenAI -> executeOpenAiChatWithFallback(cfg, messages, jsonMode, maxTokens, temperature)
                AiProviderType.Anthropic -> executeAnthropicChatWithFallback(cfg, messages, maxTokens, temperature)
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (e: Throwable) {
            Result.failure(e)
        }
    }

    override suspend fun listModels(configOverride: AiConfig?): Result<List<String>> = withContext(Dispatchers.IO) {
        val cfg = configOverride ?: settings.config.value
        val baseUrl = cfg.effectiveBaseUrl
        if (baseUrl.isEmpty()) return@withContext Result.failure(IllegalStateException("Base URL is empty"))
        try {
            val url = when (cfg.provider) {
                AiProviderType.OpenAI -> buildOpenAiEndpoint(baseUrl, "models")
                AiProviderType.Anthropic -> buildAnthropicEndpoint(baseUrl, "models")
            }
            val resp = http.execute(
                HttpRequestSpec(
                    method = "GET",
                    url = url,
                    headers = buildHeaders(cfg),
                    connectTimeoutMs = ConnectTimeoutMs,
                    readTimeoutMs = ReadTimeoutMs,
                    writeTimeoutMs = WriteTimeoutMs,
                    callTimeoutMs = ReadTimeoutMs,
                    followRedirects = true,
                ),
                maxBytes = MaxLlmResponseBytes,
            )
            val body = resp.body?.decodeToString() ?: ""
            if (resp.status !in 200..299) {
                return@withContext Result.failure(HttpStatusException(resp.status, extractErrorMessage(body) ?: "HTTP ${resp.status}"))
            }
            Result.success(parseModelIds(body))
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (e: Throwable) {
            Result.failure(e)
        }
    }

    private data class ChatOutcome(
        val text: String,
        val thinkingDetected: Boolean? = null,
        val reasoningTokens: Int? = null,
    )

    private enum class OpenAiThinkingSuppression {
        ReasoningEffortNone,
        ReasoningEffortOff,
        ThinkingDisabled,
        EnableThinkingFalse,
        ReasoningEnabledFalse,
        Omit,
    }

    private data class AutoProbeState(
        val nextIndex: Int = 0,
        val lockedMode: OpenAiThinkingSuppression? = null,
        val fallbackMode: OpenAiThinkingSuppression? = null,
    )

    private val openAiAutoProbeCache = ConcurrentMap<String, AutoProbeState>()
    private val anthropicThinkingOmitCache = ConcurrentMap<String, Boolean>()

    override fun clearThinkingCache() {
        openAiAutoProbeCache.clear()
        anthropicThinkingOmitCache.clear()
    }

    override suspend fun testConnection(configOverride: AiConfig?): Result<LlmTestResult> = withContext(Dispatchers.IO) {
        val cfg = (configOverride ?: settings.config.value).copy(enabled = true)
        val cacheKey = endpointCacheKey(cfg)
        val isOpenAiAutoOff = cfg.provider == AiProviderType.OpenAI &&
            !cfg.thinkingEnabled &&
            cfg.effectiveThinkingOffMode == AiThinkingOffMode.Auto
        if (isOpenAiAutoOff) {
            openAiAutoProbeCache.remove(cacheKey)
        }

        // Omit temperature and avoid tiny max_tokens caps on OpenAI so reasoning/thinking models succeed cleanly.
        val maxProbes = if (isOpenAiAutoOff) 5 else 1
        var lastOutcome: LlmTestResult? = null
        for (attempt in 0 until maxProbes) {
            val started = monotonicNanos()
            val result = chatWithOutcome(
                messages = listOf(LlmMessage("user", "Hi")),
                jsonMode = false,
                maxTokens = if (cfg.provider == AiProviderType.Anthropic) 64 else null,
                temperature = null,
                configOverride = cfg,
            )
            val latencyMs = ((monotonicNanos() - started) / 1_000_000L).coerceAtLeast(1L)
            if (result.isFailure) {
                return@withContext if (lastOutcome != null) {
                    Result.success(lastOutcome)
                } else {
                    Result.failure(result.exceptionOrNull() ?: PlatformHttpException(message = "Connection test failed"))
                }
            }
            val outcome = result.getOrThrow()
            val current = LlmTestResult(
                latencyMs = latencyMs,
                thinkingDetected = outcome.thinkingDetected,
                reasoningTokens = outcome.reasoningTokens,
            )
            lastOutcome = current
            if (!isOpenAiAutoOff || outcome.thinkingDetected != true) {
                return@withContext Result.success(current)
            }
            val probeState = openAiAutoProbeCache[cacheKey]
            if (probeState?.lockedMode != null) {
                return@withContext Result.success(current)
            }
        }
        Result.success(lastOutcome ?: LlmTestResult(latencyMs = 1L))
    }

    // -------------------------------------------------------------------------
    // OpenAI Chat Completions protocol
    // -------------------------------------------------------------------------

    private fun endpointCacheKey(cfg: AiConfig): String = "${cfg.effectiveBaseUrl}|${cfg.effectiveModel}"

    private fun autoOpenAiThinkingChain(cfg: AiConfig): List<OpenAiThinkingSuppression> {
        val baseLower = cfg.effectiveBaseUrl.lowercase()
        val modelLower = cfg.effectiveModel.lowercase()
        return when {
            "openrouter.ai" in baseLower -> listOf(
                OpenAiThinkingSuppression.ReasoningEnabledFalse,
                OpenAiThinkingSuppression.ReasoningEffortNone,
                OpenAiThinkingSuppression.ReasoningEffortOff,
                OpenAiThinkingSuppression.ThinkingDisabled,
                OpenAiThinkingSuppression.EnableThinkingFalse,
                OpenAiThinkingSuppression.Omit,
            )
            "dashscope" in baseLower || "siliconflow" in baseLower || "qwen" in modelLower -> listOf(
                OpenAiThinkingSuppression.EnableThinkingFalse,
                OpenAiThinkingSuppression.ReasoningEffortNone,
                OpenAiThinkingSuppression.ThinkingDisabled,
                OpenAiThinkingSuppression.ReasoningEnabledFalse,
                OpenAiThinkingSuppression.ReasoningEffortOff,
                OpenAiThinkingSuppression.Omit,
            )
            "volces.com" in baseLower ||
                "bigmodel.cn" in baseLower ||
                "doubao" in modelLower ||
                "glm-4.5" in modelLower ||
                "glm-4.6" in modelLower ||
                "glm-4.7" in modelLower ||
                "glm-5" in modelLower -> listOf(
                OpenAiThinkingSuppression.ThinkingDisabled,
                OpenAiThinkingSuppression.ReasoningEffortNone,
                OpenAiThinkingSuppression.EnableThinkingFalse,
                OpenAiThinkingSuppression.ReasoningEnabledFalse,
                OpenAiThinkingSuppression.ReasoningEffortOff,
                OpenAiThinkingSuppression.Omit,
            )
            else -> listOf(
                OpenAiThinkingSuppression.ReasoningEffortNone,
                OpenAiThinkingSuppression.ThinkingDisabled,
                OpenAiThinkingSuppression.EnableThinkingFalse,
                OpenAiThinkingSuppression.ReasoningEnabledFalse,
                OpenAiThinkingSuppression.ReasoningEffortOff,
                OpenAiThinkingSuppression.Omit,
            )
        }
    }

    private fun explicitOpenAiSuppression(mode: AiThinkingOffMode): OpenAiThinkingSuppression = when (mode) {
        AiThinkingOffMode.ReasoningEffortNone -> OpenAiThinkingSuppression.ReasoningEffortNone
        AiThinkingOffMode.ReasoningEffortOff -> OpenAiThinkingSuppression.ReasoningEffortOff
        AiThinkingOffMode.ThinkingDisabled -> OpenAiThinkingSuppression.ThinkingDisabled
        AiThinkingOffMode.EnableThinkingFalse -> OpenAiThinkingSuppression.EnableThinkingFalse
        AiThinkingOffMode.ReasoningEnabledFalse -> OpenAiThinkingSuppression.ReasoningEnabledFalse
        AiThinkingOffMode.None, AiThinkingOffMode.Custom, AiThinkingOffMode.Auto -> OpenAiThinkingSuppression.Omit
    }

    private suspend fun executeOpenAiChatWithFallback(
        cfg: AiConfig,
        messages: List<LlmMessage>,
        jsonMode: Boolean,
        maxTokens: Int?,
        temperature: Double?,
    ): Result<ChatOutcome> {
        val cacheKey = endpointCacheKey(cfg)
        val offMode = cfg.effectiveThinkingOffMode
        val isAutoOff = !cfg.thinkingEnabled && offMode == AiThinkingOffMode.Auto
        val customThinkingParams = if (!cfg.thinkingEnabled && offMode == AiThinkingOffMode.Custom) {
            AiConfig.parseCustomThinkingJson(cfg.thinkingCustomJson)
        } else {
            null
        }

        val autoChain = if (isAutoOff) autoOpenAiThinkingChain(cfg) else emptyList()
        val cachedProbe = if (isAutoOff) openAiAutoProbeCache[cacheKey] else null
        val pendingModes = ArrayDeque<OpenAiThinkingSuppression>()
        if (isAutoOff) {
            val locked = cachedProbe?.lockedMode
            if (locked != null) {
                pendingModes.addLast(locked)
                autoChain.filter { it != locked }.forEach { pendingModes.addLast(it) }
            } else {
                val startIdx = (cachedProbe?.nextIndex ?: 0).coerceIn(0, autoChain.lastIndex)
                for (i in startIdx until autoChain.size) {
                    pendingModes.addLast(autoChain[i])
                }
            }
        }
        var thinkingMode = when {
            cfg.thinkingEnabled -> OpenAiThinkingSuppression.Omit
            isAutoOff -> pendingModes.removeFirstOrNull() ?: OpenAiThinkingSuppression.Omit
            else -> explicitOpenAiSuppression(offMode)
        }
        val triedModes = mutableSetOf(thinkingMode)

        var currentMessages = messages
        var currentJsonMode = jsonMode
        var useMaxCompletionTokens = false
        var currentTemp = temperature
        var strippedImages = false

        var lastResult: Result<ChatOutcome>? = null
        repeat(9) {
            val res = executeOpenAiChat(
                cfg = cfg,
                messages = currentMessages,
                jsonMode = currentJsonMode,
                maxTokens = maxTokens,
                useMaxCompletionTokens = useMaxCompletionTokens,
                temperature = currentTemp,
                thinkingSuppression = thinkingMode,
                customThinkingParams = customThinkingParams,
            )
            if (res.isSuccess) {
                val outcome = res.getOrThrow()
                if (isAutoOff) {
                    updateAutoProbeCache(cacheKey, autoChain, thinkingMode, outcome.thinkingDetected)
                }
                return res
            }
            lastResult = res
            val rawErr = res.exceptionOrNull()
            val httpErr = rawErr as? HttpStatusException
            val msgLower = httpErr?.message.orEmpty().lowercase()

            // Vision requests can time out on slow gateways or be rejected by non-vision / size-limited endpoints;
            // retry with text-only if the user prompt still carries text.
            if (!strippedImages &&
                currentMessages.any { it.imageUrls.isNotEmpty() } &&
                shouldFallbackFromImages(rawErr) &&
                currentMessages.any { it.role != "system" && it.content.isNotBlank() }
            ) {
                strippedImages = true
                currentMessages = currentMessages.map { it.copy(imageUrls = emptyList()) }
                if (httpErr != null && (httpErr.code == 400 || httpErr.code == 422)) {
                    currentJsonMode = false
                    if ("max_completion_tokens" in msgLower) useMaxCompletionTokens = true
                    if ("temperature" in msgLower) currentTemp = null
                }
                return@repeat
            }

            if (httpErr == null || (httpErr.code != 400 && httpErr.code != 422)) return res

            var mutated = false
            if ("max_completion_tokens" in msgLower && !useMaxCompletionTokens) {
                useMaxCompletionTokens = true
                mutated = true
            }
            if ("temperature" in msgLower && currentTemp != null) {
                currentTemp = null
                mutated = true
            }
            if (currentJsonMode && ("response_format" in msgLower || "json_object" in msgLower)) {
                currentJsonMode = false
                mutated = true
            }
            if (!mutated && isAutoOff && pendingModes.isNotEmpty()) {
                val preferOff = thinkingMode == OpenAiThinkingSuppression.ReasoningEffortNone &&
                    ("reasoning_effort" in msgLower || "reasoning" in msgLower) &&
                    "none" in msgLower &&
                    OpenAiThinkingSuppression.ReasoningEffortOff !in triedModes &&
                    pendingModes.remove(OpenAiThinkingSuppression.ReasoningEffortOff)
                thinkingMode = if (preferOff) {
                    OpenAiThinkingSuppression.ReasoningEffortOff
                } else {
                    pendingModes.removeFirst()
                }
                triedModes += thinkingMode
                mutated = true
            }
            if (!mutated && currentJsonMode) {
                currentJsonMode = false
                mutated = true
            }
            if (!mutated) return res
        }
        return lastResult ?: Result.failure(PlatformHttpException(message = "OpenAI request failed"))
    }

    private fun updateAutoProbeCache(
        cacheKey: String,
        chain: List<OpenAiThinkingSuppression>,
        succeededMode: OpenAiThinkingSuppression,
        thinkingDetected: Boolean?,
    ) {
        if (thinkingDetected != true || succeededMode == OpenAiThinkingSuppression.Omit) {
            openAiAutoProbeCache[cacheKey] = AutoProbeState(
                nextIndex = chain.size,
                lockedMode = succeededMode,
                fallbackMode = succeededMode,
            )
            return
        }
        // Endpoint returned 200 OK but silently ignored the suppression parameter and kept thinking.
        // Advance to the next non-Omit candidate so the following request probes an alternative field.
        val existing = openAiAutoProbeCache[cacheKey]
        val fallback = existing?.fallbackMode ?: succeededMode
        val currentIdx = chain.indexOf(succeededMode)
        val nextCandidateIdx = if (currentIdx >= 0) {
            ((currentIdx + 1) until chain.size).firstOrNull { chain[it] != OpenAiThinkingSuppression.Omit }
        } else {
            null
        }
        if (nextCandidateIdx != null) {
            openAiAutoProbeCache[cacheKey] = AutoProbeState(
                nextIndex = nextCandidateIdx,
                lockedMode = null,
                fallbackMode = fallback,
            )
        } else {
            openAiAutoProbeCache[cacheKey] = AutoProbeState(
                nextIndex = chain.size,
                lockedMode = fallback,
                fallbackMode = fallback,
            )
        }
    }

    private suspend fun executeOpenAiChat(
        cfg: AiConfig,
        messages: List<LlmMessage>,
        jsonMode: Boolean,
        maxTokens: Int?,
        useMaxCompletionTokens: Boolean,
        temperature: Double?,
        thinkingSuppression: OpenAiThinkingSuppression,
        customThinkingParams: JsonObject?,
    ): Result<ChatOutcome> {
        val url = buildOpenAiEndpoint(cfg.effectiveBaseUrl, "chat/completions")
        val payload = buildJsonObject {
            put("model", cfg.effectiveModel)
            if (temperature != null) {
                put("temperature", temperature)
            }
            if (maxTokens != null && maxTokens > 0) {
                put(if (useMaxCompletionTokens) "max_completion_tokens" else "max_tokens", maxTokens)
            }
            when (thinkingSuppression) {
                OpenAiThinkingSuppression.ReasoningEffortNone -> {
                    put("reasoning_effort", "none")
                }
                OpenAiThinkingSuppression.ReasoningEffortOff -> {
                    put("reasoning_effort", "off")
                }
                OpenAiThinkingSuppression.ThinkingDisabled -> {
                    put("thinking", buildJsonObject { put("type", "disabled") })
                }
                OpenAiThinkingSuppression.EnableThinkingFalse -> {
                    put("enable_thinking", false)
                }
                OpenAiThinkingSuppression.ReasoningEnabledFalse -> {
                    put("reasoning", buildJsonObject { put("enabled", false) })
                }
                OpenAiThinkingSuppression.Omit -> Unit
            }
            if (jsonMode) {
                put(
                    "response_format",
                    buildJsonObject { put("type", "json_object") },
                )
            }
            put(
                "messages",
                buildJsonArray {
                    for (m in messages) {
                        add(
                            buildJsonObject {
                                put("role", m.role)
                                if (m.imageUrls.isEmpty()) {
                                    put("content", m.content)
                                } else {
                                    put(
                                        "content",
                                        buildJsonArray {
                                            if (m.content.isNotBlank()) {
                                                add(
                                                    buildJsonObject {
                                                        put("type", "text")
                                                        put("text", m.content)
                                                    },
                                                )
                                            }
                                            for (imgUrl in m.imageUrls) {
                                                add(
                                                    buildJsonObject {
                                                        put("type", "image_url")
                                                        put(
                                                            "image_url",
                                                            buildJsonObject { put("url", imgUrl) },
                                                        )
                                                    },
                                                )
                                            }
                                        },
                                    )
                                }
                            },
                        )
                    }
                },
            )
            if (customThinkingParams != null) {
                for ((k, v) in customThinkingParams) {
                    if (k != "model" && k != "messages") {
                        put(k, v)
                    }
                }
            }
        }.toString()

        val resp = http.execute(
            HttpRequestSpec(
                method = "POST",
                url = url,
                headers = buildHeaders(cfg),
                body = payload.encodeToByteArray(),
                contentType = JsonMediaType,
                connectTimeoutMs = ConnectTimeoutMs,
                readTimeoutMs = ReadTimeoutMs,
                writeTimeoutMs = WriteTimeoutMs,
                callTimeoutMs = ReadTimeoutMs,
                followRedirects = true,
            ),
            maxBytes = MaxLlmResponseBytes,
        )
        val body = resp.body?.decodeToString() ?: ""
        if (resp.status !in 200..299) {
            return Result.failure(HttpStatusException(resp.status, extractErrorMessage(body) ?: "HTTP ${resp.status}"))
        }
        val outcome = parseOpenAiOutcome(body)
            ?: return Result.failure(PlatformHttpException(message = describeEmptyOpenAiResponse(body)))
        return Result.success(outcome)
    }

    // -------------------------------------------------------------------------
    // Anthropic Messages API protocol
    // -------------------------------------------------------------------------

    private suspend fun executeAnthropicChatWithFallback(
        cfg: AiConfig,
        messages: List<LlmMessage>,
        maxTokens: Int?,
        temperature: Double?,
    ): Result<ChatOutcome> {
        val cacheKey = endpointCacheKey(cfg)
        val offMode = cfg.effectiveThinkingOffMode
        val isAutoOff = !cfg.thinkingEnabled && offMode == AiThinkingOffMode.Auto
        val customThinkingParams = if (!cfg.thinkingEnabled && offMode == AiThinkingOffMode.Custom) {
            AiConfig.parseCustomThinkingJson(cfg.thinkingCustomJson)
        } else {
            null
        }
        var disableThinking = !cfg.thinkingEnabled && when (offMode) {
            AiThinkingOffMode.Auto -> anthropicThinkingOmitCache[cacheKey] != true
            AiThinkingOffMode.ThinkingDisabled -> true
            else -> false
        }
        var currentMessages = messages
        var strippedImages = false
        var lastResult: Result<ChatOutcome>? = null

        repeat(3) {
            val res = executeAnthropicChat(cfg, currentMessages, maxTokens, temperature, disableThinking, customThinkingParams)
            if (res.isSuccess) return res
            lastResult = res
            val err = res.exceptionOrNull()
            val httpErr = err as? HttpStatusException
            if (isAutoOff && disableThinking && httpErr != null && (httpErr.code == 400 || httpErr.code == 422)) {
                anthropicThinkingOmitCache[cacheKey] = true
                disableThinking = false
                return@repeat
            }
            if (!strippedImages &&
                currentMessages.any { it.imageUrls.isNotEmpty() } &&
                shouldFallbackFromImages(err) &&
                currentMessages.any { it.role != "system" && it.content.isNotBlank() }
            ) {
                strippedImages = true
                currentMessages = currentMessages.map { it.copy(imageUrls = emptyList()) }
                return@repeat
            }
            return res
        }
        return lastResult ?: Result.failure(PlatformHttpException(message = "Anthropic request failed"))
    }

    private fun shouldFallbackFromImages(err: Throwable?): Boolean = when (err) {
        is PlatformHttpException -> err.isTimeout
        is HttpStatusException -> err.code in ImageFallbackStatusCodes
        else -> false
    }

    private suspend fun executeAnthropicChat(
        cfg: AiConfig,
        messages: List<LlmMessage>,
        maxTokens: Int?,
        temperature: Double?,
        disableThinking: Boolean,
        customThinkingParams: JsonObject?,
    ): Result<ChatOutcome> {
        val url = buildAnthropicEndpoint(cfg.effectiveBaseUrl, "messages")
        val payload = buildAnthropicPayload(
            model = cfg.effectiveModel,
            messages = messages,
            maxTokens = maxTokens,
            temperature = temperature,
            disableThinking = disableThinking,
            customThinkingParams = customThinkingParams,
        )
        val resp = http.execute(
            HttpRequestSpec(
                method = "POST",
                url = url,
                headers = buildHeaders(cfg),
                body = payload.encodeToByteArray(),
                contentType = JsonMediaType,
                connectTimeoutMs = ConnectTimeoutMs,
                readTimeoutMs = ReadTimeoutMs,
                writeTimeoutMs = WriteTimeoutMs,
                callTimeoutMs = ReadTimeoutMs,
                followRedirects = true,
            ),
            maxBytes = MaxLlmResponseBytes,
        )
        val body = resp.body?.decodeToString() ?: ""
        if (resp.status !in 200..299) {
            return Result.failure(HttpStatusException(resp.status, extractErrorMessage(body) ?: "HTTP ${resp.status}"))
        }
        val outcome = parseAnthropicOutcome(body)
            ?: return Result.failure(PlatformHttpException(message = describeEmptyAnthropicResponse(body)))
        return Result.success(outcome)
    }

    private fun extractErrorMessage(body: String): String? {
        val trimmed = body.trim()
        if (trimmed.isEmpty()) return null
        return runCatching {
            val root = json.parseToJsonElement(trimmed).jsonObject
            val errObj = root["error"] as? JsonObject
            errObj?.get("message")?.jsonPrimitive?.contentOrNull
                ?: root["message"]?.jsonPrimitive?.contentOrNull
        }.getOrNull()?.take(180)
    }

    private fun buildHeaders(cfg: AiConfig): List<Pair<String, String>> = buildList {
        add("Accept" to "application/json")
        val key = cfg.apiKey.trim()
        when (cfg.provider) {
            AiProviderType.OpenAI -> {
                if (key.isNotEmpty()) {
                    add("Authorization" to "Bearer $key")
                }
            }
            AiProviderType.Anthropic -> {
                add("anthropic-version" to AnthropicApiVersion)
                if (key.isNotEmpty()) {
                    add("x-api-key" to key)
                }
            }
        }
    }

    companion object {
        private const val JsonMediaType = "application/json; charset=utf-8"
        private const val ConnectTimeoutMs = 20_000L
        private const val ReadTimeoutMs = 180_000L
        private const val WriteTimeoutMs = 20_000L
        private const val MaxLlmResponseBytes = 16 * 1024 * 1024
        private const val AnthropicApiVersion = "2023-06-01"
        private const val DefaultAnthropicMaxTokens = 8_192
        private val ImageFallbackStatusCodes = setOf(400, 408, 413, 415, 422, 500, 502, 504)
        private val parser = Json { ignoreUnknownKeys = true }

        private fun parseDataUrl(url: String): Pair<String, String>? {
            if (!url.startsWith("data:", ignoreCase = true)) return null
            val comma = url.indexOf(',')
            if (comma <= 5 || comma >= url.lastIndex) return null
            val meta = url.substring(5, comma)
            if (!meta.endsWith(";base64", ignoreCase = true)) return null
            val mediaType = meta.substringBefore(';').trim().ifEmpty { "image/jpeg" }
            val data = url.substring(comma + 1).trim()
            if (data.isEmpty()) return null
            return mediaType to data
        }

        private fun normalizeBaseUrl(raw: String): String {
            val trimmed = raw.trim().trimEnd('/')
            if (trimmed.isEmpty() || "://" in trimmed) return trimmed
            val lower = trimmed.lowercase()
            val local = lower.startsWith("localhost") ||
                lower.startsWith("127.0.0.1") ||
                lower.startsWith("10.") ||
                lower.startsWith("192.168.")
            return if (local) "http://$trimmed" else "https://$trimmed"
        }

        private fun extractUriPath(url: String): String {
            val schemeEnd = url.indexOf("://")
            val afterScheme = if (schemeEnd >= 0) schemeEnd + 3 else 0
            val slash = url.indexOf('/', afterScheme)
            if (slash < 0) return ""
            val end = url.indexOfAny(charArrayOf('?', '#'), slash).let { if (it < 0) url.length else it }
            return url.substring(slash, end).trimEnd('/')
        }

        fun buildOpenAiEndpoint(baseUrl: String, path: String): String {
            val clean = normalizeBaseUrl(baseUrl)
            val cleanPath = path.trimStart('/')
            if (cleanPath == "chat/completions" && clean.endsWith("/chat/completions")) return clean
            val stripped = clean.removeSuffix("/chat/completions")
            val uriPath = extractUriPath(stripped)
            val baseWithVersion = if (uriPath.isEmpty()) "$stripped/v1" else stripped
            return if (baseWithVersion.endsWith("/$cleanPath")) baseWithVersion else "$baseWithVersion/$cleanPath"
        }

        fun buildAnthropicEndpoint(baseUrl: String, path: String): String {
            val clean = normalizeBaseUrl(baseUrl)
            val cleanPath = path.trimStart('/')
            if (cleanPath == "messages" && clean.endsWith("/messages")) return clean
            val stripped = clean.removeSuffix("/messages")
            val uriPath = extractUriPath(stripped)
            val baseWithVersion = if (uriPath.isEmpty()) "$stripped/v1" else stripped
            return if (baseWithVersion.endsWith("/$cleanPath")) baseWithVersion else "$baseWithVersion/$cleanPath"
        }

        fun buildAnthropicPayload(
            model: String,
            messages: List<LlmMessage>,
            maxTokens: Int?,
            temperature: Double?,
            disableThinking: Boolean = false,
            customThinkingParams: JsonObject? = null,
        ): String {
            val systemText = messages
                .filter { it.role.equals("system", ignoreCase = true) }
                .map { it.content.trim() }
                .filter { it.isNotEmpty() }
                .joinToString("\n\n")
            val conversation = messages
                .filterNot { it.role.equals("system", ignoreCase = true) }
                .map { m ->
                    val role = if (m.role.equals("assistant", ignoreCase = true)) "assistant" else "user"
                    LlmMessage(role = role, content = m.content, imageUrls = m.imageUrls)
                }
                .ifEmpty { listOf(LlmMessage("user", "OK")) }

            return buildJsonObject {
                put("model", model)
                put("max_tokens", (maxTokens ?: DefaultAnthropicMaxTokens).coerceAtLeast(16))
                if (temperature != null) {
                    put("temperature", temperature.coerceIn(0.0, 1.0))
                }
                if (disableThinking) {
                    put("thinking", buildJsonObject { put("type", "disabled") })
                }
                if (systemText.isNotEmpty()) {
                    put("system", systemText)
                }
                put(
                    "messages",
                    buildJsonArray {
                        for (m in conversation) {
                            add(
                                buildJsonObject {
                                    put("role", m.role)
                                    if (m.imageUrls.isEmpty()) {
                                        put("content", m.content)
                                    } else {
                                        put(
                                            "content",
                                            buildJsonArray {
                                                if (m.content.isNotBlank()) {
                                                    add(
                                                        buildJsonObject {
                                                            put("type", "text")
                                                            put("text", m.content)
                                                        },
                                                    )
                                                }
                                                for (imgUrl in m.imageUrls) {
                                                    val dataUrl = parseDataUrl(imgUrl)
                                                    add(
                                                        buildJsonObject {
                                                            put("type", "image")
                                                            put(
                                                                "source",
                                                                buildJsonObject {
                                                                    if (dataUrl != null) {
                                                                        put("type", "base64")
                                                                        put("media_type", dataUrl.first)
                                                                        put("data", dataUrl.second)
                                                                    } else {
                                                                        put("type", "url")
                                                                        put("url", imgUrl)
                                                                    }
                                                                },
                                                            )
                                                        },
                                                    )
                                                }
                                            },
                                        )
                                    }
                                },
                            )
                        }
                    },
                )
                if (customThinkingParams != null) {
                    for ((k, v) in customThinkingParams) {
                        if (k != "model" && k != "messages") {
                            put(k, v)
                        }
                    }
                }
            }.toString()
        }

        fun parseModelIds(body: String): List<String> {
            val parsed = runCatching { parser.parseToJsonElement(body) }.getOrNull() ?: return emptyList()
            val array = when (parsed) {
                is JsonArray -> parsed
                is JsonObject -> (parsed["data"] as? JsonArray) ?: (parsed["models"] as? JsonArray)
                else -> null
            } ?: return emptyList()
            return array.mapNotNull { elem ->
                when (elem) {
                    is JsonPrimitive -> elem.contentOrNull?.trim()?.takeIf { it.isNotEmpty() }
                    is JsonObject -> {
                        val raw = elem["id"]?.jsonPrimitive?.contentOrNull
                            ?: elem["name"]?.jsonPrimitive?.contentOrNull
                        raw?.trim()?.removePrefix("models/")?.takeIf { it.isNotEmpty() }
                    }
                    else -> null
                }
            }.distinct().sorted()
        }

        fun parseOpenAiResponseText(body: String): String? = parseOpenAiOutcome(body)?.text

        private fun parseOpenAiOutcome(body: String): ChatOutcome? {
            val root = runCatching { parser.parseToJsonElement(body).jsonObject }.getOrNull() ?: return null
            val choices = root["choices"] as? JsonArray
            val first = choices?.firstOrNull() as? JsonObject
            val msg = first?.get("message") as? JsonObject
            val contentText = extractOpenAiContent(msg?.get("content"))
            val reasoningText = extractOpenAiContent(msg?.get("reasoning_content"))
                ?: extractOpenAiContent(msg?.get("reasoning"))
            val text = contentText ?: reasoningText ?: return null

            val usage = root["usage"] as? JsonObject
            val details = usage?.get("completion_tokens_details") as? JsonObject
            val reasoningTokens = (details?.get("reasoning_tokens") as? JsonPrimitive)?.intOrNull
                ?: (usage?.get("reasoning_tokens") as? JsonPrimitive)?.intOrNull
            val hasThinkTag = contentText?.contains("<think>", ignoreCase = true) == true
            val thinkingDetected = when {
                reasoningTokens != null && reasoningTokens > 0 -> true
                !reasoningText.isNullOrBlank() || hasThinkTag -> true
                else -> false
            }
            return ChatOutcome(text = text, thinkingDetected = thinkingDetected, reasoningTokens = reasoningTokens)
        }

        private fun describeEmptyOpenAiResponse(body: String): String {
            val root = runCatching { parser.parseToJsonElement(body).jsonObject }.getOrNull()
                ?: return "Empty model response"
            val errObj = root["error"] as? JsonObject
            val errMsg = errObj?.get("message")?.jsonPrimitive?.contentOrNull?.take(80)
            if (!errMsg.isNullOrBlank()) return errMsg
            val first = (root["choices"] as? JsonArray)?.firstOrNull() as? JsonObject
            val finishReason = first?.get("finish_reason")?.jsonPrimitive?.contentOrNull
            return if (!finishReason.isNullOrBlank()) "Empty model response ($finishReason)" else "Empty model response"
        }

        private fun describeEmptyAnthropicResponse(body: String): String {
            val root = runCatching { parser.parseToJsonElement(body).jsonObject }.getOrNull()
                ?: return "Empty model response"
            val stopReason = root["stop_reason"]?.jsonPrimitive?.contentOrNull
            return if (!stopReason.isNullOrBlank()) "Empty model response ($stopReason)" else "Empty model response"
        }

        fun parseAnthropicResponseText(body: String): String? = parseAnthropicOutcome(body)?.text

        private fun parseAnthropicOutcome(body: String): ChatOutcome? {
            val root = runCatching { parser.parseToJsonElement(body).jsonObject }.getOrNull() ?: return null
            val content = root["content"] as? JsonArray ?: return null
            var hasThinkingBlock = false
            val textParts = content.mapNotNull { elem ->
                val obj = elem as? JsonObject ?: return@mapNotNull null
                val type = obj["type"]?.jsonPrimitive?.contentOrNull
                if (type == "thinking" || type == "redacted_thinking") {
                    hasThinkingBlock = true
                    null
                } else if (type == null || type == "text") {
                    obj["text"]?.jsonPrimitive?.contentOrNull
                } else {
                    null
                }
            }
            val text = textParts.joinToString("").takeIf { it.isNotBlank() } ?: return null
            val thinkingDetected = hasThinkingBlock || text.contains("<think>", ignoreCase = true)
            return ChatOutcome(text = text, thinkingDetected = thinkingDetected)
        }

        private fun extractOpenAiContent(elem: JsonElement?): String? = when (elem) {
            is JsonPrimitive -> elem.contentOrNull?.takeIf { it.isNotBlank() }
            is JsonArray -> elem.mapNotNull { part ->
                (part as? JsonObject)?.get("text")?.jsonPrimitive?.contentOrNull
            }.joinToString("").takeIf { it.isNotBlank() }
            else -> null
        }
    }
}

class HttpStatusException(val code: Int, message: String) : Exception(message)
