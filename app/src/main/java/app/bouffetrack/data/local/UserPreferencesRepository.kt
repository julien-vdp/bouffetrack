package app.bouffetrack.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import app.bouffetrack.BuildConfig
import app.bouffetrack.domain.model.ActivityLevel
import app.bouffetrack.domain.model.DailyGoals
import app.bouffetrack.domain.model.FitnessGoal
import app.bouffetrack.domain.model.UserBodyProfile
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "bouffetrack_prefs")

enum class AppThemeMode(val storageKey: String, val labelFr: String) {
    DARK("dark", "Sombre"),
    LIGHT("light", "Clair"),
    SYSTEM("system", "Système");

    companion object {
        fun fromKey(key: String?): AppThemeMode =
            entries.firstOrNull { it.storageKey == key } ?: DARK
    }
}

data class UserSettings(
    val goals: DailyGoals = DailyGoals(),
    val bodyProfile: UserBodyProfile = UserBodyProfile(),
    val geminiApiKey: String = "",
    val geminiModel: String = DEFAULT_GEMINI_MODEL,
    val githubRepo: String = BuildConfig.DEFAULT_GITHUB_REPO,
    val syncNutritionToHealthConnect: Boolean = false,
    val coachFlirtyMode: Boolean = true,
    val themeMode: AppThemeMode = AppThemeMode.DARK,
    val unlockedCoachScenes: Set<String> = emptySet(),
    val bpReminderEnabled: Boolean = false,
    val coachEveningReminderEnabled: Boolean = false
) {
    companion object {
        const val DEFAULT_GEMINI_MODEL = "gemini-3.5-flash-lite"
    }
}

@Singleton
class UserPreferencesRepository @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private object Keys {
        val CALORIES = intPreferencesKey("goal_calories")
        val PROTEIN = intPreferencesKey("goal_protein")
        val CARBS = intPreferencesKey("goal_carbs")
        val FAT = intPreferencesKey("goal_fat")
        val FIBER = intPreferencesKey("goal_fiber")

        val PROFILE_AGE = intPreferencesKey("profile_age")
        val PROFILE_IS_MALE = booleanPreferencesKey("profile_is_male")
        val PROFILE_HEIGHT_CM = intPreferencesKey("profile_height_cm")
        val PROFILE_WEIGHT_KG = doublePreferencesKey("profile_weight_kg")
        val PROFILE_TARGET_WEIGHT_KG = doublePreferencesKey("profile_target_weight_kg")
        val PROFILE_ACTIVITY = stringPreferencesKey("profile_activity")
        val PROFILE_GOAL = stringPreferencesKey("profile_goal")
        val PROFILE_MONITORS_BP = booleanPreferencesKey("profile_monitors_bp")

