package app.bouffetrack

import app.bouffetrack.domain.model.FoodSource
import app.bouffetrack.domain.model.MealType
import app.bouffetrack.domain.model.SavedMeal
import app.bouffetrack.domain.model.SavedMealItem
import org.junit.Assert.assertEquals
import org.junit.Test

class SavedMealModelsTest {

    @Test
    fun savedMealTotalsAndScaledLoggingWorkCorrectly() {
        val meal = SavedMeal(
            id = 1L,
            name = "Mon petit-déjeuner",
            defaultMealType = MealType.BREAKFAST,
            source = FoodSource.MANUAL,
            items = listOf(
                SavedMealItem(
                    foodName = "Skyr nature",
                    quantityGrams = 200.0,
                    caloriesKcal = 126.0,
                    proteinGrams = 20.0,
                    carbsGrams = 8.0,
                    fatGrams = 0.4,
                    fiberGrams = 0.0
                ),
                SavedMealItem(
                    foodName = "Flocons d'avoine",
                    quantityGrams = 60.0,
                    caloriesKcal = 225.0,
                    proteinGrams = 8.0,
                    carbsGrams = 36.0,
                    fatGrams = 4.2,
                    fiberGrams = 6.0
                )
            )
        )

        assertEquals(351.0, meal.totalCalories, 0.01)
        assertEquals(28.0, meal.totalProtein, 0.01)
        assertEquals(6.0, meal.totalFiber, 0.01)

        val entries = meal.toMealEntries(date = "2026-12-30", mealType = MealType.BREAKFAST, scale = 1.5)
        assertEquals(2, entries.size)
        assertEquals(300.0, entries[0].quantityGrams, 0.01)
        assertEquals(189.0, entries[0].caloriesKcal, 0.01)
        assertEquals(90.0, entries[1].quantityGrams, 0.01)
        assertEquals(9.0, entries[1].fiberGrams, 0.01)
    }
}
