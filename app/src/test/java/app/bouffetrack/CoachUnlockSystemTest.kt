package app.bouffetrack

import app.bouffetrack.domain.model.DailyGoals
import app.bouffetrack.domain.model.DailyHealthMetrics
import app.bouffetrack.domain.model.FoodSource
import app.bouffetrack.domain.model.MealEntry
import app.bouffetrack.domain.model.MealType
import app.bouffetrack.domain.util.CoachRewardId
import app.bouffetrack.domain.util.CoachRewardRarity
import app.bouffetrack.domain.util.CoachUnlockSystem
import app.bouffetrack.domain.util.NutritionQualityCalculator
import app.bouffetrack.domain.util.StreakStats
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.MonthDay

class CoachUnlockSystemTest {

    @Test
    fun specialScenesStayLockedAtStartAndUnlockProgressively() {
        val goals = DailyGoals(caloriesKcal = 2100, proteinGrams = 120)
        val emptySummary = NutritionQualityCalculator.summarize("2027-01-02", emptyList(), goals)

        val initial = CoachUnlockSystem.evaluate(
            summary = emptySummary,
            goals = goals,
            streak = StreakStats(currentStreakDays = 1, totalLoggedDays = 1),
            healthMetrics = DailyHealthMetrics(date = "2027-01-02", steps = 2000L, activeCaloriesBurned = 90.0),
            savedMealsCount = 0,
            aiPhotoDishesCount = 0,
            persistedUnlockedKeys = emptySet()
        )
        assertEquals(0, initial.unlockedCount)
        assertEquals("Nouvelle recrue", initial.collectorRank.titleFr)
        assertFalse(initial.isUnlocked(CoachRewardId.SHOWER))
        assertFalse(initial.isUnlocked(CoachRewardId.SOFA_TEASE))
        assertTrue(CoachRewardId.SOFA_TEASE.rarity.isMysteryWhenLocked)
        assertTrue(CoachRewardId.VALENTINE_ROSE.rarity.isMysteryWhenLocked)

        // Two meals hitting 85% protein + 7500 steps + 1 saved meal unlocks starter & rare cards, NOT secret cards yet
        val entries = listOf(
            MealEntry(
                date = "2027-01-02",
                timestampMillis = 1L,
                mealType = MealType.BREAKFAST,
                foodName = "Omelette protéinée",
                source = FoodSource.MANUAL,
                quantityGrams = 200.0,
                caloriesKcal = 350.0,
                proteinGrams = 26.0,
                carbsGrams = 15.0,
                fatGrams = 16.0,
                fiberGrams = 4.0
            ),
            MealEntry(
                date = "2027-01-02",
                timestampMillis = 2L,
                mealType = MealType.LUNCH,
                foodName = "Poulet & légumes",
                source = FoodSource.MANUAL,
                quantityGrams = 400.0,
                caloriesKcal = 700.0,
                proteinGrams = 80.0,
                carbsGrams = 45.0,
                fatGrams = 14.0,
                fiberGrams = 10.0
            )
        )
        val strongSummary = NutritionQualityCalculator.summarize("2027-01-02", entries, goals)
        val unlocked = CoachUnlockSystem.evaluate(
            summary = strongSummary,
            goals = goals,
            streak = StreakStats(currentStreakDays = 2, totalLoggedDays = 2),
            healthMetrics = DailyHealthMetrics(date = "2027-01-02", steps = 7500L, activeCaloriesBurned = 310.0),
            savedMealsCount = 1,
            aiPhotoDishesCount = 1,
            persistedUnlockedKeys = emptySet(),
            hasHealthLog = true
        )
        assertTrue(unlocked.isUnlocked(CoachRewardId.KITCHEN_APRON))
        assertTrue(unlocked.isUnlocked(CoachRewardId.SHOWER))
        assertTrue(unlocked.isUnlocked(CoachRewardId.MORNING_COFFEE))
        assertTrue(unlocked.isUnlocked(CoachRewardId.FOOTBALL))
        assertTrue(unlocked.isUnlocked(CoachRewardId.POOL_SWIM))
        assertFalse(unlocked.isUnlocked(CoachRewardId.MIRROR_FLEX))
        assertFalse(unlocked.isUnlocked(CoachRewardId.VALENTINE_ROSE))
        assertTrue(CoachRewardId.SHOWER in unlocked.newlyUnlocked)
    }