        val GEMINI_API_KEY = stringPreferencesKey("gemini_api_key")
        val GEMINI_MODEL = stringPreferencesKey("gemini_model")
        val GITHUB_REPO = stringPreferencesKey("github_repo")
        val SYNC_HEALTH_CONNECT = booleanPreferencesKey("sync_health_connect")
        val COACH_FLIRTY_MODE = booleanPreferencesKey("coach_flirty_mode")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val UNLOCKED_COACH_SCENES = stringSetPreferencesKey("unlocked_coach_scenes")
        val BP_REMINDER_ENABLED = booleanPreferencesKey("bp_reminder_enabled")
        val COACH_EVENING_REMINDER_ENABLED = booleanPreferencesKey("coach_evening_reminder_enabled")
    }

    val settingsFlow: Flow<UserSettings> = context.dataStore.data.map { prefs ->
        UserSettings(
            goals = DailyGoals(
                caloriesKcal = prefs[Keys.CALORIES] ?: 2100,
                proteinGrams = prefs[Keys.PROTEIN] ?: 120,
                carbsGrams = prefs[Keys.CARBS] ?: 230,
                fatGrams = prefs[Keys.FAT] ?: 70,
                fiberGrams = prefs[Keys.FIBER] ?: 30
            ),
            bodyProfile = UserBodyProfile(
                ageYears = prefs[Keys.PROFILE_AGE] ?: 35,
                isMale = prefs[Keys.PROFILE_IS_MALE] ?: true,
                heightCm = prefs[Keys.PROFILE_HEIGHT_CM] ?: 178,
                currentWeightKg = prefs[Keys.PROFILE_WEIGHT_KG] ?: 78.0,
                targetWeightKg = prefs[Keys.PROFILE_TARGET_WEIGHT_KG] ?: 75.0,
                activityLevel = ActivityLevel.fromKey(prefs[Keys.PROFILE_ACTIVITY]),
                fitnessGoal = FitnessGoal.fromKey(prefs[Keys.PROFILE_GOAL]),
                monitorsBloodPressure = prefs[Keys.PROFILE_MONITORS_BP] ?: true
            ),
            geminiApiKey = prefs[Keys.GEMINI_API_KEY] ?: "",
            geminiModel = (prefs[Keys.GEMINI_MODEL] ?: UserSettings.DEFAULT_GEMINI_MODEL)
                .let { if (it == "gemini-2.5-flash") UserSettings.DEFAULT_GEMINI_MODEL else it },
            githubRepo = prefs[Keys.GITHUB_REPO] ?: BuildConfig.DEFAULT_GITHUB_REPO,
            syncNutritionToHealthConnect = prefs[Keys.SYNC_HEALTH_CONNECT] ?: false,
            coachFlirtyMode = prefs[Keys.COACH_FLIRTY_MODE] ?: true,
            themeMode = AppThemeMode.fromKey(prefs[Keys.THEME_MODE]),
            unlockedCoachScenes = prefs[Keys.UNLOCKED_COACH_SCENES] ?: emptySet(),
            bpReminderEnabled = prefs[Keys.BP_REMINDER_ENABLED] ?: false,
            coachEveningReminderEnabled = prefs[Keys.COACH_EVENING_REMINDER_ENABLED] ?: false
        )
    }

    suspend fun getSettings(): UserSettings = settingsFlow.first()

    suspend fun updateGoals(goals: DailyGoals) {
        context.dataStore.edit { prefs ->
            prefs[Keys.CALORIES] = goals.caloriesKcal.coerceIn(800, 6000)
            prefs[Keys.PROTEIN] = goals.proteinGrams.coerceIn(20, 400)
            prefs[Keys.CARBS] = goals.carbsGrams.coerceIn(20, 700)
            prefs[Keys.FAT] = goals.fatGrams.coerceIn(15, 250)
            prefs[Keys.FIBER] = goals.fiberGrams.coerceIn(5, 100)
        }
    }

    suspend fun updateBodyProfile(profile: UserBodyProfile) {
        context.dataStore.edit { prefs ->
            prefs[Keys.PROFILE_AGE] = profile.ageYears.coerceIn(16, 100)
            prefs[Keys.PROFILE_IS_MALE] = profile.isMale
            prefs[Keys.PROFILE_HEIGHT_CM] = profile.heightCm.coerceIn(120, 230)
            prefs[Keys.PROFILE_WEIGHT_KG] = profile.currentWeightKg.coerceIn(35.0, 250.0)
            prefs[Keys.PROFILE_TARGET_WEIGHT_KG] = profile.targetWeightKg.coerceIn(35.0, 250.0)
            prefs[Keys.PROFILE_ACTIVITY] = profile.activityLevel.storageKey
            prefs[Keys.PROFILE_GOAL] = profile.fitnessGoal.storageKey
            prefs[Keys.PROFILE_MONITORS_BP] = profile.monitorsBloodPressure
        }
    }

    suspend fun updateCurrentWeight(weightKg: Double) {
        context.dataStore.edit { prefs ->
            prefs[Keys.PROFILE_WEIGHT_KG] = weightKg.coerceIn(35.0, 250.0)
        }
    }

    suspend fun updateGeminiConfig(apiKey: String, model: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.GEMINI_API_KEY] = apiKey.trim()
            prefs[Keys.GEMINI_MODEL] = model.trim().ifBlank { UserSettings.DEFAULT_GEMINI_MODEL }
        }
    }

    suspend fun updateGithubRepo(repo: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.GITHUB_REPO] = repo.trim().removePrefix("https://github.com/").removeSuffix("/")
        }
    }

    suspend fun setSyncNutritionToHealthConnect(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.SYNC_HEALTH_CONNECT] = enabled
        }
    }

    suspend fun setCoachFlirtyMode(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.COACH_FLIRTY_MODE] = enabled
        }
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        context.dataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.storageKey
        }
    }

    suspend fun unlockCoachScenes(sceneKeys: Set<String>) {
        if (sceneKeys.isEmpty()) return
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.UNLOCKED_COACH_SCENES] ?: emptySet()
            if (!current.containsAll(sceneKeys)) {
                prefs[Keys.UNLOCKED_COACH_SCENES] = current + sceneKeys
            }
        }
    }

    suspend fun setBpReminderEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.BP_REMINDER_ENABLED] = enabled
        }
    }

    suspend fun setCoachEveningReminderEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.COACH_EVENING_REMINDER_ENABLED] = enabled
        }
    }
}
