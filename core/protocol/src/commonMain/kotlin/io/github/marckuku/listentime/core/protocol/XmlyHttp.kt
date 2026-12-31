package io.github.marckuku.listentime.core.protocol

import io.github.marckuku.listentime.core.model.Credentials
import io.github.marckuku.listentime.core.model.ExternalRetry
import io.github.marckuku.listentime.core.model.ReadPolicy
import io.github.marckuku.listentime.core.model.XmlyException
import io.github.marckuku.listentime.core.platform.ConcurrentMap
import io.github.marckuku.listentime.core.platform.HttpRequestSpec
import io.github.marckuku.listentime.core.platform.currentTimeMillis
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/**
 * The one door to the API hosts: it signs nothing and decodes nothing domain-specific, but owns the rules every
 * call shares. Reads are retried with backoff; anything else is sent once and reported as "uncertain" if its outcome
 * is unknown, because replaying a reward or a debit could apply it twice. A rate-limit cooldown is kept per account and
 * host, as the original app kept it per client.
 */
class XmlyHttp internal constructor(
    private val executor: HttpExecutor,
    private val clock: () -> Long,
    private val wait: suspend (Long) -> Unit,
) {
    constructor() : this(PlatformHttpExecutor(), ::currentTimeMillis, { delay(it) })

    private val cooldowns = ConcurrentMap<String, Long>()

    /** Calls [endpoint] and returns its JSON object once the server reports success. */
    internal suspend fun call(
        endpoint: Endpoint,
        credentials: Credentials?,
        timestamp: Long? = null,
        body: JsonObject? = null,
        query: Map<String, String> = emptyMap(),
        trackId: String? = null,
        historyForm: Map<String, String>? = null,
        form: Map<String, String>? = null,
    ): JsonObject {
        val historyMerge = endpoint === Endpoints.HistoryMerge
        require((historyForm != null) == historyMerge && (historyForm == null || body == null))
        require(form == null || (body == null && historyForm == null))
        if (endpoint.login == Login.Required && credentials == null) throw XmlyException("login_required", definitive = true)
        val account = credentials.takeIf { endpoint.login != Login.Never }
        // The body is stable across attempts; an authorization read gets a fresh ticket header each time.
        val baseUrl = endpoint.host.origin + endpoint.resolve(timestamp, trackId)
        val url = if (query.isEmpty()) {
            baseUrl
        } else {
            val encoded = query.entries.joinToString("&") { (name, value) ->
                encodeQueryComponent(name) + "=" + encodeQueryComponent(value)
            }
            if ('?' in baseUrl) "$baseUrl&$encoded" else "$baseUrl?$encoded"
        }
        val requestBody: ByteArray?
        val contentType: String?
        when {
            historyForm != null -> {
                requestBody = encodeForm(historyForm)
                contentType = FormMediaType
            }
            form != null -> {
                requestBody = encodeForm(form)
                contentType = FormMediaType
            }
            body != null -> {
                requestBody = body.toString().encodeToByteArray()
                contentType = JsonMediaType
            }
            else -> {
                requestBody = null
                contentType = null
            }
        }
        val baseHeaders = buildList {
            add("Accept" to (if (historyMerge) "*/*" else "application/json"))
            if (historyMerge) add("User-Agent" to "ting_3.4.10.3(Android,30)")
            if (account != null) add("Cookie" to account.cookie)
        }
        val baseSpec = HttpRequestSpec(
            method = endpoint.method,
            url = url,
            headers = baseHeaders,
            body = requestBody,
            contentType = contentType,
            connectTimeoutMs = 10_000L,
            writeTimeoutMs = 25_000L,
            readTimeoutMs = 25_000L,
            callTimeoutMs = 25_000L,
            followRedirects = false,
        )
        val key = "${account?.identity.orEmpty()}@${endpoint.host.origin}"
        val context = currentCoroutineContext()
        val external = context[ExternalRetry] != null
        val policy = context[ReadPolicy].takeIf { endpoint.idempotent }
        var failures = 0
        var rateRetries = 0
        while (true) {
            var rateDelay = 0L
            val cooling = (cooldowns[key] ?: 0) - clock()
            if (cooling > 0) {
                if (external || policy?.rateLimitRetries == 0) throw XmlyException("rate_limited", retryAfter = cooling.milliseconds)
                wait(cooling)
            }
            try {
                context.ensureActive()
                val attemptRequest = if (endpoint.playbackTicket && account != null) {
                    baseSpec.copy(headers = baseHeaders + ("x-tk" to XmlyCrypto.freshTicket(account, nowMillis = clock())))
                } else baseSpec
                return attempt(attemptRequest, endpoint, key, account != null)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: HttpTransportException) {
                if (!endpoint.idempotent || external || failures++ >= MaxFailures) {
                    throw XmlyException(if (endpoint.idempotent) "network" else "uncertain", cause = failure)
                }
            } catch (failure: ServerUnavailable) {
                if (!endpoint.idempotent || external || failures++ >= MaxFailures) {
                    throw XmlyException(if (endpoint.idempotent) "network" else "uncertain", cause = failure)
                }
            } catch (failure: XmlyException) {
                if (!endpoint.idempotent || external || failure.code != "rate_limited") throw failure
                if (policy != null) {
                    if (rateRetries++ >= policy.rateLimitRetries) throw failure
                    rateDelay = maxOf(failure.retryAfter?.inWholeMilliseconds ?: 0, policy.minimumRateLimitDelay.inWholeMilliseconds)
                } else if (failures++ >= MaxFailures) {
                    throw failure
                }
            }
            val backoff = (1L shl (failures - 1).coerceIn(0, 4)) * 1000
            wait(maxOf(backoff, (cooldowns[key] ?: 0) - clock(), rateDelay))
        }
    }

    private suspend fun attempt(request: HttpRequestSpec, endpoint: Endpoint, key: String, authenticated: Boolean): JsonObject {
        val reply = try {
            executor.execute(request, MaxResponseBytes)
        } catch (failure: HttpTransportException) {
            // A broken body does not hide the status: a 429 still carries its cooldown.
            val status = failure.status?.takeIf { it != 200 } ?: throw failure
            HttpReply(status, failure.retryAfter, ByteArray(0))
        }
        when {
            reply.status == 429 -> rateLimit(key, parseRetryAfter(reply.retryAfter, clock()) ?: DefaultCooldown)
            reply.status == 401 || (reply.status == 403 && authenticated) -> throw expired()
            reply.status in 500..599 -> throw ServerUnavailable()
            reply.status != 200 -> {
                val clientError = reply.status in 400..499
                throw XmlyException(if (clientError) "rejected" else "protocol", definitive = clientError)
            }
        }
        val bytes = reply.body ?: throw XmlyException("response_too_large")
        val payload = try {
            Json.parseToJsonElement(decodeUtf8Strict(bytes)) as? JsonObject ?: throw XmlyException("invalid_json")
        } catch (failure: XmlyException) {
            throw failure
        } catch (_: Exception) {
            throw XmlyException("invalid_json")
        }
        val code = listOf(payload["ret"], payload["status"]).firstOrNull { it != null && it != JsonNull }
        // A mutation with no ret or status has no known outcome, as the Dart client reads it; other reads count it as success.
        val text = (code as? JsonPrimitive)?.content ?: if (code == null && !endpoint.resultRequired) endpoint.successCode else "invalid"
        return when {
            text == endpoint.successCode || text in endpoint.acceptedCodes -> payload
            text == "429" -> rateLimit(key, DefaultCooldown)
            text == "401" || (authenticated && text in AuthExpiredCodes) -> throw expired()
            text == "924" && endpoint.host == Host.Mobile -> throw XmlyException("content_removed", definitive = true)
            text in PermissionCodes -> throw XmlyException("permission_denied", definitive = true)
            text in RateLimitCodes -> rateLimit(key, DefaultCooldown)
            else -> throw XmlyException("rejected", definitive = text != "invalid")
        }
    }

    private fun rateLimit(key: String, durationMs: Long): Nothing {
        val bounded = durationMs.coerceIn(0, MaxCooldown)
        val until = clock() + bounded
        val previous = cooldowns[key] ?: 0
        if (until > previous) cooldowns[key] = until
        throw XmlyException("rate_limited", retryAfter = bounded.milliseconds)
    }

    private fun expired() = XmlyException("login_expired", definitive = true)

    private class ServerUnavailable : Exception("server unavailable")

    private fun encodeForm(fields: Map<String, String>): ByteArray =
        fields.entries.joinToString("&") { (name, value) ->
            encodeQueryComponent(name) + "=" + encodeQueryComponent(value)
        }.encodeToByteArray()

    private companion object {
        const val JsonMediaType = "application/json; charset=utf-8"
        const val FormMediaType = "application/x-www-form-urlencoded"
        const val MaxResponseBytes = 8 * 1024 * 1024
        const val MaxFailures = 3
        const val DefaultCooldown = 60_000L
        const val MaxCooldown = 3_600_000L
        val AuthExpiredCodes = setOf("50", "200", "201", "202", "203", "204", "401")
        val PermissionCodes = setOf("5", "403", "726")
        val RateLimitCodes = setOf("1000", "1001")
    }
}
