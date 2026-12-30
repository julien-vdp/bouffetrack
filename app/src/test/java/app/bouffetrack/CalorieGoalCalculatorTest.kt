package app.bouffetrack

import app.bouffetrack.domain.model.ActivityLevel
import app.bouffetrack.domain.model.BloodPressureCategory
import app.bouffetrack.domain.model.FitnessGoal
import app.bouffetrack.domain.model.UserBodyProfile
import app.bouffetrack.domain.util.CalorieGoalCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CalorieGoalCalculatorTest {

    @Test
    fun calculatesRealisticGoalsForRecompAndBloodPressure() {
        val profile = UserBodyProfile(
            ageYears = 35,
            isMale = true,
            heightCm = 178,
            currentWeightKg = 80.0,
            targetWeightKg = 76.0,
            activityLevel = ActivityLevel.MODERATE,
            fitnessGoal = FitnessGoal.RECOMP,
            monitorsBloodPressure = true
        )
        val plan = CalorieGoalCalculator.calculate(profile)
        assertTrue(plan.bmrKcal in 1650..1850)
        assertTrue(plan.tdeeKcal > plan.bmrKcal)
        assertEquals(plan.tdeeKcal - 200, plan.goals.caloriesKcal)
        assertTrue(plan.goals.proteinGrams >= 130)
        assertTrue(plan.explanationFr.contains("5 g"))
    }

    @Test
    fun classifiesBloodPressureCorrectly() {
        assertEquals(BloodPressureCategory.OPTIMAL, BloodPressureCategory.classify(115, 74))
        assertEquals(BloodPressureCategory.NORMAL, BloodPressureCategory.classify(124, 81))
        assertEquals(BloodPressureCategory.HIGH_NORMAL, BloodPressureCategory.classify(135, 86))
        assertEquals(BloodPressureCategory.ELEVATED, BloodPressureCategory.classify(145, 92))
    }
}
