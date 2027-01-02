package io.github.marckuku.listentime.desktop.native

import io.github.marckuku.listentime.core.media.PlatformSystemTts
import io.github.marckuku.listentime.core.media.SystemTtsEngineInfo
import io.github.marckuku.listentime.core.media.SystemTtsVoiceInfo
import java.lang.foreign.Arena
import java.lang.foreign.FunctionDescriptor
import java.lang.foreign.MemorySegment
import java.lang.foreign.ValueLayout
import java.lang.invoke.MethodHandle
import java.util.Locale
import java.util.concurrent.atomic.AtomicLong
import java.util.concurrent.atomic.AtomicReference
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * OS-native offline TTS bridge for novel read-aloud (`NarrationCoordinator` uses HTTP TTS natively in `commonMain`):
 * - macOS: system Speech Synthesis (`/usr/bin/say` voices backed by `AVSpeechSynthesizer`)
 * - Windows: persistent WinRT OneCore TTS (`listentime-win-media.dll`), falling back to `System.Speech`
 * - Linux: `speech-dispatcher` (`spd-say`) / `espeak-ng`
 */
class DesktopSystemTts(
    cacheDir: String? = null,
) : PlatformSystemTts {
    private val activeProcess = AtomicReference<Process?>(null)
    private val speakGen = AtomicLong(0L)
    private val nativeLock = Any()

    init {
        if (!cacheDir.isNullOrBlank()) {
            WinMediaNativeKit.init(cacheDir)
        }
    }

    private val winLookup get() = WinMediaNativeKit.winMediaLookup
    private val fnWinListVoices: MethodHandle? by lazy {
        winLookup?.let {
            PanamaNative.downcall(
                it,
                "lt_wintts_list_voices",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.JAVA_INT),
            )
        }
    }
    private val fnWinCreate: MethodHandle? by lazy {
        winLookup?.let { PanamaNative.downcall(it, "lt_wintts_create", FunctionDescriptor.of(ValueLayout.ADDRESS)) }
    }
    private val fnWinDestroy: MethodHandle? by lazy {
        winLookup?.let { PanamaNative.downcall(it, "lt_wintts_destroy", FunctionDescriptor.ofVoid(ValueLayout.ADDRESS)) }
    }
    private val fnWinSpeakBlocking: MethodHandle? by lazy {
        winLookup?.let {
            PanamaNative.downcall(
                it,
                "lt_wintts_speak_blocking",
                FunctionDescriptor.of(
                    ValueLayout.JAVA_INT,
                    ValueLayout.ADDRESS,
                    ValueLayout.ADDRESS,
                    ValueLayout.ADDRESS,
                    ValueLayout.JAVA_DOUBLE,
                    ValueLayout.JAVA_DOUBLE,
                ),
            )
        }
    }
    private val fnWinStop: MethodHandle? by lazy {
        winLookup?.let { PanamaNative.downcall(it, "lt_wintts_stop", FunctionDescriptor.ofVoid(ValueLayout.ADDRESS)) }
    }

    @Volatile
    private var winHandle: MemorySegment = MemorySegment.NULL

    @Volatile
    private var released = false

    private fun ensureWinHandle(): MemorySegment {
        val existing = winHandle
        if (existing != MemorySegment.NULL) return existing
        val create = fnWinCreate ?: return MemorySegment.NULL
        return synchronized(nativeLock) {
            if (released) return@synchronized MemorySegment.NULL
            if (winHandle != MemorySegment.NULL) return@synchronized winHandle
            val created = runCatching { create.invoke() as MemorySegment }.getOrDefault(MemorySegment.NULL)
            winHandle = created
            created
        }
    }

    override suspend fun queryEngines(): List<SystemTtsEngineInfo> = withContext(Dispatchers.IO) {
        when (DesktopOs.current) {
            DesktopOs.Mac -> listOf(SystemTtsEngineInfo("apple.avspeech", "macOS Speech"))
            DesktopOs.Windows -> listOf(SystemTtsEngineInfo("windows.onecore", "Windows Speech"))
            DesktopOs.Linux -> listOf(SystemTtsEngineInfo("linux.speechd", "Speech Dispatcher"))
        }
    }

    override suspend fun queryVoices(enginePackage: String): List<SystemTtsVoiceInfo> = withContext(Dispatchers.IO) {
        val raw = when (DesktopOs.current) {
            DesktopOs.Mac -> queryMacVoices()
            DesktopOs.Windows -> queryWindowsVoicesNative().ifEmpty { queryWindowsVoicesPowerShell() }
            DesktopOs.Linux -> queryLinuxVoices()
        }
        sortVoicesByLocalePriority(raw)
    }

    private fun sortVoicesByLocalePriority(voices: List<SystemTtsVoiceInfo>): List<SystemTtsVoiceInfo> {
        val defaultLang = Locale.getDefault().language.lowercase()
        return voices.sortedWith(
            compareBy<SystemTtsVoiceInfo>(
                { v ->
                    val tag = v.localeTag.lowercase()
                    when {
                        tag.startsWith("zh-cn") || tag.startsWith("zh_cn") -> 0
                        tag.startsWith("zh") -> 1
                        defaultLang.isNotBlank() && tag.startsWith(defaultLang) -> 2
                        tag.startsWith("en") -> 3
                        else -> 4
                    }
                },
                { it.displayName.lowercase() },
            ),
        )
    }

    override suspend fun speak(
        utteranceId: String,
        text: String,
        rate: Float,
        pitch: Float,
        enginePackage: String,
        voiceName: String,
        onStart: () -> Unit,
        onDone: () -> Unit,
        onError: (String?) -> Unit,
    ) = withContext(Dispatchers.IO) {
        stop()
        if (released) return@withContext
        val myGen = speakGen.incrementAndGet()
        if (text.isBlank()) {
            onDone()
            return@withContext
        }

        if (DesktopOs.current == DesktopOs.Windows) {
            val handle = ensureWinHandle()
            val speakFn = fnWinSpeakBlocking
            if (handle != MemorySegment.NULL && speakFn != null) {
                val clampedRate = rate.coerceIn(0.5f, 3.0f).toDouble()
                val clampedPitch = pitch.coerceIn(0.5f, 2.0f).toDouble()
                onStart()
                val rc = runCatching {
                    Arena.ofConfined().use { local ->
                        speakFn.invoke(
                            handle,
                            local.allocateFrom(text),
                            local.allocateFrom(voiceName),
                            clampedRate,
                            clampedPitch,
                        ) as Int
                    }
                }.getOrDefault(-1)
                if (myGen != speakGen.get() || released || rc == 1) return@withContext
                if (rc == 0) {
                    onDone()
                    return@withContext
                }
                // Fall through to PowerShell SAPI only if native OneCore playback failed unexpectedly.
            }
        }

        val commands = buildSpeakCommands(text, rate, pitch, voiceName)
        if (commands.isEmpty()) {
            onError("tts_unavailable")
            return@withContext
        }
        var lastError: String? = null
        var started = false
        for ((index, command) in commands.withIndex()) {
            try {
                if (myGen != speakGen.get() || released) return@withContext
                val proc = ProcessBuilder(command).redirectErrorStream(true).start()
                activeProcess.set(proc)
                if (!started) {
                    started = true
                    onStart()
                }
                val exitCode = proc.waitFor()
                if (!activeProcess.compareAndSet(proc, null)) return@withContext
                if (myGen != speakGen.get() || released) return@withContext
                if (exitCode == 0) {
                    onDone()
                    return@withContext
                }
                lastError = "tts_exit_$exitCode"
                if (index == commands.lastIndex) onError(lastError)
            } catch (t: Throwable) {
                activeProcess.set(null)
                lastError = t.message
                if (index == commands.lastIndex) onError(lastError)
            }
        }
    }

    override fun stop() {
        speakGen.incrementAndGet()
        activeProcess.getAndSet(null)?.let { proc ->
            runCatching { proc.destroyForcibly() }
        }
        val handle = winHandle
        if (handle != MemorySegment.NULL) {
            runCatching { fnWinStop?.invoke(handle) }
        }
    }

    override fun release() {
        released = true
        stop()
        val toDestroy: MemorySegment
        synchronized(nativeLock) {
            toDestroy = winHandle
            winHandle = MemorySegment.NULL
        }
        if (toDestroy != MemorySegment.NULL) {
            runCatching { fnWinDestroy?.invoke(toDestroy) }
        }
    }

    private fun queryWindowsVoicesNative(): List<SystemTtsVoiceInfo> {
        val listFn = fnWinListVoices ?: return emptyList()
        return runCatching {
            val needed = listFn.invoke(MemorySegment.NULL, 0) as Int
            if (needed <= 0) return@runCatching emptyList()
            Arena.ofConfined().use { local ->
                val cap = needed + 1
                val buf = local.allocate(cap.toLong())
                val wrote = listFn.invoke(buf, cap) as Int
                if (wrote <= 0) return@use emptyList()
                val text = buf.getString(0L)
                text.lineSequence()
                    .filter { it.isNotBlank() }
                    .mapNotNull { line ->
                        val parts = line.split('\t')
                        if (parts.size < 3 || parts[0].isBlank()) return@mapNotNull null
                        SystemTtsVoiceInfo(
                            name = parts[0],
                            displayName = parts[1].ifBlank { parts[0] },
                            localeTag = parts[2],
                            isNetwork = false,
                        )
                    }
                    .toList()
            }
        }.getOrDefault(emptyList())
    }

    private fun buildSpeakCommands(text: String, rate: Float, pitch: Float, voiceName: String): List<List<String>> {
        val clampedRate = rate.coerceIn(0.5f, 3.0f)
        val clampedPitch = pitch.coerceIn(0.5f, 2.0f)
        return when (DesktopOs.current) {
            DesktopOs.Mac -> listOf(buildList {
                add("/usr/bin/say")
                add("-r")
                add((clampedRate * 185f).toInt().coerceIn(80, 500).toString())
                if (voiceName.isNotBlank()) {
                    add("-v")
                    add(voiceName)
                }
                // Apply pitch via macOS Speech Synthesis Manager embedded pbas command when non-default.
                val spokenText = if (abs(clampedPitch - 1f) > 0.04f) {
                    val pbas = (48f + (clampedPitch - 1f) * 18f).roundToInt().coerceIn(30, 68)
                    "[[pbas $pbas]] $text"
                } else {
                    text
                }
                add(spokenText)
            })
            DesktopOs.Windows -> listOf(buildList {
                val sapiRate = ((clampedRate - 1f) * 5f).toInt().coerceIn(-10, 10)
                val safeText = text.replace("'", "''")
                val voiceSelect = if (voiceName.isNotBlank() && !voiceName.startsWith("HKEY_")) {
                    "\$s.SelectVoice('${voiceName.replace("'", "''")}');"
                } else ""
                add("powershell.exe")
                add("-NoProfile")
                add("-NonInteractive")
                add("-Command")
                add("Add-Type -AssemblyName System.Speech; \$s = New-Object System.Speech.Synthesis.SpeechSynthesizer; $voiceSelect \$s.Rate = $sapiRate; \$s.Speak('$safeText')")
            })
            DesktopOs.Linux -> {
                val spdRate = ((clampedRate - 1f) * 50f).toInt().coerceIn(-100, 100)
                val spdPitch = ((clampedPitch - 1f) * 100f).toInt().coerceIn(-100, 100)
                val speechDispatcher = buildList {
                    add("spd-say")
                    add("--wait")
                    add("-r")
                    add(spdRate.toString())
                    add("-p")
                    add(spdPitch.toString())
                    if (voiceName.isNotBlank()) {
                        add("-y")
                        add(voiceName)
                    }
                    add(text)
                }
                val espeak = buildList {
                    add("espeak-ng")
                    add("-s")
                    add((185f * clampedRate).toInt().coerceIn(80, 500).toString())
                    add("-p")
                    add(((clampedPitch - 1f) * 50f + 50f).toInt().coerceIn(0, 100).toString())
                    if (voiceName.isNotBlank()) {
                        add("-v")
                        add(voiceName)
                    }
                    add(text)
                }
                listOf(speechDispatcher, espeak, espeak.map { if (it == "espeak-ng") "espeak" else it })
            }
        }
    }

    private fun queryMacVoices(): List<SystemTtsVoiceInfo> = runCatching {
        val proc = ProcessBuilder("/usr/bin/say", "-v", "?").redirectErrorStream(false).start()
        val lines = proc.inputStream.bufferedReader().readLines()
        if (proc.waitFor() != 0) return emptyList()
        val pattern = Regex("""^(.+?)\s+([a-z]{2}_[A-Z]{2})\s+#""")
        lines.mapNotNull { line ->
            val match = pattern.find(line) ?: return@mapNotNull null
            val name = match.groupValues[1].trim()
            val locale = match.groupValues[2].replace('_', '-')
            SystemTtsVoiceInfo(name = name, displayName = name, localeTag = locale, isNetwork = false)
        }
    }.getOrDefault(emptyList())

    private fun queryWindowsVoicesPowerShell(): List<SystemTtsVoiceInfo> = runCatching {
        val proc = ProcessBuilder(
            "powershell.exe", "-NoProfile", "-NonInteractive", "-Command",
            "Add-Type -AssemblyName System.Speech; (New-Object System.Speech.Synthesis.SpeechSynthesizer).GetInstalledVoices() | ForEach-Object { \$_.VoiceInfo.Name + '|' + \$_.VoiceInfo.Culture.Name }",
        ).redirectErrorStream(false).start()
        val lines = proc.inputStream.bufferedReader().readLines()
        if (proc.waitFor() != 0) return emptyList()
        lines.mapNotNull { line ->
            val parts = line.split('|')
            if (parts.size < 2 || parts[0].isBlank()) return@mapNotNull null
            SystemTtsVoiceInfo(name = parts[0], displayName = parts[0], localeTag = parts[1], isNetwork = false)
        }
    }.getOrDefault(emptyList())

    private fun queryLinuxVoices(): List<SystemTtsVoiceInfo> = runCatching {
        val proc = ProcessBuilder("spd-say", "-L").redirectErrorStream(false).start()
        val lines = proc.inputStream.bufferedReader().readLines().drop(1)
        if (proc.waitFor() != 0) return emptyList()
        lines.mapNotNull { line ->
            val cols = line.trim().split(Regex("\\s+"))
            if (cols.size < 2) return@mapNotNull null
            SystemTtsVoiceInfo(name = cols[0], displayName = cols[0], localeTag = cols[1], isNetwork = false)
        }
    }.getOrDefault(emptyList())
}
