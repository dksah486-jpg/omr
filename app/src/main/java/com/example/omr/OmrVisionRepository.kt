package com.example.omr

import android.graphics.Bitmap
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "OmrVisionRepo"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

data class OmrScanOutput(
    val detectedQuestionCount: Int,
    val answers: Map<Int, MarkedBubble>,
    val sheetNotes: String
)

class OmrVisionRepository {

    private val omrResponseSchema = Schema.obj(
        properties = mapOf(
            "detectedQuestionCount" to Schema.integer(
                description = "Total number of question rows visible on the OMR sheet"
            ),
            "sheetNotes" to Schema.string(
                description = "Brief observation about photo clarity, lighting, or any double-marked/faint bubbles"
            ),
            "answers" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "q" to Schema.integer(description = "Question number starting from 1"),
                        "marked" to Schema.enumeration(
                            values = listOf("A", "B", "C", "D", "NONE", "MULTIPLE"),
                            description = "Filled bubble option A, B, C, or D; NONE if no bubble is filled; MULTIPLE if two or more bubbles are filled"
                        )
                    )
                ),
                description = "Ordered list of detected bubbles for every question on the sheet"
            )
        ),
        optionalProperties = listOf("sheetNotes")
    )

    private val systemPrompt = content {
        text(
            """
            You are a high-precision Optical Mark Recognition (OMR) exam sheet reader.
            Carefully examine the uploaded OMR sheet photo row by row and column by column.
            For each question number (1, 2, 3, ...), check the 4 bubbles (A, B, C, D) carefully:
            - Return "A", "B", "C", or "D" if that specific bubble is darkened/filled with pen or pencil.
            - Return "NONE" if all bubbles in that row are blank/unmarked.
            - Return "MULTIPLE" if two or more bubbles in the same question row are filled or crossed out and darkened.
            Never guess or skip sequential question numbers; inspect the exact dark shading inside each circle.
            """.trimIndent()
        )
    }

    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = omrResponseSchema
                maxOutputTokens = 8192
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = systemPrompt
        )

    private val primaryModel by lazy {
        createModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        createModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary OMR model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary OMR model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    suspend fun scanOmrSheet(bitmap: Bitmap, expectedQuestions: Int): OmrScanOutput {
        val prompt = content {
            image(bitmap)
            text(
                """
                Scan this OMR sheet photo carefully and read the filled bubbles (A, B, C, D) for questions 1 to $expectedQuestions.
                If the sheet has fewer or more visible numbered questions, include all visible question numbers accurately in ascending order.
                """.trimIndent()
            )
        }

        val jsonString = runWithFallback { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString()
        }

        if (jsonString.isBlank()) {
            throw IllegalStateException("OMR scanner returned an empty response. Please try a clearer photo.")
        }

        val root = JSONObject(jsonString)
        val detectedCount = root.optInt("detectedQuestionCount", expectedQuestions)
        val notes = root.optString("sheetNotes", "").trim()
        val answersArray = root.getJSONArray("answers")
        val answersMap = linkedMapOf<Int, MarkedBubble>()

        for (i in 0 until answersArray.length()) {
            val item = answersArray.getJSONObject(i)
            val qNum = item.optInt("q", i + 1)
            val markedToken = item.optString("marked", "NONE")
            if (qNum > 0) {
                answersMap[qNum] = MarkedBubble.fromToken(markedToken)
            }
        }

        return OmrScanOutput(
            detectedQuestionCount = detectedCount,
            answers = answersMap,
            sheetNotes = notes
        )
    }
}
