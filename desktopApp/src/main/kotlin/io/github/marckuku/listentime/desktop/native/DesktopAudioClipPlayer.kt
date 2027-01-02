package io.github.marckuku.listentime.desktop.native

import io.github.marckuku.listentime.core.media.PlatformAudioClipPlayer
import java.io.ByteArrayInputStream
import java.io.File
import java.lang.foreign.Arena
import java.lang.foreign.FunctionDescriptor
import java.lang.foreign.MemorySegment
import java.lang.foreign.ValueLayout
import java.lang.invoke.MethodHandle
import java.util.concurrent.atomic.AtomicLong
import java.util.concurrent.atomic.AtomicReference
import javax.sound.sampled.AudioSystem
import javax.sound.sampled.Clip
import javax.sound.sampled.LineEvent
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Desktop short-audio clip player for Legado-compatible HTTP TTS novel narration.
 * Completely isolated from [DesktopAudioEngine] and Ximalaya `UsageLedger`.
 *
 * - macOS: `/usr/bin/afplay` (CoreAudio native support for MP3/M4A/AAC/WAV/FLAC/AIFF)
 * - Windows: `javax.sound.sampled` for WAV/PCM; persistent WinRT `MediaPlayer` (`listentime-win-media.dll`)
 *   for MP3/M4A/OGG/AAC/FLAC, falling back to `mpv.exe` / `ffplay.exe` / PowerShell
 * - Linux: `javax.sound.sampled` for WAV/PCM; isolated persistent `libmpv` FFM handle for compressed formats,
 *   falling back to `mpv` / `ffplay` / `paplay` / `aplay`
 */
