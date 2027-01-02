package app.bouffetrack

import app.bouffetrack.domain.model.BarcodeCandidate
import app.bouffetrack.domain.model.BarcodeComparator
import app.bouffetrack.domain.model.DishHistoryItem
import app.bouffetrack.domain.model.FoodItem
import app.bouffetrack.domain.model.FoodSource
import app.bouffetrack.domain.model.MealType
import app.bouffetrack.domain.model.NovaGroup
import app.bouffetrack.domain.model.NutriScore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BarcodeComparisonTest {

    @Test
    fun concordantSources_areMarkedConsistentAndBothPreserved() {
        val off = BarcodeCandidate(
            sourceId = "OFF",
            sourceName = "Open Food Facts",
            sourceBadge = "OFF",
            food = FoodItem(
                name = "Biscottes complètes",
                brand = "Heudebert",
                barcode = "3017760000010",
                caloriesPer100g = 405.0,
                proteinPer100g = 11.5,
                carbsPer100g = 71.0,
                fatPer100g = 6.5,
                nutriScore = NutriScore.A,
                source = FoodSource.OPEN_FOOD_FACTS
            )
        )
        val usda = BarcodeCandidate(
            sourceId = "USDA",
            sourceName = "USDA FoodData",
            sourceBadge = "USDA",
            food = FoodItem(
                name = "Whole wheat rusks",
                brand = "Heudebert",
                barcode = "3017760000010",
                caloriesPer100g = 412.0,
                proteinPer100g = 11.0,
                carbsPer100g = 72.0,
                fatPer100g = 6.8,
                source = FoodSource.USDA
            )
        )

        val result = BarcodeComparator.analyze("3017760000010", listOf(off, usda))

        assertTrue(result.hasMultipleSources)
        assertTrue(result.isConsistent)
        assertEquals(2, result.candidates.size)
        assertEquals("OFF", result.candidates.first().sourceId)
    }

    @Test
    fun divergentSources_flagDiscrepancyAndExplainGap() {
        val off = BarcodeCandidate(
            sourceId = "OFF",
            sourceName = "Open Food Facts",
            sourceBadge = "OFF",
            food = FoodItem(
                name = "Yaourt Grec",
                barcode = "1234567890123",
                caloriesPer100g = 120.0,
                proteinPer100g = 9.0,
                carbsPer100g = 4.0,
                fatPer100g = 8.0,
                source = FoodSource.OPEN_FOOD_FACTS
            )
        )
        val usda = BarcodeCandidate(
            sourceId = "USDA",
            sourceName = "USDA FoodData",
            sourceBadge = "USDA",
            food = FoodItem(
                name = "Greek Yogurt 0%",
                barcode = "1234567890123",
                caloriesPer100g = 59.0,
                proteinPer100g = 10.0,
                carbsPer100g = 3.6,
                fatPer100g = 0.4,
                source = FoodSource.USDA
            )
        )

        val result = BarcodeComparator.analyze("1234567890123", listOf(off, usda))

        assertTrue(result.hasMultipleSources)
        assertFalse(result.isConsistent)
        assertTrue(result.divergenceSummary.contains("kcal/100g"))
        assertTrue(result.divergenceSummary.contains("Lip."))
    }

    @Test
    fun identicalLocalCache_isDeduplicatedAgainstRemote() {
        val food = FoodItem(
            name = "Flocons d'avoine",
            barcode = "3017760000099",
            caloriesPer100g = 370.0,
            proteinPer100g = 13.0,
            carbsPer100g = 59.0,
            fatPer100g = 7.0,
            packageQuantityGrams = 500.0,
            source = FoodSource.OPEN_FOOD_FACTS
        )
        val off = BarcodeCandidate("OFF", "Open Food Facts", "OFF", food)
        val local = BarcodeCandidate("LOCAL", "Ta fiche enregistrée", "Local", food)

        val result = BarcodeComparator.analyze("3017760000099", listOf(off, local))

        assertEquals(1, result.candidates.size)
        assertEquals("OFF", result.candidates.first().sourceId)
    }

    @Test
    fun dishHistory_countsOccurrencesPerMealTypeAccurately() {
        val biscottes = DishHistoryItem(
            foodName = "Biscottes complètes",
            brand = "Heudebert",
            source = FoodSource.OPEN_FOOD_FACTS,
            lastQuantityGrams = 40.0,
            lastCaloriesKcal = 160.0,
            lastProteinGrams = 4.5,
            lastCarbsGrams = 28.0,
            lastSugarsGrams = 3.0,
            lastFatGrams = 2.6,
            lastSaturatedFatGrams = 0.5,
            lastFiberGrams = 3.2,
            lastSaltGrams = 0.4,
            nutriScore = NutriScore.A,
            novaGroup = NovaGroup.GROUP_3,
            timesLogged = 5,
            lastTimestampMillis = 1000L,
            lastMealType = MealType.BREAKFAST,
            mealTypeCounts = mapOf(MealType.BREAKFAST to 4, MealType.SNACK to 1)
        )
        val vinBlanc = DishHistoryItem(
            foodName = "Vin blanc sec",
            brand = "",
            source = FoodSource.CIQUAL,
            lastQuantityGrams = 150.0,
            lastCaloriesKcal = 123.0,
            lastProteinGrams = 0.0,
            lastCarbsGrams = 3.0,
            lastSugarsGrams = 2.0,
            lastFatGrams = 0.0,
            lastSaturatedFatGrams = 0.0,
            lastFiberGrams = 0.0,
            lastSaltGrams = 0.0,
            nutriScore = NutriScore.UNKNOWN,
            novaGroup = NovaGroup.GROUP_3,
            timesLogged = 2,
            lastTimestampMillis = 2000L,
            lastMealType = MealType.DINNER,
            mealTypeCounts = mapOf(MealType.DINNER to 2)
        )

        val breakfastItems = listOf(biscottes, vinBlanc).filter { it.countForMeal(MealType.BREAKFAST) > 0 }
        assertEquals(1, breakfastItems.size)
        assertEquals("Biscottes complètes", breakfastItems.first().foodName)
        assertEquals(4, biscottes.countForMeal(MealType.BREAKFAST))
        assertEquals(0, vinBlanc.countForMeal(MealType.BREAKFAST))
    }
}
