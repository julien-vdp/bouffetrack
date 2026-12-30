package app.bouffetrack.data.export

import app.bouffetrack.domain.model.HealthLogEntry
import java.io.OutputStream
import java.io.OutputStreamWriter
import java.nio.charset.StandardCharsets
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Clean doctor-friendly CSV export for daily weight & blood pressure tracking (Excel/LibreOffice UTF-8 BOM).
 */
object HealthReportExporter {

    private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm")

    fun writeToStream(logs: List<HealthLogEntry>, outputStream: OutputStream) {
        outputStream.write(byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()))
        OutputStreamWriter(outputStream, StandardCharsets.UTF_8).use { writer ->
            writer.appendLine("Date;Heure;Systolique (mmHg);Diastolique (mmHg);Pouls (bpm);Classification HAS/ESC;Poids (kg);Contexte / Notes")
            logs.sortedByDescending { it.timestampMillis }.forEach { log ->
                val timeStr = Instant.ofEpochMilli(log.timestampMillis)
                    .atZone(ZoneId.systemDefault())
                    .format(timeFormatter)
                val sys = log.systolicMmHg?.toString() ?: ""
                val dia = log.diastolicMmHg?.toString() ?: ""
                val pulse = log.pulseBpm?.toString() ?: ""
                val cat = if (log.hasBloodPressure) log.bpCategory.labelFr else ""
                val weight = log.weightKg?.let { "%.1f".format(Locale.US, it) } ?: ""
                val notes = escapeCsv(log.notes)
                writer.appendLine("${log.date};$timeStr;$sys;$dia;$pulse;${escapeCsv(cat)};$weight;$notes")
            }
            writer.flush()
        }
    }

    private fun escapeCsv(raw: String): String {
        val clean = raw.replace("\n", " ").replace("\r", " ").trim()
        return if (clean.contains(";") || clean.contains("\"")) {
            "\"${clean.replace("\"", "\"\"")}\""
        } else {
            clean
        }
    }
}
