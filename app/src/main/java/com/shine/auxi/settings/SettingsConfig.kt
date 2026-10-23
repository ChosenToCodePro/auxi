package com.shine.auxi.settings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
data class SettingsValues(
    val darkMode: DarkModeSetting = DarkModeSetting.SYSTEM,
    val materialYou: Boolean = true,
    val auxiTheme: String = "MaterialDesign"
)
enum class DarkModeSetting {
    SYSTEM,
    LIGHT,
    DARK
}
class SettingsConfig {
    private val _current = MutableStateFlow(SettingsValues())
    val current: StateFlow<SettingsValues> = _current.asStateFlow()
    fun update(transform: (SettingsValues) -> SettingsValues) {
        _current.value = transform(_current.value)
    }
}
private val Context.scoreDataStore by preferencesDataStore("auxiliary_score")
object ScoreStorage {
    private val LIFETIME_SCORE = floatPreferencesKey("lifetime_score")
    private val TOTAL_SCORE = floatPreferencesKey("total_score")
    fun observeScore(context: Context): Flow<Float> {
        return context.scoreDataStore.data.map { preferences ->
            preferences[TOTAL_SCORE] ?: 0f
        }
    }
    suspend fun saveScore(context: Context, score: Float) {
        context.scoreDataStore.edit { preferences ->
            preferences[TOTAL_SCORE] = score
        }
    }
    suspend fun addPoints(context: Context, amount: Float) {
        context.scoreDataStore.edit { preferences ->
            val currentScore = preferences[TOTAL_SCORE] ?: 0f
            preferences[TOTAL_SCORE] = currentScore + amount
        }
    }
    fun observeLifetimeScore(context: Context): Flow<Float> {
        return context.scoreDataStore.data.map { preferences ->
            preferences[LIFETIME_SCORE] ?: 0f
        }
    }
    suspend fun addLifetimePoints(context: Context, amount: Float) {
        context.scoreDataStore.edit { preferences ->
            val current = preferences[LIFETIME_SCORE] ?: 0f
            preferences[LIFETIME_SCORE] = current + amount
        }
    }
    suspend fun saveLifetimeScore(context: Context, score: Float) {
        context.scoreDataStore.edit { preferences ->
            preferences[LIFETIME_SCORE] = score
        }
    }
}
