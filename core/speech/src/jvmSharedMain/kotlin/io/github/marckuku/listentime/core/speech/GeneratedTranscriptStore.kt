package io.github.marckuku.listentime.core.speech

import java.io.File
import kotlinx.serialization.json.Json

/**
 * Local LRU-bounded cache of generated episode transcripts, one atomic JSON file per track.
 *
 * Kept separately from the audio media cache so text transcripts survive audio cache eviction, while capping total
 * storage at [MaxEpisodes] files / [MaxTotalBytes] (32 MiB) by evicting the least recently used tracks.
 */
class GeneratedTranscriptStore(
    private val directory: File,
    private val maxEpisodes: Int = MaxEpisodes,
    private val maxTotalBytes: Long = MaxTotalBytes,
) {

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val lock = Any()

    fun read(trackId: String): GeneratedTranscript? = synchronized(lock) {
        val file = fileFor(trackId)
        if (!file.exists()) return null
        val parsed = runCatching { json.decodeFromString<GeneratedTranscript>(file.readText()) }.getOrNull()
        if (parsed != null) {
            runCatching { file.setLastModified(System.currentTimeMillis()) }
        }
        parsed
    }

    fun save(transcript: GeneratedTranscript) {
        synchronized(lock) {
            runCatching {
                directory.mkdirs()
                val target = fileFor(transcript.trackId)
                val temp = File(directory, "${target.name}.tmp")
                val payload = json.encodeToString(GeneratedTranscript.serializer(), transcript)
                temp.writeText(payload)
                if (!temp.renameTo(target)) {
                    target.writeText(payload)
                    temp.delete()
                }
                evictLocked(keepFileName = target.name)
            }
        }
    }

    fun delete(trackId: String) = synchronized(lock) {
        fileFor(trackId).delete()
    }

    fun usedBytes(): Long = synchronized(lock) {
        directory.listFiles()?.sumOf { if (it.isFile && it.name.endsWith(".json")) it.length() else 0L } ?: 0L
    }

    fun count(): Int = synchronized(lock) {
        directory.listFiles()?.count { it.isFile && it.name.endsWith(".json") } ?: 0
    }

    fun clearAll() = synchronized(lock) {
        directory.listFiles()?.forEach { it.delete() }
    }

    private fun evictLocked(keepFileName: String) {
        val files = directory.listFiles()
            ?.filter { it.isFile && it.name.endsWith(".json") }
            ?: return
        var totalCount = files.size
        var totalBytes = files.sumOf { it.length() }
        if (totalCount <= maxEpisodes && totalBytes <= maxTotalBytes) return

        val oldestFirst = files
            .filter { it.name != keepFileName }
            .sortedBy { it.lastModified() }
        for (file in oldestFirst) {
            if (totalCount <= maxEpisodes && totalBytes <= maxTotalBytes) break
            val size = file.length()
            if (file.delete()) {
                totalCount -= 1
                totalBytes -= size
            }
        }
    }

    private fun fileFor(trackId: String): File {
        val safe = trackId.replace(Regex("[^A-Za-z0-9_-]"), "_").ifBlank { "unknown" }
        return File(directory, "$safe.json")
    }

    companion object {
        const val MaxEpisodes = 500
        const val MaxTotalBytes = 32L * 1024 * 1024
    }
}