    @Test
    fun persistedUnlockRemainsInCollectionWhileDailyChallengeResets() {
        val goals = DailyGoals()
        val emptySummary = NutritionQualityCalculator.summarize("2027-01-03", emptyList(), goals)
        val nextDay = CoachUnlockSystem.evaluate(
            summary = emptySummary,
            goals = goals,
            streak = StreakStats(currentStreakDays = 1, totalLoggedDays = 1),
            healthMetrics = null,
            savedMealsCount = 0,
            aiPhotoDishesCount = 0,
            persistedUnlockedKeys = setOf(CoachRewardId.SHOWER.storageKey)
        )
        assertTrue(nextDay.isUnlocked(CoachRewardId.SHOWER))
        assertFalse(CoachRewardId.SHOWER in nextDay.newlyUnlocked)
        assertFalse(nextDay.isUnlockedForDay(CoachRewardId.SHOWER))
        assertEquals(0, nextDay.dayUnlockedCount)
    }

    @Test
    fun seasonalValentineCardUnlocksDuringEventWindowAndSupportsYearWrap() {
        val goals = DailyGoals()
        val valentineEntry = MealEntry(
            date = "2027-02-14",
            timestampMillis = 1L,
            mealType = MealType.DINNER,
            foodName = "Saumon & asperges",
            source = FoodSource.MANUAL,
            quantityGrams = 300.0,
            caloriesKcal = 520.0,
            proteinGrams = 38.0,
            carbsGrams = 20.0,
            fatGrams = 24.0
        )
        val valentineSummary = NutritionQualityCalculator.summarize("2027-02-14", listOf(valentineEntry), goals)
        val result = CoachUnlockSystem.evaluate(
            summary = valentineSummary,
            goals = goals,
            streak = StreakStats(currentStreakDays = 1, totalLoggedDays = 1),
            healthMetrics = null,
            savedMealsCount = 0,
            aiPhotoDishesCount = 0,
            persistedUnlockedKeys = emptySet()
        )
        assertTrue(result.isUnlockedForDay(CoachRewardId.VALENTINE_ROSE))
        assertEquals(CoachRewardRarity.SEASONAL, CoachRewardId.VALENTINE_ROSE.rarity)

        // Verify year-wrap helper (e.g. Dec 31 -> Jan 5 for future New Year event)
        assertTrue(
            CoachUnlockSystem.isDateInSeasonWindow(
                LocalDate.of(2027, 1, 2),
                MonthDay.of(12, 31),
                MonthDay.of(1, 5)
            )
        )
        assertFalse(
            CoachUnlockSystem.isDateInSeasonWindow(
                LocalDate.of(2027, 1, 10),
                MonthDay.of(12, 31),
                MonthDay.of(1, 5)
            )
        )
    }

    @Test
    fun secretCardsUnlockOnEliteFullDayAndHighStreak() {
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
            streak = StreakStats(currentStreakDays = 14, totalLoggedDays = 20),
            healthMetrics = DailyHealthMetrics(date = "2027-01-02", steps = 11500L, activeCaloriesBurned = 460.0),
            savedMealsCount = 1,
            aiPhotoDishesCount = 3,
            persistedUnlockedKeys = emptySet(),
            hasHealthLog = true
        )
        assertTrue(result.isUnlockedForDay(CoachRewardId.SOFA_TEASE))
        assertTrue(result.isUnlockedForDay(CoachRewardId.MIRROR_FLEX))
        assertTrue(result.isUnlockedForDay(CoachRewardId.HAMMAM_STEAM))
        assertTrue(result.isUnlockedForDay(CoachRewardId.VALENTINE_ROSE))
        assertTrue(result.unlockedCount >= 14)
        assertEquals("Légende de Karim", result.collectorRank.titleFr)
    }
}