class DesktopAudioClipPlayer(
    cacheDir: String,
) : PlatformAudioClipPlayer {
    private val tempDir = File(cacheDir, "tts-clips").apply { mkdirs() }
    private val activeProcess = AtomicReference<Process?>(null)
    private val activeClip = AtomicReference<Clip?>(null)
    private val activeTempFile = AtomicReference<File?>(null)
    private val playGen = AtomicLong(0L)
    private val handleLock = Any()

    init {
        WinMediaNativeKit.init(cacheDir)
    }

    // Windows native clip player handles
    private val fnWinClipCreate: MethodHandle? by lazy {
        WinMediaNativeKit.winMediaLookup?.let {
            PanamaNative.downcall(it, "lt_winclip_create", FunctionDescriptor.of(ValueLayout.ADDRESS))
        }
    }
    private val fnWinClipDestroy: MethodHandle? by lazy {
        WinMediaNativeKit.winMediaLookup?.let {
            PanamaNative.downcall(it, "lt_winclip_destroy", FunctionDescriptor.ofVoid(ValueLayout.ADDRESS))
        }
    }
    private val fnWinClipPlayFile: MethodHandle? by lazy {
        WinMediaNativeKit.winMediaLookup?.let {
            PanamaNative.downcall(
                it,
                "lt_winclip_play_file_blocking",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS),
            )
        }
    }
    private val fnWinClipStop: MethodHandle? by lazy {
        WinMediaNativeKit.winMediaLookup?.let {
            PanamaNative.downcall(it, "lt_winclip_stop", FunctionDescriptor.ofVoid(ValueLayout.ADDRESS))
        }
    }

    // Linux isolated libmpv handles
    private val fnMpvCreate: MethodHandle? by lazy {
        if (DesktopOs.current != DesktopOs.Linux) null
        else WinMediaNativeKit.libmpvLookup?.let {
            PanamaNative.downcall(it, "mpv_create", FunctionDescriptor.of(ValueLayout.ADDRESS))
        }
    }
    private val fnMpvSetOpt: MethodHandle? by lazy {
        if (DesktopOs.current != DesktopOs.Linux) null
        else WinMediaNativeKit.libmpvLookup?.let {
            PanamaNative.downcall(
                it,
                "mpv_set_option_string",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS),
            )
        }
    }
    private val fnMpvInit: MethodHandle? by lazy {
        if (DesktopOs.current != DesktopOs.Linux) null
        else WinMediaNativeKit.libmpvLookup?.let {
            PanamaNative.downcall(it, "mpv_initialize", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS))
        }
    }
    private val fnMpvCommand: MethodHandle? by lazy {
        if (DesktopOs.current != DesktopOs.Linux) null
        else WinMediaNativeKit.libmpvLookup?.let {
            PanamaNative.downcall(it, "mpv_command", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS))
        }
    }
    private val fnMpvWaitEvent: MethodHandle? by lazy {
        if (DesktopOs.current != DesktopOs.Linux) null
        else WinMediaNativeKit.libmpvLookup?.let {
            PanamaNative.downcall(it, "mpv_wait_event", FunctionDescriptor.of(ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_DOUBLE))
        }
    }
    private val fnMpvDestroy: MethodHandle? by lazy {
        if (DesktopOs.current != DesktopOs.Linux) null
        else WinMediaNativeKit.libmpvLookup?.let {
            PanamaNative.downcall(it, "mpv_terminate_destroy", FunctionDescriptor.ofVoid(ValueLayout.ADDRESS))
        }
    }

    @Volatile
    private var winClipHandle: MemorySegment = MemorySegment.NULL

    @Volatile
    private var linuxMpvHandle: MemorySegment = MemorySegment.NULL

    @Volatile
    private var released = false

    override suspend fun playClip(
        bytes: ByteArray,
        contentType: String?,
        onStart: () -> Unit,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        stop()
        if (released) return@withContext Result.success(Unit)
        if (bytes.isEmpty()) return@withContext Result.failure(IllegalArgumentException("empty_audio"))
        val myGen = playGen.incrementAndGet()

        val ext = detectExtension(bytes, contentType)
        if (ext == "wav" && DesktopOs.current != DesktopOs.Mac) {
            val wavResult = runCatching { playWavWithJavaSound(bytes, onStart) }
            if (wavResult.isSuccess) return@withContext wavResult
        }

        val tempFile = File(tempDir, "tts-${System.nanoTime()}.$ext")
        try {
            tempDir.mkdirs()
            tempFile.writeBytes(bytes)
            activeTempFile.set(tempFile)

            if (DesktopOs.current == DesktopOs.Windows) {
                val nativeRes = tryPlayWindowsNative(tempFile, myGen, onStart)
                if (nativeRes != null) return@withContext nativeRes
            } else if (DesktopOs.current == DesktopOs.Linux) {
                val nativeRes = tryPlayLinuxLibmpv(tempFile, myGen, onStart)
                if (nativeRes != null) return@withContext nativeRes
            }

            if (myGen != playGen.get() || released) return@withContext Result.success(Unit)
            val cmd = buildPlaybackCommand(tempFile)
                ?: return@withContext Result.failure(IllegalStateException("audio_clip_player_unavailable"))
            val proc = ProcessBuilder(cmd).redirectErrorStream(true).start()
            activeProcess.set(proc)
            onStart()
            val exitCode = proc.waitFor()
            if (activeProcess.compareAndSet(proc, null)) {
                if (exitCode == 0 || myGen != playGen.get()) {
                    Result.success(Unit)
                } else {
                    Result.failure(IllegalStateException("audio_clip_exit_$exitCode"))
                }
            } else {
                Result.success(Unit)
            }
        } catch (cancel: CancellationException) {
            stop()
            throw cancel
        } catch (t: Throwable) {
            activeProcess.set(null)
            Result.failure(t)
        } finally {
            activeTempFile.compareAndSet(tempFile, null)
            runCatching { tempFile.delete() }
        }
    }

    override fun stop() {
        playGen.incrementAndGet()
        activeProcess.getAndSet(null)?.let { proc ->
            runCatching { proc.destroyForcibly() }
        }
        activeClip.getAndSet(null)?.let { clip ->
            runCatching {
                clip.stop()
                clip.close()
            }
        }
        val winH = winClipHandle
        if (winH != MemorySegment.NULL) {
            runCatching { fnWinClipStop?.invoke(winH) }
        }
        val mpvH = linuxMpvHandle
        if (mpvH != MemorySegment.NULL) {
            sendMpvCommand(mpvH, "stop")
        }
        activeTempFile.getAndSet(null)?.let { file ->
            runCatching { file.delete() }
        }
    }

    override fun release() {
        released = true
        stop()
        val oldWin: MemorySegment
        val oldMpv: MemorySegment
        synchronized(handleLock) {
            oldWin = winClipHandle
            winClipHandle = MemorySegment.NULL
            oldMpv = linuxMpvHandle
            linuxMpvHandle = MemorySegment.NULL
        }
        if (oldWin != MemorySegment.NULL) {
            runCatching { fnWinClipDestroy?.invoke(oldWin) }
        }
        if (oldMpv != MemorySegment.NULL) {
            runCatching { fnMpvDestroy?.invoke(oldMpv) }
        }
        runCatching {
            tempDir.listFiles()?.forEach { it.delete() }
        }
    }

    private fun tryPlayWindowsNative(file: File, myGen: Long, onStart: () -> Unit): Result<Unit>? {
        val playFn = fnWinClipPlayFile ?: return null
        val createFn = fnWinClipCreate ?: return null
        val handle = synchronized(handleLock) {
            if (released) return Result.success(Unit)
            if (winClipHandle == MemorySegment.NULL) {
                winClipHandle = runCatching { createFn.invoke() as MemorySegment }.getOrDefault(MemorySegment.NULL)
            }
            winClipHandle
        }
        if (handle == MemorySegment.NULL) return null
        onStart()
        val rc = runCatching {
            Arena.ofConfined().use { local ->
                playFn.invoke(handle, local.allocateFrom(file.absolutePath)) as Int
            }
        }.getOrDefault(-1)
        if (myGen != playGen.get() || released || rc == 1) return Result.success(Unit)
        return if (rc == 0) Result.success(Unit) else null
    }

    private fun tryPlayLinuxLibmpv(file: File, myGen: Long, onStart: () -> Unit): Result<Unit>? {
        val create = fnMpvCreate ?: return null
        val setOpt = fnMpvSetOpt ?: return null
        val init = fnMpvInit ?: return null
        val waitEv = fnMpvWaitEvent ?: return null
        val destroy = fnMpvDestroy ?: return null

        val handle = synchronized(handleLock) {
            if (released) return Result.success(Unit)
            if (linuxMpvHandle == MemorySegment.NULL) {
                val ctx = runCatching { create.invoke() as MemorySegment }.getOrDefault(MemorySegment.NULL)
                if (ctx != MemorySegment.NULL) {
                    fun opt(k: String, v: String) {
                        Arena.ofConfined().use { local ->
                            setOpt.invoke(ctx, local.allocateFrom(k), local.allocateFrom(v)) as Int
                        }
                    }
                    runCatching {
                        opt("config", "no")
                        opt("video", "no")
                        opt("terminal", "no")
                        opt("keep-open", "no")
                    }
                    val rc = runCatching { init.invoke(ctx) as Int }.getOrDefault(-1)
                    if (rc == 0) {
                        linuxMpvHandle = ctx
                    } else {
                        runCatching { destroy.invoke(ctx) }
                    }
                }
            }
            linuxMpvHandle
        }
        if (handle == MemorySegment.NULL) return null

        // Drain stale events before loading new clip.
        while (true) {
            val evPtr = runCatching { waitEv.invoke(handle, 0.0) as MemorySegment }.getOrDefault(MemorySegment.NULL)
            if (evPtr == MemorySegment.NULL) break
            if (evPtr.reinterpret(24L).get(ValueLayout.JAVA_INT, 0L) == MpvEventNone) break
        }
        if (myGen != playGen.get() || released) return Result.success(Unit)
        val rc = sendMpvCommand(handle, "loadfile", file.absolutePath, "replace")
        if (rc < 0) return null
        onStart()

        while (myGen == playGen.get() && !released) {
            val evPtr = runCatching { waitEv.invoke(handle, 0.25) as MemorySegment }.getOrDefault(MemorySegment.NULL)
            if (evPtr == MemorySegment.NULL) continue
            val ev = evPtr.reinterpret(24L)
            val eventId = ev.get(ValueLayout.JAVA_INT, 0L)
            if (eventId == MpvEventEndFile) {
                val dataPtr = ev.get(ValueLayout.ADDRESS, 16L)
                val reason = if (dataPtr != MemorySegment.NULL) {
                    dataPtr.reinterpret(8L).get(ValueLayout.JAVA_INT, 0L)
                } else {
                    MpvEndFileReasonEof
                }
                return when (reason) {
                    MpvEndFileReasonEof, MpvEndFileReasonStop -> Result.success(Unit)
                    else -> Result.failure(IllegalStateException("audio_clip_mpv_reason_$reason"))
                }
            }
            if (eventId == MpvEventShutdown) return null
        }
        sendMpvCommand(handle, "stop")
        return Result.success(Unit)
    }

    private fun sendMpvCommand(ctx: MemorySegment, vararg args: String): Int {
        val cmdFn = fnMpvCommand ?: return -1
        return runCatching {
            Arena.ofConfined().use { local ->
                val argv = local.allocate(ValueLayout.ADDRESS, (args.size + 1).toLong())
                for (i in args.indices) {
                    argv.setAtIndex(ValueLayout.ADDRESS, i.toLong(), local.allocateFrom(args[i]))
                }
                argv.setAtIndex(ValueLayout.ADDRESS, args.size.toLong(), MemorySegment.NULL)
                cmdFn.invoke(ctx, argv) as Int
            }
        }.getOrDefault(-1)
    }

    private suspend fun playWavWithJavaSound(bytes: ByteArray, onStart: () -> Unit) {
        val stream = AudioSystem.getAudioInputStream(ByteArrayInputStream(bytes))
        val clip = AudioSystem.getClip()
        val done = CompletableDeferred<Unit>()
        clip.addLineListener { event ->
            if (event.type == LineEvent.Type.STOP || event.type == LineEvent.Type.CLOSE) {
                done.complete(Unit)
            }
        }
        clip.open(stream)
        activeClip.set(clip)
        try {
            onStart()
            clip.start()
            done.await()
        } catch (cancel: CancellationException) {
            runCatching {
                clip.stop()
                clip.close()
            }
            throw cancel
        } finally {
            if (activeClip.compareAndSet(clip, null)) {
                runCatching { clip.close() }
            }
            runCatching { stream.close() }
        }
    }

    private fun buildPlaybackCommand(file: File): List<String>? = when (DesktopOs.current) {
        DesktopOs.Mac -> listOf("/usr/bin/afplay", file.absolutePath)
        DesktopOs.Windows -> when {
            commandExists("mpv.exe") -> listOf("mpv.exe", "--no-video", "--really-quiet", file.absolutePath)
            commandExists("ffplay.exe") -> listOf("ffplay.exe", "-nodisp", "-autoexit", "-loglevel", "quiet", file.absolutePath)
            else -> {
                val safePath = file.absolutePath.replace("'", "''")
                val script = buildString {
                    append("Add-Type -AssemblyName PresentationCore; ")
                    append("\$p = New-Object System.Windows.Media.MediaPlayer; ")
                    append("\$p.Open([Uri]::new('$safePath')); ")
                    append("\$p.Play(); ")
                    append("\$w = 0; while (-not \$p.NaturalDuration.HasTimeSpan -and \$w -lt 80) { Start-Sleep -Milliseconds 50; \$w++ }; ")
                    append("if (\$p.NaturalDuration.HasTimeSpan) { \$ms = [int]\$p.NaturalDuration.TimeSpan.TotalMilliseconds + 150; Start-Sleep -Milliseconds \$ms }; ")
                    append("\$p.Close()")
                }
                listOf("powershell.exe", "-NoProfile", "-NonInteractive", "-STA", "-Command", script)
            }
        }
        DesktopOs.Linux -> when {
            commandExists("mpv") -> listOf("mpv", "--no-video", "--really-quiet", file.absolutePath)
            commandExists("ffplay") -> listOf("ffplay", "-nodisp", "-autoexit", "-loglevel", "quiet", file.absolutePath)
            commandExists("paplay") -> listOf("paplay", file.absolutePath)
            commandExists("aplay") -> listOf("aplay", "-q", file.absolutePath)
            else -> null
        }
    }

    private fun commandExists(cmd: String): Boolean = runCatching {
        val check = if (DesktopOs.current == DesktopOs.Windows) {
            ProcessBuilder("where", cmd)
        } else {
            ProcessBuilder("which", cmd)
        }
        check.redirectErrorStream(true).start().waitFor() == 0
    }.getOrDefault(false)

    private fun detectExtension(bytes: ByteArray, contentType: String?): String {
        val ct = contentType?.lowercase().orEmpty()
        when {
            "wav" in ct -> return "wav"
            "ogg" in ct || "opus" in ct -> return "ogg"
            "mp4" in ct || "m4a" in ct -> return "m4a"
            "aac" in ct -> return "aac"
            "flac" in ct -> return "flac"
            "mpeg" in ct || "mp3" in ct -> return "mp3"
        }
        if (bytes.size >= 4) {
            val b0 = bytes[0].toInt() and 0xFF
            val b1 = bytes[1].toInt() and 0xFF
            val b2 = bytes[2].toInt() and 0xFF
            val b3 = bytes[3].toInt() and 0xFF
            if (b0 == 'R'.code && b1 == 'I'.code && b2 == 'F'.code && b3 == 'F'.code) return "wav"
            if (b0 == 'O'.code && b1 == 'g'.code && b2 == 'g'.code && b3 == 'S'.code) return "ogg"
            if (b0 == 'f'.code && b1 == 'L'.code && b2 == 'a'.code && b3 == 'C'.code) return "flac"
            if (bytes.size >= 8 && bytes[4].toInt() == 'f'.code && bytes[5].toInt() == 't'.code) return "m4a"
        }
        return "mp3"
    }

    private companion object {
        const val MpvEventNone = 0
        const val MpvEventEndFile = 7
        const val MpvEventShutdown = 8
        const val MpvEndFileReasonEof = 0
        const val MpvEndFileReasonStop = 2
    }
}
