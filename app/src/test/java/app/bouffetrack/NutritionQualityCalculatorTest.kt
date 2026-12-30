package app.bouffetrack

import app.bouffetrack.domain.model.DailyGoals
import app.bouffetrack.domain.model.FoodSource
import app.bouffetrack.domain.model.MealEntry
import app.bouffetrack.domain.model.MealType
import app.bouffetrack.domain.model.NovaGroup
import app.bouffetrack.domain.model.NutriScore
import app.bouffetrack.domain.util.NutritionQualityCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NutritionQualityCalculatorTest {

    @Test
    fun `empty day returns zero quality score`() {
        val summary = NutritionQualityCalculator.summarize("2026-12-30", emptyList())
        assertEquals(0, summary.qualityScore)
        assertEquals(0, summary.ultraProcessedSharePercent)
        assertEquals(0.0, summary.totalCalories, 0.01)
    }

    @Test
    fun `whole food meal yields high quality score and zero ultra-processed share`() {
        val entries = listOf(
            MealEntry(
                date = "2026-12-30",
                timestampMillis = 1_700_000_000_000,
                mealType = MealType.LUNCH,
                foodName = "Blanc de poulet",
                source = FoodSource.CIQUAL,
                quantityGrams = 150.0,
                caloriesKcal = 247.5,
                proteinGrams = 46.5,
                carbsGrams = 0.0,
                fatGrams = 5.4,
                fiberGrams = 0.0,
                nutriScore = NutriScore.A,
                novaGroup = NovaGroup.GROUP_1
            ),
            MealEntry(
                date = "2026-12-30",
                timestampMillis = 1_700_000_001_000,
                mealType = MealType.LUNCH,
                foodName = "Lentilles vertes",
                source = FoodSource.CIQUAL,
                quantityGrams = 300.0,
                caloriesKcal = 348.0,
                proteinGrams = 27.0,
                carbsGrams = 43.5,
                fatGrams = 1.5,
                fiberGrams = 23.7,
                nutriScore = NutriScore.A,
                novaGroup = NovaGroup.GROUP_1
            )
        )

        val summary = NutritionQualityCalculator.summarize("2026-12-30", entries, DailyGoals(fiberGrams = 25))
        assertEquals(0, summary.ultraProcessedSharePercent)
        assertTrue("Expected high quality score, got ${summary.qualityScore}", summary.qualityScore >= 90)
    }

    @Test
    fun `ultra processed high sugar entry lowers quality score`() {
        val entries = listOf(
            MealEntry(
                date = "2026-12-30",
                timestampMillis = 1_700_000_000_000,
                mealType = MealType.SNACK,
                foodName = "Biscuit industriel",
                source = FoodSource.OPEN_FOOD_FACTS,
                quantityGrams = 200.0,
                caloriesKcal = 1000.0,
                proteinGrams = 10.0,
                carbsGrams = 130.0,
                sugarsGrams = 80.0,
                fatGrams = 48.0,
                saturatedFatGrams = 22.0,
                fiberGrams = 2.0,
                saltGrams = 2.0,
                nutriScore = NutriScore.E,
                novaGroup = NovaGroup.GROUP_4
            )
        )

        val summary = NutritionQualityCalculator.summarize("2026-12-30", entries)
        assertEquals(100, summary.ultraProcessedSharePercent)
        assertTrue("Expected low quality score, got ${summary.qualityScore}", summary.qualityScore < 25)
    }
}
