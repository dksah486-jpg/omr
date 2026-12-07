package com.example.omr

object AnswerKeyParser {
    private val numberedPairRegex = Regex("""(\d{1,3})\s*[:.\-)=\s]\s*([A-Da-d])""")
    private val sequentialTokenRegex = Regex("""\b([A-Da-d])\b""")

    /**
     * Parses user-entered answer keys supporting multiple common formats:
     * 1) Numbered pairs: "1:A, 2:B, 3:C" or "1. A  2. B" or "1-C\n2-D"
     * 2) Space/comma separated letters: "A B C D A ..."
     * 3) Compact letter string: "ABCDABCD..."
     */
    fun parse(rawInput: String, maxQuestions: Int): Map<Int, AnswerChoice> {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) return emptyMap()

        val numberedMatches = numberedPairRegex.findAll(trimmed).toList()
        if (numberedMatches.isNotEmpty() && trimmed.any { it.isDigit() }) {
            val result = linkedMapOf<Int, AnswerChoice>()
            for (match in numberedMatches) {
                val number = match.groupValues[1].toIntOrNull() ?: continue
                val choice = match.groupValues[2].firstOrNull()?.let(AnswerChoice::fromChar) ?: continue
                if (number in 1..maxQuestions) {
                    result[number] = choice
                }
            }
            if (result.isNotEmpty()) return result
        }

        val tokenMatches = sequentialTokenRegex.findAll(trimmed).toList()
        if (tokenMatches.size > 1) {
            val result = linkedMapOf<Int, AnswerChoice>()
            tokenMatches.take(maxQuestions).forEachIndexed { index, match ->
                val choice = match.groupValues[1].firstOrNull()?.let(AnswerChoice::fromChar)
                if (choice != null) {
                    result[index + 1] = choice
                }
            }
            if (result.isNotEmpty()) return result
        }

        val compactLetters = trimmed.filter { it.uppercaseChar() in 'A'..'D' }
        val result = linkedMapOf<Int, AnswerChoice>()
        compactLetters.take(maxQuestions).forEachIndexed { index, ch ->
            AnswerChoice.fromChar(ch)?.let { result[index + 1] = it }
        }
        return result
    }

    fun formatCompactNumbered(keyMap: Map<Int, AnswerChoice>, totalQuestions: Int): String {
        return (1..totalQuestions)
            .mapNotNull { q -> keyMap[q]?.let { "$q:${it.label}" } }
            .joinToString(", ")
    }
}
