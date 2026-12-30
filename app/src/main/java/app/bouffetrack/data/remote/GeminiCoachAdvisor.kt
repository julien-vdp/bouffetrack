package app.bouffetrack.data.remote

import app.bouffetrack.data.local.UserPreferencesRepository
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
    suspend fun generateDailyFeedback(
        summary: DailySummary,
        goals: DailyGoals,
        streak: StreakStats,
        healthMetrics: DailyHealthMetrics?
    ): Result<String> = runCatching {
        val settings = preferencesRepository.getSettings()
        val apiKey = settings.geminiApiKey.trim()
        require(apiKey.isNotBlank()) {
            "Ajoute ta clé gratuite Google AI Studio dans Réglages pour recevoir les conseils IA de Karim !"
        }
        val model = settings.geminiModel.trim().ifBlank { "gemini-3.5-flash-lite" }

        val mealsList = if (summary.entries.isEmpty()) {
            "Aucun repas enregistré pour l'instant aujourd'hui."
        } else {
            summary.entries.joinToString("\n") { e ->
                "- [${e.mealType.labelFr}] ${e.foodName} (${e.quantityGrams.roundToInt()}g) : ${e.caloriesKcal.roundToInt()} kcal, P ${e.proteinGrams.roundToInt()}g, G ${e.carbsGrams.roundToInt()}g, L ${e.fatGrams.roundToInt()}g, Fibres ${e.fiberGrams.roundToInt()}g, Nutri-Score ${e.nutriScore.grade}, NOVA ${e.novaGroup.number ?: "?"}"
            }
        }

        val healthLine = if (healthMetrics != null) {
            "Données Google Health du jour : ${healthMetrics.steps} pas, ${healthMetrics.activeCaloriesBurned.roundToInt()} kcal actives brûlées" +
                (healthMetrics.latestWeightKg?.let { ", poids ${"%.1f".format(it)} kg" } ?: "")
        } else {
            "Google Health non connecté."
        }

        val personaInstruction = if (settings.coachFlirtyMode) {
            """
            Tu es Karim, le coach nutrition & fitness personnel de l'utilisateur dans Bouffetrack.
            Ta personnalité : homme maghrébin de 38 ans, viril, barbe poivre et sel, direct, exigeant et un peu dominateur (humour urbain complice + légère drague gay assumée, toujours respectueuse), MAIS surtout très calé et PÉDAGOGIQUE en nutrition.
            RÈGLES IMPORTANTES :
            - N'utilise JAMAIS l'expression "c'est carré" ni le mot "carré" (trop répétitif). Varie ton vocabulaire !
            - Ne fais PAS une fixette sur le score NOVA 4 : concentre-toi prioritairement sur la VRAIE nutrition (protéines pour la satiété/muscles, fibres et index glycémique, équilibre sucres/graisses saturées/bons lipides, répartition des calories sur la journée).
            - Explique brièvement POURQUOI ton conseil est utile biologiquement/nutritionnellement, tout en gardant ton ton piquant, drôle et un peu dominateur.
            """.trimIndent()
        } else {
            """
            Tu es le coach nutrition pédagogique de l'application Bouffetrack.
            Concentre-toi sur l'équilibre nutritionnel concret (protéines, fibres, glycémie, bons lipides) plutôt que sur NOVA 4, avec des explications claires et encourageantes en français.
            """.trimIndent()
        }

        val prompt = """
            $personaInstruction

            Voici le bilan du jour (${summary.date}) :
            - Série en cours (streak) : ${streak.currentStreakDays} jour(s) (${streak.rankLabel})
            - Calories : ${summary.totalCalories.roundToInt()} / ${goals.caloriesKcal} kcal
            - Protéines : ${summary.totalProtein.roundToInt()} / ${goals.proteinGrams} g
            - Glucides : ${summary.totalCarbs.roundToInt()} / ${goals.carbsGrams} g (dont sucres ${summary.totalSugars.roundToInt()} g)
            - Lipides : ${summary.totalFat.roundToInt()} / ${goals.fatGrams} g (dont saturés ${summary.totalSaturatedFat.roundToInt()} g)
            - Fibres : ${summary.totalFiber.roundToInt()} / ${goals.fiberGrams} g
            - Sel : ${"%.1f".format(summary.totalSalt)} g
            - Score nutritionnel : ${summary.qualityScore}/100
            - $healthLine

            Repas saisis :
            $mealsList

            Rédige un retour de 3 à 4 phrases maximum : 1 point fort nutritionnel précis, 1 explication pédagogique claire sur ce qui manque ou déséquilibre (protéines, fibres, sucres ou lipides), et 1 action concrète pour le prochain repas. Pas de markdown ni de puces.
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
                put("maxOutputTokens", 300)
            }
        }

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
        parsed.candidates.firstOrNull()?.content?.parts?.firstOrNull { !it.text.isNullOrBlank() }?.text?.trim()
            ?: throw IllegalStateException("Karim n'a rien répondu cette fois, réessaie !")
    }
}
