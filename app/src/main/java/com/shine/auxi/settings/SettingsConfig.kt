package com.shine.auxi.settings
import android.content.Context
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.shine.auxi.remote.PendingAssessmentReward
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json

data class SettingsValues(
    val darkMode: DarkModeSetting = DarkModeSetting.SYSTEM,
    val materialYou: Boolean = true,
    val useSystemFont: Boolean = false,
    val auxiTheme: String = "MaterialDesign",
    val reduceMotion: Boolean = false,
    val soundEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val doubleTapToConfirmEnabled: Boolean = true
)
val LocalReduceMotion = staticCompositionLocalOf { false }
val LocalSoundEnabled = staticCompositionLocalOf { true }
val LocalVibrationEnabled = staticCompositionLocalOf { true }
enum class DarkModeSetting {
    SYSTEM,
    LIGHT,
    DARK
}
private val Context.settingsDataStore by preferencesDataStore("auxiliary_settings")
private val REDUCE_MOTION = booleanPreferencesKey("reduce_motion")
private val USE_SYSTEM_FONT = booleanPreferencesKey("use_system_font")
private val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
private val VIBRATION_ENABLED = booleanPreferencesKey("vibration_enabled")
private val DOUBLE_TAP_TO_CONFIRM_ENABLED = booleanPreferencesKey("double_tap_to_confirm_enabled")

class SettingsConfig(
    context: Context,
    private val scope: CoroutineScope
) {
    private val appContext = context.applicationContext
    private val _current = MutableStateFlow(SettingsValues())
    val current: StateFlow<SettingsValues> = _current.asStateFlow()

    @Volatile
    private var reduceMotionWasUpdated = false
    @Volatile
    private var useSystemFontWasUpdated = false
    @Volatile
    private var soundWasUpdated = false
    @Volatile
    private var vibrationWasUpdated = false
    @Volatile
    private var doubleTapToConfirmWasUpdated = false

    init {
        scope.launch {
            val savedSettings = runCatching {
                appContext.settingsDataStore.data.first()
            }.getOrNull()
            if (savedSettings != null) {
                val current = _current.value
                _current.value = current.copy(
                    useSystemFont = if (useSystemFontWasUpdated) current.useSystemFont
                    else savedSettings[USE_SYSTEM_FONT] ?: false,
                    reduceMotion = if (reduceMotionWasUpdated) current.reduceMotion
                    else savedSettings[REDUCE_MOTION] ?: false,
                    soundEnabled = if (soundWasUpdated) current.soundEnabled
                    else savedSettings[SOUND_ENABLED] ?: true,
                    vibrationEnabled = if (vibrationWasUpdated) current.vibrationEnabled
                    else savedSettings[VIBRATION_ENABLED] ?: true,
                    doubleTapToConfirmEnabled = if (doubleTapToConfirmWasUpdated) {
                        current.doubleTapToConfirmEnabled
                    } else savedSettings[DOUBLE_TAP_TO_CONFIRM_ENABLED] ?: true
                )
            }
        }
    }

    fun update(transform: (SettingsValues) -> SettingsValues) {
        val updated = transform(_current.value)
        if (updated.useSystemFont != _current.value.useSystemFont) {
            useSystemFontWasUpdated = true
        }
        if (updated.reduceMotion != _current.value.reduceMotion) {
            reduceMotionWasUpdated = true
        }
        if (updated.soundEnabled != _current.value.soundEnabled) {
            soundWasUpdated = true
        }
        if (updated.vibrationEnabled != _current.value.vibrationEnabled) {
            vibrationWasUpdated = true
        }
        if (updated.doubleTapToConfirmEnabled != _current.value.doubleTapToConfirmEnabled) {
            doubleTapToConfirmWasUpdated = true
        }
        _current.value = updated
        scope.launch {
            runCatching {
                appContext.settingsDataStore.edit { preferences ->
                    preferences[USE_SYSTEM_FONT] = updated.useSystemFont
                    preferences[REDUCE_MOTION] = updated.reduceMotion
                    preferences[SOUND_ENABLED] = updated.soundEnabled
                    preferences[VIBRATION_ENABLED] = updated.vibrationEnabled
                    preferences[DOUBLE_TAP_TO_CONFIRM_ENABLED] = updated.doubleTapToConfirmEnabled
                }
            }
        }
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
