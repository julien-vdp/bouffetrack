package app.bouffetrack

import app.bouffetrack.data.remote.GeminiMealPhotoAnalyzer
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test

class GeminiMealPhotoAnalyzerTest {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    @Test
    fun `parses structured json payload from gemini envelope`() {
        val raw = """
            {
              "candidates": [
                {
                  "content": {
                    "parts": [
                      {
                        "text": "{\"dishTitle\":\"Assiette poulet riz brocolis\",\"qualitySummary\":\"Repas équilibré riche en protéines et fibres.\",\"items\":[{\"name\":\"Filet de poulet grillé\",\"estimatedGrams\":150,\"caloriesKcal\":248,\"proteinGrams\":46.5,\"carbsGrams\":0,\"fatGrams\":5.4,\"fiberGrams\":0,\"estimatedNutriScore\":\"A\",\"estimatedNovaGroup\":1,\"confidence\":0.92}]}"
                      }
                    ]
                  }
                }
              ]
            }
        """.trimIndent()

        val result = GeminiMealPhotoAnalyzer.parseGeminiResponse(raw, json)
        assertEquals("Assiette poulet riz brocolis", result.dishTitle)
        assertEquals(1, result.items.size)
        assertEquals("Filet de poulet grillé", result.items.first().name)
        assertEquals(150.0, result.items.first().estimatedGrams, 0.01)
        assertEquals("A", result.items.first().estimatedNutriScore)
        assertEquals(1, result.items.first().estimatedNovaGroup)
    }
}
