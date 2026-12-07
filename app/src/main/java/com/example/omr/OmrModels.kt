package com.example.omr

import kotlin.math.abs

enum class AnswerChoice(val label: String) {
    A("A"),
    B("B"),
    C("C"),
    D("D");

    companion object {
        fun fromChar(ch: Char): AnswerChoice? = when (ch.uppercaseChar()) {
            'A' -> A
            'B' -> B
            'C' -> C
            'D' -> D
            else -> null
        }
    }
}

enum class MarkedBubble(val label: String) {
    A("A"),
    B("B"),
    C("C"),
    D("D"),
    NONE("LEFT"),
    MULTIPLE("MULTI");

    fun toAnswerChoice(): AnswerChoice? = when (this) {
        A -> AnswerChoice.A
        B -> AnswerChoice.B
        C -> AnswerChoice.C
        D -> AnswerChoice.D
        NONE, MULTIPLE -> null
    }

    companion object {
        fun fromToken(token: String): MarkedBubble = when (token.trim().uppercase()) {
            "A" -> A
            "B" -> B
            "C" -> C
            "D" -> D
            "MULTIPLE", "MULTI" -> MULTIPLE
            else -> NONE
        }
    }
}

data class ScannedQuestion(
    val number: Int,
    val marked: MarkedBubble
)

enum class QuestionResultStatus {
    CORRECT,
    WRONG,
    LEFT,
    NO_KEY
}

data class GradedQuestion(
    val number: Int,
    val marked: MarkedBubble,
    val correctAnswer: AnswerChoice?,
    val status: QuestionResultStatus
)

data class GradingConfig(
    val totalQuestions: Int = 50,
    val marksPerCorrect: Double = 1.0,
    val negativePerWrong: Double = 0.0
)

data class OmrGradeResult(
    val totalQuestions: Int,
    val keyedQuestionsCount: Int,
    val correctCount: Int,
    val wrongCount: Int,
    val leftCount: Int,
    val marksObtained: Double,
    val maxMarks: Double,
    val wrongQuestionNumbers: List<Int>,
    val leftQuestionNumbers: List<Int>,
    val items: List<GradedQuestion>
) {
    fun formatMarksValue(value: Double): String {
        val rounded = kotlin.math.round(value * 100.0) / 100.0
        return if (abs(rounded - rounded.toInt()) < 0.001) {
            rounded.toInt().toString()
        } else {
            rounded.toString()
        }
    }

    fun formatSummaryText(): String {
        val wrongText = if (wrongQuestionNumbers.isEmpty()) {
            "None"
        } else {
            wrongQuestionNumbers.joinToString(", ")
        }
        return buildString {
            appendLine("Total Questions: $totalQuestions")
            appendLine("Correct: $correctCount")
            appendLine("Wrong: $wrongCount")
            appendLine("Left: $leftCount")
            appendLine("Marks: ${formatMarksValue(marksObtained)} / ${formatMarksValue(maxMarks)}")
            append("Galat Questions: $wrongText")
        }
    }
}

object OmrGrader {
    fun grade(
        scannedAnswers: Map<Int, MarkedBubble>,
        answerKey: Map<Int, AnswerChoice>,
        config: GradingConfig
    ): OmrGradeResult {
        var correctCount = 0
        var wrongCount = 0
        var leftCount = 0
        val wrongQuestions = mutableListOf<Int>()
        val leftQuestions = mutableListOf<Int>()
        val items = ArrayList<GradedQuestion>(config.totalQuestions)

        for (q in 1..config.totalQuestions) {
            val marked = scannedAnswers[q] ?: MarkedBubble.NONE
            val key = answerKey[q]

            val status = when {
                key == null -> QuestionResultStatus.NO_KEY
                marked == MarkedBubble.NONE -> {
                    leftCount++
                    leftQuestions.add(q)
                    QuestionResultStatus.LEFT
                }
                marked.toAnswerChoice() == key -> {
                    correctCount++
                    QuestionResultStatus.CORRECT
                }
                else -> {
                    wrongCount++
                    wrongQuestions.add(q)
                    QuestionResultStatus.WRONG
                }
            }
            items.add(
                GradedQuestion(
                    number = q,
                    marked = marked,
                    correctAnswer = key,
                    status = status
                )
            )
        }

        val marksObtained = (correctCount * config.marksPerCorrect) - (wrongCount * config.negativePerWrong)
        val maxMarks = config.totalQuestions * config.marksPerCorrect

        return OmrGradeResult(
            totalQuestions = config.totalQuestions,
            keyedQuestionsCount = (1..config.totalQuestions).count { answerKey.containsKey(it) },
            correctCount = correctCount,
            wrongCount = wrongCount,
            leftCount = leftCount,
            marksObtained = marksObtained,
            maxMarks = maxMarks,
            wrongQuestionNumbers = wrongQuestions,
            leftQuestionNumbers = leftQuestions,
            items = items
        )
    }
}
