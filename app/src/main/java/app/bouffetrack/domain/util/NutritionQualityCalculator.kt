package app.bouffetrack.domain.util

import app.bouffetrack.domain.model.DailyGoals
import app.bouffetrack.domain.model.DailySummary
import app.bouffetrack.domain.model.MealEntry
import app.bouffetrack.domain.model.NovaGroup
import app.bouffetrack.domain.model.NutriScore
import kotlin.math.roundToInt

object NutritionQualityCalculator {

    fun summarize(date: String, entries: List<MealEntry>, goals: DailyGoals = DailyGoals()): DailySummary {
        val totalCalories = entries.sumOf { it.caloriesKcal }
        val totalProtein = entries.sumOf { it.proteinGrams }
        val totalCarbs = entries.sumOf { it.carbsGrams }
        val totalSugars = entries.sumOf { it.sugarsGrams }
        val totalFat = entries.sumOf { it.fatGrams }
        val totalSatFat = entries.sumOf { it.saturatedFatGrams }
        val totalFiber = entries.sumOf { it.fiberGrams }
        val totalSalt = entries.sumOf { it.saltGrams }

        val nutriCounts = entries
            .filter { it.nutriScore != NutriScore.UNKNOWN }
            .groupingBy { it.nutriScore }
            .eachCount()

        val novaCounts = entries
            .filter { it.novaGroup != NovaGroup.UNKNOWN }
            .groupingBy { it.novaGroup }
            .eachCount()

        val ultraProcessedShare = computeUltraProcessedShare(entries)
        val qualityScore = computeQualityScore(
            entries = entries,
            totalCalories = totalCalories,
            totalProtein = totalProtein,
            totalFiber = totalFiber,
            totalSugars = totalSugars,
            totalSatFat = totalSatFat,
            totalSalt = totalSalt,
            ultraProcessedSharePercent = ultraProcessedShare,
            goals = goals
        )

        return DailySummary(
            date = date,
            entries = entries,
            totalCalories = totalCalories,
            totalProtein = totalProtein,
            totalCarbs = totalCarbs,
            totalSugars = totalSugars,
            totalFat = totalFat,
            totalSaturatedFat = totalSatFat,
            totalFiber = totalFiber,
            totalSalt = totalSalt,
            qualityScore = qualityScore,
            ultraProcessedSharePercent = ultraProcessedShare,
            nutriScoreCounts = nutriCounts,
            novaCounts = novaCounts
        )
    }

    private fun computeUltraProcessedShare(entries: List<MealEntry>): Int {
        val knownNovaEntries = entries.filter { it.novaGroup != NovaGroup.UNKNOWN }
        if (knownNovaEntries.isEmpty()) return 0
        val totalKcal = knownNovaEntries.sumOf { it.caloriesKcal.coerceAtLeast(1.0) }
        val ultraKcal = knownNovaEntries
            .filter { it.novaGroup == NovaGroup.GROUP_4 }
            .sumOf { it.caloriesKcal.coerceAtLeast(1.0) }
        return ((ultraKcal / totalKcal) * 100.0).roundToInt().coerceIn(0, 100)
    }

    /**
     * Score nutritionnel global sur 100 centré sur la valeur nutritionnelle réelle :
     * - Protéines & densité protéique (25 pts)
     * - Modération sucres, graisses saturées & sel (25 pts)
     * - Apport en fibres (20 pts)
     * - Qualité Nutri-Score moyenne (20 pts)
     * - Bonus aliments peu transformés / NOVA (10 pts max — secondaire)
     */
    private fun computeQualityScore(
        entries: List<MealEntry>,
        totalCalories: Double,
        totalProtein: Double,
        totalFiber: Double,
        totalSugars: Double,
        totalSatFat: Double,
        totalSalt: Double,
        ultraProcessedSharePercent: Int,
        goals: DailyGoals
    ): Int {
        if (entries.isEmpty()) return 0

        // 1. Densité et atteinte protéique (0..25)
        // Évalue la part de calories issues des protéines (repère 18-30% selon objectifs) + progression objectif
        val proteinKcalShare = if (totalCalories > 0) (totalProtein * 4.0) / totalCalories else 0.0
        val proteinDensityScore = (proteinKcalShare / 0.22).coerceIn(0.0, 1.0) * 15.0
        val proteinGoalScore = (totalProtein / goals.proteinGrams.coerceAtLeast(40)).coerceIn(0.0, 1.0) * 10.0
        val proteinPoints = proteinDensityScore + proteinGoalScore

        // 2. Modération sucres, graisses saturées & sel (0..25)
        var moderationPoints = 25.0
        if (totalCalories > 0) {
            val sugarRatio = totalSugars / 50.0 // repère OMS ~50g
            if (sugarRatio > 0.9) {
                moderationPoints -= ((sugarRatio - 0.9) * 10.0).coerceAtMost(10.0)
            }
            val satFatRatio = totalSatFat / 22.0 // repère ~22g/j
            if (satFatRatio > 0.9) {
                moderationPoints -= ((satFatRatio - 0.9) * 8.0).coerceAtMost(8.0)
            }
            val saltRatio = totalSalt / 5.0 // repère OMS 5g
            if (saltRatio > 0.9) {
                moderationPoints -= ((saltRatio - 0.9) * 7.0).coerceAtMost(7.0)
            }
        }

        // 3. Apport en fibres (0..20)
        val fiberTarget = goals.fiberGrams.coerceAtLeast(10).toDouble()
        val fiberPoints = (totalFiber / fiberTarget).coerceIn(0.0, 1.0) * 20.0

        // 4. Nutri-Score pondéré par les calories (0..20)
        val knownNutri = entries.filter { it.nutriScore != NutriScore.UNKNOWN }
        val nutriPoints = if (knownNutri.isNotEmpty()) {
            val weightSum = knownNutri.sumOf { it.caloriesKcal.coerceAtLeast(10.0) }
            val weighted = knownNutri.sumOf { entry ->
                val gradeVal = when (entry.nutriScore) {
                    NutriScore.A -> 1.0
                    NutriScore.B -> 0.8
                    NutriScore.C -> 0.55
                    NutriScore.D -> 0.3
                    NutriScore.E -> 0.1
                    NutriScore.UNKNOWN -> 0.6
                }
                gradeVal * entry.caloriesKcal.coerceAtLeast(10.0)
            }
            (weighted / weightSum) * 20.0
        } else {
            13.0
        }

        // 5. Bonus secondaire NOVA (0..10)
        val novaPoints = ((100 - ultraProcessedSharePercent) / 100.0) * 10.0

        return (proteinPoints + moderationPoints + fiberPoints + nutriPoints + novaPoints)
            .roundToInt()
            .coerceIn(0, 100)
    }
}
