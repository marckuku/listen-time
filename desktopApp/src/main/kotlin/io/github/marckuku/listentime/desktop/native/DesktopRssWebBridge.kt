package io.github.marckuku.listentime.desktop.native

import io.github.marckuku.listentime.core.book.RssReader
import io.github.marckuku.listentime.core.book.SourceLink
import io.github.marckuku.listentime.core.book.engine.DEFAULT_BOOK_USER_AGENT
import io.github.marckuku.listentime.core.book.model.RssArticle
import io.github.marckuku.listentime.core.book.model.RssSource
import io.github.marckuku.listentime.shared.AppGraph
import io.github.marckuku.listentime.shared.book.SharedRssWebRequest
import io.github.marckuku.listentime.shared.generated.resources.Res
import io.github.marckuku.listentime.shared.generated.resources.action_back
import io.github.marckuku.listentime.shared.generated.resources.action_cancel
import io.github.marckuku.listentime.shared.generated.resources.action_close
import io.github.marckuku.listentime.shared.generated.resources.action_confirm
import io.github.marckuku.listentime.shared.generated.resources.action_retry
import io.github.marckuku.listentime.shared.generated.resources.player_favorite
import io.github.marckuku.listentime.shared.generated.resources.rss_error
import io.github.marckuku.listentime.shared.generated.resources.rss_import_link_done
import io.github.marckuku.listentime.shared.generated.resources.rss_open_browser
import io.github.marckuku.listentime.shared.generated.resources.rss_refresh
import io.github.marckuku.listentime.shared.generated.resources.rss_unstar
import io.github.marckuku.listentime.shared.generated.resources.rss_webview_forward
import io.github.marckuku.listentime.shared.generated.resources.rss_webview_import_failed
import io.github.marckuku.listentime.shared.generated.resources.rss_webview_importing
import io.github.marckuku.listentime.shared.generated.resources.rss_webview_open_failed
import java.io.BufferedInputStream
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.net.SocketTimeoutException
import java.net.URLDecoder
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import java.util.Collections
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject
import org.jetbrains.compose.resources.getString

/**
 * Desktop RSS WebView & loopback browser bridge:
 * - On macOS: spawns the lightweight bundled native WKWebView helper (`listentime-rss-webview`, ~125 KB)
 *   for full 1:1 parity with Android `RssWebReader` (back/forward/reload/favorite/startHtml/injectJs/
 *   legado:// & yuedu:// & .json live import interception, 0 MB idle RAM once closed).
 * - On Windows / Linux (or fallback): serves HTML/startHtml pages via an ephemeral loopback HTTP bridge
 *   with an injected import interceptor, and opens remote URLs in the system browser (backed by OS URL
 *   protocol handling for `legado://` and `yuedu://`).
 */
