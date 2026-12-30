package app.bouffetrack.data.remote

import app.bouffetrack.data.local.UserPreferencesRepository
import app.bouffetrack.domain.model.AiMealAnalysis
import app.bouffetrack.domain.model.CoachChatMessage
import app.bouffetrack.domain.model.DailyGoals
import app.bouffetrack.domain.model.DailyHealthMetrics
import app.bouffetrack.domain.model.DailySummary
import app.bouffetrack.domain.model.HealthLogEntry
import app.bouffetrack.domain.model.UserBodyProfile
import app.bouffetrack.domain.util.CalculatedGoalPlan
import app.bouffetrack.domain.util.CalorieGoalCalculator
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

@Serializable
private data class AiGoalJsonPayload(
    val caloriesKcal: Int = 2100,
    val proteinGrams: Int = 120,
    val carbsGrams: Int = 230,
    val fatGrams: Int = 70,
    val fiberGrams: Int = 30,
    val explanation: String = ""
)

@Serializable
data class SuggestedMealOption(
    val title: String = "",
    val description: String = "",
    val gramsTotal: Double = 300.0,
    val caloriesKcal: Double = 450.0,
    val proteinGrams: Double = 35.0,
    val carbsGrams: Double = 40.0,
    val fatGrams: Double = 14.0,
    val fiberGrams: Double = 8.0,
    val saltGrams: Double = 0.8,
    val nutriScore: String = "A",
    val karimNote: String = ""
)

@Serializable
private data class MealSuggestionsResponse(
    val coachIntro: String = "",
    val suggestions: List<SuggestedMealOption> = emptyList()
)

