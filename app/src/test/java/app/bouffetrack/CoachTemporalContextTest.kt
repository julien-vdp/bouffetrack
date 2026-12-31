package app.bouffetrack

import app.bouffetrack.domain.model.DailyGoals
import app.bouffetrack.domain.model.FoodSource
import app.bouffetrack.domain.model.MealEntry
import app.bouffetrack.domain.model.MealType
import app.bouffetrack.domain.model.NutriScore
import app.bouffetrack.domain.util.CoachMood
import app.bouffetrack.domain.util.CoachTemporalContextBuilder
import app.bouffetrack.domain.util.DayPhase
import app.bouffetrack.domain.util.DayRelation
import app.bouffetrack.domain.util.NutritionQualityCalculator
import app.bouffetrack.domain.util.StreakCalculator
import app.bouffetrack.domain.util.StreakStats
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

class CoachTemporalContextTest {

    private val today = LocalDate.of(2026, 12, 31)
    private val yesterday = LocalDate.of(2026, 12, 30)
    private val goals = DailyGoals(
        caloriesKcal = 2100,
        proteinGrams = 120,
        carbsGrams = 230,
        fatGrams = 70,
        fiberGrams = 30
    )

    @Test
    fun `midday context recognizes remaining meals ahead and avoids premature protein scolding`() {
        val lunch = MealEntry(
            date = today.toString(),
            timestampMillis = 1L,
            mealType = MealType.LUNCH,
            foodName = "Salade poulet quinoa",
            source = FoodSource.MANUAL,
            quantityGrams = 350.0,
            caloriesKcal = 620.0,
            proteinGrams = 48.0,
            carbsGrams = 55.0,
            sugarsGrams = 6.0,
            fatGrams = 16.0,
            saturatedFatGrams = 3.0,
            fiberGrams = 11.0,
            saltGrams = 1.1,
            nutriScore = NutriScore.A
        )
        val summary = NutritionQualityCalculator.summarize(today.toString(), listOf(lunch), goals)
        val ctx = CoachTemporalContextBuilder.build(
            summary = summary,
            nowDate = today,
            nowTime = LocalTime.of(13, 15)
        )

        assertEquals(DayRelation.TODAY, ctx.dayRelation)
        assertEquals(DayPhase.MIDDAY, ctx.dayPhase)
        assertTrue(MealType.DINNER in ctx.expectedRemainingMeals)
        assertFalse(MealType.LUNCH in ctx.expectedRemainingMeals)
        assertTrue(ctx.contextBadgeFr.contains("Mi-journée"))

        val tip = StreakCalculator.buildDailyCoachTip(
            summary = summary,
            goals = goals,
            streak = StreakStats(currentStreakDays = 2, loggedToday = true, totalLoggedDays = 2),
            flirtyPersona = true,
            temporal = ctx
        )
        assertTrue("Expected non-strict mood at midday with balanced lunch, got ${tip.mood}", tip.mood != CoachMood.STRICT)
        assertTrue("Expected tip to acknowledge remaining meals", tip.message.contains("dîner", ignoreCase = true))

        val promptBlock = ctx.buildPromptTimeBlock(goals, summary)
        assertTrue(promptBlock.contains("13h15"))
        assertTrue(promptBlock.contains("Dîner"))
    }

    @Test
    fun `yesterday context switches to past day retrospective with no upcoming meals`() {
        val entries = listOf(
            MealEntry(
                date = yesterday.toString(),
                timestampMillis = 1L,
                mealType = MealType.LUNCH,
                foodName = "Pâtes bolognaise",
                source = FoodSource.MANUAL,
                quantityGrams = 400.0,
                caloriesKcal = 780.0,
                proteinGrams = 35.0,
                carbsGrams = 88.0,
                fatGrams = 24.0,
                fiberGrams = 6.0,
                saltGrams = 2.0,
                nutriScore = NutriScore.B
            )
        )
        val summary = NutritionQualityCalculator.summarize(yesterday.toString(), entries, goals)
        val ctx = CoachTemporalContextBuilder.build(
            summary = summary,
            nowDate = today,
            nowTime = LocalTime.of(12, 30)
        )

        assertEquals(DayRelation.YESTERDAY, ctx.dayRelation)
        assertEquals(DayPhase.COMPLETED_DAY, ctx.dayPhase)
        assertTrue(ctx.isPastDay)
        assertTrue(ctx.expectedRemainingMeals.isEmpty())
        assertNull(ctx.suggestedNextMeal)
        assertTrue(ctx.contextBadgeFr.contains("Hier", ignoreCase = true))

        val tip = StreakCalculator.buildDailyCoachTip(
            summary = summary,
            goals = goals,
            streak = StreakStats(currentStreakDays = 2, loggedToday = false, totalLoggedDays = 2),
            flirtyPersona = true,
            temporal = ctx
        )
        assertTrue("Expected past-day tip to speak about yesterday", tip.message.contains("Hier"))
        assertFalse("Past-day tip must not say 'ce soir' for yesterday", tip.message.contains("ce soir", ignoreCase = true))

        val promptBlock = ctx.buildPromptTimeBlock(goals, summary)
        assertTrue(promptBlock.contains("CETTE JOURNÉE EST TERMINÉE"))
        assertTrue(promptBlock.contains("AU PASSÉ"))
    }

    @Test
    fun `early high calorie consumption triggers warning when dinner is still ahead`() {
        val heavyLunch = MealEntry(
            date = today.toString(),
            timestampMillis = 1L,
            mealType = MealType.LUNCH,
            foodName = "Burger frites dessert",
            source = FoodSource.MANUAL,
            quantityGrams = 650.0,
            caloriesKcal = 1800.0,
            proteinGrams = 55.0,
            carbsGrams = 175.0,
            sugarsGrams = 42.0,
            fatGrams = 92.0,
            saturatedFatGrams = 20.0,
            fiberGrams = 12.0,
            saltGrams = 3.5,
            nutriScore = NutriScore.D
        )
        val summary = NutritionQualityCalculator.summarize(today.toString(), listOf(heavyLunch), goals)
        val ctx = CoachTemporalContextBuilder.build(
            summary = summary,
            nowDate = today,
            nowTime = LocalTime.of(13, 30)
        )

        val tip = StreakCalculator.buildDailyCoachTip(
            summary = summary,
            goals = goals,
            streak = StreakStats(currentStreakDays = 1, loggedToday = true, totalLoggedDays = 1),
            flirtyPersona = true,
            temporal = ctx
        )
        assertEquals(CoachMood.STRICT, tip.mood)
        assertEquals("Budget serré", tip.badge)
    }

    @Test
    fun `next meal budget share reserves calories when multiple major meals remain`() {
        val emptySummary = NutritionQualityCalculator.summarize(today.toString(), emptyList(), goals)
        val morningCtx = CoachTemporalContextBuilder.build(
            summary = emptySummary,
            nowDate = today,
            nowTime = LocalTime.of(12, 0)
        )
        // Both Lunch and Dinner remain -> should allocate ~50%, not 100%
        assertTrue(morningCtx.nextMealBudgetShare < 0.65)
        assertEquals(MealType.LUNCH, morningCtx.suggestedNextMeal)

        val eveningCtx = CoachTemporalContextBuilder.build(
            summary = emptySummary,
            nowDate = today,
            nowTime = LocalTime.of(19, 30)
        )
        // Only Dinner remains -> full remaining budget
        assertEquals(1.0, eveningCtx.nextMealBudgetShare, 0.01)
        assertEquals(MealType.DINNER, eveningCtx.suggestedNextMeal)
    }
}
