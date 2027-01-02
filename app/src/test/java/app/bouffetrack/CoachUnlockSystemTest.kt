package app.bouffetrack

import app.bouffetrack.domain.model.DailyGoals
import app.bouffetrack.domain.model.DailyHealthMetrics
import app.bouffetrack.domain.model.FoodSource
import app.bouffetrack.domain.model.MealEntry
import app.bouffetrack.domain.model.MealType
import app.bouffetrack.domain.util.CoachRewardId
import app.bouffetrack.domain.util.CoachUnlockSystem
import app.bouffetrack.domain.util.NutritionQualityCalculator
import app.bouffetrack.domain.util.StreakStats
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CoachUnlockSystemTest {

    @Test
    fun specialScenesStayLockedAtStartAndUnlockOnGoals() {
        val goals = DailyGoals(caloriesKcal = 2100, proteinGrams = 120)
        val emptySummary = NutritionQualityCalculator.summarize("2026-12-30", emptyList(), goals)

        val initial = CoachUnlockSystem.evaluate(
            summary = emptySummary,
            goals = goals,
            streak = StreakStats(currentStreakDays = 1, totalLoggedDays = 1),
            healthMetrics = DailyHealthMetrics(date = "2026-12-30", steps = 2000L, activeCaloriesBurned = 90.0),
            savedMealsCount = 0,
            aiPhotoDishesCount = 0,
            persistedUnlockedKeys = emptySet()
        )
        assertFalse(initial.isUnlocked(CoachRewardId.SHOWER))
        assertFalse(initial.isUnlocked(CoachRewardId.FOOTBALL))

        // Hit protein goal (>= 85% of 120g = 102g) + 6500 steps -> unlocks SHOWER & FOOTBALL
        val strongEntry = MealEntry(
            date = "2026-12-30",
            timestampMillis = 1L,
            mealType = MealType.LUNCH,
            foodName = "Poulet & légumes",
            source = FoodSource.MANUAL,
            quantityGrams = 400.0,
            caloriesKcal = 700.0,
            proteinGrams = 105.0,
            carbsGrams = 45.0,
            fatGrams = 14.0,
            fiberGrams = 12.0
        )
        val strongSummary = NutritionQualityCalculator.summarize("2026-12-30", listOf(strongEntry), goals)
        val unlocked = CoachUnlockSystem.evaluate(
            summary = strongSummary,
            goals = goals,
            streak = StreakStats(currentStreakDays = 2, totalLoggedDays = 2),
            healthMetrics = DailyHealthMetrics(date = "2026-12-30", steps = 6500L, activeCaloriesBurned = 310.0),
            savedMealsCount = 2,
            aiPhotoDishesCount = 1,
            persistedUnlockedKeys = emptySet()
        )
        assertTrue(unlocked.isUnlocked(CoachRewardId.SHOWER))
        assertTrue(unlocked.isUnlocked(CoachRewardId.FOOTBALL))
        assertTrue(unlocked.isUnlocked(CoachRewardId.KITCHEN_APRON))
        assertTrue(CoachRewardId.SHOWER in unlocked.newlyUnlocked)
    }

    @Test
    fun persistedUnlockRemainsInCollectionWhileDailyChallengeResets() {
        val goals = DailyGoals()
        val emptySummary = NutritionQualityCalculator.summarize("2026-12-31", emptyList(), goals)
        val nextDay = CoachUnlockSystem.evaluate(
            summary = emptySummary,
            goals = goals,
            streak = StreakStats(currentStreakDays = 1, totalLoggedDays = 1),
            healthMetrics = null,
            savedMealsCount = 0,
            aiPhotoDishesCount = 0,
            persistedUnlockedKeys = setOf(CoachRewardId.SHOWER.storageKey)
        )
        // Permanent collection retains SHOWER
        assertTrue(nextDay.isUnlocked(CoachRewardId.SHOWER))
        assertFalse(CoachRewardId.SHOWER in nextDay.newlyUnlocked)
        // Daily challenge resets fresh on the new empty day
        assertFalse(nextDay.isUnlockedForDay(CoachRewardId.SHOWER))
        assertTrue(nextDay.dayUnlockedCount == 0)
    }

    @Test
    fun loggingTwoMealsUnlocksKitchenAndThreeControlledMealsUnlocksRunningVideo() {
        val goals = DailyGoals(caloriesKcal = 2100, proteinGrams = 120)
        val entries = listOf(
            MealEntry(
                date = "2026-12-31",
                timestampMillis = 1L,
                mealType = MealType.BREAKFAST,
                foodName = "Porridge protéiné",
                source = FoodSource.MANUAL,
                quantityGrams = 250.0,
                caloriesKcal = 420.0,
                proteinGrams = 28.0,
                carbsGrams = 48.0,
                fatGrams = 10.0,
                fiberGrams = 8.0
            ),
            MealEntry(
                date = "2026-12-31",
                timestampMillis = 2L,
                mealType = MealType.LUNCH,
                foodName = "Saumon riz brocolis",
                source = FoodSource.MANUAL,
                quantityGrams = 400.0,
                caloriesKcal = 680.0,
                proteinGrams = 44.0,
                carbsGrams = 62.0,
                fatGrams = 22.0,
                fiberGrams = 9.0
            ),
            MealEntry(
                date = "2026-12-31",
                timestampMillis = 3L,
                mealType = MealType.DINNER,
                foodName = "Poulet lentilles",
                source = FoodSource.MANUAL,
                quantityGrams = 380.0,
                caloriesKcal = 620.0,
                proteinGrams = 50.0,
                carbsGrams = 58.0,
                fatGrams = 14.0,
                fiberGrams = 11.0
            )
        )
        val summary = NutritionQualityCalculator.summarize("2026-12-31", entries, goals)
        val result = CoachUnlockSystem.evaluate(
            summary = summary,
            goals = goals,
            streak = StreakStats(currentStreakDays = 1, totalLoggedDays = 1),
            healthMetrics = null,
            savedMealsCount = 0,
            aiPhotoDishesCount = 0,
            persistedUnlockedKeys = emptySet()
        )
        assertTrue(result.isUnlockedForDay(CoachRewardId.KITCHEN_APRON))
        assertTrue(result.isUnlockedForDay(CoachRewardId.SHOWER))
        assertTrue(result.isUnlockedForDay(CoachRewardId.RUNNING_SWEAT))
        assertTrue(result.isUnlockedForDay(CoachRewardId.GYM_SHIRTLESS))
        assertTrue(result.isUnlockedForDay(CoachRewardId.POOL_SWIM))
        assertTrue(result.isUnlockedForDay(CoachRewardId.PULLUPS_PARK))
    }

    @Test
    fun eliteChallengesUnlockBoxingAndHammamScenes() {
        val goals = DailyGoals(caloriesKcal = 2000, proteinGrams = 120)
        val entries = listOf(
            MealEntry(
                date = "2027-01-02",
                timestampMillis = 1L,
                mealType = MealType.BREAKFAST,
                foodName = "Flocons d'avoine & fromage blanc",
                source = FoodSource.CIQUAL,
                quantityGrams = 300.0,
                caloriesKcal = 550.0,
                proteinGrams = 35.0,
                carbsGrams = 65.0,
                fatGrams = 12.0,
                fiberGrams = 10.0,
                saltGrams = 0.6
            ),
            MealEntry(
                date = "2027-01-02",
                timestampMillis = 2L,
                mealType = MealType.LUNCH,
                foodName = "Saumon quinoa brocolis",
                source = FoodSource.CIQUAL,
                quantityGrams = 420.0,
                caloriesKcal = 720.0,
                proteinGrams = 45.0,
                carbsGrams = 68.0,
                fatGrams = 22.0,
                fiberGrams = 10.0,
                saltGrams = 1.2
            ),
            MealEntry(
                date = "2027-01-02",
                timestampMillis = 3L,
                mealType = MealType.DINNER,
                foodName = "Poulet lentilles légumes",
                source = FoodSource.CIQUAL,
                quantityGrams = 400.0,
                caloriesKcal = 630.0,
                proteinGrams = 46.0,
                carbsGrams = 60.0,
                fatGrams = 14.0,
                fiberGrams = 12.0,
                saltGrams = 1.1
            )
        )
        val summary = NutritionQualityCalculator.summarize("2027-01-02", entries, goals)
        val result = CoachUnlockSystem.evaluate(
            summary = summary,
            goals = goals,
            streak = StreakStats(currentStreakDays = 10, totalLoggedDays = 10),
            healthMetrics = DailyHealthMetrics(date = "2027-01-02", steps = 10500L, activeCaloriesBurned = 450.0),
            savedMealsCount = 2,
            aiPhotoDishesCount = 3,
            persistedUnlockedKeys = emptySet()
        )
        assertTrue(result.isUnlockedForDay(CoachRewardId.BOXING_RING))
        assertTrue(result.isUnlockedForDay(CoachRewardId.PULLUPS_PARK))
        assertTrue(result.isUnlockedForDay(CoachRewardId.POOL_SWIM))
        assertTrue(result.isUnlockedForDay(CoachRewardId.HAMMAM_STEAM))
        assertTrue(result.isUnlockedForDay(CoachRewardId.MORNING_COFFEE))
    }

    @Test
    fun playfulBoxerScenesUnlockOnBreakfastFlexSofaAndFourMeals() {
        val goals = DailyGoals(caloriesKcal = 2000, proteinGrams = 120)
        val entries = listOf(
            MealEntry(
                date = "2027-01-02",
                timestampMillis = 1L,
                mealType = MealType.BREAKFAST,
                foodName = "Omelette & avoine",
                source = FoodSource.CIQUAL,
                quantityGrams = 280.0,
                caloriesKcal = 450.0,
                proteinGrams = 32.0,
                carbsGrams = 42.0,
                fatGrams = 14.0,
                fiberGrams = 8.0,
                saltGrams = 0.7
            ),
            MealEntry(
                date = "2027-01-02",
                timestampMillis = 2L,
                mealType = MealType.LUNCH,
                foodName = "Dinde quinoa brocolis",
                source = FoodSource.CIQUAL,
                quantityGrams = 400.0,
                caloriesKcal = 620.0,
                proteinGrams = 48.0,
                carbsGrams = 60.0,
                fatGrams = 14.0,
                fiberGrams = 10.0,
                saltGrams = 1.0
            ),
            MealEntry(
                date = "2027-01-02",
                timestampMillis = 3L,
                mealType = MealType.SNACK,
                foodName = "Skyr & amandes",
                source = FoodSource.CIQUAL,
                quantityGrams = 200.0,
                caloriesKcal = 240.0,
                proteinGrams = 24.0,
                carbsGrams = 12.0,
                fatGrams = 10.0,
                fiberGrams = 4.0,
                saltGrams = 0.2
            ),
            MealEntry(
                date = "2027-01-02",
                timestampMillis = 4L,
                mealType = MealType.DINNER,
                foodName = "Cabillaud lentilles légumes",
                source = FoodSource.CIQUAL,
                quantityGrams = 380.0,
                caloriesKcal = 550.0,
                proteinGrams = 42.0,
                carbsGrams = 55.0,
                fatGrams = 10.0,
                fiberGrams = 12.0,
                saltGrams = 0.9
            )
        )
        val summary = NutritionQualityCalculator.summarize("2027-01-02", entries, goals)
        val result = CoachUnlockSystem.evaluate(
            summary = summary,
            goals = goals,
            streak = StreakStats(currentStreakDays = 3, totalLoggedDays = 5),
            healthMetrics = DailyHealthMetrics(date = "2027-01-02", steps = 12500L, activeCaloriesBurned = 460.0),
            savedMealsCount = 1,
            aiPhotoDishesCount = 1,
            persistedUnlockedKeys = emptySet()
        )
        assertTrue(result.isUnlockedForDay(CoachRewardId.MORNING_COFFEE))
        assertTrue(result.isUnlockedForDay(CoachRewardId.BEDROOM_STRETCH))
        assertTrue(result.isUnlockedForDay(CoachRewardId.MIRROR_FLEX))
        assertTrue(result.isUnlockedForDay(CoachRewardId.SOFA_TEASE))
    }
}
