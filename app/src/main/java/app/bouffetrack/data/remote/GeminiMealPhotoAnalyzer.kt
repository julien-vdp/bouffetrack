package app.bouffetrack.data.remote

import android.util.Base64
import app.bouffetrack.data.local.UserPreferencesRepository
import app.bouffetrack.domain.model.AiMealAnalysis
import io.ktor.client.HttpClient
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject
import javax.inject.Inject
import javax.inject.Singleton

interface MealPhotoAnalyzer {
    suspend fun analyzeMealPhoto(
        jpegBytes: ByteArray,
        userHint: String = ""
    ): Result<AiMealAnalysis>
}

@Serializable
private data class GeminiGenerateResponse(
    val candidates: List<GeminiCandidate> = emptyList(),
    val error: GeminiError? = null
)

@Serializable
private data class GeminiCandidate(
    val content: GeminiContent? = null
)

@Serializable
private data class GeminiContent(
    val parts: List<GeminiPart> = emptyList()
)

@Serializable
private data class GeminiPart(
    val text: String? = null
)

@Serializable
private data class GeminiError(
    val code: Int? = null,
    val message: String? = null
)

@Singleton
class GeminiMealPhotoAnalyzer @Inject constructor(
    private val httpClient: HttpClient,
    private val preferencesRepository: UserPreferencesRepository,
    private val json: Json
) : MealPhotoAnalyzer {

    override suspend fun analyzeMealPhoto(
        jpegBytes: ByteArray,
        userHint: String
    ): Result<AiMealAnalysis> = runCatching {
        val settings = preferencesRepository.getSettings()
        val apiKey = settings.geminiApiKey.trim()
        require(apiKey.isNotBlank()) {
            "Clé API Gemini manquante. Ajoute ta clé gratuite Google AI Studio dans Réglages."
        }
        val model = settings.geminiModel.trim().ifBlank { "gemini-3.5-flash-lite" }
        val base64Image = Base64.encodeToString(jpegBytes, Base64.NO_WRAP)

        val requestPayload = buildRequestJson(base64Image, userHint, settings.coachFlirtyMode)
        val url = "https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent"

        val response = httpClient.post(url) {
            header("x-goog-api-key", apiKey)
            contentType(ContentType.Application.Json)
            setBody(requestPayload)
        }

        val rawBody = response.bodyAsText()
        if (!response.status.isSuccess()) {
            val apiError = runCatching { json.decodeFromString<GeminiGenerateResponse>(rawBody).error }.getOrNull()
            val detail = apiError?.message ?: "HTTP ${response.status.value}"
            throw IllegalStateException("Erreur API Gemini : $detail")
        }

        parseGeminiResponse(rawBody, json)
    }

    private fun buildRequestJson(
        base64Image: String,
        userHint: String,
        flirtyCoachTone: Boolean
    ): JsonObject {
        val hintClause = if (userHint.isNotBlank()) {
            "\nIndication supplémentaire de l'utilisateur : $userHint"
        } else {
            ""
        }
        val summaryTone = if (flirtyCoachTone) {
            "Rédige qualitySummary dans la peau de Karim : coach fitness rebeu viril, un peu cliché lascar de banlieue dominateur et dragueur gay au second degré. Il n'est pas tendre si le plat est trop gras/sucré/industriel (il recadre cash avec humour) et il valide avec un charme dominateur si le plat est propre et protéiné (1 à 2 phrases max, naturel et percutant)."
        } else {
            "Donne un court résumé qualitatif en français dans qualitySummary (1 à 2 phrases max, bienveillant et factuel)."
        }
        val prompt = """
            Tu es un diététicien-nutritionniste expert. Analyse cette photo de repas.
            Identifie chaque aliment ou composant visible de l'assiette en français (ex: "Filet de poulet grillé", "Riz basmati cuit", "Brocolis vapeur", "Sauce vinaigrette").
            Estime pour chaque élément la quantité réaliste en grammes et les valeurs nutritionnelles totales pour cette portion (caloriesKcal, proteinGrams, carbsGrams, sugarsGrams, fatGrams, saturatedFatGrams, fiberGrams, saltGrams).
            Estime également le Nutri-Score probable ("A", "B", "C", "D", "E") et le groupe NOVA probable (1=brut, 2=ingrédient culinaire, 3=transformé, 4=ultra-transformé).
            $summaryTone$hintClause
        """.trimIndent()

        return buildJsonObject {
            putJsonArray("contents") {
                add(
                    buildJsonObject {
                        putJsonArray("parts") {
                            add(buildJsonObject { put("text", prompt) })
                            add(
                                buildJsonObject {
                                    putJsonObject("inline_data") {
                                        put("mime_type", "image/jpeg")
                                        put("data", base64Image)
                                    }
                                }
                            )
                        }
                    }
                )
            }
            putJsonObject("generationConfig") {
                put("temperature", 0.2)
                put("responseMimeType", "application/json")
                put("responseSchema", mealAnalysisSchema())
            }
        }
    }

    companion object {
        internal fun parseGeminiResponse(rawBody: String, json: Json): AiMealAnalysis {
            val envelope = json.decodeFromString<GeminiGenerateResponse>(rawBody)
            val text = envelope.candidates
                .firstOrNull()
                ?.content
                ?.parts
                ?.firstOrNull { !it.text.isNullOrBlank() }
                ?.text
                ?: throw IllegalStateException("L'IA n'a renvoyé aucune analyse exploitable.")

            val cleaned = text.trim()
                .removePrefix("```json")
                .removePrefix("```")
                .removeSuffix("```")
                .trim()

            return json.decodeFromString<AiMealAnalysis>(cleaned)
        }

        private fun mealAnalysisSchema(): JsonObject = buildJsonObject {
            put("type", "OBJECT")
            putJsonObject("properties") {
                putJsonObject("dishTitle") { put("type", "STRING") }
                putJsonObject("qualitySummary") { put("type", "STRING") }
                putJsonObject("items") {
                    put("type", "ARRAY")
                    putJsonObject("items") {
                        put("type", "OBJECT")
                        putJsonObject("properties") {
                            putJsonObject("name") { put("type", "STRING") }
                            putJsonObject("estimatedGrams") { put("type", "NUMBER") }
                            putJsonObject("caloriesKcal") { put("type", "NUMBER") }
                            putJsonObject("proteinGrams") { put("type", "NUMBER") }
                            putJsonObject("carbsGrams") { put("type", "NUMBER") }
                            putJsonObject("sugarsGrams") { put("type", "NUMBER") }
                            putJsonObject("fatGrams") { put("type", "NUMBER") }
                            putJsonObject("saturatedFatGrams") { put("type", "NUMBER") }
                            putJsonObject("fiberGrams") { put("type", "NUMBER") }
                            putJsonObject("saltGrams") { put("type", "NUMBER") }
                            putJsonObject("estimatedNutriScore") {
                                put("type", "STRING")
                                put(
                                    "enum",
                                    buildJsonArray {
                                        add(kotlinx.serialization.json.JsonPrimitive("A"))
                                        add(kotlinx.serialization.json.JsonPrimitive("B"))
                                        add(kotlinx.serialization.json.JsonPrimitive("C"))
                                        add(kotlinx.serialization.json.JsonPrimitive("D"))
                                        add(kotlinx.serialization.json.JsonPrimitive("E"))
                                    }
                                )
                            }
                            putJsonObject("estimatedNovaGroup") { put("type", "INTEGER") }
                            putJsonObject("confidence") { put("type", "NUMBER") }
                        }
                        put(
                            "required",
                            buildJsonArray {
                                listOf(
                                    "name",
                                    "estimatedGrams",
                                    "caloriesKcal",
                                    "proteinGrams",
                                    "carbsGrams",
                                    "fatGrams",
                                    "fiberGrams",
                                    "estimatedNutriScore",
                                    "estimatedNovaGroup"
                                ).forEach { add(kotlinx.serialization.json.JsonPrimitive(it)) }
                            }
                        )
                    }
                }
            }
            put(
                "required",
                buildJsonArray {
                    add(kotlinx.serialization.json.JsonPrimitive("dishTitle"))
                    add(kotlinx.serialization.json.JsonPrimitive("qualitySummary"))
                    add(kotlinx.serialization.json.JsonPrimitive("items"))
                }
            )
        }
    }
}
