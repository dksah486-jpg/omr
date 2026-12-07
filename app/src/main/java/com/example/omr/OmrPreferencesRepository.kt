package com.example.omr

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.omrDataStore: DataStore<Preferences> by preferencesDataStore(name = "omr_prefs")

data class SavedOmrSettings(
    val answerKeyText: String = "",
    val totalQuestions: Int = 50,
    val negativePerWrong: Double = 0.0
)

class OmrPreferencesRepository(private val context: Context) {

    private object Keys {
        val ANSWER_KEY_TEXT = stringPreferencesKey("answer_key_text")
        val TOTAL_QUESTIONS = intPreferencesKey("total_questions")
        val NEGATIVE_PER_WRONG = doublePreferencesKey("negative_per_wrong")
    }

    val settingsFlow: Flow<SavedOmrSettings> = context.omrDataStore.data.map { prefs ->
        SavedOmrSettings(
            answerKeyText = prefs[Keys.ANSWER_KEY_TEXT] ?: "",
            totalQuestions = (prefs[Keys.TOTAL_QUESTIONS] ?: 50).coerceIn(5, 100),
            negativePerWrong = (prefs[Keys.NEGATIVE_PER_WRONG] ?: 0.0).coerceAtLeast(0.0)
        )
    }

    suspend fun saveAnswerKeyText(text: String) {
        context.omrDataStore.edit { prefs ->
            prefs[Keys.ANSWER_KEY_TEXT] = text
        }
    }

    suspend fun saveTotalQuestions(count: Int) {
        context.omrDataStore.edit { prefs ->
            prefs[Keys.TOTAL_QUESTIONS] = count.coerceIn(5, 100)
        }
    }

    suspend fun saveNegativePerWrong(penalty: Double) {
        context.omrDataStore.edit { prefs ->
            prefs[Keys.NEGATIVE_PER_WRONG] = penalty.coerceAtLeast(0.0)
        }
    }
}
