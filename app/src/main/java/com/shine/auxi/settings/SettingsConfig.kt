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
    val HorizontalPagerEnabled: Boolean = false,
    val DisablePagerBackGesture: Boolean = false,
    val HomeButtonRefreshEnabled: Boolean = true,
    val pullToRefreshEnabled: Boolean = true,
    val auxiTheme: String = "RubyDung",
    val reduceMotion: Boolean = false,
    val soundEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val submissionInteractionMode: SubmissionInteractionMode = SubmissionInteractionMode.BOTH,
    val longPressPagerLockEnabled: Boolean = true,
    val autoUnlockPagerOnSubmit: Boolean = true,
    val autoLockPager: Boolean = true,
    val demoModeEnabled: Boolean = false,
    val averageToggleFormatInstead: Boolean = false,
    val onboardingEveryRestart: Boolean = false,
    val disableLogin: Boolean = true,
    val hasCompletedOnboarding: Boolean = false
)
val LocalReduceMotion = staticCompositionLocalOf { false }
val LocalSoundEnabled = staticCompositionLocalOf { true }
val LocalVibrationEnabled = staticCompositionLocalOf { true }
val LocalAverageToggleFormatInstead = staticCompositionLocalOf { false }
enum class DarkModeSetting {
    SYSTEM,
    LIGHT,
    DARK
}
enum class SubmissionInteractionMode {
    DOUBLE_TAP,
    SUBMIT_BUTTON,
    BOTH
}
private val Context.settingsDataStore by preferencesDataStore("auxiliary_settings")
private val Context.onboardingDataStore by preferencesDataStore("auxiliary_onboarding")
private val DARK_MODE = stringPreferencesKey("dark_mode")
private val AUXI_THEME = stringPreferencesKey("auxi_theme")
private val REDUCE_MOTION = booleanPreferencesKey("reduce_motion")
private val USE_SYSTEM_FONT = booleanPreferencesKey("use_system_font")
private val HORIZONTAL_PAGER_ENABLED = booleanPreferencesKey("horizontal_pager_enabled")
private val DISABLE_PAGER_BACK_GESTURE = booleanPreferencesKey("disable_pager_back_gesture")
private val HOME_BUTTON_REFRESH_ENABLED = booleanPreferencesKey("home_button_refresh_enabled")
private val PULL_TO_REFRESH_ENABLED = booleanPreferencesKey("pull_to_refresh_enabled")
private val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
private val VIBRATION_ENABLED = booleanPreferencesKey("vibration_enabled")
private val DOUBLE_TAP_TO_CONFIRM_ENABLED = booleanPreferencesKey("double_tap_to_confirm_enabled")
private val SUBMISSION_INTERACTION_MODE = stringPreferencesKey("submission_interaction_mode")
private val LONG_PRESS_PAGER_LOCK_ENABLED = booleanPreferencesKey("long_press_pager_lock_enabled")
private val AUTO_UNLOCK_PAGER_ON_SUBMIT = booleanPreferencesKey("auto_unlock_pager_on_submit")
private val AUTO_LOCK_PAGER = booleanPreferencesKey("auto_lock_pager")
private val DEMO_MODE_ENABLED = booleanPreferencesKey("demo_mode_enabled")
private val AVERAGE_TOGGLE_FORMAT_INSTEAD = booleanPreferencesKey("average_toggle_format_instead")
private val ONBOARDING_EVERY_RESTART = booleanPreferencesKey("onboarding_every_restart")
private val DISABLE_LOGIN = booleanPreferencesKey("disable_login")
private val HAS_COMPLETED_ONBOARDING = booleanPreferencesKey("has_completed_onboarding")
class SettingsConfig(
    context: Context,
    private val scope: CoroutineScope
) {
    private val appContext = context.applicationContext
    private val _current = MutableStateFlow(SettingsValues())
    val current: StateFlow<SettingsValues> = _current.asStateFlow()
    private val _isLoaded = MutableStateFlow(false)
    val isLoaded: StateFlow<Boolean> = _isLoaded.asStateFlow()
    @Volatile
    private var darkModeWasUpdated = false
    @Volatile
    private var reduceMotionWasUpdated = false
    @Volatile
    private var useSystemFontWasUpdated = false
    @Volatile
    private var horizontalPagerWasUpdated = false
    @Volatile
    private var disablePagerBackGestureWasUpdated = false
    @Volatile
    private var homeButtonRefreshWasUpdated = false
    @Volatile
    private var pullToRefreshWasUpdated = false
    @Volatile
    private var soundWasUpdated = false
    @Volatile
    private var vibrationWasUpdated = false
    @Volatile
    private var submissionInteractionModeWasUpdated = false
    @Volatile
    private var longPressPagerLockWasUpdated = false
    @Volatile
    private var autoUnlockPagerOnSubmitWasUpdated = false
    @Volatile
    private var autoLockPagerWasUpdated = false
    @Volatile
    private var demoModeWasUpdated = false
    @Volatile
    private var averageToggleFormatInsteadWasUpdated = false
    @Volatile
    private var onboardingCompletionWasUpdated = false
    @Volatile
    private var disableLoginWasUpdated = false
    init {
        scope.launch {
            val savedSettings = runCatching {
                appContext.settingsDataStore.data.first()
            }.getOrNull()
            val savedOnboarding = runCatching {
                appContext.onboardingDataStore.data.first()
            }.getOrNull()
            if (savedSettings != null) {
                val current = _current.value
                _current.value = current.copy(
                    darkMode = if (darkModeWasUpdated) current.darkMode else {
                        runCatching {
                            DarkModeSetting.valueOf(
                                savedSettings[DARK_MODE] ?: DarkModeSetting.SYSTEM.name
                            )
                        }.getOrDefault(DarkModeSetting.SYSTEM)
                    },
                    auxiTheme = savedSettings[AUXI_THEME] ?: current.auxiTheme,
                    useSystemFont = if (useSystemFontWasUpdated) current.useSystemFont
                    else savedSettings[USE_SYSTEM_FONT] ?: false,
                    HorizontalPagerEnabled = if (horizontalPagerWasUpdated) {
                        current.HorizontalPagerEnabled
                    } else savedSettings[HORIZONTAL_PAGER_ENABLED] ?: false,
                    DisablePagerBackGesture = if (disablePagerBackGestureWasUpdated) {
                        current.DisablePagerBackGesture
                    } else savedSettings[DISABLE_PAGER_BACK_GESTURE] ?: false,
                    HomeButtonRefreshEnabled = if (homeButtonRefreshWasUpdated) {
                        current.HomeButtonRefreshEnabled
                    } else savedSettings[HOME_BUTTON_REFRESH_ENABLED] ?: true,
                    pullToRefreshEnabled = if (pullToRefreshWasUpdated) {
                        current.pullToRefreshEnabled
                    } else savedSettings[PULL_TO_REFRESH_ENABLED] ?: true,
                    reduceMotion = if (reduceMotionWasUpdated) current.reduceMotion
                    else savedSettings[REDUCE_MOTION] ?: false,
                    soundEnabled = if (soundWasUpdated) current.soundEnabled
                    else savedSettings[SOUND_ENABLED] ?: true,
                    vibrationEnabled = if (vibrationWasUpdated) current.vibrationEnabled
                    else savedSettings[VIBRATION_ENABLED] ?: true,
                    submissionInteractionMode = if (submissionInteractionModeWasUpdated) {
                        current.submissionInteractionMode
                    } else {
                        savedSettings[SUBMISSION_INTERACTION_MODE]?.let { SavedMode ->
                            runCatching {
                                SubmissionInteractionMode.valueOf(SavedMode)
                            }.getOrNull()
                        } ?: savedSettings[DOUBLE_TAP_TO_CONFIRM_ENABLED]?.let { LegacyDoubleTapEnabled ->
                            if (LegacyDoubleTapEnabled) {
                                SubmissionInteractionMode.DOUBLE_TAP
                            } else {
                                SubmissionInteractionMode.SUBMIT_BUTTON
                            }
                        } ?: SubmissionInteractionMode.BOTH
                    },
                    longPressPagerLockEnabled = if (longPressPagerLockWasUpdated) {
                        current.longPressPagerLockEnabled
                    } else savedSettings[LONG_PRESS_PAGER_LOCK_ENABLED] ?: true,
                    autoUnlockPagerOnSubmit = if (autoUnlockPagerOnSubmitWasUpdated) {
                        current.autoUnlockPagerOnSubmit
                    } else savedSettings[AUTO_UNLOCK_PAGER_ON_SUBMIT] ?: true,
                    autoLockPager = if (autoLockPagerWasUpdated) current.autoLockPager
                    else savedSettings[AUTO_LOCK_PAGER] ?: true,
                    demoModeEnabled = if (demoModeWasUpdated) current.demoModeEnabled
                    else savedSettings[DEMO_MODE_ENABLED] ?: false,
                    averageToggleFormatInstead = if (averageToggleFormatInsteadWasUpdated) {
                        current.averageToggleFormatInstead
                    } else savedSettings[AVERAGE_TOGGLE_FORMAT_INSTEAD] ?: false,
                    onboardingEveryRestart = savedSettings[ONBOARDING_EVERY_RESTART] ?: false,
                    disableLogin = if (disableLoginWasUpdated) current.disableLogin
                    else savedSettings[DISABLE_LOGIN] ?: true,
                    // Keep first-run completion out of the backed-up settings file so a
                    // reinstall or device restore always presents onboarding again.
                    hasCompletedOnboarding = if (onboardingCompletionWasUpdated) {
                        current.hasCompletedOnboarding
                    } else {
                        savedOnboarding?.get(HAS_COMPLETED_ONBOARDING) ?: false
                    }
                )
            }
            _isLoaded.value = true
        }
    }
    suspend fun awaitLoaded() {
        isLoaded.first { it }
    }
    fun update(transform: (SettingsValues) -> SettingsValues) {
        val updated = transform(_current.value)
        if (updated.darkMode != _current.value.darkMode) {
            darkModeWasUpdated = true
        }
        if (updated.useSystemFont != _current.value.useSystemFont) {
            useSystemFontWasUpdated = true
        }
        if (updated.HorizontalPagerEnabled != _current.value.HorizontalPagerEnabled) {
            horizontalPagerWasUpdated = true
        }
        if (updated.DisablePagerBackGesture != _current.value.DisablePagerBackGesture) {
            disablePagerBackGestureWasUpdated = true
        }
        if (updated.HomeButtonRefreshEnabled != _current.value.HomeButtonRefreshEnabled) {
            homeButtonRefreshWasUpdated = true
        }
        if (updated.pullToRefreshEnabled != _current.value.pullToRefreshEnabled) {
            pullToRefreshWasUpdated = true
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
        if (updated.submissionInteractionMode != _current.value.submissionInteractionMode) {
            submissionInteractionModeWasUpdated = true
        }
        if (updated.longPressPagerLockEnabled != _current.value.longPressPagerLockEnabled) {
            longPressPagerLockWasUpdated = true
        }
        if (updated.autoUnlockPagerOnSubmit != _current.value.autoUnlockPagerOnSubmit) {
            autoUnlockPagerOnSubmitWasUpdated = true
        }
        if (updated.autoLockPager != _current.value.autoLockPager) autoLockPagerWasUpdated = true
        if (updated.demoModeEnabled != _current.value.demoModeEnabled) {
            demoModeWasUpdated = true
        }
        if (updated.averageToggleFormatInstead != _current.value.averageToggleFormatInstead) {
            averageToggleFormatInsteadWasUpdated = true
        }
        if (updated.hasCompletedOnboarding != _current.value.hasCompletedOnboarding) {
            onboardingCompletionWasUpdated = true
        }
        if (updated.disableLogin != _current.value.disableLogin) {
            disableLoginWasUpdated = true
        }
        _current.value = updated
        scope.launch {
            runCatching {
                appContext.settingsDataStore.edit { preferences ->
                    preferences[DARK_MODE] = updated.darkMode.name
                    preferences[AUXI_THEME] = updated.auxiTheme
                    preferences[USE_SYSTEM_FONT] = updated.useSystemFont
                    preferences[HORIZONTAL_PAGER_ENABLED] = updated.HorizontalPagerEnabled
                    preferences[DISABLE_PAGER_BACK_GESTURE] = updated.DisablePagerBackGesture
                    preferences[HOME_BUTTON_REFRESH_ENABLED] = updated.HomeButtonRefreshEnabled
                    preferences[PULL_TO_REFRESH_ENABLED] = updated.pullToRefreshEnabled
                    preferences[REDUCE_MOTION] = updated.reduceMotion
                    preferences[SOUND_ENABLED] = updated.soundEnabled
                    preferences[VIBRATION_ENABLED] = updated.vibrationEnabled
                    preferences[SUBMISSION_INTERACTION_MODE] =
                        updated.submissionInteractionMode.name
                    preferences[LONG_PRESS_PAGER_LOCK_ENABLED] = updated.longPressPagerLockEnabled
                    preferences[AUTO_UNLOCK_PAGER_ON_SUBMIT] = updated.autoUnlockPagerOnSubmit
                    preferences[AUTO_LOCK_PAGER] = updated.autoLockPager
                    preferences[DEMO_MODE_ENABLED] = updated.demoModeEnabled
                    preferences[AVERAGE_TOGGLE_FORMAT_INSTEAD] = updated.averageToggleFormatInstead
                    preferences[ONBOARDING_EVERY_RESTART] = updated.onboardingEveryRestart
                    preferences[DISABLE_LOGIN] = updated.disableLogin
                    preferences.remove(HAS_COMPLETED_ONBOARDING)
                }
            }
            if (onboardingCompletionWasUpdated) {
                runCatching {
                    appContext.onboardingDataStore.edit { preferences ->
                        preferences[HAS_COMPLETED_ONBOARDING] = updated.hasCompletedOnboarding
                    }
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
