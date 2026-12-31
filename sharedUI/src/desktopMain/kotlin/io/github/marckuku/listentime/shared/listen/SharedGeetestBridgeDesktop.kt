package io.github.marckuku.listentime.shared.listen

import io.github.marckuku.listentime.core.protocol.GeetestProof
import io.github.marckuku.listentime.core.protocol.XmlyLogin
import java.awt.Desktop
import java.awt.Frame
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.net.SocketTimeoutException
import java.net.URI
import java.net.URLDecoder
import java.security.SecureRandom
import java.util.Base64
import javax.swing.SwingUtilities
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

private const val CaptchaTimeoutMs = 180_000L
private const val MaxBodyBytes = 65_536

actual suspend fun runSharedGeetestCaptcha(
    language: String,
    copy: SharedCaptchaCopy,
): SharedCaptchaOutcome = withContext(Dispatchers.IO) {
    val token = randomUrlToken()
    val nonce = randomUrlToken()
    val lang = if (language.startsWith("zh", ignoreCase = true)) "zho" else "eng"
    val htmlBytes = buildCaptchaHtml(
        nonce = nonce,
        captchaId = XmlyLogin.CaptchaId,
        language = lang,
        copy = copy,
    ).toByteArray(Charsets.UTF_8)

    val ipv4Loopback = InetAddress.getByAddress(byteArrayOf(127, 0, 0, 1))
    val server = try {
        ServerSocket(0, 16, ipv4Loopback).apply {
            soTimeout = 400
        }
    } catch (_: Throwable) {
        return@withContext SharedCaptchaOutcome.Failed
    }

    val outcomeDeferred = CompletableDeferred<SharedCaptchaOutcome>()
    try {
        coroutineScope {
            val acceptJob = launch(Dispatchers.IO) {
                while (isActive && !outcomeDeferred.isCompleted) {
                    val socket = try {
                        server.accept()
                    } catch (_: SocketTimeoutException) {
                        continue
                    } catch (_: Throwable) {
                        break
                    }
                    // Handle each browser socket concurrently so speculative preconnects or
                    // favicon requests never block or tear down the captcha server.
                    launch(Dispatchers.IO) {
                        val result = runCatching {
                            handleClient(socket, token, nonce, htmlBytes)
                        }.getOrNull()
                        if (result != null) {
                            outcomeDeferred.complete(result)
                        }
                    }
                }
            }

            val url = "http://127.0.0.1:${server.localPort}/captcha?t=$token"
            if (!openSystemBrowser(url)) {
                acceptJob.cancel()
                return@coroutineScope SharedCaptchaOutcome.Failed
            }

            val outcome = withTimeoutOrNull(CaptchaTimeoutMs) {
                outcomeDeferred.await()
            } ?: SharedCaptchaOutcome.Failed

            // Brief grace period so the browser finishes reading the /complete 200 OK response.
            delay(200)
            acceptJob.cancel()
            restoreAppForeground()
            outcome
        }
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (_: Throwable) {
        SharedCaptchaOutcome.Failed
    } finally {
        runCatching { server.close() }
    }
}

private fun handleClient(
    socket: Socket,
    expectedToken: String,
    expectedNonce: String,
    htmlBytes: ByteArray,
): SharedCaptchaOutcome? {
    socket.use { client ->
        client.soTimeout = 8_000
        val input = BufferedInputStream(client.getInputStream())
        val requestLine = readLine(input) ?: return null
        val parts = requestLine.split(' ')
        if (parts.size < 2) {
            writeResponse(client, 400, "text/plain; charset=utf-8", ByteArray(0))
            return null
        }
        val method = parts[0].uppercase()
        val rawTarget = parts[1]
        val path = rawTarget.substringBefore('?').trimEnd('/').ifEmpty { "/" }
        val query = rawTarget.substringAfter('?', "")

        var contentLength = -1
        while (true) {
            val header = readLine(input) ?: break
            if (header.isEmpty()) break
            val colon = header.indexOf(':')
            if (colon > 0) {
                val name = header.substring(0, colon).trim().lowercase()
                if (name == "content-length") {
                    contentLength = header.substring(colon + 1).trim().toIntOrNull()?.coerceIn(0, MaxBodyBytes) ?: -1
                }
            }
        }

        if (method == "OPTIONS") {
            writeResponse(client, 204, "text/plain; charset=utf-8", ByteArray(0))
            return null
        }

        if (method == "GET" && path == "/favicon.ico") {
            writeResponse(client, 204, "image/x-icon", ByteArray(0))
            return null
        }

        if (method == "GET" && path == "/captcha") {
            val tokenParam = query.split('&')
                .firstOrNull { it.startsWith("t=") }
                ?.substring(2)
                ?.let { runCatching { URLDecoder.decode(it, "UTF-8") }.getOrNull() }
            if (tokenParam == expectedToken) {
                writeResponse(client, 200, "text/html; charset=utf-8", htmlBytes)
            } else {
                writeResponse(client, 403, "text/plain; charset=utf-8", ByteArray(0))
            }
            return null
        }

        if (method == "POST" && path == "/complete") {
            val bodyBytes = readRequestBody(input, contentLength)
            val parsed = runCatching {
                Json.parseToJsonElement(bodyBytes.decodeToString()).jsonObject
            }.getOrNull()

            val msgNonce = parsed?.get("nonce")?.jsonPrimitive?.contentOrNull
            if (parsed == null || msgNonce != expectedNonce) {
                writeResponse(client, 403, "application/json", """{"ok":false}""".toByteArray())
                return null
            }

            if (parsed["closed"]?.jsonPrimitive?.booleanOrNull == true) {
                writeResponse(client, 200, "application/json", """{"ok":true}""".toByteArray())
                return SharedCaptchaOutcome.Cancelled
            }
            if (parsed["error"]?.jsonPrimitive?.booleanOrNull == true) {
                writeResponse(client, 200, "application/json", """{"ok":true}""".toByteArray())
                return SharedCaptchaOutcome.Failed
            }

            val proofObj = parsed["proof"] as? JsonObject
            val proof = proofObj?.let { runCatching { GeetestProof.fromBridge(it) }.getOrNull() }
            if (proof != null) {
                writeResponse(client, 200, "application/json", """{"ok":true}""".toByteArray())
                return SharedCaptchaOutcome.Success(proof)
            }
            writeResponse(client, 400, "application/json", """{"ok":false}""".toByteArray())
            return SharedCaptchaOutcome.Failed
        }

        writeResponse(client, 404, "text/plain; charset=utf-8", ByteArray(0))
        return null
    }
}

private fun readRequestBody(input: BufferedInputStream, contentLength: Int): ByteArray {
    if (contentLength == 0) return ByteArray(0)
    if (contentLength > 0) {
        val body = ByteArray(contentLength)
        var read = 0
        while (read < contentLength) {
            val n = input.read(body, read, contentLength - read)
            if (n <= 0) break
            read += n
        }
        return if (read == contentLength) body else body.copyOf(read)
    }
    val out = ByteArrayOutputStream()
    val buf = ByteArray(1024)
    while (out.size() < MaxBodyBytes) {
        val n = runCatching { input.read(buf) }.getOrDefault(-1)
        if (n <= 0) break
        out.write(buf, 0, n)
    }
    return out.toByteArray()
}

private fun readLine(input: BufferedInputStream): String? {
    val out = ByteArrayOutputStream()
    while (true) {
        val b = input.read()
        if (b == -1) return if (out.size() == 0) null else out.toString(Charsets.ISO_8859_1)
        if (b == '\n'.code) break
        if (b != '\r'.code) out.write(b)
        if (out.size() > 8_192) return null
    }
    return out.toString(Charsets.ISO_8859_1)
}

private fun writeResponse(socket: Socket, status: Int, contentType: String, body: ByteArray) {
    val reason = when (status) {
        200 -> "OK"
        204 -> "No Content"
        400 -> "Bad Request"
        403 -> "Forbidden"
        else -> "Not Found"
    }
    val headers = buildString {
        append("HTTP/1.1 ").append(status).append(' ').append(reason).append("\r\n")
        append("Content-Type: ").append(contentType).append("\r\n")
        append("Content-Length: ").append(body.size).append("\r\n")
        append("Cache-Control: no-store\r\n")
        append("Connection: close\r\n\r\n")
    }.toByteArray(Charsets.US_ASCII)
    runCatching {
        socket.getOutputStream().apply {
            write(headers)
            if (body.isNotEmpty()) write(body)
            flush()
        }
    }
}

private fun openSystemBrowser(url: String): Boolean {
    val os = System.getProperty("os.name").orEmpty().lowercase()
    if ("mac" in os) {
        if (runCatching { ProcessBuilder("open", url).start(); true }.getOrDefault(false)) return true
    }
    val uri = runCatching { URI(url) }.getOrNull() ?: return false
    if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
        if (runCatching { Desktop.getDesktop().browse(uri) }.isSuccess) return true
    }
    val cmd = when {
        "win" in os -> listOf("rundll32", "url.dll,FileProtocolHandler", url)
        else -> listOf("xdg-open", url)
    }
    return runCatching { ProcessBuilder(cmd).start(); true }.getOrDefault(false)
}

