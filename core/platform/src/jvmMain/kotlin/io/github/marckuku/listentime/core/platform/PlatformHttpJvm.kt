package io.github.marckuku.listentime.core.platform

import java.io.IOException
import java.io.InterruptedIOException
import java.net.SocketTimeoutException
import java.util.concurrent.TimeUnit
import javax.net.ssl.SSLException
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.suspendCancellableCoroutine
import okhttp3.Call
import okhttp3.Callback
import okhttp3.CookieJar
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response

private val SharedBaseOkHttp: OkHttpClient by lazy {
    OkHttpClient.Builder()
        .followRedirects(false)
        .followSslRedirects(false)
        .cookieJar(CookieJar.NO_COOKIES)
        .retryOnConnectionFailure(false)
        .connectTimeout(10, TimeUnit.SECONDS)
        .writeTimeout(25, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .callTimeout(25, TimeUnit.SECONDS)
        .build()
}

actual fun createPlatformHttpClient(): PlatformHttpClient = OkHttpPlatformHttpClient(SharedBaseOkHttp)

actual fun createPlatformHttpStreamer(): PlatformHttpStreamer = OkHttpPlatformHttpStreamer(SharedBaseOkHttp)

/** Wraps an existing [OkHttpClient] so JVM/Android callers may reuse connection pools or custom interceptors. */
fun wrapOkHttpClient(client: OkHttpClient): PlatformHttpClient = OkHttpPlatformHttpClient(client)

/** Wraps an existing [OkHttpClient] for streaming downloads. */
fun wrapOkHttpStreamer(client: OkHttpClient): PlatformHttpStreamer = OkHttpPlatformHttpStreamer(client)

private class OkHttpPlatformHttpStreamer(private val base: OkHttpClient) : PlatformHttpStreamer {
    override suspend fun stream(
        request: HttpRequestSpec,
        onHead: suspend (HttpStreamResponse) -> Boolean,
        onChunk: suspend (buffer: ByteArray, offset: Int, count: Int) -> Unit,
    ): HttpStreamResponse {
        val okClient = base.newBuilder()
            .followRedirects(request.followRedirects)
            .followSslRedirects(request.followRedirects)
            .connectTimeout(request.connectTimeoutMs, TimeUnit.MILLISECONDS)
            .readTimeout(request.readTimeoutMs, TimeUnit.MILLISECONDS)
            .writeTimeout(request.writeTimeoutMs, TimeUnit.MILLISECONDS)
            .callTimeout(request.callTimeoutMs, TimeUnit.MILLISECONDS)
            .build()

        val mediaType = request.contentType?.toMediaTypeOrNull()
        val reqBody = when {
            request.method.equals("GET", ignoreCase = true) || request.method.equals("HEAD", ignoreCase = true) -> null
            request.body != null -> request.body.toRequestBody(mediaType)
            else -> ByteArray(0).toRequestBody(mediaType)
        }
        val okRequest = try {
            Request.Builder()
                .url(request.url)
                .apply {
                    for ((name, value) in request.headers) addHeader(name, value)
                }
                .method(request.method, reqBody)
                .build()
        } catch (e: IllegalArgumentException) {
            throw PlatformHttpException(message = e.message, cause = e)
        }

        val response = suspendCancellableCoroutine<Response> { continuation ->
            val call = okClient.newCall(okRequest)
            continuation.invokeOnCancellation { call.cancel() }
            call.enqueue(object : Callback {
                override fun onFailure(call: Call, e: IOException) {
                    if (!continuation.isActive) return
                    continuation.resumeWithException(
                        PlatformHttpException(
                            isTimeout = e is InterruptedIOException || e is SocketTimeoutException,
                            isTlsError = e is SSLException,
                            message = e.message,
                            cause = e,
                        ),
                    )
                }

                override fun onResponse(call: Call, response: Response) {
                    if (continuation.isActive) {
                        continuation.resumeWith(Result.success(response))
                    } else {
                        response.close()
                    }
                }
            })
        }

        return response.use { res ->
            val headers = buildList(res.headers.size) {
                for (i in 0 until res.headers.size) {
                    add(res.headers.name(i) to res.headers.value(i))
                }
            }
            val head = HttpStreamResponse(
                status = res.code,
                statusText = res.message,
                url = res.request.url.toString(),
                headers = headers,
                contentLength = res.body.contentLength(),
            )
            if (onHead(head)) {
                val retryAfter = res.header("Retry-After")
                try {
                    val source = res.body.source()
                    val buffer = ByteArray(16_384)
                    while (true) {
                        val read = source.read(buffer)
                        if (read < 0) break
                        if (read > 0) onChunk(buffer, 0, read)
                    }
                } catch (error: IOException) {
                    throw PlatformHttpException(
                        status = res.code,
                        retryAfter = retryAfter,
                        isTimeout = error is InterruptedIOException || error is SocketTimeoutException,
                        isTlsError = error is SSLException,
                        message = error.message,
                        cause = error,
                    )
                }
            }
            head
        }
    }
}

private class OkHttpPlatformHttpClient(private val base: OkHttpClient) : PlatformHttpClient {
    override suspend fun execute(request: HttpRequestSpec, maxBytes: Int): HttpResponseData {
        val okClient = base.newBuilder()
            .followRedirects(request.followRedirects)
            .followSslRedirects(request.followRedirects)
            .connectTimeout(request.connectTimeoutMs, TimeUnit.MILLISECONDS)
            .readTimeout(request.readTimeoutMs, TimeUnit.MILLISECONDS)
            .writeTimeout(request.writeTimeoutMs, TimeUnit.MILLISECONDS)
            .callTimeout(request.callTimeoutMs, TimeUnit.MILLISECONDS)
            .build()

        val mediaType = request.contentType?.toMediaTypeOrNull()
        val reqBody = when {
            request.method.equals("GET", ignoreCase = true) || request.method.equals("HEAD", ignoreCase = true) -> null
            request.body != null -> request.body.toRequestBody(mediaType)
            else -> ByteArray(0).toRequestBody(mediaType)
        }
        val okRequest = try {
            Request.Builder()
                .url(request.url)
                .apply {
                    for ((name, value) in request.headers) addHeader(name, value)
                }
                .method(request.method, reqBody)
                .build()
        } catch (e: IllegalArgumentException) {
            throw PlatformHttpException(message = e.message, cause = e)
        }

        return suspendCancellableCoroutine { continuation ->
            val call = okClient.newCall(okRequest)
            continuation.invokeOnCancellation { call.cancel() }
            call.enqueue(object : Callback {
                override fun onFailure(call: Call, e: IOException) {
                    if (!continuation.isActive) return
                    continuation.resumeWithException(
                        PlatformHttpException(
                            isTimeout = e is InterruptedIOException || e is SocketTimeoutException,
                            isTlsError = e is SSLException,
                            message = e.message,
                            cause = e,
                        ),
                    )
                }

                override fun onResponse(call: Call, response: Response) {
                    val result = runCatching { response.use { readBounded(it, maxBytes) } }
                    if (continuation.isActive) continuation.resumeWith(result)
                }
            })
        }
    }

    private fun readBounded(response: Response, maxBytes: Int): HttpResponseData {
        val retryAfter = response.header("Retry-After")
        val headers = buildList(response.headers.size) {
            for (i in 0 until response.headers.size) {
                add(response.headers.name(i) to response.headers.value(i))
            }
        }
        val body = response.body
        if (body.contentLength() > maxBytes) {
            return HttpResponseData(response.code, response.message, response.request.url.toString(), headers, null)
        }
        try {
            val source = body.source()
            if (source.request(maxBytes + 1L)) {
                return HttpResponseData(response.code, response.message, response.request.url.toString(), headers, null)
            }
            return HttpResponseData(response.code, response.message, response.request.url.toString(), headers, source.readByteArray())
        } catch (error: IOException) {
            throw PlatformHttpException(
                status = response.code,
                retryAfter = retryAfter,
                isTimeout = error is InterruptedIOException || error is SocketTimeoutException,
                isTlsError = error is SSLException,
                message = error.message,
                cause = error,
            )
        }
    }
}
