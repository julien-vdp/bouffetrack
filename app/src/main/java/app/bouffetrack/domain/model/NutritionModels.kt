package app.bouffetrack.domain.model

import kotlinx.serialization.Serializable

enum class MealType(val labelFr: String) {
    BREAKFAST("Petit-déjeuner"),
    LUNCH("Déjeuner"),
    DINNER("Dîner"),
    SNACK("Collation");

    companion object {
        fun fromString(value: String): MealType =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: LUNCH
    }
}

enum class FoodSource(val labelFr: String) {
    CIQUAL("Ciqual"),
    OPEN_FOOD_FACTS("Code-barres"),
    USDA("USDA"),
    AI_PHOTO("Photo IA"),
    MANUAL("Manuel");

    companion object {
        fun fromString(value: String): FoodSource =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: MANUAL
    }
}

enum class NutriScore(val grade: String) {
    A("A"),
    B("B"),
    C("C"),
    D("D"),
    E("E"),
    UNKNOWN("?");

    companion object {
        fun fromRaw(raw: String?): NutriScore {
            if (raw.isNullOrBlank()) return UNKNOWN
            return when (raw.trim().uppercase()) {
                "A" -> A
                "B" -> B
                "C" -> C
                "D" -> D
                "E" -> E
                else -> UNKNOWN
            }
        }
    }
}

enum class NovaGroup(val number: Int?, val labelFr: String) {
    GROUP_1(1, "Brut / peu transformé"),
    GROUP_2(2, "Ingrédient culinaire"),
    GROUP_3(3, "Transformé"),
    GROUP_4(4, "Ultra-transformé"),
    UNKNOWN(null, "Non renseigné");

    companion object {
        fun fromNumber(num: Int?): NovaGroup = when (num) {
            1 -> GROUP_1
            2 -> GROUP_2
            3 -> GROUP_3
            4 -> GROUP_4
            else -> UNKNOWN
        }

        fun fromRaw(raw: String?): NovaGroup {
            if (raw.isNullOrBlank()) return UNKNOWN
            return entries.firstOrNull { it.name.equals(raw.trim(), ignoreCase = true) }
                ?: fromNumber(raw.trim().toIntOrNull())
        }
    }
}

data class FoodItem(
    val id: Long = 0,
    val name: String,
    val brand: String = "",
    val barcode: String? = null,
    val caloriesPer100g: Double,
    val proteinPer100g: Double,
    val carbsPer100g: Double,
    val sugarsPer100g: Double = 0.0,
    val fatPer100g: Double,
    val saturatedFatPer100g: Double = 0.0,
    val fiberPer100g: Double = 0.0,
    val saltPer100g: Double = 0.0,
    val nutriScore: NutriScore = NutriScore.UNKNOWN,
    val novaGroup: NovaGroup = NovaGroup.UNKNOWN,
    val source: FoodSource = FoodSource.MANUAL,
    val imageUrl: String? = null,
    val isFavorite: Boolean = false,
    val packageQuantityGrams: Double? = null,
    val servingQuantityGrams: Double? = null,
    val packageLabel: String = ""
) {
    fun defaultLogGrams(): Double =
        packageQuantityGrams?.takeIf { it in 1.0..5000.0 }
            ?: servingQuantityGrams?.takeIf { it in 1.0..5000.0 }
            ?: 100.0
}

data class MealEntry(
    val id: Long = 0,
    val date: String, // YYYY-MM-DD
    val timestampMillis: Long,
    val mealType: MealType,
    val foodName: String,
    val brand: String = "",
    val source: FoodSource,
    val quantityGrams: Double,
    val caloriesKcal: Double,
    val proteinGrams: Double,
    val carbsGrams: Double,
    val sugarsGrams: Double = 0.0,
    val fatGrams: Double,
    val saturatedFatGrams: Double = 0.0,
    val fiberGrams: Double = 0.0,
    val saltGrams: Double = 0.0,
    val nutriScore: NutriScore = NutriScore.UNKNOWN,
    val novaGroup: NovaGroup = NovaGroup.UNKNOWN,
    val notes: String = ""
) {
    companion object {
        fun fromFoodItem(
            food: FoodItem,
            date: String,
            mealType: MealType,
            quantityGrams: Double,
            timestampMillis: Long = System.currentTimeMillis(),
            notes: String = ""
        ): MealEntry {
            val factor = quantityGrams / 100.0
            return MealEntry(
                date = date,
                timestampMillis = timestampMillis,
                mealType = mealType,
                foodName = food.name,
                brand = food.brand,
                source = food.source,
                quantityGrams = quantityGrams,
                caloriesKcal = food.caloriesPer100g * factor,
                proteinGrams = food.proteinPer100g * factor,
                carbsGrams = food.carbsPer100g * factor,
                sugarsGrams = food.sugarsPer100g * factor,
                fatGrams = food.fatPer100g * factor,
                saturatedFatGrams = food.saturatedFatPer100g * factor,
                fiberGrams = food.fiberPer100g * factor,
                saltGrams = food.saltPer100g * factor,
                nutriScore = food.nutriScore,
                novaGroup = food.novaGroup,
                notes = notes
            )
        }
    }
}