data class MealSuggestionsResult(
    val coachIntro: String,
    val suggestions: List<SuggestedMealOption>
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
        healthMetrics: DailyHealthMetrics?,
        bodyProfile: UserBodyProfile? = null,
        latestWeight: HealthLogEntry? = null,
        latestBp: HealthLogEntry? = null
    ): String {
        val mealsList = if (summary.entries.isEmpty()) {
            "Aucun repas enregistré pour l'instant aujourd'hui."
        } else {
            summary.entries.joinToString("\n") { e ->
                "- [${e.mealType.labelFr}] ${e.foodName} (${e.quantityGrams.roundToInt()}g) : ${e.caloriesKcal.roundToInt()} kcal, P ${e.proteinGrams.roundToInt()}g, G ${e.carbsGrams.roundToInt()}g, L ${e.fatGrams.roundToInt()}g, Fibres ${e.fiberGrams.roundToInt()}g, Sel ${"%.1f".format(e.saltGrams)}g, Nutri-Score ${e.nutriScore.grade}"
            }
        }
        val healthLine = if (healthMetrics != null) {
            "Google Health aujourd'hui : ${healthMetrics.steps} pas, ${healthMetrics.activeCaloriesBurned.roundToInt()} kcal actives brûlées" +
                (healthMetrics.latestWeightKg?.let { ", poids ${"%.1f".format(it)} kg" } ?: "")
        } else {
            "Google Health non connecté."
        }
        val profileLine = bodyProfile?.let { p ->
            "Profil : ${p.ageYears} ans, ${if (p.isMale) "Homme" else "Femme"}, ${p.heightCm} cm, poids actuel ${"%.1f".format(latestWeight?.weightKg ?: p.currentWeightKg)} kg (cible ${"%.1f".format(p.targetWeightKg)} kg), activité ${p.activityLevel.labelFr}, objectif ${p.fitnessGoal.labelFr}" +
                if (p.monitorsBloodPressure) ", surveille sa tension artérielle (vigilance sel < 5 g/j)" else ""
        } ?: ""
        val bpLine = latestBp?.takeIf { it.hasBloodPressure }?.let { bp ->
            "Dernière tension saisie (${bp.date}) : ${bp.systolicMmHg}/${bp.diastolicMmHg} mmHg (${bp.bpCategory.labelFr})" +
                (bp.pulseBpm?.let { ", pouls $it bpm" } ?: "")
        } ?: "Aucune tension enregistrée récemment."

        return """
            Données réelles du jour (${summary.date}) :
            - $profileLine
            - $bpLine
            - Série (streak) : ${streak.currentStreakDays} jour(s) (${streak.rankLabel})
            - Calories : ${summary.totalCalories.roundToInt()} / ${goals.caloriesKcal} kcal (reste ${(goals.caloriesKcal - summary.totalCalories).roundToInt()} kcal)
            - Protéines : ${summary.totalProtein.roundToInt()} / ${goals.proteinGrams} g
            - Glucides : ${summary.totalCarbs.roundToInt()} / ${goals.carbsGrams} g (sucres ${summary.totalSugars.roundToInt()} g)
            - Lipides : ${summary.totalFat.roundToInt()} / ${goals.fatGrams} g (saturés ${summary.totalSaturatedFat.roundToInt()} g)
            - Fibres : ${summary.totalFiber.roundToInt()} / ${goals.fiberGrams} g
            - Sel : ${"%.1f".format(summary.totalSalt)} g (repère OMS < 5 g/j)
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
        - Tu ne parles QUE de sport, nutrition, alimentation, recettes équilibrées, macros, récupération, entraînement, suivi poids/tension côté hygiène de vie (sel/potassium/fibres/cardio). Si l'utilisateur a une tension élevée (≥140/90), donne des conseils d'hygiène alimentaire (réduire le sel caché, légumes, activité douce) et rappelle simplement d'en parler à son médecin sans jamais poser de diagnostic médical.
        - Si l'utilisateur part sur un sujet hors sport/nutrition/santé quotidienne, recadre-le avec ton humour de coach.
        - N'utilise JAMAIS l'expression "c'est carré" ni le mot "carré". Varie ton vocabulaire !
        - Ne fais PAS une fixette sur NOVA 4 : privilégie la vraie nutrition (protéines, fibres, index glycémique, bons lipides, sel/sodium si suivi tension, équilibre calorique).
        - Explique toujours brièvement le POURQUOI biologique/sportif de tes conseils.
        - Réponds en français naturel, concis et percutant, sans markdown complexe.
        """.trimIndent()
    } else {
        """
        Tu es le coach sport & nutrition pédagogique de l'application Bouffetrack.
        Tu ne parles QUE de sport, nutrition, recettes, macros, poids et bonnes pratiques alimentaires pour la tension (sans jamais poser de diagnostic médical).
        Concentre-toi sur l'équilibre nutritionnel concret (protéines, fibres, glycémie, bons lipides, sel < 5g/j si tension suivie) avec des explications claires en français.
        """.trimIndent()
    }

    suspend fun suggestGoalsWithAi(
        profile: UserBodyProfile,
        latestBp: HealthLogEntry?
    ): Result<CalculatedGoalPlan> = runCatching {
        val baseline = CalorieGoalCalculator.calculate(profile)
        val settings = preferencesRepository.getSettings()
        val apiKey = settings.geminiApiKey.trim()
        require(apiKey.isNotBlank()) {
            "Ajoute ta clé gratuite Google AI Studio dans Réglages pour le calcul IA (sinon utilise le bouton Calcul scientifique juste à côté)."
        }
        val model = settings.geminiModel.trim().ifBlank { "gemini-3.5-flash-lite" }

        val bpInfo = latestBp?.takeIf { it.hasBloodPressure }?.let {
            "Dernière tension enregistrée : ${it.systolicMmHg}/${it.diastolicMmHg} mmHg (${it.bpCategory.labelFr})."
        } ?: if (profile.monitorsBloodPressure) "L'utilisateur surveille sa tension artérielle." else "Pas de suivi tension particulier."

        val prompt = """
            ${buildPersonaInstruction(settings.coachFlirtyMode)}

            Calcule des objectifs nutritionnels journaliers réalistes et sains pour ce profil :
            - Âge : ${profile.ageYears} ans
            - Sexe : ${if (profile.isMale) "Homme" else "Femme"}
            - Taille : ${profile.heightCm} cm
            - Poids actuel : ${"%.1f".format(profile.currentWeightKg)} kg
            - Poids cible : ${"%.1f".format(profile.targetWeightKg)} kg
            - Niveau d'activité : ${profile.activityLevel.labelFr}
            - Objectif : ${profile.fitnessGoal.labelFr}
            - Base Mifflin-St Jeor : BMR ${baseline.bmrKcal} kcal, TDEE ${baseline.tdeeKcal} kcal/j
            - $bpInfo

            Réponds UNIQUEMENT en JSON valide respectant ce schéma exact :
            {
              "caloriesKcal": 2100,
              "proteinGrams": 140,
              "carbsGrams": 220,
              "fatGrams": 68,
              "fiberGrams": 32,
              "explanation": "Explication pédagogique de Karim en 2-3 phrases (sans markdown, sans le mot carré), incluant un conseil sel/potassium si la tension est surveillée."
            }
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
                put("temperature", 0.35)
                put("maxOutputTokens", 400)
                put("responseMimeType", "application/json")
            }
        }

        val rawText = callGemini(apiKey, model, payload)
        val cleanJson = rawText.trim().removePrefix("```json").removePrefix("```").removeSuffix("```").trim()
        val parsed = json.decodeFromString<AiGoalJsonPayload>(cleanJson)

        val safeGoals = DailyGoals(
            caloriesKcal = parsed.caloriesKcal.coerceIn(1200, 4500),
            proteinGrams = parsed.proteinGrams.coerceIn(60, 260),
            carbsGrams = parsed.carbsGrams.coerceIn(60, 550),
            fatGrams = parsed.fatGrams.coerceIn(40, 150),
            fiberGrams = parsed.fiberGrams.coerceIn(20, 60)
        )
        CalculatedGoalPlan(
            bmrKcal = baseline.bmrKcal,
            tdeeKcal = baseline.tdeeKcal,
            goals = safeGoals,
            explanationFr = parsed.explanation.ifBlank { baseline.explanationFr }
        )
    }

    /**
     * Parses a natural spoken or typed French meal description into structured nutrition items.
     */
    suspend fun parseSpokenMeal(spokenText: String): Result<AiMealAnalysis> = runCatching {
        val cleanText = spokenText.trim()
        require(cleanText.length >= 3) { "Dicte ou écris au moins un aliment." }
        val settings = preferencesRepository.getSettings()
        val apiKey = settings.geminiApiKey.trim()
        require(apiKey.isNotBlank()) {
            "Ajoute ta clé gratuite Google AI Studio dans Réglages pour utiliser la saisie vocale IA."
        }
        val model = settings.geminiModel.trim().ifBlank { "gemini-3.5-flash-lite" }

        val prompt = """
            ${buildPersonaInstruction(settings.coachFlirtyMode)}

            L'utilisateur a dicté son repas en français : "$cleanText"
            Décompose ce repas en aliments individuels réalistes avec leurs quantités en grammes et valeurs nutritionnelles (valeurs françaises Ciqual).
            Réponds UNIQUEMENT en JSON valide respectant exactement ce schéma :
            {
              "dishTitle": "Nom court du repas",
              "qualitySummary": "Commentaire pédagogique court de Karim (1-2 phrases, sans le mot carré)",
              "items": [
                {
                  "name": "Nom de l'aliment en français",
                  "estimatedGrams": 150.0,
                  "caloriesKcal": 210.0,
                  "proteinGrams": 25.0,
                  "carbsGrams": 2.0,
                  "sugarsGrams": 0.5,
                  "fatGrams": 10.0,
                  "saturatedFatGrams": 2.5,
                  "fiberGrams": 0.0,
                  "saltGrams": 0.4,
                  "estimatedNutriScore": "A",
                  "estimatedNovaGroup": 1,
                  "confidence": 0.88
                }
              ]
            }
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
                put("temperature", 0.25)
                put("maxOutputTokens", 1200)
                put("responseMimeType", "application/json")
            }
        }

        val rawText = callGemini(apiKey, model, payload)
        val cleanJson = rawText.trim().removePrefix("```json").removePrefix("```").removeSuffix("```").trim()
        json.decodeFromString<AiMealAnalysis>(cleanJson)
    }

    /**
     * Suggests 3 concrete meal/snack ideas tailored to remaining daily calories, protein, fiber & salt budget.
     */
    suspend fun suggestNextMeals(
        summary: DailySummary,
        goals: DailyGoals,
        mealLabelFr: String,
        latestBp: HealthLogEntry? = null
    ): Result<MealSuggestionsResult> = runCatching {
        val settings = preferencesRepository.getSettings()
        val apiKey = settings.geminiApiKey.trim()
        require(apiKey.isNotBlank()) {
            "Ajoute ta clé gratuite Google AI Studio dans Réglages pour les idées repas IA de Karim."
        }
        val model = settings.geminiModel.trim().ifBlank { "gemini-3.5-flash-lite" }

        val remKcal = (goals.caloriesKcal - summary.totalCalories).roundToInt().coerceAtLeast(180)
        val remProt = (goals.proteinGrams - summary.totalProtein).roundToInt().coerceAtLeast(15)
        val remFiber = (goals.fiberGrams - summary.totalFiber).roundToInt().coerceAtLeast(4)
        val remSalt = (5.0 - summary.totalSalt).coerceAtLeast(0.3)

        val prompt = """
            ${buildPersonaInstruction(settings.coachFlirtyMode)}

            Propose exactement 3 idées concrètes, simples et réalistes pour le prochain repas ($mealLabelFr) en fonction de ce qu'il reste à l'utilisateur aujourd'hui :
            - Calories restantes : ~$remKcal kcal
            - Protéines manquantes : ~$remProt g
            - Fibres manquantes : ~$remFiber g
            - Marge de sel restante (objectif < 5g/j) : ${"%.1f".format(remSalt)} g
            - Suivi tension artérielle : ${if (settings.bodyProfile.monitorsBloodPressure) "OUI (privilégie peu de sel, herbes/épices, légumes riches en potassium)" else "Non"}
            ${latestBp?.formattedBp?.let { "- Dernière tension : $it" } ?: ""}

            Réponds UNIQUEMENT en JSON valide respectant ce schéma exact :
            {
              "coachIntro": "1 phrase punchy de Karim adaptée à ses macros restantes (sans le mot carré)",
              "suggestions": [
                {
                  "title": "Nom appétissant du plat",
                  "description": "Ingrédients avec grammes exacts (ex: 150g poulet grillé, 180g brocolis, 60g quinoa)",
                  "gramsTotal": 390.0,
                  "caloriesKcal": 480.0,
                  "proteinGrams": 42.0,
                  "carbsGrams": 44.0,
                  "fatGrams": 12.0,
                  "fiberGrams": 9.0,
                  "saltGrams": 0.6,
                  "nutriScore": "A",
                  "karimNote": "Pourquoi ce plat colle pile à ton objectif du soir"
                }
              ]
            }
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
                put("temperature", 0.7)
                put("maxOutputTokens", 1400)
                put("responseMimeType", "application/json")
            }
        }

        val rawText = callGemini(apiKey, model, payload)
        val cleanJson = rawText.trim().removePrefix("```json").removePrefix("```").removeSuffix("```").trim()
        val parsed = json.decodeFromString<MealSuggestionsResponse>(cleanJson)
        MealSuggestionsResult(
            coachIntro = parsed.coachIntro.ifBlank { "Voici 3 options taillées sur tes macros restantes." },
            suggestions = parsed.suggestions
        )
    }

    suspend fun generateDailyFeedback(
        summary: DailySummary,
        goals: DailyGoals,
        streak: StreakStats,
        healthMetrics: DailyHealthMetrics?,
        bodyProfile: UserBodyProfile? = null,
        latestWeight: HealthLogEntry? = null,
        latestBp: HealthLogEntry? = null
    ): Result<String> = runCatching {
        val settings = preferencesRepository.getSettings()
        val apiKey = settings.geminiApiKey.trim()
        require(apiKey.isNotBlank()) {
            "Ajoute ta clé gratuite Google AI Studio dans Réglages pour discuter avec Karim !"
        }
        val model = settings.geminiModel.trim().ifBlank { "gemini-3.5-flash-lite" }

        val prompt = """
            ${buildPersonaInstruction(settings.coachFlirtyMode)}

            ${buildContextBlock(summary, goals, streak, healthMetrics, bodyProfile ?: settings.bodyProfile, latestWeight, latestBp)}

            Rédige un débrief clair en 3 à 5 phrases : 1 point fort nutritionnel précis, 1 explication pédagogique sur ce qui manque ou déséquilibre (protéines, fibres, sucres, lipides, ou sel si tension surveillée), et 1 action concrète pour le prochain repas ou entraînement. Pas de markdown.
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
                put("maxOutputTokens", 420)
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
        healthMetrics: DailyHealthMetrics?,
        bodyProfile: UserBodyProfile? = null,
        latestWeight: HealthLogEntry? = null,
        latestBp: HealthLogEntry? = null
    ): Result<String> = runCatching {
        val settings = preferencesRepository.getSettings()
        val apiKey = settings.geminiApiKey.trim()
        require(apiKey.isNotBlank()) {
            "Ajoute ta clé gratuite Google AI Studio dans Réglages pour discuter avec Coach Karim !"
        }
        val model = settings.geminiModel.trim().ifBlank { "gemini-3.5-flash-lite" }

        val systemText = """
            ${buildPersonaInstruction(settings.coachFlirtyMode)}

            Contexte nutrition, poids, tension & activité en temps réel de l'utilisateur :
            ${buildContextBlock(summary, goals, streak, healthMetrics, bodyProfile ?: settings.bodyProfile, latestWeight, latestBp)}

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
