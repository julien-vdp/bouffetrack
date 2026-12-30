package app.bouffetrack.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import app.bouffetrack.BuildConfig
import app.bouffetrack.domain.model.DailyGoals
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
    val geminiApiKey: String = "",
    val geminiModel: String = DEFAULT_GEMINI_MODEL,
    val githubRepo: String = BuildConfig.DEFAULT_GITHUB_REPO,
    val syncNutritionToHealthConnect: Boolean = false,
    val coachFlirtyMode: Boolean = true,
    val themeMode: AppThemeMode = AppThemeMode.DARK,
    val unlockedCoachScenes: Set<String> = emptySet()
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
        val GEMINI_API_KEY = stringPreferencesKey("gemini_api_key")
        val GEMINI_MODEL = stringPreferencesKey("gemini_model")
        val GITHUB_REPO = stringPreferencesKey("github_repo")
        val SYNC_HEALTH_CONNECT = booleanPreferencesKey("sync_health_connect")
        val COACH_FLIRTY_MODE = booleanPreferencesKey("coach_flirty_mode")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val UNLOCKED_COACH_SCENES = stringSetPreferencesKey("unlocked_coach_scenes")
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
            geminiApiKey = prefs[Keys.GEMINI_API_KEY] ?: "",
            geminiModel = (prefs[Keys.GEMINI_MODEL] ?: UserSettings.DEFAULT_GEMINI_MODEL)
                .let { if (it == "gemini-2.5-flash") UserSettings.DEFAULT_GEMINI_MODEL else it },
            githubRepo = prefs[Keys.GITHUB_REPO] ?: BuildConfig.DEFAULT_GITHUB_REPO,
            syncNutritionToHealthConnect = prefs[Keys.SYNC_HEALTH_CONNECT] ?: false,
            coachFlirtyMode = prefs[Keys.COACH_FLIRTY_MODE] ?: true,
            themeMode = AppThemeMode.fromKey(prefs[Keys.THEME_MODE]),
            unlockedCoachScenes = prefs[Keys.UNLOCKED_COACH_SCENES] ?: emptySet()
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
}
