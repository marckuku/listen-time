package io.github.marckuku.listentime.desktop.native

import io.github.marckuku.listentime.core.designsystem.updateDesktopSystemAnimationsEnabled
import io.github.marckuku.listentime.core.speech.DesktopSpeechPlatform
import java.io.File
import java.lang.foreign.Arena
import java.lang.foreign.FunctionDescriptor
import java.lang.foreign.MemorySegment
import java.lang.foreign.SymbolLookup
import java.lang.foreign.ValueLayout
import java.lang.invoke.MethodHandle

/**
 * Shared loader for Batch 2 OS-native desktop bridges:
 * - Windows: `listentime-win-media.dll` (Media Foundation PCM decode, WinRT OneCore TTS, Clip Player, SMTC)
 * - Linux: `liblistentime-linux-bridge.so` (GDBus MPRIS2 + dynamic `dlopen` X11/XWayland click-through)
 *   plus isolated `libmpv` lookup for HTTP TTS clip playback and fallback 16 kHz PCM decoding.
 */
internal object WinMediaNativeKit {
    private val arena: Arena = Arena.ofShared()

    @Volatile
    private var cachedDir: String? = null

    val winMediaLookup: SymbolLookup? by lazy {
        if (DesktopOs.current != DesktopOs.Windows) return@lazy null
        val bundled = NativeBinaryLocator.resolveBundledOrExtractedBinary(
            baseName = "listentime-win-media.dll",
            cacheDir = cachedDir,
            executable = false,
        )
        val candidates = buildList {
            if (bundled != null) add(bundled.absolutePath)
            add("listentime-win-media.dll")
        }
        PanamaNative.loadLibrary(arena, candidates)
    }

    val linuxBridgeLookup: SymbolLookup? by lazy {
        if (DesktopOs.current != DesktopOs.Linux) return@lazy null
        val bundled = NativeBinaryLocator.resolveBundledOrExtractedBinary(
            baseName = "liblistentime-linux-bridge.so",
            cacheDir = cachedDir,
            executable = false,
        )
        val candidates = buildList {
            if (bundled != null) add(bundled.absolutePath)
            add("liblistentime-linux-bridge.so")
        }
        PanamaNative.loadLibrary(arena, candidates)
    }

    val libmpvLookup: SymbolLookup? by lazy {
        if (DesktopOs.current == DesktopOs.Mac) return@lazy null
        val fileNames = when (DesktopOs.current) {
            DesktopOs.Windows -> listOf("libmpv-2.dll", "mpv-2.dll", "libmpv-1.dll")
            else -> listOf("libmpv.so.2", "libmpv.so.1", "libmpv.so")
        }
        val candidates = buildList {
            for (dir in NativeBinaryLocator.appSearchDirectories()) {
                for (name in fileNames) {
                    val f = File(dir, name)
                    if (f.isFile) add(f.absolutePath)
                }
            }
            addAll(fileNames)
            if (DesktopOs.current == DesktopOs.Linux) {
                add("/usr/lib/x86_64-linux-gnu/libmpv.so.2")
                add("/usr/lib/aarch64-linux-gnu/libmpv.so.2")
                add("/usr/lib/libmpv.so.2")
            }
        }
        PanamaNative.loadLibrary(arena, candidates)
    }

    private val fnWinDecodeToWav16k: MethodHandle? by lazy {
        winMediaLookup?.let {
            PanamaNative.downcall(
                it,
                "lt_winmedia_decode_to_wav_16k",
                FunctionDescriptor.of(
                    ValueLayout.JAVA_INT,
                    ValueLayout.ADDRESS,
                    ValueLayout.ADDRESS,
                    ValueLayout.JAVA_INT,
                ),
            )
        }
    }

