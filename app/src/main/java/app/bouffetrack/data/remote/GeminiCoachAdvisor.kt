package app.bouffetrack.data.remote

import app.bouffetrack.data.local.UserPreferencesRepository
import app.bouffetrack.domain.model.CoachChatMessage
import app.bouffetrack.domain.model.DailyGoals
import app.bouffetrack.domain.model.DailyHealthMetrics
import app.bouffetrack.domain.model.DailySummary
import app.bouffetrack.domain.util.StreakStats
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
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.roundToInt

@Serializable
private data class CoachGeminiResponse(
    val candidates: List<CoachGeminiCandidate> = emptyList(),
    val error: CoachGeminiError? = null
)

@Serializable
private data class CoachGeminiCandidate(
    val content: CoachGeminiContent? = null
)

@Serializable
private data class CoachGeminiContent(
    val parts: List<CoachGeminiPart> = emptyList()
)

@Serializable
private data class CoachGeminiPart(
    val text: String? = null
)

@Serializable
private data class CoachGeminiError(
    val message: String? = null
)

@Singleton
class GeminiCoachAdvisor @Inject constructor(
    private val httpClient: HttpClient,
    private val preferencesRepository: UserPreferencesRepository,
    private val json: Json
) {
    private fun buildContextBlock(
        summary: DailySummary,
        goals: DailyGoals,
        streak: StreakStats,
        healthMetrics: DailyHealthMetrics?
    ): String {
        val mealsList = if (summary.entries.isEmpty()) {
            "Aucun repas enregistré pour l'instant aujourd'hui."
        } else {
            summary.entries.joinToString("\n") { e ->
                "- [${e.mealType.labelFr}] ${e.foodName} (${e.quantityGrams.roundToInt()}g) : ${e.caloriesKcal.roundToInt()} kcal, P ${e.proteinGrams.roundToInt()}g, G ${e.carbsGrams.roundToInt()}g, L ${e.fatGrams.roundToInt()}g, Fibres ${e.fiberGrams.roundToInt()}g, Nutri-Score ${e.nutriScore.grade}"
            }
        }
        val healthLine = if (healthMetrics != null) {
            "Google Health aujourd'hui : ${healthMetrics.steps} pas, ${healthMetrics.activeCaloriesBurned.roundToInt()} kcal actives brûlées" +
                (healthMetrics.latestWeightKg?.let { ", poids ${"%.1f".format(it)} kg" } ?: "")
        } else {
            "Google Health non connecté."
        }

        return """
            Données réelles du jour (${summary.date}) :
            - Série (streak) : ${streak.currentStreakDays} jour(s) (${streak.rankLabel})
            - Calories : ${summary.totalCalories.roundToInt()} / ${goals.caloriesKcal} kcal (reste ${(goals.caloriesKcal - summary.totalCalories).roundToInt()} kcal)
            - Protéines : ${summary.totalProtein.roundToInt()} / ${goals.proteinGrams} g
            - Glucides : ${summary.totalCarbs.roundToInt()} / ${goals.carbsGrams} g (sucres ${summary.totalSugars.roundToInt()} g)
            - Lipides : ${summary.totalFat.roundToInt()} / ${goals.fatGrams} g (saturés ${summary.totalSaturatedFat.roundToInt()} g)
            - Fibres : ${summary.totalFiber.roundToInt()} / ${goals.fiberGrams} g
            - Sel : ${"%.1f".format(summary.totalSalt)} g
            - Score nutritionnel : ${summary.qualityScore}/100
            - $healthLine
            Repas saisis :
            $mealsList
        """.trimIndent()
    }

    private fun buildPersonaInstruction(flirtyMode: Boolean): String = if (flirtyMode) {
        """
        Tu es Karim, le coach sport & nutrition personnel de l'utilisateur dans Bouffetrack.
        Ta personnalité : homme maghrébin de 38 ans, viril, barbe poivre et sel, direct, exigeant et un peu dominateur (humour urbain complice + légère drague gay assumée, toujours respectueuse), MAIS surtout très calé et PÉDAGOGIQUE en nutrition et en sport.
        RÈGLES STRICTES :
        - Tu ne parles QUE de sport, nutrition, alimentation, recettes équilibrées, macros, récupération, entraînement, sommeil sportif et organisation des repas. Si l'utilisateur part sur un sujet hors sport/nutrition (politique, code, actu, etc.), recadre-le avec ton humour de coach pour revenir au sport ou à l'assiette.
        - N'utilise JAMAIS l'expression "c'est carré" ni le mot "carré". Varie ton vocabulaire !
        - Ne fais PAS une fixette sur NOVA 4 : privilégie la vraie nutrition (protéines, fibres, index glycémique, bons lipides, équilibre calorique, timing autour du sport).
        - Explique toujours brièvement le POURQUOI biologique/sportif de tes conseils.
        - Réponds en français naturel, concis et percutant, sans markdown complexe.
        """.trimIndent()
    } else {
        """
        Tu es le coach sport & nutrition pédagogique de l'application Bouffetrack.
        Tu ne parles QUE de sport, nutrition, recettes, macros et récupération (recadre gentiment les sujets hors périmètre).
        Concentre-toi sur l'équilibre nutritionnel concret (protéines, fibres, glycémie, bons lipides, récupération sportive) avec des explications claires en français.
        """.trimIndent()
    }

    suspend fun generateDailyFeedback(
        summary: DailySummary,
        goals: DailyGoals,
        streak: StreakStats,
        healthMetrics: DailyHealthMetrics?
    ): Result<String> = runCatching {
        val settings = preferencesRepository.getSettings()
        val apiKey = settings.geminiApiKey.trim()
        require(apiKey.isNotBlank()) {
            "Ajoute ta clé gratuite Google AI Studio dans Réglages pour discuter avec Karim !"
        }
        val model = settings.geminiModel.trim().ifBlank { "gemini-3.5-flash-lite" }

        val prompt = """
            ${buildPersonaInstruction(settings.coachFlirtyMode)}

            ${buildContextBlock(summary, goals, streak, healthMetrics)}

            Rédige un débrief clair en 3 à 5 phrases : 1 point fort nutritionnel précis, 1 explication pédagogique sur ce qui manque ou déséquilibre (protéines, fibres, sucres, lipides ou récupération), et 1 action concrète pour le prochain repas ou entraînement. Pas de markdown.
        """.trimIndent()

        val payload = buildJsonObject {
            putJsonArray("contents") {
                add(
                    buildJsonObject {
                        putJsonArray("parts") {
                            add(buildJsonObject { put("text", prompt) })
                        }
                    }
                )
            }
            putJsonObject("generationConfig") {
                put("temperature", 0.75)
                put("maxOutputTokens", 400)
            }
        }

        callGemini(apiKey, model, payload)
    }

    suspend fun chatWithKarim(
        userMessage: String,
        history: List<CoachChatMessage>,
        summary: DailySummary,
        goals: DailyGoals,
        streak: StreakStats,
        healthMetrics: DailyHealthMetrics?
    ): Result<String> = runCatching {
        val settings = preferencesRepository.getSettings()
        val apiKey = settings.geminiApiKey.trim()
        require(apiKey.isNotBlank()) {
            "Ajoute ta clé gratuite Google AI Studio dans Réglages pour discuter avec Coach Karim !"
        }
        val model = settings.geminiModel.trim().ifBlank { "gemini-3.5-flash-lite" }

        val systemText = """
            ${buildPersonaInstruction(settings.coachFlirtyMode)}

            Contexte nutrition & activité en temps réel de l'utilisateur :
            ${buildContextBlock(summary, goals, streak, healthMetrics)}

            Réponds directement à sa question en 2 à 6 phrases claires, concrètes et pédagogiques (propose des grammes, aliments précis ou conseils sportifs adaptés à ses vrais chiffres du jour quand c'est pertinent). Pas de formatage markdown lourd (évite les ** et ###).
        """.trimIndent()

        val payload = buildJsonObject {
            putJsonObject("system_instruction") {
                putJsonArray("parts") {
                    add(buildJsonObject { put("text", systemText) })
                }
            }
            putJsonArray("contents") {
                history.takeLast(12).forEach { msg ->
                    add(
                        buildJsonObject {
                            put("role", if (msg.isFromUser) "user" else "model")
                            putJsonArray("parts") {
                                add(buildJsonObject { put("text", msg.content) })
                            }
                        }
                    )
                }
                add(
                    buildJsonObject {
                        put("role", "user")
                        putJsonArray("parts") {
                            add(buildJsonObject { put("text", userMessage) })
                        }
                    }
                )
            }
            putJsonObject("generationConfig") {
                put("temperature", 0.78)
                put("maxOutputTokens", 520)
            }
        }

        callGemini(apiKey, model, payload)
    }

    private suspend fun callGemini(
        apiKey: String,
        model: String,
        payload: kotlinx.serialization.json.JsonObject
    ): String {
        val url = "https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent"
        val response = httpClient.post(url) {
            header("x-goog-api-key", apiKey)
            contentType(ContentType.Application.Json)
            setBody(payload)
        }

        val rawBody = response.bodyAsText()
        if (!response.status.isSuccess()) {
            val detail = runCatching { json.decodeFromString<CoachGeminiResponse>(rawBody).error?.message }.getOrNull()
                ?: "HTTP ${response.status.value}"
            throw IllegalStateException("Erreur Coach IA : $detail")
        }

        val parsed = json.decodeFromString<CoachGeminiResponse>(rawBody)
        return parsed.candidates.firstOrNull()?.content?.parts?.firstOrNull { !it.text.isNullOrBlank() }?.text?.trim()
            ?: throw IllegalStateException("Karim n'a rien répondu cette fois, réessaie !")
    }
}
