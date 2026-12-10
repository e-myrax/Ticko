package com.example.domain.nlp

data class WakeWordResult(
    val matched: Boolean,
    val wakeWord: String? = null,
    val trailingCommand: String = ""
)

/**
 * Matches continuous hands-free wake words ("Hello" or "Ticko") at the beginning of a spoken phrase,
 * extracting any inline command (e.g. "Ticko, buy $25 of SOL" -> "buy $25 of SOL")
 * or recognizing a standalone wake cue ("Hello" / "Ticko") to open command capture.
 */
object WakeWordMatcher {

    private val leadingWakeRegex = Regex(
        pattern = """^\s*(?:(?:hey|ok|okay|yo|hi)\s+)?(ticko|tiko|tico|hello)\b[,:;.!?\-\s]*(.*)$""",
        option = RegexOption.IGNORE_CASE
    )

    fun match(transcript: String): WakeWordResult {
        val trimmed = transcript.trim()
        if (trimmed.isBlank()) return WakeWordResult(matched = false)

        val match = leadingWakeRegex.find(trimmed) ?: return WakeWordResult(matched = false)
        val rawWord = match.groupValues[1].lowercase()
        val normalizedWord = if (rawWord == "hello") "Hello" else "Ticko"
        val trailing = match.groupValues[2].trim()
        return WakeWordResult(
            matched = true,
            wakeWord = normalizedWord,
            trailingCommand = trailing
        )
    }
}
