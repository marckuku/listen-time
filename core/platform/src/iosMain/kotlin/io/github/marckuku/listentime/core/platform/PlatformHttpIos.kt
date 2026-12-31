package io.github.marckuku.listentime.core.platform

import io.ktor.client.HttpClient
import io.ktor.client.engine.darwin.Darwin
import io.ktor.client.engine.darwin.DarwinHttpRequestException
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.timeout
import io.ktor.client.request.header
import io.ktor.client.request.prepareRequest
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsChannel
import io.ktor.http.ContentType
import io.ktor.http.HttpMethod
import io.ktor.http.content.ByteArrayContent
import io.ktor.utils.io.readAvailable
import kotlinx.coroutines.CancellationException
import platform.Foundation.NSURLErrorCannotConnectToHost
import platform.Foundation.NSURLErrorClientCertificateRejected
import platform.Foundation.NSURLErrorClientCertificateRequired
import platform.Foundation.NSURLErrorSecureConnectionFailed
import platform.Foundation.NSURLErrorServerCertificateHasBadDate
import platform.Foundation.NSURLErrorServerCertificateHasUnknownRoot
import platform.Foundation.NSURLErrorServerCertificateNotYetValid
import platform.Foundation.NSURLErrorServerCertificateUntrusted
import platform.Foundation.NSURLErrorTimedOut

private val SharedNoRedirectClient: HttpClient by lazy { buildDarwinClient(followRedirects = false) }
private val SharedRedirectClient: HttpClient by lazy { buildDarwinClient(followRedirects = true) }

private fun buildDarwinClient(followRedirects: Boolean): HttpClient = HttpClient(Darwin) {
    this.followRedirects = followRedirects
    expectSuccess = false
    install(HttpTimeout)
    engine {
        configureSession {
            HTTPShouldSetCookies = false
            HTTPCookieStorage = null
            URLCache = null
        }
    }
}

actual fun createPlatformHttpClient(): PlatformHttpClient = DarwinPlatformHttpClient()

actual fun createPlatformHttpStreamer(): PlatformHttpStreamer = DarwinPlatformHttpStreamer()

private class DarwinPlatformHttpStreamer : PlatformHttpStreamer {
    override suspend fun stream(
        request: HttpRequestSpec,
        onHead: suspend (HttpStreamResponse) -> Boolean,
        onChunk: suspend (buffer: ByteArray, offset: Int, count: Int) -> Unit,
    ): HttpStreamResponse {
        val client = if (request.followRedirects) SharedRedirectClient else SharedNoRedirectClient
        val httpMethod = HttpMethod.parse(request.method.uppercase())
        try {
            return client.prepareRequest(request.url) {
                method = httpMethod
                timeout {
                    connectTimeoutMillis = request.connectTimeoutMs
                    socketTimeoutMillis = request.readTimeoutMs
                    requestTimeoutMillis = request.callTimeoutMs
                }
                for ((name, value) in request.headers) {
                    if (!name.equals("Content-Type", ignoreCase = true)) {
                        header(name, value)
                    }
                }
                if (httpMethod != HttpMethod.Get && httpMethod != HttpMethod.Head) {
                    val bytes = request.body ?: ByteArray(0)
                    val ct = request.contentType?.let { runCatching { ContentType.parse(it) }.getOrNull() }
                    setBody(ByteArrayContent(bytes, ct))
                }
            }.execute { response ->
                val status = response.status.value
                val headers = buildList {
                    response.headers.forEach { name, values ->
                        for (v in values) add(name to v)
                    }
                }
                val head = HttpStreamResponse(
                    status = status,
                    statusText = response.status.description,
                    url = response.call.request.url.toString(),
                    headers = headers,
                    contentLength = response.headers["Content-Length"]?.toLongOrNull() ?: -1L,
                )
                if (onHead(head)) {
                    val retryAfter = response.headers["Retry-After"]
                    try {
                        val channel = response.bodyAsChannel()
                        val chunk = ByteArray(16_384)
                        while (true) {
                            val read = channel.readAvailable(chunk, 0, chunk.size)
                            if (read <= 0) break
                            onChunk(chunk, 0, read)
                        }
                    } catch (c: CancellationException) {
                        throw c
                    } catch (t: Throwable) {
                        throw mapDarwinError(t, status, retryAfter)
                    }
                }
                head
            }
        } catch (c: CancellationException) {
            throw c
        } catch (e: PlatformHttpException) {
            throw e
        } catch (t: Throwable) {
            throw mapDarwinError(t, null, null)
        }
    }
}

