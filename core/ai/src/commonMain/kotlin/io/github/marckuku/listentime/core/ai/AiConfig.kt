package io.github.marckuku.listentime.core.ai

import io.github.marckuku.listentime.core.platform.parseUriHost
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject

/**
 * Wire protocol family for LLM API requests. Users supply their own API Base URL, key, and model.
 */
@Serializable(with = AiProviderTypeSerializer::class)
enum class AiProviderType(
    val exampleBaseUrl: String,
    val exampleModel: String,
) {
    OpenAI(
        exampleBaseUrl = "https://api.openai.com/v1",
        exampleModel = "gpt-4o-mini",
    ),
    Anthropic(
        exampleBaseUrl = "https://api.anthropic.com/v1",
        exampleModel = "claude-sonnet-4-5",
    ),
}

/** Lenient serializer so configs saved by earlier RC builds (DeepSeek/Qwen/etc.) migrate cleanly to [AiProviderType.OpenAI]. */
internal object AiProviderTypeSerializer : KSerializer<AiProviderType> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("AiProviderType", PrimitiveKind.STRING)

    override fun serialize(encoder: Encoder, value: AiProviderType) {
        encoder.encodeString(value.name)
    }

    override fun deserialize(decoder: Decoder): AiProviderType {
        val raw = decoder.decodeString().trim()
        return if (raw.equals("Anthropic", ignoreCase = true) || raw.equals("Claude", ignoreCase = true)) {
            AiProviderType.Anthropic
        } else {
            AiProviderType.OpenAI
        }
    }
}

/**
 * How thinking / reasoning is suppressed when [AiConfig.thinkingEnabled] is false.
 */
@Serializable(with = AiThinkingOffModeSerializer::class)
enum class AiThinkingOffMode {
    /** Automatically tries single-field suppression modes and detects silent fallback. */
    Auto,
    /** OpenAI / Gemini / standard router: {"reasoning_effort": "none"}. */
    ReasoningEffortNone,
    /** Routers accepting "off": {"reasoning_effort": "off"}. */
    ReasoningEffortOff,
    /** Anthropic / Volcengine / Zhipu style: {"thinking": {"type": "disabled"}}. */
    ThinkingDisabled,
    /** Qwen / DashScope / SiliconFlow style: {"enable_thinking": false}. */
    EnableThinkingFalse,
    /** OpenRouter style: {"reasoning": {"enabled": false}}. */
    ReasoningEnabledFalse,
    /** Do not attach any thinking-suppression parameter. */
    None,
    /** Merge user-provided top-level JSON object fields into the request body. */
    Custom;

    fun isSupportedBy(provider: AiProviderType): Boolean = when (provider) {
        AiProviderType.OpenAI -> true
        AiProviderType.Anthropic -> this == Auto || this == ThinkingDisabled || this == None || this == Custom
    }
}

internal object AiThinkingOffModeSerializer : KSerializer<AiThinkingOffMode> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("AiThinkingOffMode", PrimitiveKind.STRING)

    override fun serialize(encoder: Encoder, value: AiThinkingOffMode) {
        encoder.encodeString(value.name)
    }

    override fun deserialize(decoder: Decoder): AiThinkingOffMode {
        val raw = decoder.decodeString().trim()
        return AiThinkingOffMode.entries.firstOrNull { it.name.equals(raw, ignoreCase = true) }
            ?: AiThinkingOffMode.Auto
    }
}

/**
 * Persisted LLM service configuration and feature switches.
 */
@Serializable
data class AiConfig(
    val enabled: Boolean = true,
    val provider: AiProviderType = AiProviderType.OpenAI,
    val baseUrl: String = "",
    val apiKey: String = "",
    val model: String = "",
    val cachedModels: List<String> = emptyList(),
    val thinkingEnabled: Boolean = false,
    val thinkingOffMode: AiThinkingOffMode = AiThinkingOffMode.Auto,
    val thinkingCustomJson: String = "",
    val smartPurifyEnabled: Boolean = true,
    val asrRefineAutoEnabled: Boolean = false,
    val multiRoleEnabled: Boolean = false,
    val lastTestLatencyMs: Long? = null,
) {
    val effectiveBaseUrl: String
        get() = baseUrl.trim().trimEnd('/')

    val effectiveModel: String
        get() = model.trim()

    val isLocalEndpoint: Boolean
        get() = isLocalUrl(effectiveBaseUrl)

    val requiresApiKey: Boolean
        get() = !isLocalEndpoint

    /** True when endpoint, model, and required API key are filled in, regardless of [enabled]. */
    val hasValidConnection: Boolean
        get() = effectiveBaseUrl.isNotEmpty() &&
            effectiveModel.isNotEmpty() &&
            (!requiresApiKey || apiKey.trim().isNotEmpty())

    /** True when AI is globally enabled and connection credentials are complete. */
    val isConfigured: Boolean
        get() = enabled && hasValidConnection

    fun withProvider(next: AiProviderType): AiConfig {
        if (next == provider) return this
        val nextThinkingMode = if (thinkingOffMode.isSupportedBy(next)) thinkingOffMode else AiThinkingOffMode.Auto
        return copy(
            provider = next,
            cachedModels = emptyList(),
            thinkingOffMode = nextThinkingMode,
            lastTestLatencyMs = null,
        )
    }

    val effectiveThinkingOffMode: AiThinkingOffMode
        get() = if (thinkingOffMode.isSupportedBy(provider)) thinkingOffMode else AiThinkingOffMode.Auto

    fun maskedKey(): String {
        val raw = apiKey.trim()
        if (raw.isEmpty()) return ""
        return when {
            raw.length <= 8 -> "••••••••"
            else -> "${raw.take(6)}••••••••${raw.takeLast(4)}"
        }
    }

    companion object {
        private val customJsonParser = Json { ignoreUnknownKeys = true }

        /** Parses a non-empty user-supplied JSON object for custom thinking parameters, or null if invalid. */
        fun parseCustomThinkingJson(raw: String): JsonObject? {
            val trimmed = raw.trim()
            if (trimmed.isEmpty()) return null
            return runCatching { customJsonParser.parseToJsonElement(trimmed) as? JsonObject }.getOrNull()
        }

        internal fun isLocalUrl(url: String): Boolean {
            if (url.isBlank()) return false
            val host = parseUriHost(url).orEmpty()
            return host == "localhost" ||
                host == "127.0.0.1" ||
                host == "::1" ||
                host == "10.0.2.2" ||
                host.startsWith("192.168.") ||
                host.startsWith("10.") ||
                host.endsWith(".local")
        }
    }
}
