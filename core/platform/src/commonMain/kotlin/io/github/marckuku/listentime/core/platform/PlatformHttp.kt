package io.github.marckuku.listentime.core.platform

/** Platform-agnostic bounded HTTP request specification with explicit control over redirects and headers. */
data class HttpRequestSpec(
    val method: String,
    val url: String,
    val headers: List<Pair<String, String>> = emptyList(),
    val body: ByteArray? = null,
    val contentType: String? = null,
    val connectTimeoutMs: Long = 10_000L,
    val readTimeoutMs: Long = 25_000L,
    val writeTimeoutMs: Long = 25_000L,
    val callTimeoutMs: Long = 25_000L,
    val followRedirects: Boolean = false,
)

/**
 * Bounded HTTP response. [body] is null when the response exceeded the caller's `maxBytes` cap;
 * [status] and [headers] remain valid.
 */
data class HttpResponseData(
    val status: Int,
    val statusText: String,
    val url: String,
    val headers: List<Pair<String, String>>,
    val body: ByteArray?,
) {
    fun header(name: String): String? =
        headers.firstOrNull { it.first.equals(name, ignoreCase = true) }?.second
}

/** Transport-level HTTP failure carrying any already-received status head and Retry-After header. */
class PlatformHttpException(
    val status: Int? = null,
    val retryAfter: String? = null,
    val isTimeout: Boolean = false,
    val isTlsError: Boolean = false,
    message: String? = null,
    cause: Throwable? = null,
) : Exception(message ?: cause?.message, cause)

/** Bounded, non-retrying HTTP transport. Higher layers own retry, cookie, and rate-limit policies. */
fun interface PlatformHttpClient {
    suspend fun execute(request: HttpRequestSpec, maxBytes: Int): HttpResponseData
}

/** Response head returned before streaming body chunks. */
data class HttpStreamResponse(
    val status: Int,
    val statusText: String,
    val url: String,
    val headers: List<Pair<String, String>>,
    val contentLength: Long,
) {
    fun header(name: String): String? =
        headers.firstOrNull { it.first.equals(name, ignoreCase = true) }?.second
}

/**
 * Unbounded streaming HTTP transport for audio downloads, media caching, and large transfers.
 * Callers inspect [HttpStreamResponse] in `onHead` and return `true` to receive body chunks via `onChunk`.
 */
fun interface PlatformHttpStreamer {
    suspend fun stream(
        request: HttpRequestSpec,
        onHead: suspend (HttpStreamResponse) -> Boolean,
        onChunk: suspend (buffer: ByteArray, offset: Int, count: Int) -> Unit,
    ): HttpStreamResponse
}

expect fun createPlatformHttpClient(): PlatformHttpClient

expect fun createPlatformHttpStreamer(): PlatformHttpStreamer
