package io.github.marckuku.listentime.desktop.native

import io.github.marckuku.listentime.core.media.PlatformAudioClipPlayer
import java.io.ByteArrayInputStream
import java.io.File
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
 * - Windows: `javax.sound.sampled` for WAV/PCM; `mpv` / `ffplay` / PowerShell `MediaPlayer` for MP3/M4A/OGG
 * - Linux: `javax.sound.sampled` for WAV/PCM; `mpv` / `ffplay` / `paplay` / `aplay` for compressed formats
 */
class DesktopAudioClipPlayer(
    cacheDir: String,
) : PlatformAudioClipPlayer {
    private val tempDir = File(cacheDir, "tts-clips").apply { mkdirs() }
    private val activeProcess = AtomicReference<Process?>(null)
    private val activeClip = AtomicReference<Clip?>(null)
    private val activeTempFile = AtomicReference<File?>(null)

    override suspend fun playClip(
        bytes: ByteArray,
        contentType: String?,
        onStart: () -> Unit,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        stop()
        if (bytes.isEmpty()) return@withContext Result.failure(IllegalArgumentException("empty_audio"))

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
            val cmd = buildPlaybackCommand(tempFile)
                ?: return@withContext Result.failure(IllegalStateException("audio_clip_player_unavailable"))
            val proc = ProcessBuilder(cmd).redirectErrorStream(true).start()
            activeProcess.set(proc)
            onStart()
            val exitCode = proc.waitFor()
            if (activeProcess.compareAndSet(proc, null)) {
                if (exitCode == 0) {
                    Result.success(Unit)
                } else {
                    Result.failure(IllegalStateException("audio_clip_exit_$exitCode"))
                }
            } else {
                // Stopped externally via stop()
                Result.success(Unit)
            }
        } catch (cancel: CancellationException) {
            stop()
            throw cancel
        } catch (t: Throwable) {
            activeProcess.set(null)
            Result.failure(t)
        } finally {
            if (activeTempFile.compareAndSet(tempFile, null)) {
                runCatching { tempFile.delete() }
            } else {
                runCatching { tempFile.delete() }
            }
        }
    }

    override fun stop() {
        activeProcess.getAndSet(null)?.let { proc ->
            runCatching { proc.destroyForcibly() }
        }
        activeClip.getAndSet(null)?.let { clip ->
            runCatching {
                clip.stop()
                clip.close()
            }
        }
        activeTempFile.getAndSet(null)?.let { file ->
            runCatching { file.delete() }
        }
    }

    override fun release() {
        stop()
        runCatching {
            tempDir.listFiles()?.forEach { it.delete() }
        }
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
}
