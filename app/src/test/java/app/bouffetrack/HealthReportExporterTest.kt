package app.bouffetrack

import app.bouffetrack.data.export.HealthReportExporter
import app.bouffetrack.domain.model.HealthLogEntry
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.nio.charset.StandardCharsets

class HealthReportExporterTest {

    @Test
    fun exportsDoctorCsvWithBomAndClassification() {
        val out = ByteArrayOutputStream()
        HealthReportExporter.writeToStream(
            logs = listOf(
                HealthLogEntry(
                    date = "2026-12-30",
                    timestampMillis = 1798640000000L,
                    weightKg = 77.4,
                    systolicMmHg = 128,
                    diastolicMmHg = 82,
                    pulseBpm = 64,
                    notes = "Matin au repos"
                )
            ),
            outputStream = out
        )
        val csv = out.toByteArray().toString(StandardCharsets.UTF_8)
        assertTrue(csv.contains("Systolique (mmHg)"))
        assertTrue(csv.contains("128;82;64;Normale;77.4;Matin au repos"))
    }
}