    private val mpvCreate: MethodHandle? by lazy {
        libmpvLookup?.let { PanamaNative.downcall(it, "mpv_create", FunctionDescriptor.of(ValueLayout.ADDRESS)) }
    }
    private val mpvSetOptionString: MethodHandle? by lazy {
        libmpvLookup?.let {
            PanamaNative.downcall(
                it,
                "mpv_set_option_string",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS),
            )
        }
    }
    private val mpvInitialize: MethodHandle? by lazy {
        libmpvLookup?.let {
            PanamaNative.downcall(it, "mpv_initialize", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS))
        }
    }
    private val mpvCommand: MethodHandle? by lazy {
        libmpvLookup?.let {
            PanamaNative.downcall(it, "mpv_command", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS))
        }
    }
    private val mpvWaitEvent: MethodHandle? by lazy {
        libmpvLookup?.let {
            PanamaNative.downcall(it, "mpv_wait_event", FunctionDescriptor.of(ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_DOUBLE))
        }
    }
    private val mpvTerminateDestroy: MethodHandle? by lazy {
        libmpvLookup?.let {
            PanamaNative.downcall(it, "mpv_terminate_destroy", FunctionDescriptor.ofVoid(ValueLayout.ADDRESS))
        }
    }

    fun init(cacheDir: String?) {
        if (!cacheDir.isNullOrBlank()) {
            cachedDir = cacheDir
        }
        DesktopSpeechPlatform.registerPcmTranscoder(::transcodeToWav)
        if (DesktopOs.current == DesktopOs.Windows) {
            queryWindowsClientAreaAnimation()?.let(::updateDesktopSystemAnimationsEnabled)
        }
    }

    private fun transcodeToWav(inputFile: File, outputWav: File, sampleRate: Int): Boolean = when (DesktopOs.current) {
        DesktopOs.Windows -> transcodeWindowsMf(inputFile, outputWav, sampleRate)
        DesktopOs.Linux -> transcodeLinuxLibmpv(inputFile, outputWav, sampleRate)
        DesktopOs.Mac -> false
    }

    private fun transcodeWindowsMf(inputFile: File, outputWav: File, sampleRate: Int): Boolean {
        val fn = fnWinDecodeToWav16k ?: return false
        return runCatching {
            Arena.ofConfined().use { local ->
                val rc = fn.invoke(
                    local.allocateFrom(inputFile.absolutePath),
                    local.allocateFrom(outputWav.absolutePath),
                    sampleRate,
                ) as Int
                rc == 1 && outputWav.isFile && outputWav.length() > 44L
            }
        }.getOrDefault(false)
    }

    private fun transcodeLinuxLibmpv(inputFile: File, outputWav: File, sampleRate: Int): Boolean {
        val create = mpvCreate ?: return false
        val setOpt = mpvSetOptionString ?: return false
        val init = mpvInitialize ?: return false
        val cmd = mpvCommand ?: return false
        val waitEv = mpvWaitEvent ?: return false
        val destroy = mpvTerminateDestroy ?: return false

        val ctx = runCatching { create.invoke() as MemorySegment }.getOrDefault(MemorySegment.NULL)
        if (ctx == MemorySegment.NULL) return false
        try {
            fun setOption(k: String, v: String) {
                Arena.ofConfined().use { local ->
                    setOpt.invoke(ctx, local.allocateFrom(k), local.allocateFrom(v)) as Int
                }
            }
            setOption("config", "no")
            setOption("video", "no")
            setOption("terminal", "no")
            setOption("ao", "pcm")
            setOption("ao-pcm-waveheader", "yes")
            setOption("ao-pcm-file", outputWav.absolutePath)
            setOption("audio-samplerate", sampleRate.toString())
            setOption("audio-channels", "mono")
            setOption("audio-format", "s16")
            val initRc = runCatching { init.invoke(ctx) as Int }.getOrDefault(-1)
            if (initRc != 0) return false

            val loadRc = runCatching {
                Arena.ofConfined().use { local ->
                    val argv = local.allocate(ValueLayout.ADDRESS, 4L)
                    argv.setAtIndex(ValueLayout.ADDRESS, 0L, local.allocateFrom("loadfile"))
                    argv.setAtIndex(ValueLayout.ADDRESS, 1L, local.allocateFrom(inputFile.absolutePath))
                    argv.setAtIndex(ValueLayout.ADDRESS, 2L, local.allocateFrom("replace"))
                    argv.setAtIndex(ValueLayout.ADDRESS, 3L, MemorySegment.NULL)
                    cmd.invoke(ctx, argv) as Int
                }
            }.getOrDefault(-1)
            if (loadRc < 0) return false

            while (true) {
                val evPtr = runCatching { waitEv.invoke(ctx, 1.0) as MemorySegment }.getOrDefault(MemorySegment.NULL)
                if (evPtr == MemorySegment.NULL) continue
                val ev = evPtr.reinterpret(24L)
                val eventId = ev.get(ValueLayout.JAVA_INT, 0L)
                if (eventId == MpvEventEndFile) {
                    val dataPtr = ev.get(ValueLayout.ADDRESS, 16L)
                    if (dataPtr == MemorySegment.NULL) return false
                    val reason = dataPtr.reinterpret(8L).get(ValueLayout.JAVA_INT, 0L)
                    return reason == MpvEndFileReasonEof && outputWav.isFile && outputWav.length() > 44L
                }
                if (eventId == MpvEventShutdown) return false
            }
        } catch (_: Throwable) {
            return false
        } finally {
            runCatching { destroy.invoke(ctx) }
        }
    }

    private fun queryWindowsClientAreaAnimation(): Boolean? = runCatching {
        Arena.ofConfined().use { local ->
            val user32 = PanamaNative.loadLibrary(local, listOf("User32.dll", "user32")) ?: return@use null
            val spi = PanamaNative.downcall(
                user32,
                "SystemParametersInfoW",
                FunctionDescriptor.of(
                    ValueLayout.JAVA_INT,
                    ValueLayout.JAVA_INT,
                    ValueLayout.JAVA_INT,
                    ValueLayout.ADDRESS,
                    ValueLayout.JAVA_INT,
                ),
            ) ?: return@use null
            val out = local.allocate(ValueLayout.JAVA_INT)
            val ok = spi.invoke(SpiGetClientAreaAnimation, 0, out, 0) as Int
            if (ok != 0) out.get(ValueLayout.JAVA_INT, 0L) != 0 else null
        }
    }.getOrNull()

    private const val SpiGetClientAreaAnimation = 0x1042
    private const val MpvEventEndFile = 7
    private const val MpvEventShutdown = 8
    private const val MpvEndFileReasonEof = 0
}
