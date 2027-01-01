package io.github.marckuku.listentime.core.speech

actual object GlossaryCorrector {
    actual fun apply(text: String, entries: List<GlossaryEntry>): String {
        if (text.isEmpty() || entries.isEmpty()) return text
        var result = text
        val pairs = entries
            .flatMap { entry -> entry.aliases.map { alias -> alias.trim() to entry.term.trim() } }
            .filter { (wrong, right) -> wrong.isNotEmpty() && right.isNotEmpty() && wrong != right }
            .sortedByDescending { it.first.length }
        for ((wrong, right) in pairs) {
            result = result.replace(wrong, right)
        }
        return PronounCorrector.apply(result, entries)
    }

    actual fun applyToCues(cues: List<TranscriptCue>, entries: List<GlossaryEntry>): List<TranscriptCue> {
        if (cues.isEmpty() || entries.isEmpty()) return cues
        return cues.map { cue ->
            val updated = apply(cue.text, entries)
            if (updated == cue.text) cue else cue.copy(text = updated)
        }
    }
}