private fun mapDarwinError(t: Throwable, status: Int?, retryAfter: String?): PlatformHttpException {
    val code = (t as? DarwinHttpRequestException)?.origin?.code
    val isTimeout = code == NSURLErrorTimedOut ||
        t::class.simpleName?.contains("Timeout", ignoreCase = true) == true
    val isTls = code == NSURLErrorSecureConnectionFailed ||
        code == NSURLErrorServerCertificateHasBadDate ||
        code == NSURLErrorServerCertificateUntrusted ||
        code == NSURLErrorServerCertificateHasUnknownRoot ||
        code == NSURLErrorServerCertificateNotYetValid ||
        code == NSURLErrorClientCertificateRejected ||
        code == NSURLErrorClientCertificateRequired
    return PlatformHttpException(
        status = status,
        retryAfter = retryAfter,
        isTimeout = isTimeout,
        isTlsError = isTls,
        message = t.message,
        cause = t,
    )
}

private class DarwinPlatformHttpClient : PlatformHttpClient {
    override suspend fun execute(request: HttpRequestSpec, maxBytes: Int): HttpResponseData {
        val client = if (request.followRedirects) SharedRedirectClient else SharedNoRedirectClient
        val httpMethod = HttpMethod.parse(request.method.uppercase())
        try {
            return client.prepareRequest(request.url) {
                method = httpMethod
                timeout {
                    connectTimeoutMillis = request.connectTimeoutMs
                    socketTimeoutMillis = request.readTimeoutMs
                    requestTimeoutMillis = request.callTimeoutMs
                }
                for ((name, value) in request.headers) {
                    if (!name.equals("Content-Type", ignoreCase = true)) {
                        header(name, value)
                    }
                }
                if (httpMethod != HttpMethod.Get && httpMethod != HttpMethod.Head) {
                    val bytes = request.body ?: ByteArray(0)
                    val ct = request.contentType?.let { runCatching { ContentType.parse(it) }.getOrNull() }
                    setBody(ByteArrayContent(bytes, ct))
                }
            }.execute { response ->
                val status = response.status.value
                val statusText = response.status.description
                val headers = buildList {
                    response.headers.forEach { name, values ->
                        for (v in values) add(name to v)
                    }
                }
                val retryAfter = response.headers["Retry-After"]
                val contentLength = response.headers["Content-Length"]?.toLongOrNull()
                if (contentLength != null && contentLength > maxBytes) {
                    return@execute HttpResponseData(status, statusText, response.call.request.url.toString(), headers, null)
                }
                val bodyBytes = try {
                    val channel = response.bodyAsChannel()
                    val buf = ArrayList<Byte>(minOf(maxBytes, 8192))
                    val chunk = ByteArray(8192)
                    var exceeded = false
                    while (true) {
                        val read = channel.readAvailable(chunk, 0, chunk.size)
                        if (read <= 0) break
                        if (buf.size + read > maxBytes) {
                            exceeded = true
                            break
                        }
                        for (i in 0 until read) buf.add(chunk[i])
                    }
                    if (exceeded) null else buf.toByteArray()
                } catch (c: CancellationException) {
                    throw c
                } catch (t: Throwable) {
                    throw mapDarwinError(t, status, retryAfter)
                }
                HttpResponseData(status, statusText, response.call.request.url.toString(), headers, bodyBytes)
            }
        } catch (c: CancellationException) {
            throw c
        } catch (e: PlatformHttpException) {
            throw e
        } catch (t: Throwable) {
            throw mapDarwinError(t, null, null)
        }
    }
}
