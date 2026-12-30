package app.bouffetrack.data.export

import app.bouffetrack.domain.model.MealEntry
import java.io.OutputStream
import java.io.OutputStreamWriter
import java.nio.charset.StandardCharsets
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

object CsvExporter {

    private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm", Locale.FRANCE)
    private const val HEADER =
        "date;heure;repas;aliment;marque;source;quantite_g;calories_kcal;proteines_g;glucides_g;sucres_g;lipides_g;graisses_saturees_g;fibres_g;sel_g;nutriscore;nova;notes"

    fun buildCsvContent(
        entries: List<MealEntry>,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): String {
        val sb = StringBuilder()
        sb.append('\uFEFF') // UTF-8 BOM pour ouverture directe dans Excel / LibreOffice
        sb.append(HEADER).append("\r\n")
        for (entry in entries) {
            val time = Instant.ofEpochMilli(entry.timestampMillis).atZone(zoneId).format(timeFormatter)
            val fields = listOf(
                entry.date,
                time,
                entry.mealType.labelFr,
                entry.foodName,
                entry.brand,
                entry.source.labelFr,
                formatNum(entry.quantityGrams),
                formatNum(entry.caloriesKcal),
                formatNum(entry.proteinGrams),
                formatNum(entry.carbsGrams),
                formatNum(entry.sugarsGrams),
                formatNum(entry.fatGrams),
                formatNum(entry.saturatedFatGrams),
                formatNum(entry.fiberGrams),
                formatNum(entry.saltGrams),
                entry.nutriScore.grade,
                entry.novaGroup.number?.toString() ?: "",
                entry.notes
            )
            sb.append(fields.joinToString(";") { escapeField(it) }).append("\r\n")
        }
        return sb.toString()
    }

    fun writeToStream(
        entries: List<MealEntry>,
        outputStream: OutputStream,
        zoneId: ZoneId = ZoneId.systemDefault()
    ) {
        val content = buildCsvContent(entries, zoneId)
        OutputStreamWriter(outputStream, StandardCharsets.UTF_8).use { writer ->
            writer.write(content)
            writer.flush()
        }
    }

    private fun formatNum(value: Double): String = String.format(Locale.US, "%.1f", value)

    private fun escapeField(raw: String): String {
        val needsQuotes = raw.contains(';') || raw.contains('"') || raw.contains('\n') || raw.contains('\r')
        if (!needsQuotes) return raw
        return "\"" + raw.replace("\"", "\"\"") + "\""
    }
}
