package app.bouffetrack

import app.bouffetrack.domain.model.DishHistoryItem
import app.bouffetrack.domain.model.FoodSource
import app.bouffetrack.domain.model.MealType
import app.bouffetrack.domain.model.NovaGroup
import app.bouffetrack.domain.model.NutriScore
import org.junit.Assert.assertEquals
import org.junit.Test

class DishHistoryTest {

    @Test
    fun `relogging dish scales nutrition proportionally to chosen grams`() {
        val dish = DishHistoryItem(
            foodName = "Pavé de saumon grillé",
            brand = "Assiette saumon",
            source = FoodSource.AI_PHOTO,
            lastQuantityGrams = 150.0,
            lastCaloriesKcal = 300.0,
            lastProteinGrams = 33.0,
            lastCarbsGrams = 0.0,
            lastSugarsGrams = 0.0,
            lastFatGrams = 18.0,
            lastSaturatedFatGrams = 3.6,
            lastFiberGrams = 0.0,
            lastSaltGrams = 0.3,
            nutriScore = NutriScore.A,
            novaGroup = NovaGroup.GROUP_1,
            timesLogged = 3,
            lastTimestampMillis = 1_700_000_000_000
        )

        val relogged = dish.toMealEntry(date = "2026-12-30", mealType = MealType.DINNER, quantityGrams = 225.0)
        assertEquals(MealType.DINNER, relogged.mealType)
        assertEquals(225.0, relogged.quantityGrams, 0.01)
        assertEquals(450.0, relogged.caloriesKcal, 0.01)
        assertEquals(49.5, relogged.proteinGrams, 0.01)
        assertEquals(27.0, relogged.fatGrams, 0.01)
    }
}
