package io.github.marckuku.listentime.core.speech

/** Cross-platform glossary corrector (Pinyin phonetic matching on Android/Desktop JVM; explicit aliases + pronouns on iOS). */
expect object GlossaryCorrector {
    fun apply(text: String, entries: List<GlossaryEntry>): String
    fun applyToCues(cues: List<TranscriptCue>, entries: List<GlossaryEntry>): List<TranscriptCue>
}