private fun restoreAppForeground() {
    SwingUtilities.invokeLater {
        runCatching {
            if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.APP_REQUEST_FOREGROUND)) {
                Desktop.getDesktop().requestForeground(true)
            }
        }
        val frame = Frame.getFrames().firstOrNull { it.isShowing && it.isFocusableWindow } ?: return@invokeLater
        runCatching {
            frame.toFront()
            frame.requestFocus()
        }
    }
}

private fun randomUrlToken(): String =
    Base64.getUrlEncoder().withoutPadding().encodeToString(ByteArray(32).also(SecureRandom()::nextBytes))

private fun escapeHtml(text: String): String = text
    .replace("&", "&amp;")
    .replace("<", "&lt;")
    .replace(">", "&gt;")
    .replace("\"", "&quot;")

private fun buildCaptchaHtml(
    nonce: String,
    captchaId: String,
    language: String,
    copy: SharedCaptchaCopy,
): String {
    val safeTitle = escapeHtml(copy.title)
    val safeDone = JsonPrimitive(copy.done).toString()
    val safeNonce = JsonPrimitive(nonce).toString()
    val safeId = JsonPrimitive(captchaId).toString()
    val safeLang = JsonPrimitive(language).toString()
    val safeReady = JsonPrimitive(copy.ready).toString()
    val safeFail = JsonPrimitive(copy.failed).toString()
    return """
<!doctype html>
<html>
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width,initial-scale=1">
<meta name="referrer" content="no-referrer">
<meta http-equiv="Content-Security-Policy" content="default-src 'none'; script-src 'unsafe-inline' https://*.geetest.com https://*.geevisit.com https://*.gsensebot.com; connect-src 'self' http://127.0.0.1:* https://*.geetest.com https://*.geevisit.com https://*.gsensebot.com; img-src data: blob: https://*.geetest.com https://*.geevisit.com https://*.gsensebot.com; style-src 'unsafe-inline' https://*.geetest.com https://*.geevisit.com https://*.gsensebot.com; font-src data: https://*.geetest.com https://*.geevisit.com https://*.gsensebot.com; frame-src https://*.geetest.com https://*.geevisit.com https://*.gsensebot.com; object-src 'none'; base-uri 'none'; form-action 'none'">
<title>$safeTitle</title>
<style>
  html, body { margin: 0; height: 100%; font-family: -apple-system, BlinkMacSystemFont, "PingFang SC", "Segoe UI", sans-serif; background: #f6f7f9; color: #191c1e; display: flex; align-items: center; justify-content: center; }
  .card { background: #ffffff; border-radius: 20px; padding: 28px 32px; box-shadow: 0 10px 30px rgba(0,0,0,0.06); text-align: center; max-width: 400px; width: calc(100% - 32px); box-sizing: border-box; }
  h1 { font-size: 18px; margin: 0 0 10px; font-weight: 600; }
  p { font-size: 14px; color: #5b636b; margin: 0; line-height: 1.55; }
  button { margin-top: 16px; border: none; border-radius: 14px; background: #006b58; color: #fff; font: 600 14px/1 inherit; padding: 12px 22px; cursor: pointer; }
  button:hover { opacity: 0.92; }
  button[hidden] { display: none; }
</style>
</head>
<body>
<div class="card">
  <h1>$safeTitle</h1>
  <p id="status">${escapeHtml(copy.loading)}</p>
  <button id="verify" hidden>${escapeHtml(copy.startButton)}</button>
</div>
<script>
(() => {
  const nonce = $safeNonce, id = $safeId, language = $safeLang, doneText = $safeDone, readyText = $safeReady, failText = $safeFail;
  const statusEl = document.getElementById('status');
  const btn = document.getElementById('verify');
  let finished = false;
  const report = (payload) => {
    if (finished) return;
    finished = true;
    const body = JSON.stringify(Object.assign({ nonce }, payload));
    fetch('/complete', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body,
      keepalive: true
    }).catch(() => {});
  };
  const fail = (err) => {
    const code = err && (err.code || err.msg) ? (' (' + (err.code || err.msg) + ')') : '';
    statusEl.textContent = failText + code;
    btn.hidden = true;
    report({ error: true });
  };
  const start = () => {
    if (typeof initGeetest4 !== 'function') return fail({ code: 'no_sdk' });
    initGeetest4({ captchaId: id, product: 'bind', language, protocol: 'https://', onError: fail, offlineCb: fail }, captcha => {
      captcha.onReady(() => {
        statusEl.textContent = readyText;
        btn.hidden = false;
        btn.onclick = () => captcha.showCaptcha();
        captcha.showCaptcha();
      })
        .onSuccess(() => {
          const v = captcha.getValidate();
          if (!v) return fail({ code: 'empty' });
          const proof = { captcha_id: id };
          ['lot_number', 'pass_token', 'gen_time', 'captcha_output'].forEach(k => proof[k] = v[k]);
          btn.hidden = true;
          statusEl.textContent = doneText;
          report({ proof });
        })
        .onError(fail)
        .onClose(() => {
          if (!finished) {
            statusEl.textContent = readyText;
            btn.hidden = false;
          }
        });
    });
  };
  window.addEventListener('pagehide', () => {
    if (!finished) {
      finished = true;
      const body = JSON.stringify({ nonce, closed: true });
      if (navigator.sendBeacon) {
        navigator.sendBeacon('/complete', new Blob([body], { type: 'application/json' }));
      }
    }
  });
  const script = document.createElement('script');
  script.src = 'https://static.geetest.com/v4/gt4.js';
  script.onload = start;
  script.onerror = () => fail({ code: 'script_load' });
  document.head.appendChild(script);
})();
</script>
</body>
</html>
    """.trimIndent()
}
