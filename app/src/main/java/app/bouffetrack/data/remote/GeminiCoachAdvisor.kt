package app.bouffetrack.data.remote

import app.bouffetrack.data.local.UserPreferencesRepository
import app.bouffetrack.domain.model.AiMealAnalysis
import app.bouffetrack.domain.model.CoachChatMessage
import app.bouffetrack.domain.model.DailyGoals
import app.bouffetrack.domain.model.DailyHealthMetrics
import app.bouffetrack.domain.model.DailySummary
import app.bouffetrack.domain.model.HealthLogEntry
import app.bouffetrack.domain.model.MealType
import app.bouffetrack.domain.model.UserBodyProfile
import app.bouffetrack.domain.util.CalculatedGoalPlan
import app.bouffetrack.domain.util.CalorieGoalCalculator
import app.bouffetrack.domain.util.CoachTemporalContext
import app.bouffetrack.domain.util.CoachTemporalContextBuilder
import app.bouffetrack.domain.util.DayRelation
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
        latestBp: HealthLogEntry? = null,
        temporal: CoachTemporalContext = CoachTemporalContextBuilder.build(summary)
    ): String {
        val mealBreakdown = if (summary.entries.isEmpty()) {
            "Aucun repas enregistré pour cette journée."
        } else {
            MealType.entries.mapNotNull { mealType ->
                val group = summary.entries.filter { it.mealType == mealType }
                if (group.isEmpty()) return@mapNotNull null
                val subKcal = group.sumOf { it.caloriesKcal }.roundToInt()
                val subProt = group.sumOf { it.proteinGrams }.roundToInt()
                val subFiber = group.sumOf { it.fiberGrams }.roundToInt()
                val itemsText = group.joinToString("\n") { e ->
                    "  • ${e.foodName} (${e.quantityGrams.roundToInt()}g) : ${e.caloriesKcal.roundToInt()} kcal, P ${e.proteinGrams.roundToInt()}g, G ${e.carbsGrams.roundToInt()}g (sucres ${e.sugarsGrams.roundToInt()}g), L ${e.fatGrams.roundToInt()}g, Fibres ${e.fiberGrams.roundToInt()}g, Sel ${"%.1f".format(e.saltGrams)}g, Nutri-Score ${e.nutriScore.grade}"
                }
                "[${mealType.labelFr} — $subKcal kcal, P ${subProt}g, Fibres ${subFiber}g]\n$itemsText"
            }.joinToString("\n")
        }

        val healthLabel = if (temporal.isToday) "Google Health aujourd'hui" else "Google Health ce jour-là"
        val healthLine = if (healthMetrics != null) {
            "$healthLabel : ${healthMetrics.steps} pas, ${healthMetrics.activeCaloriesBurned.roundToInt()} kcal actives brûlées" +
                (healthMetrics.latestWeightKg?.let { ", poids ${"%.1f".format(it)} kg" } ?: "")
        } else {
            "Google Health non connecté ou sans mesure pour cette date."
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
            ${temporal.buildPromptTimeBlock(goals, summary)}

            Données nutritionnelles de la journée consultée (${summary.date}) :
            - $profileLine
            - $bpLine
            - Série (streak) : ${streak.currentStreakDays} jour(s) (${streak.rankLabel})
            - Calories : ${summary.totalCalories.roundToInt()} / ${goals.caloriesKcal} kcal (écart ${(goals.caloriesKcal - summary.totalCalories).roundToInt()} kcal)
            - Protéines : ${summary.totalProtein.roundToInt()} / ${goals.proteinGrams} g
            - Glucides : ${summary.totalCarbs.roundToInt()} / ${goals.carbsGrams} g (sucres ${summary.totalSugars.roundToInt()} g)
            - Lipides : ${summary.totalFat.roundToInt()} / ${goals.fatGrams} g (saturés ${summary.totalSaturatedFat.roundToInt()} g)
            - Fibres : ${summary.totalFiber.roundToInt()} / ${goals.fiberGrams} g
            - Sel : ${"%.1f".format(summary.totalSalt)} g (repère OMS < 5 g/j)
            - Score nutritionnel : ${summary.qualityScore}/100
            - $healthLine
            Détail des repas saisis :
            $mealBreakdown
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
     * Suggests 3 concrete meal/snack ideas tailored to remaining daily macros AND remaining meals ahead.
     */
    suspend fun suggestNextMeals(
        summary: DailySummary,
        goals: DailyGoals,
        mealLabelFr: String,
        latestBp: HealthLogEntry? = null,
        targetMealType: MealType? = null,
        temporal: CoachTemporalContext = CoachTemporalContextBuilder.build(summary)
    ): Result<MealSuggestionsResult> = runCatching {
        val settings = preferencesRepository.getSettings()
        val apiKey = settings.geminiApiKey.trim()
        require(apiKey.isNotBlank()) {
            "Ajoute ta clé gratuite Google AI Studio dans Réglages pour les idées repas IA de Karim."
        }
        val model = settings.geminiModel.trim().ifBlank { "gemini-3.5-flash-lite" }

        val rawRemKcal = (goals.caloriesKcal - summary.totalCalories).roundToInt().coerceAtLeast(180)
        val rawRemProt = (goals.proteinGrams - summary.totalProtein).roundToInt().coerceAtLeast(15)
        val rawRemFiber = (goals.fiberGrams - summary.totalFiber).roundToInt().coerceAtLeast(4)
        val rawRemSalt = (5.0 - summary.totalSalt).coerceAtLeast(0.3)

        // Share of remaining daily budget allocated to THIS specific meal so we leave room for subsequent meals!
        val share = when {
            temporal.isPastDay -> when (targetMealType) {
                MealType.SNACK -> 0.15
                MealType.BREAKFAST -> 0.25
                else -> 0.35
            }
            targetMealType == MealType.SNACK && MealType.DINNER in temporal.expectedRemainingMeals -> 0.25
            targetMealType == MealType.BREAKFAST && temporal.expectedRemainingMeals.size >= 2 -> 0.30
            targetMealType == MealType.LUNCH && MealType.DINNER in temporal.expectedRemainingMeals -> 0.50
            else -> temporal.nextMealBudgetShare
        }

        val targetKcal = (rawRemKcal * share).roundToInt().coerceIn(160, 950)
        val targetProt = (rawRemProt * share).roundToInt().coerceIn(12, 65)
        val targetFiber = (rawRemFiber * share).roundToInt().coerceIn(3, 18)
        val targetSalt = (rawRemSalt * share).coerceIn(0.2, 2.0)

        val mealsAfterThis = if (temporal.isToday) {
            temporal.expectedRemainingMeals.filter { it != targetMealType }
        } else {
            emptyList()
        }
        val pacingNote = if (mealsAfterThis.isNotEmpty()) {
            "ATTENTION : il restera encore d'autres repas après celui-ci (${mealsAfterThis.joinToString(", ") { it.labelFr }}). Garde donc une marge confortable pour la suite et vise environ ~$targetKcal kcal et ~$targetProt g de protéines pour ce $mealLabelFr (sur $rawRemKcal kcal et $rawRemProt g restants sur la journée)."
        } else {
            "C'est le dernier repas majeur à calibrer sur le budget restant (~$targetKcal kcal, ~$targetProt g de protéines)."
        }

        val prompt = """
            ${buildPersonaInstruction(settings.coachFlirtyMode)}

            Il est actuellement ${temporal.formattedTimeFr} (${temporal.contextBadgeFr}).
            Propose exactement 3 idées concrètes, simples, savoureuses et réalistes pour : $mealLabelFr.
            $pacingNote
            Objectifs ciblés pour CE repas :
            - Calories visées : ~$targetKcal kcal (reste journée : $rawRemKcal kcal)
            - Protéines visées : ~$targetProt g (manque journée : $rawRemProt g)
            - Fibres visées : ~$targetFiber g (manque journée : $rawRemFiber g)
            - Sel max pour ce repas : ~${"%.1f".format(targetSalt)} g (marge journée < 5g/j : ${"%.1f".format(rawRemSalt)} g)
            - Suivi tension artérielle : ${if (settings.bodyProfile.monitorsBloodPressure) "OUI (privilégie peu de sel, herbes/épices, légumes riches en potassium)" else "Non"}
            ${latestBp?.formattedBp?.let { "- Dernière tension : $it" } ?: ""}

            Réponds UNIQUEMENT en JSON valide respectant ce schéma exact :
            {
              "coachIntro": "1-2 phrases punchy de Karim qui mentionnent le moment de la journée et la place laissée aux repas suivants si applicable (sans le mot carré)",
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
                  "karimNote": "Pourquoi ce plat colle pile à ton moment de la journée et tes objectifs"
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
            coachIntro = parsed.coachIntro.ifBlank { "Voici 3 options taillées sur ton moment de la journée et tes macros." },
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
        latestBp: HealthLogEntry? = null,
        temporal: CoachTemporalContext = CoachTemporalContextBuilder.build(summary)
    ): Result<String> = runCatching {
        val settings = preferencesRepository.getSettings()
        val apiKey = settings.geminiApiKey.trim()
        require(apiKey.isNotBlank()) {
            "Ajoute ta clé gratuite Google AI Studio dans Réglages pour recevoir l'analyse IA de Karim !"
        }
        val model = settings.geminiModel.trim().ifBlank { "gemini-3.5-flash-lite" }

        val taskDirective = when (temporal.dayRelation) {
            DayRelation.YESTERDAY, DayRelation.PAST_DAY -> {
                val dayRef = if (temporal.dayRelation == DayRelation.YESTERDAY) "d'hier (${temporal.formattedDateFr})" else "du ${temporal.formattedDateFr}"
                """
                    Rédige le bilan complet et soigné de la journée $dayRef en 3 courts paragraphes bien séparés par un saut de ligne (pas de ** ni de ###, français naturel et fluide) :
                    1) Verdict de cette journée passée (ce qui a bien tourné, chiffré et au passé).
                    2) Point nutritionnel clé à corriger sur ce jour-là avec une courte explication biologique/sportive (protéines, fibres, sucres, lipides, ou sel si tension surveillée).
                    3) Leçon concrète à appliquer aujourd'hui ou demain (aliments ou réflexe précis).
                """.trimIndent()
            }
            DayRelation.TODAY -> {
                """
                    Rédige un point d'étape soigné adapté à l'heure exacte (${temporal.formattedTimeFr}, ${temporal.dayPhase.labelFr}) en 3 courts paragraphes bien séparés par un saut de ligne (pas de ** ni de ###, français naturel et fluide) :
                    1) Où tu en es à ${temporal.formattedTimeFr} : évalue le rythme réel par rapport aux repas déjà saisis (${temporal.loggedMealsSummaryFr}) en gardant bien en tête les repas encore à venir (${temporal.remainingMealsSummaryFr}). Ne reproche jamais un total partiel qui est normal pour cette heure !
                    2) Point d'attention nutritionnel précis avec le POURQUOI biologique/sportif (protéines, fibres, glycémie, bons lipides, ou sel/potassium si suivi tension).
                    3) Plan d'action concret et chiffré pour la suite de la journée (exemples d'aliments/grammes adaptés au budget restant et aux repas qu'il reste à faire).
                """.trimIndent()
            }
        }

        val prompt = """
            ${buildPersonaInstruction(settings.coachFlirtyMode)}

            ${buildContextBlock(summary, goals, streak, healthMetrics, bodyProfile ?: settings.bodyProfile, latestWeight, latestBp, temporal)}

            $taskDirective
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
                put("temperature", 0.72)
                put("maxOutputTokens", 760)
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
        latestBp: HealthLogEntry? = null,
        temporal: CoachTemporalContext = CoachTemporalContextBuilder.build(summary)
    ): Result<String> = runCatching {
        val settings = preferencesRepository.getSettings()
        val apiKey = settings.geminiApiKey.trim()
        require(apiKey.isNotBlank()) {
            "Ajoute ta clé gratuite Google AI Studio dans Réglages pour discuter avec Coach Karim !"
        }
        val model = settings.geminiModel.trim().ifBlank { "gemini-3.5-flash-lite" }

        val systemText = """
            ${buildPersonaInstruction(settings.coachFlirtyMode)}

            Contexte nutrition, poids, tension, heure actuelle & activité de l'utilisateur :
            ${buildContextBlock(summary, goals, streak, healthMetrics, bodyProfile ?: settings.bodyProfile, latestWeight, latestBp, temporal)}

            Réponds directement à sa question en 2 à 6 phrases claires, concrètes et pédagogiques (propose des grammes, aliments précis ou conseils sportifs adaptés à la journée consultée et à l'heure actuelle quand c'est pertinent). Pas de formatage markdown lourd (évite les ** et ###).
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
