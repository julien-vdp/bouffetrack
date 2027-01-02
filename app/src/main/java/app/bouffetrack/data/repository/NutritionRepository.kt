package app.bouffetrack.data.repository

import android.content.Context
import app.bouffetrack.data.health.HealthConnectManager
import app.bouffetrack.data.local.CiqualAssetLoader
import app.bouffetrack.data.local.UserPreferencesRepository
import app.bouffetrack.data.local.dao.CoachMessageDao
import app.bouffetrack.data.local.dao.FoodItemDao
import app.bouffetrack.data.local.dao.HealthLogDao
import app.bouffetrack.data.local.dao.MealEntryDao
import app.bouffetrack.data.local.dao.SavedMealDao
import app.bouffetrack.data.local.entity.CoachMessageEntity
import app.bouffetrack.data.local.entity.FoodItemEntity
import app.bouffetrack.data.local.entity.HealthLogEntity
import app.bouffetrack.data.local.entity.MealEntryEntity
import app.bouffetrack.data.local.entity.SavedMealEntity
import app.bouffetrack.data.local.entity.SavedMealItemEntity
import app.bouffetrack.data.remote.MultiDatabaseBarcodeClient
import app.bouffetrack.data.remote.OpenFoodFactsClient
import app.bouffetrack.domain.model.BarcodeComparisonResult
import app.bouffetrack.domain.model.CoachChatMessage
import app.bouffetrack.domain.model.DailySummary
import app.bouffetrack.domain.model.DishHistoryItem
import app.bouffetrack.domain.model.FoodItem
import app.bouffetrack.domain.model.FoodSource
import app.bouffetrack.domain.model.HealthLogEntry
import app.bouffetrack.domain.model.MealEntry
import app.bouffetrack.domain.model.MealType
import app.bouffetrack.domain.model.NovaGroup
import app.bouffetrack.domain.model.NutriScore
import app.bouffetrack.domain.model.SavedMeal
import app.bouffetrack.domain.model.SavedMealItem
import app.bouffetrack.domain.util.NutritionQualityCalculator
import app.bouffetrack.domain.util.StreakCalculator
import app.bouffetrack.domain.util.StreakStats
import app.bouffetrack.widget.CoachWidgetProvider
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import java.io.File
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NutritionRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val foodItemDao: FoodItemDao,
    private val mealEntryDao: MealEntryDao,
    private val savedMealDao: SavedMealDao,
    private val coachMessageDao: CoachMessageDao,
    private val healthLogDao: HealthLogDao,
    private val ciqualAssetLoader: CiqualAssetLoader,
    private val openFoodFactsClient: OpenFoodFactsClient,
    private val multiDatabaseBarcodeClient: MultiDatabaseBarcodeClient,
    private val preferencesRepository: UserPreferencesRepository,
    private val healthConnectManager: HealthConnectManager
) {
    fun observeStreakStats(): Flow<StreakStats> =
        mealEntryDao.observeLoggedDates().map { dates ->
            StreakCalculator.compute(dates)
        }

    suspend fun ensureCiqualSeeded() {
        ciqualAssetLoader.seedIfEmpty()
    }

    fun observeDailySummary(date: String): Flow<DailySummary> {
        return combine(
            mealEntryDao.observeEntriesForDate(date),
            preferencesRepository.settingsFlow
        ) { entities, settings ->
            NutritionQualityCalculator.summarize(
                date = date,
                entries = entities.map { it.toDomain() },
                goals = settings.goals
            )
        }
    }

    fun observeSummariesForLastDays(days: Int, endDate: LocalDate = LocalDate.now()): Flow<List<DailySummary>> {
        val startDate = endDate.minusDays((days - 1).coerceAtLeast(0).toLong())
        return combine(
            mealEntryDao.observeEntriesInRange(startDate.toString(), endDate.toString()),
            preferencesRepository.settingsFlow
        ) { entities, settings ->
            val grouped = entities.map { it.toDomain() }.groupBy { it.date }
            (0 until days).map { offset ->
                val d = startDate.plusDays(offset.toLong()).toString()
                NutritionQualityCalculator.summarize(
                    date = d,
                    entries = grouped[d].orEmpty(),
                    goals = settings.goals
                )
            }
        }
    }

    fun observeDishHistory(query: String = ""): Flow<List<DishHistoryItem>> =
        mealEntryDao.observeRecentEntries().map { entities ->
            val normalizedQuery = query.trim().lowercase()
            entities
                .groupBy { "${it.foodName.trim().lowercase()}|${it.brand.trim().lowercase()}" }
                .values
                .map { group ->
                    val latest = group.first()
                    val mealCounts = group
                        .groupingBy { MealType.fromString(it.mealType) }
                        .eachCount()
                    DishHistoryItem(
                        foodName = latest.foodName,
                        brand = latest.brand,
                        source = FoodSource.fromString(latest.source),
                        lastQuantityGrams = latest.quantityGrams,
                        lastCaloriesKcal = latest.caloriesKcal,
                        lastProteinGrams = latest.proteinGrams,
                        lastCarbsGrams = latest.carbsGrams,
                        lastSugarsGrams = latest.sugarsGrams,
                        lastFatGrams = latest.fatGrams,
                        lastSaturatedFatGrams = latest.saturatedFatGrams,
                        lastFiberGrams = latest.fiberGrams,
                        lastSaltGrams = latest.saltGrams,
                        nutriScore = NutriScore.fromRaw(latest.nutriScore),
                        novaGroup = NovaGroup.fromRaw(latest.novaGroup),
                        timesLogged = group.size,
                        lastTimestampMillis = latest.timestampMillis,
                        lastMealType = MealType.fromString(latest.mealType),
                        mealTypeCounts = mealCounts
                    )
                }
                .filter { item ->
                    normalizedQuery.isBlank() ||
                        item.foodName.lowercase().contains(normalizedQuery) ||
                        item.brand.lowercase().contains(normalizedQuery)
                }
                .sortedWith(
                    compareByDescending<DishHistoryItem> { it.lastTimestampMillis }
                        .thenByDescending { it.timesLogged }
                )
        }

    // ---- Saved Whole Meals (Templates + Reusable Photo IA Meals) ----

    fun observeSavedMeals(query: String = ""): Flow<List<SavedMeal>> =
        savedMealDao.observeAllSavedMeals().map { list ->
            val q = query.trim().lowercase()
            list.map { it.toDomain() }
                .filter { meal ->
                    q.isBlank() ||
                        meal.name.lowercase().contains(q) ||
                        meal.items.any { it.foodName.lowercase().contains(q) }
                }
        }

    suspend fun saveMealTemplate(
        name: String,
        defaultMealType: MealType,
        items: List<SavedMealItem>,
        source: FoodSource = FoodSource.MANUAL,
        photoPath: String? = null
    ): Long {
        if (items.isEmpty()) return -1L
        val now = System.currentTimeMillis()
        val entity = SavedMealEntity(
            name = name.trim().ifBlank { "Mon ${defaultMealType.labelFr.lowercase()}" },
            defaultMealType = defaultMealType.name,
            photoPath = photoPath,
            source = source.name,
            timesUsed = 1,
            createdAtMillis = now,
            lastUsedMillis = now
        )
        return savedMealDao.insertMealWithItems(entity) { mealId ->
            items.map { SavedMealItemEntity.fromDomain(mealId, it) }
        }
    }

    suspend fun logSavedMeal(
        meal: SavedMeal,
        date: String,
        mealType: MealType = meal.defaultMealType,
        scale: Double = 1.0
    ) {
        val entries = meal.toMealEntries(date = date, mealType = mealType, scale = scale)
        if (entries.isEmpty()) return
        addMealEntries(entries)
        savedMealDao.recordUsage(meal.id, System.currentTimeMillis())
    }

    suspend fun deleteSavedMeal(meal: SavedMeal) {
        savedMealDao.deleteById(meal.id)
        meal.photoPath?.let { path ->
            runCatching {
                val f = File(path)
                if (f.exists() && f.canonicalPath.startsWith(context.filesDir.canonicalPath)) {
                    f.delete()
                }
            }
        }
    }

    // ---- Coach Karim Persistent Chat ----

    fun observeCoachMessages(): Flow<List<CoachChatMessage>> =
        coachMessageDao.observeMessages().map { list -> list.map { it.toDomain() } }

    suspend fun getRecentCoachMessages(limit: Int = 14): List<CoachChatMessage> =
        coachMessageDao.getRecentMessages(limit).reversed().map { it.toDomain() }

    suspend fun saveCoachMessage(isFromUser: Boolean, content: String): Long =
        coachMessageDao.insert(
            CoachMessageEntity(
                isFromUser = isFromUser,
                content = content.trim(),
                timestampMillis = System.currentTimeMillis()
            )
        )

    suspend fun clearCoachMessages() {
        coachMessageDao.clearAll()
    }

    // ---- Daily Weight & Blood Pressure Logs ----

    fun observeRecentHealthLogs(): Flow<List<HealthLogEntry>> =
        healthLogDao.observeRecentLogs().map { list -> list.map { it.toDomain() } }

    fun observeHealthLogsForDate(date: String): Flow<List<HealthLogEntry>> =
        healthLogDao.observeLogsForDate(date).map { list -> list.map { it.toDomain() } }

    fun observeHealthLogsForLastDays(days: Int, endDate: LocalDate = LocalDate.now()): Flow<List<HealthLogEntry>> {
        val startDate = endDate.minusDays((days - 1).coerceAtLeast(0).toLong())
        return healthLogDao.observeLogsInRange(startDate.toString(), endDate.toString())
            .map { list -> list.map { it.toDomain() } }
    }

    fun observeLatestWeightLog(): Flow<HealthLogEntry?> =
        healthLogDao.observeLatestWeightLog().map { it?.toDomain() }

    fun observeLatestBloodPressureLog(): Flow<HealthLogEntry?> =
        healthLogDao.observeLatestBloodPressureLog().map { it?.toDomain() }

    suspend fun addHealthLog(entry: HealthLogEntry): Long {
        val id = healthLogDao.insert(HealthLogEntity.fromDomain(entry))
        entry.weightKg?.let { w ->
            if (w in 35.0..250.0) {
                preferencesRepository.updateCurrentWeight(w)
            }
        }
        return id
    }

    suspend fun deleteHealthLog(id: Long) {
        healthLogDao.deleteById(id)
    }

    // ---- Foods & Logging ----

    fun searchLocalFoods(query: String): Flow<List<FoodItem>> =
        foodItemDao.searchFoods(query).map { list -> list.map { it.toDomain() } }

    suspend fun searchOnlineOpenFoodFacts(query: String): Result<List<FoodItem>> =
        openFoodFactsClient.searchProducts(query)

    suspend fun lookupBarcode(barcode: String): Result<FoodItem?> {
        val clean = barcode.trim()
        val cached = foodItemDao.findByBarcode(clean)
        if (cached != null && (cached.packageQuantityGrams != null || cached.caloriesPer100g > 0.0)) {
            return Result.success(cached.toDomain())
        }
        val remoteResult = multiDatabaseBarcodeClient.lookupAcrossDatabases(clean)
        val item = remoteResult.getOrNull()
        if (item != null && item.caloriesPer100g > 0.0) {
            saveChosenBarcodeFood(item)
        }
        return remoteResult
    }

    suspend fun lookupAndCompareBarcode(barcode: String): Result<BarcodeComparisonResult> {
        val clean = barcode.trim()
        val cached = foodItemDao.findByBarcode(clean)?.toDomain()
        return multiDatabaseBarcodeClient.lookupAndCompareAcrossDatabases(
            barcode = clean,
            localCached = cached
        )
    }

    suspend fun saveChosenBarcodeFood(food: FoodItem) {
        if (food.caloriesPer100g <= 0.0) return
        val existing = food.barcode?.takeIf { it.isNotBlank() }?.let { foodItemDao.findByBarcode(it) }
        val toStore = if (existing != null) food.copy(id = existing.id) else food
        foodItemDao.insert(FoodItemEntity.fromDomain(toStore))
    }

    suspend fun saveCustomFood(item: FoodItem): Long =
        foodItemDao.insert(FoodItemEntity.fromDomain(item))

    suspend fun toggleFavorite(id: Long, favorite: Boolean) =
        foodItemDao.setFavorite(id, favorite)

    suspend fun addMealEntry(entry: MealEntry): Long {
        val id = mealEntryDao.insert(MealEntryEntity.fromDomain(entry))
        if (preferencesRepository.getSettings().syncNutritionToHealthConnect) {
            healthConnectManager.writeMealEntry(entry)
        }
        CoachWidgetProvider.requestUpdate(context)
        return id
    }

    suspend fun addMealEntries(entries: List<MealEntry>) {
        mealEntryDao.insertAll(entries.map { MealEntryEntity.fromDomain(it) })
        if (preferencesRepository.getSettings().syncNutritionToHealthConnect) {
            entries.forEach { healthConnectManager.writeMealEntry(it) }
        }
        CoachWidgetProvider.requestUpdate(context)
    }

    suspend fun deleteMealEntry(id: Long) {
        mealEntryDao.deleteById(id)
        CoachWidgetProvider.requestUpdate(context)
    }

    suspend fun getEntriesForExport(daysBack: Int?): List<MealEntry> {
        val entities = if (daysBack == null) {
            mealEntryDao.getAllEntries()
        } else {
            val end = LocalDate.now()
            val start = end.minusDays((daysBack - 1).coerceAtLeast(0).toLong())
            mealEntryDao.getEntriesInRange(start.toString(), end.toString())
        }
        return entities.map { it.toDomain() }
    }
}
