package app.bouffetrack.domain.model

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

data class BarcodeCandidate(
    val sourceId: String,
    val sourceName: String,
    val sourceBadge: String,
    val food: FoodItem
) {
    val hasNutrition: Boolean
        get() = food.caloriesPer100g > 0.0 ||
            food.proteinPer100g > 0.0 ||
            food.carbsPer100g > 0.0 ||
            food.fatPer100g > 0.0
}

data class BarcodeComparisonResult(
    val barcode: String,
    val candidates: List<BarcodeCandidate>,
    val isConsistent: Boolean,
    val divergenceSummary: String = "",
    val consultedSourcesCount: Int = 4
) {
    val hasMultipleSources: Boolean get() = candidates.size >= 2
    val bestCandidate: BarcodeCandidate? get() = candidates.firstOrNull()
}

object BarcodeComparator {

    fun analyze(
        barcode: String,
        rawCandidates: List<BarcodeCandidate>,
        consultedSourcesCount: Int = 4
    ): BarcodeComparisonResult {
        if (rawCandidates.isEmpty()) {
            return BarcodeComparisonResult(
                barcode = barcode,
                candidates = emptyList(),
                isConsistent = true,
                consultedSourcesCount = consultedSourcesCount
            )
        }

        // Remove duplicate LOCAL cached copy if a remote database already returned identical values
        val remoteCandidates = rawCandidates.filter { it.sourceId != "LOCAL" }
        val filtered = rawCandidates.filter { candidate ->
            if (candidate.sourceId != "LOCAL") {
                true
            } else {
                remoteCandidates.none { remote -> arePracticallyIdentical(candidate.food, remote.food) }
            }
        }

        val nutritionCandidates = filtered.filter { it.hasNutrition }
        val effectiveCandidates = if (nutritionCandidates.isNotEmpty()) {
            nutritionCandidates
        } else {
            filtered
        }

        val ordered = effectiveCandidates.sortedWith(
            compareByDescending<BarcodeCandidate> { it.hasNutrition }
                .thenBy { sourcePriority(it.sourceId) }
                .thenByDescending { richnessScore(it.food) }
        )

        if (ordered.size < 2 || ordered.count { it.hasNutrition } < 2) {
            return BarcodeComparisonResult(
                barcode = barcode,
                candidates = ordered,
                isConsistent = true,
                divergenceSummary = "",
                consultedSourcesCount = consultedSourcesCount
            )
        }

        val withMacros = ordered.filter { it.hasNutrition }
        val minKcal = withMacros.minOf { it.food.caloriesPer100g }
        val maxKcal = withMacros.maxOf { it.food.caloriesPer100g }
        val minP = withMacros.minOf { it.food.proteinPer100g }
        val maxP = withMacros.maxOf { it.food.proteinPer100g }
        val minC = withMacros.minOf { it.food.carbsPer100g }
        val maxC = withMacros.maxOf { it.food.carbsPer100g }
        val minF = withMacros.minOf { it.food.fatPer100g }
        val maxF = withMacros.maxOf { it.food.fatPer100g }

        val kcalThreshold = max(25.0, maxKcal * 0.12)
        val reasons = buildList {
            if (maxKcal - minKcal > kcalThreshold) {
                add("${minKcal.roundToInt()} vs ${maxKcal.roundToInt()} kcal/100g")
            }
            if (maxP - minP > 2.5) {
                add("Prot. ${minP.roundToInt()}g vs ${maxP.roundToInt()}g")
            }
            if (maxC - minC > 6.0) {
                add("Gluc. ${minC.roundToInt()}g vs ${maxC.roundToInt()}g")
            }
            if (maxF - minF > 3.5) {
                add("Lip. ${minF.roundToInt()}g vs ${maxF.roundToInt()}g")
            }
        }

        val consistent = reasons.isEmpty()
        val summary = if (consistent) {
            "Les ${withMacros.size} sources concordent sur les calories et macros. Choisis ta fiche préférée."
        } else {
            "Écart détecté : ${reasons.joinToString(" · ")}. Vérifie l'étiquette et choisis la source la plus fiable."
        }

        return BarcodeComparisonResult(
            barcode = barcode,
            candidates = ordered,
            isConsistent = consistent,
            divergenceSummary = summary,
            consultedSourcesCount = consultedSourcesCount
        )
    }

    private fun arePracticallyIdentical(a: FoodItem, b: FoodItem): Boolean {
        return a.name.trim().equals(b.name.trim(), ignoreCase = true) &&
            abs(a.caloriesPer100g - b.caloriesPer100g) <= 1.0 &&
            abs(a.proteinPer100g - b.proteinPer100g) <= 0.5 &&
            abs(a.carbsPer100g - b.carbsPer100g) <= 0.5 &&
            abs(a.fatPer100g - b.fatPer100g) <= 0.5 &&
            a.packageQuantityGrams == b.packageQuantityGrams
    }

    private fun sourcePriority(sourceId: String): Int = when (sourceId) {
        "OFF" -> 0
        "USDA" -> 1
        "OPF" -> 2
        "LOCAL" -> 3
        "UPC" -> 4
        else -> 5
    }

    private fun richnessScore(food: FoodItem): Int {
        var score = 0
        if (food.caloriesPer100g > 0.0) score += 3
        if (food.proteinPer100g > 0.0 || food.carbsPer100g > 0.0 || food.fatPer100g > 0.0) score += 2
        if (food.packageQuantityGrams != null) score += 2
        if (food.nutriScore != NutriScore.UNKNOWN) score += 1
        if (food.fiberPer100g > 0.0 || food.saltPer100g > 0.0) score += 1
        return score
    }
}
