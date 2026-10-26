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
import androidx.datastore.preferences.core.stringPreferencesKey
import com.shine.auxi.remote.PendingAssessmentReward
import kotlinx.serialization.encodeToString
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
data class SettingsValues(
    val darkMode: DarkModeSetting = DarkModeSetting.SYSTEM,
    val materialYou: Boolean = true,
    val auxiTheme: String = "MaterialDesign",
    val reduceMotion: Boolean = false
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
    private val PENDING_ASSESSMENT_REWARDS = stringPreferencesKey("pending_assessment_rewards")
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
    suspend fun savePendingAssessmentReward(
        context: Context,
        reward: PendingAssessmentReward
    ) {
        context.scoreDataStore.edit { preferences ->
            val current = Json.decodeFromString<List<PendingAssessmentReward>>(
                preferences[PENDING_ASSESSMENT_REWARDS] ?: "[]"
            )
            val updated = if (current.any {
                    it.userId == reward.userId && it.eventId == reward.eventId
                }) {
                current
            } else {
                current + reward
            }
            preferences[PENDING_ASSESSMENT_REWARDS] =
                Json.encodeToString(updated)
        }
    }
    fun observePendingAssessmentRewards(
        context: Context
    ): Flow<List<PendingAssessmentReward>> {
        return context.scoreDataStore.data.map { preferences ->
            Json.decodeFromString(
                preferences[PENDING_ASSESSMENT_REWARDS] ?: "[]"
            )
        }
    }
    suspend fun removePendingAssessmentReward(
        context: Context,
        eventId: String,
        userId: String
    ) {
        context.scoreDataStore.edit { preferences ->
            val current = Json.decodeFromString<List<PendingAssessmentReward>>(
                preferences[PENDING_ASSESSMENT_REWARDS] ?: "[]"
            )
            preferences[PENDING_ASSESSMENT_REWARDS] =
                Json.encodeToString(
                    current.filterNot {
                        it.eventId == eventId && it.userId == userId
                    }
                )
        }
    }
}
