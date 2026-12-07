package com.example.omr

import android.app.Application
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val TAG = "OmrScannerViewModel"

sealed interface ScanUiState {
    data object Idle : ScanUiState
    data object Scanning : ScanUiState
    data object Scanned : ScanUiState
    data class Error(val message: String) : ScanUiState
}

data class OmrUiState(
    val selectedImageUri: Uri? = null,
    val totalQuestions: Int = 50,
    val marksPerCorrect: Double = 1.0,
    val negativePerWrong: Double = 0.0,
    val answerKeyText: String = "",
    val parsedAnswerKey: Map<Int, AnswerChoice> = emptyMap(),
    val scannedAnswers: Map<Int, MarkedBubble> = emptyMap(),
    val sheetNotes: String = "",
    val detectedQuestionCount: Int = 0,
    val scanState: ScanUiState = ScanUiState.Idle,
    val gradeResult: OmrGradeResult? = null
)

class OmrScannerViewModel(application: Application) : AndroidViewModel(application) {

    private val preferences = OmrPreferencesRepository(application.applicationContext)
    private val visionRepo = OmrVisionRepository()

    private val _uiState = MutableStateFlow(OmrUiState())
    val uiState: StateFlow<OmrUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            preferences.settingsFlow.collect { saved ->
                _uiState.update { current ->
                    val parsed = AnswerKeyParser.parse(saved.answerKeyText, saved.totalQuestions)
                    val updated = current.copy(
                        answerKeyText = saved.answerKeyText,
                        totalQuestions = saved.totalQuestions,
                        negativePerWrong = saved.negativePerWrong,
                        parsedAnswerKey = parsed
                    )
                    recomputeGrade(updated)
                }
            }
        }
    }

    fun onImageSelected(uri: Uri) {
        _uiState.update { current ->
            current.copy(
                selectedImageUri = uri,
                scanState = ScanUiState.Idle,
                scannedAnswers = emptyMap(),
                sheetNotes = "",
                detectedQuestionCount = 0,
                gradeResult = null
            )
        }
    }

    fun clearSelectedImage() {
        _uiState.update { current ->
            current.copy(
                selectedImageUri = null,
                scanState = ScanUiState.Idle,
                scannedAnswers = emptyMap(),
                sheetNotes = "",
                detectedQuestionCount = 0,
                gradeResult = null
            )
        }
    }

    fun updateAnswerKeyText(newText: String) {
        _uiState.update { current ->
            val parsed = AnswerKeyParser.parse(newText, current.totalQuestions)
            val updated = current.copy(
                answerKeyText = newText,
                parsedAnswerKey = parsed
            )
            recomputeGrade(updated)
        }
        viewModelScope.launch {
            preferences.saveAnswerKeyText(newText)
        }
    }

    fun setAnswerKeyChoice(questionNumber: Int, choice: AnswerChoice?) {
        val currentState = _uiState.value
        val updatedMap = currentState.parsedAnswerKey.toMutableMap()
        if (choice == null) {
            updatedMap.remove(questionNumber)
        } else {
            updatedMap[questionNumber] = choice
        }
        val formattedText = AnswerKeyParser.formatCompactNumbered(updatedMap, currentState.totalQuestions)
        _uiState.update { current ->
            val updated = current.copy(
                answerKeyText = formattedText,
                parsedAnswerKey = updatedMap
            )
            recomputeGrade(updated)
        }
        viewModelScope.launch {
            preferences.saveAnswerKeyText(formattedText)
        }
    }

    fun clearAnswerKey() {
        updateAnswerKeyText("")
    }

    fun setTotalQuestions(count: Int) {
        val clamped = count.coerceIn(5, 100)
        _uiState.update { current ->
            val parsed = AnswerKeyParser.parse(current.answerKeyText, clamped)
            val updated = current.copy(
                totalQuestions = clamped,
                parsedAnswerKey = parsed
            )
            recomputeGrade(updated)
        }
        viewModelScope.launch {
            preferences.saveTotalQuestions(clamped)
        }
    }

    fun setNegativePerWrong(penalty: Double) {
        val normalized = penalty.coerceAtLeast(0.0)
        _uiState.update { current ->
            val updated = current.copy(negativePerWrong = normalized)
            recomputeGrade(updated)
        }
        viewModelScope.launch {
            preferences.saveNegativePerWrong(normalized)
        }
    }

    fun overrideScannedBubble(questionNumber: Int, marked: MarkedBubble) {
        _uiState.update { current ->
            val updatedScanned = current.scannedAnswers.toMutableMap().apply {
                put(questionNumber, marked)
            }
            val updated = current.copy(scannedAnswers = updatedScanned)
            recomputeGrade(updated)
        }
    }

    fun scanOmrSheet() {
        val state = _uiState.value
        val imageUri = state.selectedImageUri
        if (imageUri == null) {
            _uiState.update {
                it.copy(scanState = ScanUiState.Error("Please capture or select an OMR sheet photo first."))
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(scanState = ScanUiState.Scanning) }
            try {
                val bitmap = OmrImageLoader.loadOrientedBitmap(getApplication(), imageUri)
                val output = try {
                    visionRepo.scanOmrSheet(bitmap, state.totalQuestions)
                } finally {
                    bitmap.recycle()
                }

                _uiState.update { current ->
                    val updated = current.copy(
                        scannedAnswers = output.answers,
                        sheetNotes = output.sheetNotes,
                        detectedQuestionCount = output.detectedQuestionCount,
                        scanState = ScanUiState.Scanned
                    )
                    recomputeGrade(updated)
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "OMR scan timed out after fallback attempt", e)
                _uiState.update {
                    it.copy(
                        scanState = ScanUiState.Error(
                            "OMR scan timed out. Please ensure good lighting and try again."
                        )
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "OMR scan failed", e)
                _uiState.update {
                    it.copy(
                        scanState = ScanUiState.Error(
                            e.localizedMessage ?: "Failed to scan OMR sheet photo."
                        )
                    )
                }
            }
        }
    }

    private fun recomputeGrade(state: OmrUiState): OmrUiState {
        if (state.scanState !is ScanUiState.Scanned && state.scannedAnswers.isEmpty()) {
            return state.copy(gradeResult = null)
        }
        val result = OmrGrader.grade(
            scannedAnswers = state.scannedAnswers,
            answerKey = state.parsedAnswerKey,
            config = GradingConfig(
                totalQuestions = state.totalQuestions,
                marksPerCorrect = state.marksPerCorrect,
                negativePerWrong = state.negativePerWrong
            )
        )
        return state.copy(gradeResult = result)
    }
}
