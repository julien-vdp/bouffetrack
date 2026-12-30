package app.bouffetrack.domain.util

import app.bouffetrack.domain.model.DailyGoals
import app.bouffetrack.domain.model.FitnessGoal
import app.bouffetrack.domain.model.UserBodyProfile
import kotlin.math.roundToInt

data class CalculatedGoalPlan(
    val bmrKcal: Int,
    val tdeeKcal: Int,
    val goals: DailyGoals,
    val explanationFr: String
)

/**
 * Scientific Mifflin-St Jeor calorie & macro calculator tailored to body profile and blood pressure monitoring.
 */
object CalorieGoalCalculator {

    fun calculate(profile: UserBodyProfile): CalculatedGoalPlan {
        val weight = profile.currentWeightKg.coerceIn(35.0, 250.0)
        val height = profile.heightCm.coerceIn(120, 230)
        val age = profile.ageYears.coerceIn(16, 100)

        // Mifflin-St Jeor BMR formula
        val sexOffset = if (profile.isMale) 5.0 else -161.0
        val bmr = (10.0 * weight + 6.25 * height - 5.0 * age + sexOffset).roundToInt()
        val tdee = (bmr * profile.activityLevel.multiplier).roundToInt()

        val rawTargetKcal = tdee + profile.fitnessGoal.calorieDeltaKcal
        val safeMinKcal = if (profile.isMale) 1500 else 1250
        val targetKcal = rawTargetKcal.coerceIn(safeMinKcal, 4500)

        // Use target weight for protein when losing weight significantly to avoid overshooting
        val refWeightForProtein = if (profile.fitnessGoal == FitnessGoal.FAT_LOSS && profile.targetWeightKg in 40.0..weight) {
            (weight + profile.targetWeightKg) / 2.0
        } else {
            weight
        }
        val proteinG = (refWeightForProtein * profile.fitnessGoal.proteinPerKg).roundToInt().coerceIn(70, 240)
        val fatG = (weight * 0.85).roundToInt().coerceIn(45, 130)
        val remainingKcalForCarbs = (targetKcal - (proteinG * 4) - (fatG * 9)).coerceAtLeast(320)
        val carbsG = (remainingKcalForCarbs / 4.0).roundToInt().coerceIn(80, 550)
        val fiberG = if (targetKcal >= 2400) 35 else 30

        val bpNote = if (profile.monitorsBloodPressure) {
            " Avec suivi tension, vise < 5 g de sel/jour et mise sur les fibres & légumes riches en potassium."
        } else {
            ""
        }
        val explanation = "Métabolisme de base $bmr kcal · Dépense estimée $tdee kcal/j → objectif $targetKcal kcal/j (${profile.fitnessGoal.labelFr}).$bpNote"

        return CalculatedGoalPlan(
            bmrKcal = bmr,
            tdeeKcal = tdee,
            goals = DailyGoals(
                caloriesKcal = targetKcal,
                proteinGrams = proteinG,
                carbsGrams = carbsG,
                fatGrams = fatG,
                fiberGrams = fiberG
            ),
            explanationFr = explanation
        )
    }
}
