package com.example.omr

import org.junit.Assert.assertEquals
import org.junit.Test

class OmrGraderTest {

    @Test
    fun parseNumberedAndCompactAnswerKeys() {
        val numbered = AnswerKeyParser.parse("1:A, 2:B, 3. C\n4-D", maxQuestions = 50)
        assertEquals(4, numbered.size)
        assertEquals(AnswerChoice.A, numbered[1])
        assertEquals(AnswerChoice.B, numbered[2])
        assertEquals(AnswerChoice.C, numbered[3])
        assertEquals(AnswerChoice.D, numbered[4])

        val compact = AnswerKeyParser.parse("ABCDABCD", maxQuestions = 50)
        assertEquals(8, compact.size)
        assertEquals(AnswerChoice.D, compact[8])
    }

    @Test
    fun gradeFiftyQuestionsProducesExpectedFormat() {
        val key ttyl = (1..50).associateWith { AnswerChoice.A }
        val scanned = mutableMapOf<Int, MarkedBubble>()
        for (q in 1..50) {
            scanned[q] = when (q) {
                1, 5, 12 -> MarkedBubble.B
                50 -> MarkedBubble.NONE
                else -> MarkedBubble.A
            }
        }

        val result = OmrGrader.grade(
            scannedAnswers = scanned,
            answerKey = key,
            config = GradingConfig(totalQuestions = 50, marksPerCorrect = 1.0, negativePerWrong = 0.0)
        )

        assertEquals(50, result.totalQuestions)
        assertEquals(46, result.correctCount)
        assertEquals(3, result.wrongCount)
        assertEquals(1, result.leftCount)
        assertEquals(listOf(1, 5, 12), result.wrongQuestionNumbers)

        val summary = result.formatSummaryText()
        assertEquals(
            """
            Total Questions: 50
            Correct: 46
            Wrong: 3
            Left: 1
            Marks: 46 / 50
            Galat Questions: 1, 5, 12
            """.trimIndent(),
            summary
        )
    }
}