data class DailyGoals(
    val caloriesKcal: Int = 2100,
    val proteinGrams: Int = 120,
    val carbsGrams: Int = 230,
    val fatGrams: Int = 70,
    val fiberGrams: Int = 30
)

data class DailySummary(
    val date: String,
    val entries: List<MealEntry>,
    val totalCalories: Double,
    val totalProtein: Double,
    val totalCarbs: Double,
    val totalSugars: Double,
    val totalFat: Double,
    val totalSaturatedFat: Double,
    val totalFiber: Double,
    val totalSalt: Double,
    val qualityScore: Int, // 0..100
    val ultraProcessedSharePercent: Int,
    val nutriScoreCounts: Map<NutriScore, Int>,
    val novaCounts: Map<NovaGroup, Int>
)

@Serializable
data class AiRecognizedItem(
    val name: String,
    val estimatedGrams: Double,
    val caloriesKcal: Double,
    val proteinGrams: Double,
    val carbsGrams: Double,
    val sugarsGrams: Double = 0.0,
    val fatGrams: Double,
    val saturatedFatGrams: Double = 0.0,
    val fiberGrams: Double = 0.0,
    val saltGrams: Double = 0.0,
    val estimatedNutriScore: String = "UNKNOWN",
    val estimatedNovaGroup: Int = 1,
    val confidence: Double = 0.8
)

@Serializable
data class AiMealAnalysis(
    val dishTitle: String,
    val qualitySummary: String = "",
    val items: List<AiRecognizedItem>
)

data class DishHistoryItem(
    val foodName: String,
    val brand: String,
    val source: FoodSource,
    val lastQuantityGrams: Double,
    val lastCaloriesKcal: Double,
    val lastProteinGrams: Double,
    val lastCarbsGrams: Double,
    val lastSugarsGrams: Double,
    val lastFatGrams: Double,
    val lastSaturatedFatGrams: Double,
    val lastFiberGrams: Double,
    val lastSaltGrams: Double,
    val nutriScore: NutriScore,
    val novaGroup: NovaGroup,
    val timesLogged: Int,
    val lastTimestampMillis: Long,
    val lastMealType: MealType = MealType.LUNCH,
    val mealTypeCounts: Map<MealType, Int> = emptyMap()
) {
    fun countForMeal(mealType: MealType): Int = mealTypeCounts[mealType] ?: 0

    fun toMealEntry(
        date: String,
        mealType: MealType,
        quantityGrams: Double = lastQuantityGrams
    ): MealEntry {
        val factor = quantityGrams.coerceAtLeast(1.0) / lastQuantityGrams.coerceAtLeast(1.0)
        return MealEntry(
            date = date,
            timestampMillis = System.currentTimeMillis(),
            mealType = mealType,
            foodName = foodName,
            brand = brand,
            source = source,
            quantityGrams = quantityGrams.coerceAtLeast(1.0),
            caloriesKcal = lastCaloriesKcal * factor,
            proteinGrams = lastProteinGrams * factor,
            carbsGrams = lastCarbsGrams * factor,
            sugarsGrams = lastSugarsGrams * factor,
            fatGrams = lastFatGrams * factor,
            saturatedFatGrams = lastSaturatedFatGrams * factor,
            fiberGrams = lastFiberGrams * factor,
            saltGrams = lastSaltGrams * factor,
            nutriScore = nutriScore,
            novaGroup = novaGroup
        )
    }
}

enum class HealthConnectStatus {
    AVAILABLE,
    INSTALL_REQUIRED,
    UNAVAILABLE
}

data class DailyHealthMetrics(
    val date: String,
    val steps: Long = 0L,
    val activeCaloriesBurned: Double = 0.0,
    val totalCaloriesBurned: Double = 0.0,
    val latestWeightKg: Double? = null,
    val latestWeightDate: String? = null
)

data class PeriodHealthSummary(
    val days: Int,
    val totalSteps: Long = 0L,
    val avgDailySteps: Long = 0L,
    val avgActiveCaloriesBurned: Double = 0.0,
    val latestWeightKg: Double? = null,
    val weightDeltaKg: Double? = null
)

data class GitHubReleaseInfo(
    val tagName: String,
    val title: String,
    val releaseNotes: String,
    val apkDownloadUrl: String?,
    val htmlUrl: String,
    val isNewerThanCurrent: Boolean
)
