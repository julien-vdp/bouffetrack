package app.bouffetrack.data.export

import app.bouffetrack.data.local.AppThemeMode
import app.bouffetrack.data.local.UserPreferencesRepository
import app.bouffetrack.data.local.dao.FoodItemDao
import app.bouffetrack.data.local.dao.HealthLogDao
import app.bouffetrack.data.local.dao.MealEntryDao
import app.bouffetrack.data.local.dao.SavedMealDao
import app.bouffetrack.data.local.entity.HealthLogEntity
import app.bouffetrack.data.local.entity.MealEntryEntity
import app.bouffetrack.data.local.entity.SavedMealEntity
import app.bouffetrack.data.local.entity.SavedMealItemEntity
import app.bouffetrack.domain.model.ActivityLevel
import app.bouffetrack.domain.model.DailyGoals
import app.bouffetrack.domain.model.FitnessGoal
import app.bouffetrack.domain.model.UserBodyProfile
import kotlinx.coroutines.flow.first
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.InputStream
import java.io.OutputStream
import java.nio.charset.StandardCharsets
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
data class BouffetrackBackupPayload(
    val version: Int = 1,
    val exportedAtMillis: Long = System.currentTimeMillis(),
    val goals: BackupGoals = BackupGoals(),
    val profile: BackupProfile = BackupProfile(),
    val themeMode: String = AppThemeMode.DARK.storageKey,
    val coachFlirtyMode: Boolean = true,
    val unlockedCoachScenes: List<String> = emptyList(),
    val mealEntries: List<BackupMealEntry> = emptyList(),
    val savedMeals: List<BackupSavedMeal> = emptyList(),
    val healthLogs: List<BackupHealthLog> = emptyList()
)

@Serializable
data class BackupGoals(
    val caloriesKcal: Int = 2100,
    val proteinGrams: Int = 120,
    val carbsGrams: Int = 230,
    val fatGrams: Int = 70,
    val fiberGrams: Int = 30
)

@Serializable
data class BackupProfile(
    val ageYears: Int = 35,
    val isMale: Boolean = true,
    val heightCm: Int = 178,
    val currentWeightKg: Double = 78.0,
    val targetWeightKg: Double = 75.0,
    val activityLevel: String = ActivityLevel.MODERATE.storageKey,
    val fitnessGoal: String = FitnessGoal.RECOMP.storageKey,
    val monitorsBloodPressure: Boolean = true
)

@Serializable
data class BackupMealEntry(
    val date: String,
    val timestampMillis: Long,
    val mealType: String,
    val foodName: String,
    val brand: String = "",
    val source: String,
    val quantityGrams: Double,
    val caloriesKcal: Double,
    val proteinGrams: Double,
    val carbsGrams: Double,
    val sugarsGrams: Double = 0.0,
    val fatGrams: Double,
    val saturatedFatGrams: Double = 0.0,
    val fiberGrams: Double = 0.0,
    val saltGrams: Double = 0.0,
    val nutriScore: String = "UNKNOWN",
    val novaGroup: String = "UNKNOWN",
    val notes: String = ""
)

@Serializable
data class BackupSavedMeal(
    val name: String,
    val defaultMealType: String,
    val source: String,
    val timesUsed: Int = 1,
    val createdAtMillis: Long,
    val lastUsedMillis: Long,
    val items: List<BackupSavedMealItem> = emptyList()
)

@Serializable
data class BackupSavedMealItem(
    val foodName: String,
    val brand: String = "",
    val source: String,
    val quantityGrams: Double,
    val caloriesKcal: Double,
    val proteinGrams: Double,
    val carbsGrams: Double,
    val sugarsGrams: Double = 0.0,
    val fatGrams: Double,
    val saturatedFatGrams: Double = 0.0,
    val fiberGrams: Double = 0.0,
    val saltGrams: Double = 0.0,
    val nutriScore: String = "UNKNOWN",
    val novaGroup: String = "UNKNOWN"
)

@Serializable
data class BackupHealthLog(
    val date: String,
    val timestampMillis: Long,
    val weightKg: Double? = null,
    val systolicMmHg: Int? = null,
    val diastolicMmHg: Int? = null,
    val pulseBpm: Int? = null,
    val notes: String = ""
)

data class RestoreSummary(
    val mealEntriesCount: Int,
    val savedMealsCount: Int,
    val healthLogsCount: Int,
    val unlockedScenesCount: Int
)

