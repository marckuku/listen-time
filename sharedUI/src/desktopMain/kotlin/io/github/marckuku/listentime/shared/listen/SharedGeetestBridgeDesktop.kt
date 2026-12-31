package io.github.marckuku.listentime.shared.listen

import io.github.marckuku.listentime.core.protocol.GeetestProof
import io.github.marckuku.listentime.core.protocol.XmlyLogin
import java.awt.Desktop
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.net.SocketTimeoutException
import java.net.URI
import java.security.SecureRandom
import java.util.Base64
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

private const val CaptchaTimeoutMs = 120_000L
private const val MaxBodyBytes = 65_536

actual suspend fun runSharedGeetestCaptcha(
    language: String,
    title: String,
    doneMessage: String,
): SharedCaptchaOutcome = withContext(Dispatchers.IO) {
    val token = randomUrlToken()
    val nonce = randomUrlToken()
    val lang = if (language.startsWith("zh", ignoreCase = true)) "zho" else "eng"
    val htmlBytes = buildCaptchaHtml(
        nonce = nonce,
        captchaId = XmlyLogin.CaptchaId,
        language = lang,
        title = title,
        doneMessage = doneMessage,
    ).toByteArray(Charsets.UTF_8)

    val server = try {
        ServerSocket(0, 8, InetAddress.getLoopbackAddress()).apply {
            soTimeout = 500
        }
    } catch (_: Throwable) {
        return@withContext SharedCaptchaOutcome.Failed
    }

    try {
        val url = "http://127.0.0.1:${server.localPort}/captcha?t=$token"
        if (!openSystemBrowser(url)) {
            return@withContext SharedCaptchaOutcome.Failed
        }

        val deadline = System.currentTimeMillis() + CaptchaTimeoutMs
        while (System.currentTimeMillis() < deadline) {
            currentCoroutineContext().ensureActive()
            val socket = try {
                server.accept()
            } catch (_: SocketTimeoutException) {
                continue
            }
            val outcome = handleClient(socket, token, nonce, htmlBytes)
            if (outcome != null) return@withContext outcome
        }
        SharedCaptchaOutcome.Failed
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
        client.soTimeout = 5_000
        val input = BufferedInputStream(client.getInputStream())
        val requestLine = readLine(input) ?: return null
        val parts = requestLine.split(' ')
        if (parts.size < 2) {
            writeResponse(client, 400, "text/plain; charset=utf-8", ByteArray(0))
            return null
        }
        val method = parts[0]
        val target = parts[1]

        var contentLength = 0
        while (true) {
            val header = readLine(input) ?: break
            if (header.isEmpty()) break
            val colon = header.indexOf(':')
            if (colon > 0) {
                val name = header.substring(0, colon).trim().lowercase()
                if (name == "content-length") {
                    contentLength = header.substring(colon + 1).trim().toIntOrNull()?.coerceIn(0, MaxBodyBytes) ?: 0
                }
            }
        }

        if (method == "GET" && target == "/captcha?t=$expectedToken") {
            writeResponse(client, 200, "text/html; charset=utf-8", htmlBytes)
            return null
        }

        if (method == "POST" && target == "/complete") {
            val body = ByteArray(contentLength)
            var read = 0
            while (read < contentLength) {
                val n = input.read(body, read, contentLength - read)
                if (n <= 0) break
                read += n
            }
            val parsed = runCatching {
                Json.parseToJsonElement(body.decodeToString(0, read)).jsonObject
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
            write(body)
            flush()
        }
    }
}

private fun openSystemBrowser(url: String): Boolean {
    val uri = runCatching { URI(url) }.getOrNull() ?: return false
    if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
        if (runCatching { Desktop.getDesktop().browse(uri) }.isSuccess) return true
    }
    val os = System.getProperty("os.name").orEmpty().lowercase()
    val cmd = when {
        "mac" in os -> listOf("open", url)
        "win" in os -> listOf("rundll32", "url.dll,FileProtocolHandler", url)
        else -> listOf("xdg-open", url)
    }
    return runCatching { ProcessBuilder(cmd).start(); true }.getOrDefault(false)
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
    title: String,
    doneMessage: String,
): String {
    val safeTitle = escapeHtml(title)
    val safeDone = JsonPrimitive(doneMessage).toString()
    val safeNonce = JsonPrimitive(nonce).toString()
    val safeId = JsonPrimitive(captchaId).toString()
    val safeLang = JsonPrimitive(language).toString()
    return """
<!doctype html>
<html>
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width,initial-scale=1">
<meta name="referrer" content="no-referrer">
<meta http-equiv="Content-Security-Policy" content="default-src 'none'; script-src 'unsafe-inline' https://*.geetest.com https://*.geevisit.com https://*.gsensebot.com; connect-src 'self' https://*.geetest.com https://*.geevisit.com https://*.gsensebot.com; img-src data: blob: https://*.geetest.com https://*.geevisit.com https://*.gsensebot.com; style-src 'unsafe-inline' https://*.geetest.com; font-src data: https://*.geetest.com; frame-src https://*.geetest.com https://*.geevisit.com https://*.gsensebot.com; object-src 'none'; base-uri 'none'; form-action 'none'">
<title>$safeTitle</title>
<style>
  html, body { margin: 0; height: 100%; font-family: -apple-system, BlinkMacSystemFont, "PingFang SC", "Segoe UI", sans-serif; background: #f6f7f9; color: #191c1e; display: flex; align-items: center; justify-content: center; }
  .card { background: #ffffff; border-radius: 18px; padding: 28px 32px; box-shadow: 0 10px 30px rgba(0,0,0,0.06); text-align: center; max-width: 380px; }
  h1 { font-size: 18px; margin: 0 0 10px; font-weight: 600; }
  p { font-size: 14px; color: #5b636b; margin: 0; line-height: 1.5; }
</style>
</head>
<body>
<div class="card">
  <h1>$safeTitle</h1>
  <p id="status">…</p>
</div>
<script>
(() => {
  const nonce = $safeNonce, id = $safeId, language = $safeLang, doneText = $safeDone;
  const statusEl = document.getElementById('status');
  let finished = false;
  const report = (payload) => {
    if (finished) return;
    finished = true;
    fetch('/complete', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(Object.assign({ nonce }, payload))
    }).catch(() => {});
  };
  const fail = () => {
    report({ error: true });
    statusEl.textContent = 'Error';
  };
  const start = () => {
    if (typeof initGeetest4 !== 'function') return fail();
    initGeetest4({ captchaId: id, product: 'bind', language, protocol: 'https://', onError: fail, offlineCb: fail }, captcha => {
      captcha.onReady(() => { captcha.showCaptcha(); })
        .onSuccess(() => {
          const v = captcha.getValidate();
          if (!v) return fail();
          const proof = { captcha_id: id };
          ['lot_number', 'pass_token', 'gen_time', 'captcha_output'].forEach(k => proof[k] = v[k]);
          statusEl.textContent = doneText;
          report({ proof });
        })
        .onError(fail)
        .onClose(() => {
          if (!finished) report({ closed: true });
        });
    });
  };
  const script = document.createElement('script');
  script.src = 'https://static.geetest.com/v4/gt4.js';
  script.onload = start;
  script.onerror = fail;
  document.head.appendChild(script);
})();
</script>
</body>
</html>
    """.trimIndent()
}
