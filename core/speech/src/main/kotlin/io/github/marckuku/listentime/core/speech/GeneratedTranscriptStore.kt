package io.github.marckuku.listentime.core.speech

import android.content.Context
import java.io.File
import kotlinx.serialization.json.Json

/** Local cache of generated episode transcripts, one JSON file per track. */
class GeneratedTranscriptStore(private val directory: File) {
    constructor(context: Context) : this(File(context.applicationContext.filesDir, "speech/transcripts"))

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val lock = Any()

    fun read(trackId: String): GeneratedTranscript? = synchronized(lock) {
        val file = fileFor(trackId)
        if (!file.exists()) return null
        runCatching { json.decodeFromString<GeneratedTranscript>(file.readText()) }.getOrNull()
    }

    fun save(transcript: GeneratedTranscript) = synchronized(lock) {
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
        }
    }

    fun delete(trackId: String) = synchronized(lock) {
        fileFor(trackId).delete()
    }

    fun usedBytes(): Long = synchronized(lock) {
        directory.listFiles()?.sumOf { if (it.isFile) it.length() else 0L } ?: 0L
    }

    fun count(): Int = synchronized(lock) {
        directory.listFiles()?.count { it.isFile && it.name.endsWith(".json") } ?: 0
    }

    fun clearAll() = synchronized(lock) {
        directory.listFiles()?.forEach { it.delete() }
    }

    private fun fileFor(trackId: String): File {
        val safe = trackId.replace(Regex("[^A-Za-z0-9_-]"), "_").ifBlank { "unknown" }
        return File(directory, "$safe.json")
    }
}
