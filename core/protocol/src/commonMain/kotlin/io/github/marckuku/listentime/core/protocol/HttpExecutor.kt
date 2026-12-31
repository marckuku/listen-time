package io.github.marckuku.listentime.core.protocol

import io.github.marckuku.listentime.core.model.dartTrim
import io.github.marckuku.listentime.core.platform.HttpRequestSpec
import io.github.marckuku.listentime.core.platform.PlatformHttpClient
import io.github.marckuku.listentime.core.platform.PlatformHttpException
import io.github.marckuku.listentime.core.platform.createPlatformHttpClient
import io.github.marckuku.listentime.core.platform.parseHttpDateMillis
import io.github.marckuku.listentime.core.platform.parseUnsignedSecondsSaturatedMs

/** [body] is null when the response exceeded the byte limit; the status and headers are still valid. */
internal class HttpReply(val status: Int, val retryAfter: String?, val body: ByteArray?)

/** A failed exchange. [status] is set when the response head arrived before the body broke off. */
internal class HttpTransportException(
    val status: Int?,
    val retryAfter: String?,
    val isTlsError: Boolean = false,
    cause: Throwable? = null,
) : Exception(cause?.message, cause)

/** One bounded HTTP exchange, with no retry policy. Both the API client and the login client sit on it. */
internal fun interface HttpExecutor {
    suspend fun execute(request: HttpRequestSpec, maxBytes: Int): HttpReply
}

internal class PlatformHttpExecutor(
    private val client: PlatformHttpClient = createPlatformHttpClient(),
) : HttpExecutor {
    override suspend fun execute(request: HttpRequestSpec, maxBytes: Int): HttpReply {
        return try {
            val response = client.execute(request, maxBytes)
            HttpReply(response.status, response.header("Retry-After"), response.body)
        } catch (e: PlatformHttpException) {
            throw HttpTransportException(e.status, e.retryAfter, e.isTlsError, e)
        }
    }
}

internal const val MaxDartDate = 8_640_000_000_000_000L

/**
 * The server's cooldown in milliseconds, with no policy cap: values past Dart's DateTime range saturate at the
 * latest representable deadline. Null when the header is absent or is neither seconds nor an HTTP date.
 */
internal fun parseRetryAfter(header: String?, now: Long): Long? {
    val value = header?.dartTrim()?.takeIf { it.isNotEmpty() } ?: return null
    if (value.all { it in '0'..'9' }) {
        return parseUnsignedSecondsSaturatedMs(value, (MaxDartDate - now).coerceAtLeast(0))
    }
    val dateMillis = parseHttpDateMillis(value) ?: return null
    return (dateMillis - now).coerceAtLeast(0)
}