/**
 * Full portable JSON backup & restore of user history, saved meals, weight/BP logs, goals & unlocked Karim rewards.
 * API keys are intentionally excluded for safety.
 */
@Singleton
class FullBackupManager @Inject constructor(
    private val mealEntryDao: MealEntryDao,
    private val savedMealDao: SavedMealDao,
    private val healthLogDao: HealthLogDao,
    private val foodItemDao: FoodItemDao,
    private val preferencesRepository: UserPreferencesRepository,
    private val json: Json
) {
    suspend fun exportToStream(outputStream: OutputStream): RestoreSummary {
        val settings = preferencesRepository.getSettings()
        val entries = mealEntryDao.getAllEntries()
        val savedMeals = savedMealDao.observeAllSavedMeals().first()
        val healthLogs = healthLogDao.getAllLogs()

        val payload = BouffetrackBackupPayload(
            goals = BackupGoals(
                caloriesKcal = settings.goals.caloriesKcal,
                proteinGrams = settings.goals.proteinGrams,
                carbsGrams = settings.goals.carbsGrams,
                fatGrams = settings.goals.fatGrams,
                fiberGrams = settings.goals.fiberGrams
            ),
            profile = BackupProfile(
                ageYears = settings.bodyProfile.ageYears,
                isMale = settings.bodyProfile.isMale,
                heightCm = settings.bodyProfile.heightCm,
                currentWeightKg = settings.bodyProfile.currentWeightKg,
                targetWeightKg = settings.bodyProfile.targetWeightKg,
                activityLevel = settings.bodyProfile.activityLevel.storageKey,
                fitnessGoal = settings.bodyProfile.fitnessGoal.storageKey,
                monitorsBloodPressure = settings.bodyProfile.monitorsBloodPressure
            ),
            themeMode = settings.themeMode.storageKey,
            coachFlirtyMode = settings.coachFlirtyMode,
            unlockedCoachScenes = settings.unlockedCoachScenes.toList(),
            mealEntries = entries.map { e ->
                BackupMealEntry(
                    date = e.date,
                    timestampMillis = e.timestampMillis,
                    mealType = e.mealType,
                    foodName = e.foodName,
                    brand = e.brand,
                    source = e.source,
                    quantityGrams = e.quantityGrams,
                    caloriesKcal = e.caloriesKcal,
                    proteinGrams = e.proteinGrams,
                    carbsGrams = e.carbsGrams,
                    sugarsGrams = e.sugarsGrams,
                    fatGrams = e.fatGrams,
                    saturatedFatGrams = e.saturatedFatGrams,
                    fiberGrams = e.fiberGrams,
                    saltGrams = e.saltGrams,
                    nutriScore = e.nutriScore,
                    novaGroup = e.novaGroup,
                    notes = e.notes
                )
            },
            savedMeals = savedMeals.map { m ->
                BackupSavedMeal(
                    name = m.meal.name,
                    defaultMealType = m.meal.defaultMealType,
                    source = m.meal.source,
                    timesUsed = m.meal.timesUsed,
                    createdAtMillis = m.meal.createdAtMillis,
                    lastUsedMillis = m.meal.lastUsedMillis,
                    items = m.items.map { i ->
                        BackupSavedMealItem(
                            foodName = i.foodName,
                            brand = i.brand,
                            source = i.source,
                            quantityGrams = i.quantityGrams,
                            caloriesKcal = i.caloriesKcal,
                            proteinGrams = i.proteinGrams,
                            carbsGrams = i.carbsGrams,
                            sugarsGrams = i.sugarsGrams,
                            fatGrams = i.fatGrams,
                            saturatedFatGrams = i.saturatedFatGrams,
                            fiberGrams = i.fiberGrams,
                            saltGrams = i.saltGrams,
                            nutriScore = i.nutriScore,
                            novaGroup = i.novaGroup
                        )
                    }
                )
            },
            healthLogs = healthLogs.map { h ->
                BackupHealthLog(
                    date = h.date,
                    timestampMillis = h.timestampMillis,
                    weightKg = h.weightKg,
                    systolicMmHg = h.systolicMmHg,
                    diastolicMmHg = h.diastolicMmHg,
                    pulseBpm = h.pulseBpm,
                    notes = h.notes
                )
            }
        )

        val serialized = json.encodeToString(payload)
        outputStream.write(serialized.toByteArray(StandardCharsets.UTF_8))
        outputStream.flush()

        return RestoreSummary(
            mealEntriesCount = entries.size,
            savedMealsCount = savedMeals.size,
            healthLogsCount = healthLogs.size,
            unlockedScenesCount = settings.unlockedCoachScenes.size
        )
    }

    suspend fun importFromStream(inputStream: InputStream): RestoreSummary {
        val raw = inputStream.readBytes().toString(StandardCharsets.UTF_8)
        val payload = json.decodeFromString<BouffetrackBackupPayload>(raw)

        preferencesRepository.updateGoals(
            DailyGoals(
                caloriesKcal = payload.goals.caloriesKcal,
                proteinGrams = payload.goals.proteinGrams,
                carbsGrams = payload.goals.carbsGrams,
                fatGrams = payload.goals.fatGrams,
                fiberGrams = payload.goals.fiberGrams
            )
        )
        preferencesRepository.updateBodyProfile(
            UserBodyProfile(
                ageYears = payload.profile.ageYears,
                isMale = payload.profile.isMale,
                heightCm = payload.profile.heightCm,
                currentWeightKg = payload.profile.currentWeightKg,
                targetWeightKg = payload.profile.targetWeightKg,
                activityLevel = ActivityLevel.fromKey(payload.profile.activityLevel),
                fitnessGoal = FitnessGoal.fromKey(payload.profile.fitnessGoal),
                monitorsBloodPressure = payload.profile.monitorsBloodPressure
            )
        )
        preferencesRepository.setThemeMode(AppThemeMode.fromKey(payload.themeMode))
        preferencesRepository.setCoachFlirtyMode(payload.coachFlirtyMode)
        if (payload.unlockedCoachScenes.isNotEmpty()) {
            preferencesRepository.unlockCoachScenes(payload.unlockedCoachScenes.toSet())
        }

        if (payload.mealEntries.isNotEmpty()) {
            mealEntryDao.insertAll(
                payload.mealEntries.map { e ->
                    MealEntryEntity(
                        date = e.date,
                        timestampMillis = e.timestampMillis,
                        mealType = e.mealType,
                        foodName = e.foodName,
                        brand = e.brand,
                        source = e.source,
                        quantityGrams = e.quantityGrams,
                        caloriesKcal = e.caloriesKcal,
                        proteinGrams = e.proteinGrams,
                        carbsGrams = e.carbsGrams,
                        sugarsGrams = e.sugarsGrams,
                        fatGrams = e.fatGrams,
                        saturatedFatGrams = e.saturatedFatGrams,
                        fiberGrams = e.fiberGrams,
                        saltGrams = e.saltGrams,
                        nutriScore = e.nutriScore,
                        novaGroup = e.novaGroup,
                        notes = e.notes
                    )
                }
            )
        }

        payload.savedMeals.forEach { m ->
            savedMealDao.insertMealWithItems(
                meal = SavedMealEntity(
                    name = m.name,
                    defaultMealType = m.defaultMealType,
                    photoPath = null,
                    source = m.source,
                    timesUsed = m.timesUsed,
                    createdAtMillis = m.createdAtMillis,
                    lastUsedMillis = m.lastUsedMillis
                )
            ) { mealId ->
                m.items.map { i ->
                    SavedMealItemEntity(
                        savedMealId = mealId,
                        foodName = i.foodName,
                        brand = i.brand,
                        source = i.source,
                        quantityGrams = i.quantityGrams,
                        caloriesKcal = i.caloriesKcal,
                        proteinGrams = i.proteinGrams,
                        carbsGrams = i.carbsGrams,
                        sugarsGrams = i.sugarsGrams,
                        fatGrams = i.fatGrams,
                        saturatedFatGrams = i.saturatedFatGrams,
                        fiberGrams = i.fiberGrams,
                        saltGrams = i.saltGrams,
                        nutriScore = i.nutriScore,
                        novaGroup = i.novaGroup
                    )
                }
            }
        }

        payload.healthLogs.forEach { h ->
            healthLogDao.insert(
                HealthLogEntity(
                    date = h.date,
                    timestampMillis = h.timestampMillis,
                    weightKg = h.weightKg,
                    systolicMmHg = h.systolicMmHg,
                    diastolicMmHg = h.diastolicMmHg,
                    pulseBpm = h.pulseBpm,
                    notes = h.notes
                )
            )
        }

        return RestoreSummary(
            mealEntriesCount = payload.mealEntries.size,
            savedMealsCount = payload.savedMeals.size,
            healthLogsCount = payload.healthLogs.size,
            unlockedScenesCount = payload.unlockedCoachScenes.size
        )
    }
}
