package app.bouffetrack.domain.util

import kotlin.math.roundToInt

object PackagingQuantityParser {

    private val multiPackRegex = Regex(
        """(\d+)\s*[x×*]\s*(\d+(?:[.,]\d+)?)\s*(kg|g|gr|l|cl|ml)\b""",
        RegexOption.IGNORE_CASE
    )
    private val singleQtyRegex = Regex(
        """(\d+(?:[.,]\d+)?)\s*(kg|g|gr|l|cl|ml)\b""",
        RegexOption.IGNORE_CASE
    )

    /**
     * Extrait un poids équivalent en grammes/ml depuis une chaîne packaging (ex: "350 g", "2 x 125 g", "33 cl", "1,5 L").
     */
    fun parseToGrams(raw: String?): Double? {
        if (raw.isNullOrBlank()) return null
        val text = raw.trim()

        multiPackRegex.find(text)?.let { match ->
            val count = match.groupValues[1].toDoubleOrNull() ?: return@let
            val unitValue = match.groupValues[2].replace(",", ".").toDoubleOrNull() ?: return@let
            val unit = match.groupValues[3].lowercase()
            return convertToGrams(count * unitValue, unit)
        }

        singleQtyRegex.find(text)?.let { match ->
            val value = match.groupValues[1].replace(",", ".").toDoubleOrNull() ?: return@let
            val unit = match.groupValues[2].lowercase()
            return convertToGrams(value, unit)
        }

        return null
    }

    fun resolvePackageGrams(
        numericProductQuantity: Double?,
        quantityString: String?,
        servingQuantity: Double?
    ): Double? {
        val fromText = parseToGrams(quantityString)
        if (fromText != null && fromText in 1.0..10000.0) return fromText
        if (numericProductQuantity != null && numericProductQuantity in 1.0..10000.0) {
            return numericProductQuantity
        }
        if (servingQuantity != null && servingQuantity in 1.0..5000.0) {
            return servingQuantity
        }
        return null
    }

    fun formatPackageLabel(packageGrams: Double?, rawQuantity: String?): String {
        if (!rawQuantity.isNullOrBlank()) return rawQuantity.trim()
        if (packageGrams != null && packageGrams > 0) return "${packageGrams.roundToInt()} g"
        return ""
    }

    private fun convertToGrams(value: Double, unit: String): Double? {
        val grams = when (unit) {
            "kg", "l" -> value * 1000.0
            "cl" -> value * 10.0
            "g", "gr", "ml" -> value
            else -> return null
        }
        return grams.takeIf { it in 1.0..10000.0 }
    }
}
