package app.bouffetrack.domain.model

data class SavedMealItem(
    val id: Long = 0,
    val savedMealId: Long = 0,
    val foodName: String,
    val brand: String = "",
    val source: FoodSource = FoodSource.MANUAL,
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
    val novaGroup: NovaGroup = NovaGroup.UNKNOWN
) {
    fun toMealEntry(
        date: String,
        mealType: MealType,
        scale: Double = 1.0,
        mealLabel: String = "",
        timestampMillis: Long = System.currentTimeMillis()
    ): MealEntry {
        val factor = scale.coerceAtLeast(0.1)
        return MealEntry(
            date = date,
            timestampMillis = timestampMillis,
            mealType = mealType,
            foodName = foodName,
            brand = brand.ifBlank { mealLabel },
            source = source,
            quantityGrams = quantityGrams * factor,
            caloriesKcal = caloriesKcal * factor,
            proteinGrams = proteinGrams * factor,
            carbsGrams = carbsGrams * factor,
            sugarsGrams = sugarsGrams * factor,
            fatGrams = fatGrams * factor,
            saturatedFatGrams = saturatedFatGrams * factor,
            fiberGrams = fiberGrams * factor,
            saltGrams = saltGrams * factor,
            nutriScore = nutriScore,
            novaGroup = novaGroup,
            notes = if (mealLabel.isNotBlank()) "Repas : $mealLabel" else "Repas enregistré"
        )
    }

    companion object {
        fun fromMealEntry(entry: MealEntry): SavedMealItem = SavedMealItem(
            foodName = entry.foodName,
            brand = entry.brand,
            source = entry.source,
            quantityGrams = entry.quantityGrams,
            caloriesKcal = entry.caloriesKcal,
            proteinGrams = entry.proteinGrams,
            carbsGrams = entry.carbsGrams,
            sugarsGrams = entry.sugarsGrams,
            fatGrams = entry.fatGrams,
            saturatedFatGrams = entry.saturatedFatGrams,
            fiberGrams = entry.fiberGrams,
            saltGrams = entry.saltGrams,
            nutriScore = entry.nutriScore,
            novaGroup = entry.novaGroup
        )
    }
}

data class SavedMeal(
    val id: Long = 0,
    val name: String,
    val defaultMealType: MealType = MealType.LUNCH,
    val photoPath: String? = null,
    val source: FoodSource = FoodSource.MANUAL,
    val timesUsed: Int = 1,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val lastUsedMillis: Long = System.currentTimeMillis(),
    val items: List<SavedMealItem> = emptyList()
) {
    val totalCalories: Double get() = items.sumOf { it.caloriesKcal }
    val totalProtein: Double get() = items.sumOf { it.proteinGrams }
    val totalCarbs: Double get() = items.sumOf { it.carbsGrams }
    val totalFat: Double get() = items.sumOf { it.fatGrams }
    val totalFiber: Double get() = items.sumOf { it.fiberGrams }

    fun toMealEntries(
        date: String,
        mealType: MealType = defaultMealType,
        scale: Double = 1.0
    ): List<MealEntry> {
        val baseTime = System.currentTimeMillis()
        return items.mapIndexed { idx, item ->
            item.toMealEntry(
                date = date,
                mealType = mealType,
                scale = scale,
                mealLabel = name,
                timestampMillis = baseTime + idx
            )
        }
    }
}

data class CoachChatMessage(
    val id: Long = 0,
    val isFromUser: Boolean,
    val content: String,
    val timestampMillis: Long = System.currentTimeMillis()
)
