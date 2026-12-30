package app.bouffetrack

import app.bouffetrack.data.export.CsvExporter
import app.bouffetrack.domain.model.FoodSource
import app.bouffetrack.domain.model.MealEntry
import app.bouffetrack.domain.model.MealType
import app.bouffetrack.domain.model.NovaGroup
import app.bouffetrack.domain.model.NutriScore
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneOffset

class CsvExporterTest {

    @Test
    fun `csv output starts with utf8 bom and escapes semicolons`() {
        val entry = MealEntry(
            date = "2026-12-30",
            timestampMillis = 1_735_560_000_000,
            mealType = MealType.LUNCH,
            foodName = "Salade; quinoa \"maison\"",
            brand = "Maison",
            source = FoodSource.AI_PHOTO,
            quantityGrams = 250.0,
            caloriesKcal = 410.5,
            proteinGrams = 18.0,
            carbsGrams = 48.0,
            sugarsGrams = 4.5,
            fatGrams = 14.0,
            saturatedFatGrams = 2.0,
            fiberGrams = 8.2,
            saltGrams = 0.8,
            nutriScore = NutriScore.A,
            novaGroup = NovaGroup.GROUP_1,
            notes = "Analysé par IA"
        )

        val csv = CsvExporter.buildCsvContent(listOf(entry), ZoneOffset.UTC)
        assertTrue(csv.startsWith("\uFEFFdate;heure;repas;aliment;"))
        assertTrue(csv.contains("\"Salade; quinoa \"\"maison\"\"\""))
        assertTrue(csv.contains(";410.5;18.0;48.0;"))
        assertTrue(csv.contains(";A;1;Analysé par IA"))
    }
}