class DesktopRssWebBridge(
    private val graph: AppGraph,
    private val cacheDir: String,
    private val scope: CoroutineScope,
    private val onShowSnackbar: (String) -> Unit,
) {
    private val activeProcesses = Collections.newSetFromMap(ConcurrentHashMap<Process, Boolean>())
    private val activeServers = Collections.newSetFromMap(ConcurrentHashMap<ServerSocket, Boolean>())

    fun open(request: SharedRssWebRequest) {
        scope.launch {
            val resolved = withContext(Dispatchers.IO) { resolveRequest(request) }
            if (resolved == null) {
                onShowSnackbar(getString(Res.string.rss_webview_open_failed))
                return@launch
            }
            val labels = loadLabels()
            if (DesktopOs.current == DesktopOs.Mac) {
                val launched = launchMacNativeWebView(resolved, labels)
                if (launched) return@launch
            }
            launchLoopbackOrBrowserFallback(resolved, labels)
        }
    }

    fun shutdown() {
        for (proc in activeProcesses.toList()) {
            runCatching { proc.destroy() }
        }
        activeProcesses.clear()
        for (srv in activeServers.toList()) {
            runCatching { srv.close() }
        }
        activeServers.clear()
    }

    private data class ResolvedWebPayload(
        val source: RssSource,
        val article: RssArticle,
        val targetUrl: String,
        val assembledHtml: String?,
        val baseUrl: String?,
        val userAgent: String,
        val headers: Map<String, String>,
    )

    private data class WebLabels(
        val back: String,
        val forward: String,
        val refresh: String,
        val favorite: String,
        val unstar: String,
        val openBrowser: String,
        val close: String,
        val confirm: String,
        val cancel: String,
        val retry: String,
        val loadFailed: String,
        val importing: String,
        val importFailed: String,
    )

    private suspend fun loadLabels(): WebLabels = WebLabels(
        back = getString(Res.string.action_back),
        forward = getString(Res.string.rss_webview_forward),
        refresh = getString(Res.string.rss_refresh),
        favorite = getString(Res.string.player_favorite),
        unstar = getString(Res.string.rss_unstar),
        openBrowser = getString(Res.string.rss_open_browser),
        close = getString(Res.string.action_close),
        confirm = getString(Res.string.action_confirm),
        cancel = getString(Res.string.action_cancel),
        retry = getString(Res.string.action_retry),
        loadFailed = getString(Res.string.rss_error),
        importing = getString(Res.string.rss_webview_importing),
        importFailed = getString(Res.string.rss_webview_import_failed),
    )

    private suspend fun resolveRequest(request: SharedRssWebRequest): ResolvedWebPayload? {
        val source = request.source
        val article = request.article ?: run {
            val isStartHtml = !source.startHtml.isNullOrBlank()
            val url = if (isStartHtml) {
                source.sourceUrl
            } else {
                runCatching { RssReader.categories(source).firstOrNull()?.second }.getOrNull()
                    ?.takeIf { it.isNotBlank() } ?: source.sourceUrl
            }
            RssArticle(
                origin = source.sourceUrl,
                title = source.sourceName,
                link = url,
                start = isStartHtml,
            )
        }

        val rawHtml = runCatching { RssReader.content(source, article) }.getOrNull()
            ?.takeIf { it.isNotBlank() }
        val targetUrl = article.link.trim()
        val isHttpTarget = targetUrl.startsWith("http://", true) || targetUrl.startsWith("https://", true)
        if (rawHtml == null && !isHttpTarget) return null

        val baseUrl = targetUrl.takeIf { source.loadWithBaseUrl && isHttpTarget }
        val assembledHtml = rawHtml?.let { body ->
            val style = if (article.start) source.startStyle else source.style
            val js = if (article.start) source.startJs else source.injectJs
            buildHtmlDocument(
                body = body,
                baseUrl = baseUrl,
                extraStyle = style.orEmpty(),
                extraJs = if (source.enableJs) js.orEmpty() else "",
            )
        }

        val parsedHeaders = parseHeaderMap(source.header)
        val userAgent = parsedHeaders.entries
            .firstOrNull { it.key.equals("User-Agent", ignoreCase = true) }
            ?.value
            ?.takeIf { it.isNotBlank() }
            ?: DEFAULT_BOOK_USER_AGENT
        val filteredHeaders = parsedHeaders.filterKeys { !it.equals("User-Agent", ignoreCase = true) }

        return ResolvedWebPayload(
            source = source,
            article = article,
            targetUrl = targetUrl,
            assembledHtml = assembledHtml,
            baseUrl = baseUrl,
            userAgent = userAgent,
            headers = filteredHeaders,
        )
    }

    private suspend fun launchMacNativeWebView(
        payload: ResolvedWebPayload,
        labels: WebLabels,
    ): Boolean = withContext(Dispatchers.IO) {
        val helper = resolveMacHelperExecutable() ?: return@withContext false
        val isFavorite = graph.books.rssFavorites.value.any { it.id == payload.article.id }
        val configJson = buildJsonObject {
            put("title", payload.article.title.ifBlank { payload.source.sourceName })
            put("url", payload.targetUrl)
            if (payload.assembledHtml != null) {
                put("html", payload.assembledHtml)
            }
            if (payload.baseUrl != null) {
                put("baseUrl", payload.baseUrl)
            }
            put("enableJs", payload.source.enableJs)
            if (payload.assembledHtml == null && !payload.source.injectJs.isNullOrBlank()) {
                put("injectJs", payload.source.injectJs)
            }
            put("userAgent", payload.userAgent)
            putJsonObject("headers") {
                payload.headers.forEach { (k, v) -> put(k, v) }
            }
            put("favorite", isFavorite)
            put("canFavorite", true)
            putJsonObject("labels") {
                put("back", labels.back)
                put("forward", labels.forward)
                put("refresh", labels.refresh)
                put("favorite", labels.favorite)
                put("unstar", labels.unstar)
                put("openBrowser", labels.openBrowser)
                put("close", labels.close)
                put("confirm", labels.confirm)
                put("cancel", labels.cancel)
                put("retry", labels.retry)
                put("loadFailed", labels.loadFailed)
            }
        }.toString()

        val cfgDir = File(cacheDir, "webview-cfg").apply { mkdirs() }
        val cfgFile = File.createTempFile("rss-webview-", ".json", cfgDir)
        cfgFile.writeText(configJson, Charsets.UTF_8)

        val process = runCatching {
            ProcessBuilder(helper.absolutePath, cfgFile.absolutePath)
                .redirectErrorStream(false)
                .start()
        }.getOrNull() ?: run {
            cfgFile.delete()
            return@withContext false
        }

        activeProcesses += process
        val writer = BufferedWriter(OutputStreamWriter(process.outputStream, Charsets.UTF_8))

        fun sendCommand(json: JsonObject) {
            synchronized(writer) {
                runCatching {
                    writer.write(json.toString())
                    writer.newLine()
                    writer.flush()
                }
            }
        }

        scope.launch(Dispatchers.IO) {
            try {
                BufferedReader(InputStreamReader(process.inputStream, Charsets.UTF_8)).use { reader ->
                    while (isActive) {
                        val line = reader.readLine() ?: break
                        val event = runCatching { Json.parseToJsonElement(line).jsonObject }.getOrNull() ?: continue
                        val type = event["type"]?.jsonPrimitive?.contentOrNull.orEmpty()
                        when (type) {
                            "import" -> {
                                val rawUrl = event["url"]?.jsonPrimitive?.contentOrNull.orEmpty().trim()
                                if (rawUrl.isNotEmpty()) {
                                    sendCommand(
                                        buildJsonObject {
                                            put("type", "toast")
                                            put("message", labels.importing)
                                            put("isError", false)
                                            put("sticky", true)
                                        },
                                    )
                                    launch(Dispatchers.IO) {
                                        val res = graph.books.importSourceLink(rawUrl)
                                        val (msg, isErr) = res.fold(
                                            onSuccess = { count ->
                                                getString(Res.string.rss_import_link_done, count) to false
                                            },
                                            onFailure = {
                                                labels.importFailed to true
                                            },
                                        )
                                        sendCommand(
                                            buildJsonObject {
                                                put("type", "toast")
                                                put("message", msg)
                                                put("isError", isErr)
                                                put("sticky", false)
                                            },
                                        )
                                        onShowSnackbar(msg)
                                    }
                                }
                            }

                            "favorite" -> {
                                graph.books.toggleRssFavorite(payload.article)
                                val nowFav = graph.books.rssFavorites.value.any { it.id == payload.article.id }
                                sendCommand(
                                    buildJsonObject {
                                        put("type", "favorite")
                                        put("value", nowFav)
                                    },
                                )
                            }

                            "read" -> {
                                graph.books.recordRssRead(payload.article)
                            }

                            "openBrowser" -> {
                                val target = event["url"]?.jsonPrimitive?.contentOrNull.orEmpty()
                                if (target.startsWith("http", ignoreCase = true)) {
                                    DesktopWebDialog.openUrl(target)
                                }
                            }
                        }
                    }
                }
            } finally {
                runCatching { writer.close() }
                activeProcesses.remove(process)
                runCatching { if (process.isAlive) process.destroy() }
            }
        }
        true
    }

    private fun resolveMacHelperExecutable(): File? {
        // 1. Prefer signed helper embedded right inside Listen Time.app/Contents/MacOS/
        val jpackageAppPath = System.getProperty("jpackage.app-path")?.takeIf { it.isNotBlank() }
        if (jpackageAppPath != null) {
            val sibling = File(File(jpackageAppPath).parentFile, "listentime-rss-webview")
            if (sibling.isFile && sibling.canExecute()) return sibling
        }
        // 2. Also check code-source parent (Contents/app/*.jar -> Contents/MacOS/listentime-rss-webview)
        val codeSourceFile = runCatching {
            File(DesktopRssWebBridge::class.java.protectionDomain.codeSource.location.toURI())
        }.getOrNull()
        if (codeSourceFile != null) {
            val contentsDir = codeSourceFile.parentFile?.parentFile
            if (contentsDir != null && contentsDir.name == "Contents") {
                val bundled = File(contentsDir, "MacOS/listentime-rss-webview")
                if (bundled.isFile && bundled.canExecute()) return bundled
            }
        }
        // 3. Fallback for dev `./gradlew :desktopApp:run`: extract classpath resource once by hash
        val arch = System.getProperty("os.arch").orEmpty().lowercase()
        val archTag = if (arch.contains("aarch64") || arch.contains("arm64")) "arm64" else "x64"
        val resourcePath = "/native/macos/$archTag/listentime-rss-webview"
        val bytes = DesktopRssWebBridge::class.java.getResourceAsStream(resourcePath)?.use { it.readBytes() }
            ?: return null
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
            .take(8)
            .joinToString("") { "%02x".format(it) }
        val binDir = File(cacheDir, "bin").apply { mkdirs() }
        val target = File(binDir, "listentime-rss-webview-$digest")
        if (!target.isFile || target.length() != bytes.size.toLong()) {
            val tmp = File(binDir, "${target.name}.tmp")
            tmp.writeBytes(bytes)
            tmp.setExecutable(true, false)
            if (!tmp.renameTo(target)) {
                target.writeBytes(bytes)
                target.setExecutable(true, false)
                tmp.delete()
            }
        } else if (!target.canExecute()) {
            target.setExecutable(true, false)
        }
        return target.takeIf { it.isFile && it.canExecute() }
    }

    private suspend fun launchLoopbackOrBrowserFallback(
        payload: ResolvedWebPayload,
        labels: WebLabels,
    ) {
        graph.books.recordRssRead(payload.article)
        val html = payload.assembledHtml
        if (html == null) {
            if (!DesktopWebDialog.openUrl(payload.targetUrl)) {
                onShowSnackbar(getString(Res.string.rss_webview_open_failed))
            }
            return
        }

        // Serve assembled HTML (startHtml / ruleContent) over ephemeral loopback with live import bridge.
        val token = randomToken()
        val injectedHtml = injectLoopbackBridgeScript(
            html = html,
            token = token,
            importingText = labels.importing,
            importFailedText = labels.importFailed,
        )
        val htmlBytes = injectedHtml.toByteArray(Charsets.UTF_8)

        val server = withContext(Dispatchers.IO) {
            runCatching {
                val loopback = InetAddress.getByAddress(byteArrayOf(127, 0, 0, 1))
                ServerSocket(0, 16, loopback).apply { soTimeout = 500 }
            }.getOrNull()
        }
        if (server == null) {
            onShowSnackbar(getString(Res.string.rss_webview_open_failed))
            return
        }
        activeServers += server

        val url = "http://127.0.0.1:${server.localPort}/page?t=$token"
        scope.launch(Dispatchers.IO) {
            val startedAt = System.currentTimeMillis()
            val maxIdleMs = 15 * 60_000L
            var lastHit = startedAt
            try {
                while (isActive && !server.isClosed && (System.currentTimeMillis() - lastHit) < maxIdleMs) {
                    val client = try {
                        server.accept()
                    } catch (_: SocketTimeoutException) {
                        continue
                    } catch (_: Throwable) {
                        break
                    }
                    lastHit = System.currentTimeMillis()
                    launch(Dispatchers.IO) {
                        handleLoopbackClient(client, token, htmlBytes, labels)
                    }
                }
            } finally {
                activeServers.remove(server)
                runCatching { server.close() }
            }
        }

        delay(40)
        if (!DesktopWebDialog.openUrl(url)) {
            activeServers.remove(server)
            runCatching { server.close() }
            onShowSnackbar(getString(Res.string.rss_webview_open_failed))
        }
    }

    private suspend fun handleLoopbackClient(
        socket: Socket,
        expectedToken: String,
        htmlBytes: ByteArray,
        labels: WebLabels,
    ) {
        socket.use { client ->
            client.soTimeout = 10_000
            val input = BufferedInputStream(client.getInputStream())
            val requestLine = readHttpLine(input) ?: return
            val parts = requestLine.split(' ')
            if (parts.size < 2) return
            val method = parts[0]
            val fullTarget = parts[1]
            val path = fullTarget.substringBefore('?')
            val query = fullTarget.substringAfter('?', "")

            var contentLength = 0
            while (true) {
                val hdr = readHttpLine(input) ?: break
                if (hdr.isEmpty()) break
                val colon = hdr.indexOf(':')
                if (colon > 0 && hdr.substring(0, colon).trim().equals("Content-Length", ignoreCase = true)) {
                    contentLength = hdr.substring(colon + 1).trim().toIntOrNull()?.coerceIn(0, 65_536) ?: 0
                }
            }

            val tokenParam = parseQueryParam(query, "t")
            if (tokenParam != expectedToken) {
                writeHttpResponse(client, 403, "text/plain; charset=utf-8", "Forbidden".toByteArray())
                return
            }

            when {
                method == "GET" && path == "/page" -> {
                    writeHttpResponse(client, 200, "text/html; charset=utf-8", htmlBytes)
                }

                method == "POST" && path == "/__lt_import" -> {
                    val bodyBytes = ByteArray(contentLength)
                    var read = 0
                    while (read < contentLength) {
                        val n = input.read(bodyBytes, read, contentLength - read)
                        if (n <= 0) break
                        read += n
                    }
                    val bodyText = bodyBytes.decodeToString(0, read)
                    val targetUrl = runCatching {
                        Json.parseToJsonElement(bodyText).jsonObject["url"]?.jsonPrimitive?.contentOrNull.orEmpty()
                    }.getOrDefault("").trim()

                    val (ok, msg) = if (targetUrl.isNotEmpty()) {
                        graph.books.importSourceLink(targetUrl).fold(
                            onSuccess = { count -> true to getString(Res.string.rss_import_link_done, count) },
                            onFailure = { false to labels.importFailed },
                        )
                    } else {
                        false to labels.importFailed
                    }
                    onShowSnackbar(msg)
                    val reply = buildJsonObject {
                        put("ok", ok)
                        put("message", msg)
                    }.toString().toByteArray(Charsets.UTF_8)
                    writeHttpResponse(client, 200, "application/json; charset=utf-8", reply)
                }

                else -> {
                    writeHttpResponse(client, 404, "text/plain; charset=utf-8", ByteArray(0))
                }
            }
        }
    }

    private fun buildHtmlDocument(
        body: String,
        baseUrl: String?,
        extraStyle: String,
        extraJs: String,
    ): String {
        val baseTag = baseUrl?.let { "<base href=\"${escapeHtmlAttr(it)}\">" }.orEmpty()
        val hasDocShell = body.contains("<html", ignoreCase = true) || body.contains("<!doctype", ignoreCase = true)
        val styleBlock =
            "<style>body{overflow-wrap:anywhere;line-height:1.65;font-family:-apple-system,BlinkMacSystemFont,\"PingFang SC\",\"Segoe UI\",sans-serif;}" +
                "img,video{max-width:100%;height:auto;}$extraStyle</style>"
        val scriptBlock = if (extraJs.isNotBlank()) "<script>$extraJs</script>" else ""
        return if (hasDocShell) {
            val withBase = if (baseTag.isNotEmpty()) {
                body.replaceFirst(Regex("(?i)<head[^>]*>"), "$0$baseTag")
            } else {
                body
            }
            "$withBase$styleBlock$scriptBlock"
        } else {
            "<!doctype html><html><head><meta charset=\"utf-8\">$baseTag" +
                "<meta name=\"viewport\" content=\"width=device-width,initial-scale=1\">$styleBlock</head>" +
                "<body>$body$scriptBlock</body></html>"
        }
    }

    private fun injectLoopbackBridgeScript(
        html: String,
        token: String,
        importingText: String,
        importFailedText: String,
    ): String {
        val safeImporting = jsonEscapeString(importingText)
        val safeFailed = jsonEscapeString(importFailedText)
        val script = """
            <script>
            (function(){
              var toastEl = null, timer = null;
              function showToast(text, isErr) {
                if (!toastEl) {
                  toastEl = document.createElement('div');
                  toastEl.style.cssText = 'position:fixed;left:50%;bottom:24px;transform:translateX(-50%);z-index:2147483647;padding:10px 18px;border-radius:999px;font-size:13px;font-weight:500;backdrop-filter:blur(12px);box-shadow:0 8px 24px rgba(0,0,0,0.18);transition:opacity .2s;';
                  document.body.appendChild(toastEl);
                }
                toastEl.style.background = isErr ? 'rgba(180,35,24,0.92)' : 'rgba(24,28,32,0.88)';
                toastEl.style.color = '#fff';
                toastEl.textContent = text;
                toastEl.style.opacity = '1';
                clearTimeout(timer);
                timer = setTimeout(function(){ if (toastEl) toastEl.style.opacity = '0'; }, 3200);
              }
              function isImportable(url) {
                if (!url) return false;
                var s = String(url).trim().toLowerCase();
                if (s.indexOf('legado://') === 0 || s.indexOf('yuedu://') === 0) return true;
                var p = s.split('?')[0].split('#')[0];
                return (s.indexOf('http://') === 0 || s.indexOf('https://') === 0) && p.endsWith('.json');
              }
              function sendImport(url) {
                showToast($safeImporting, false);
                fetch('/__lt_import?t=$token', {
                  method: 'POST',
                  headers: {'Content-Type': 'application/json'},
                  body: JSON.stringify({url: String(url)})
                }).then(function(r){ return r.json(); }).then(function(j){
                  showToast(j.message || $safeFailed, !j.ok);
                }).catch(function(){
                  showToast($safeFailed, true);
                });
              }
              document.addEventListener('click', function(ev) {
                var a = ev.target && ev.target.closest ? ev.target.closest('a[href]') : null;
                if (!a) return;
                var href = a.getAttribute('href') || a.href || '';
                if (isImportable(href)) {
                  ev.preventDefault();
                  sendImport(href);
                }
              }, true);
            })();
            </script>
        """.trimIndent()
        return if (html.contains("</body>", ignoreCase = true)) {
            html.replaceFirst(Regex("(?i)</body>"), "$script</body>")
        } else {
            html + script
        }
    }

    private fun parseHeaderMap(raw: String?): Map<String, String> {
        val text = raw?.trim().orEmpty()
        if (!text.startsWith("{")) return emptyMap()
        return runCatching {
            Json.parseToJsonElement(text).jsonObject.mapNotNull { (k, v) ->
                (v as? JsonPrimitive)?.contentOrNull?.let { k to it }
            }.toMap()
        }.getOrDefault(emptyMap())
    }

    private fun escapeHtmlAttr(value: String): String = buildString(value.length) {
        for (ch in value) {
            when (ch) {
                '&' -> append("&amp;")
                '"' -> append("&quot;")
                '<' -> append("&lt;")
                '>' -> append("&gt;")
                else -> append(ch)
            }
        }
    }

    private fun jsonEscapeString(value: String): String = JsonPrimitive(value).toString()

    private fun randomToken(): String {
        val bytes = ByteArray(18)
        SecureRandom().nextBytes(bytes)
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
    }

    private fun readHttpLine(input: BufferedInputStream): String? {
        val out = ByteArrayOutputStream()
        var prev = -1
        while (true) {
            val b = input.read()
            if (b == -1) return if (out.size() == 0) null else out.toString(Charsets.UTF_8)
            if (b == '\n'.code) {
                val bytes = out.toByteArray()
                val len = if (prev == '\r'.code && bytes.isNotEmpty()) bytes.size - 1 else bytes.size
                return String(bytes, 0, len, Charsets.UTF_8)
            }
            out.write(b)
            prev = b
        }
    }

    private fun parseQueryParam(query: String, key: String): String? {
        if (query.isBlank()) return null
        for (pair in query.split('&')) {
            val eq = pair.indexOf('=')
            if (eq <= 0) continue
            if (pair.substring(0, eq) == key) {
                return runCatching { URLDecoder.decode(pair.substring(eq + 1), "UTF-8") }.getOrNull()
            }
        }
        return null
    }

    private fun writeHttpResponse(socket: Socket, code: Int, contentType: String, body: ByteArray) {
        val status = when (code) {
            200 -> "OK"
            403 -> "Forbidden"
            else -> "Not Found"
        }
        val headers = "HTTP/1.1 $code $status\r\n" +
            "Content-Type: $contentType\r\n" +
            "Content-Length: ${body.size}\r\n" +
            "Cache-Control: no-store\r\n" +
            "Connection: close\r\n\r\n"
        val out = socket.getOutputStream()
        out.write(headers.toByteArray(Charsets.US_ASCII))
        if (body.isNotEmpty()) out.write(body)
        out.flush()
    }

    companion object {
        fun isSupportedImportScheme(uri: String): Boolean = SourceLink.parse(uri.trim()) != null
    }
}
