package io.github.marckuku.listentime.desktop

import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.File
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import java.net.SocketTimeoutException
import java.security.SecureRandom
import java.util.Base64
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray

internal class DesktopSingleInstanceHandle(
    private val lockFile: File,
    private val server: ServerSocket,
    private val ownedToken: String,
    private val worker: Thread,
) : AutoCloseable {
    override fun close() {
        runCatching { server.close() }
        runCatching { worker.interrupt() }
        runCatching {
            if (lockFile.isFile) {
                val raw = lockFile.readText(Charsets.UTF_8)
                if (raw.contains(ownedToken)) {
                    lockFile.delete()
                }
            }
        }
    }
}

/**
 * Lightweight loopback single-instance activation lock so external `legado://` / `yuedu://` URL launches
 * (and file-open launches on Windows & Linux) forward to the existing primary window instead of spawning
 * duplicate processes competing for SQLite stores and the system tray.
 */
internal object DesktopSingleInstance {
    private const val LockFileName = "instance.lock"

    /**
     * Returns a handle if this process is the primary instance, or `null` if activation/args were forwarded
     * to an already-running instance and the caller should exit immediately.
     */
    fun tryAcquireOrForward(
        noBackupDir: String,
        args: List<String>,
        onActivate: (List<String>) -> Unit,
    ): DesktopSingleInstanceHandle? {
        val dir = File(noBackupDir).apply { mkdirs() }
        val lockFile = File(dir, LockFileName)

        // 1. Check if an active instance already listens on the recorded loopback port.
        if (lockFile.isFile) {
            val existing = runCatching {
                val obj = Json.parseToJsonElement(lockFile.readText(Charsets.UTF_8)).jsonObject
                val port = obj["port"]?.jsonPrimitive?.intOrNull
                val token = obj["token"]?.jsonPrimitive?.contentOrNull
                if (port != null && port in 1..65535 && !token.isNullOrBlank()) port to token else null
            }.getOrNull()
            if (existing != null && tryForward(existing.first, existing.second, args)) {
                return null
            }
        }

        // 2. Acquire primary loopback listener and write authenticated lock metadata.
        val loopback = InetAddress.getByAddress(byteArrayOf(127, 0, 0, 1))
        val server = runCatching {
            ServerSocket(0, 8, loopback).apply { soTimeout = 500 }
        }.getOrNull() ?: return null

        val tokenBytes = ByteArray(18)
        SecureRandom().nextBytes(tokenBytes)
        val token = Base64.getUrlEncoder().withoutPadding().encodeToString(tokenBytes)

        val lockJson = buildJsonObject {
            put("port", server.localPort)
            put("token", token)
            put("pid", ProcessHandle.current().pid())
        }.toString()
        runCatching { lockFile.writeText(lockJson, Charsets.UTF_8) }

        val thread = Thread({
            while (!server.isClosed && !Thread.currentThread().isInterrupted) {
                val socket = try {
                    server.accept()
                } catch (_: SocketTimeoutException) {
                    continue
                } catch (_: Throwable) {
                    break
                }
                handleClient(socket, token, onActivate)
            }
        }, "listentime-single-instance").apply {
            isDaemon = true
            start()
        }

        return DesktopSingleInstanceHandle(
            lockFile = lockFile,
            server = server,
            ownedToken = token,
            worker = thread,
        )
    }

    private fun tryForward(port: Int, token: String, args: List<String>): Boolean = runCatching {
        val loopback = InetAddress.getByAddress(byteArrayOf(127, 0, 0, 1))
        Socket().use { socket ->
            socket.connect(InetSocketAddress(loopback, port), 250)
            socket.soTimeout = 600
            val payload = buildJsonObject {
                put("token", token)
                putJsonArray("args") {
                    args.forEach { add(kotlinx.serialization.json.JsonPrimitive(it)) }
                }
            }.toString()
            val writer = BufferedWriter(OutputStreamWriter(socket.getOutputStream(), Charsets.UTF_8))
            writer.write(payload)
            writer.newLine()
            writer.flush()
            val reader = BufferedReader(InputStreamReader(socket.getInputStream(), Charsets.UTF_8))
            reader.readLine() == "OK"
        }
    }.getOrDefault(false)

    private fun handleClient(socket: Socket, expectedToken: String, onActivate: (List<String>) -> Unit) {
        runCatching {
            socket.use { client ->
                client.soTimeout = 600
                val reader = BufferedReader(InputStreamReader(client.getInputStream(), Charsets.UTF_8))
                val line = reader.readLine() ?: return
                val obj = Json.parseToJsonElement(line).jsonObject
                val token = obj["token"]?.jsonPrimitive?.contentOrNull
                if (token != expectedToken) return
                val args = (obj["args"] as? JsonArray)?.mapNotNull { it.jsonPrimitive.contentOrNull }.orEmpty()
                val writer = BufferedWriter(OutputStreamWriter(client.getOutputStream(), Charsets.UTF_8))
                writer.write("OK")
                writer.newLine()
                writer.flush()
                onActivate(args)
            }
        }
    }
}
