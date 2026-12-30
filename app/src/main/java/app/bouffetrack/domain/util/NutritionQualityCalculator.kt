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
            totalFiber = totalFiber,
            totalSugars = totalSugars,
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
     * Calcule un score de qualité alimentaire sur 100 combinant :
     * - Part d'aliments bruts vs ultra-transformés (NOVA)
     * - Qualité moyenne Nutri-Score pondérée par les calories
     * - Apport en fibres par rapport à l'objectif
     * - Modération sucres et sel
     */
    private fun computeQualityScore(
        entries: List<MealEntry>,
        totalCalories: Double,
        totalFiber: Double,
        totalSugars: Double,
        totalSalt: Double,
        ultraProcessedSharePercent: Int,
        goals: DailyGoals
    ): Int {
        if (entries.isEmpty()) return 0

        // 1. Score Nutri-Score pondéré (0..40)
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
            (weighted / weightSum) * 40.0
        } else {
            24.0 // neutre si non renseigné
        }

        // 2. Score NOVA / degré de transformation (0..30)
        val novaPoints = ((100 - ultraProcessedSharePercent) / 100.0) * 30.0

        // 3. Score Fibres (0..20)
        val fiberTarget = goals.fiberGrams.coerceAtLeast(10).toDouble()
        val fiberRatio = (totalFiber / fiberTarget).coerceIn(0.0, 1.0)
        val fiberPoints = fiberRatio * 20.0

        // 4. Score Modération sucres & sel (0..10)
        var moderationPoints = 10.0
        if (totalCalories > 0) {
            val sugarRatio = totalSugars / 50.0 // repère OMS ~50g
            if (sugarRatio > 1.0) {
                moderationPoints -= ((sugarRatio - 1.0) * 5.0).coerceAtMost(5.0)
            }
            val saltRatio = totalSalt / 5.0 // repère OMS 5g
            if (saltRatio > 1.0) {
                moderationPoints -= ((saltRatio - 1.0) * 5.0).coerceAtMost(5.0)
            }
        }

        return (nutriPoints + novaPoints + fiberPoints + moderationPoints)
            .roundToInt()
            .coerceIn(0, 100)
    }
}
