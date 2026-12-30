package app.bouffetrack.domain.util

import app.bouffetrack.domain.model.DailyGoals
import app.bouffetrack.domain.model.DailySummary
import app.bouffetrack.domain.model.FoodItem
import app.bouffetrack.domain.model.NutriScore
import java.time.LocalDate
import java.time.LocalTime
import kotlin.math.roundToInt

enum class CoachMood {
    DEFAULT,
    STRICT,
    PROUD,
    FIRE
}

data class CoachTip(
    val mood: CoachMood,
    val badge: String,
    val message: String
)

data class StreakStats(
    val currentStreakDays: Int = 0,
    val loggedToday: Boolean = false,
    val totalLoggedDays: Int = 0,
    val rankLabel: String = "Bleu qui débute"
)

object StreakCalculator {

    fun compute(loggedDatesIso: List<String>, today: LocalDate = LocalDate.now()): StreakStats {
        val parsed = loggedDatesIso
            .mapNotNull { runCatching { LocalDate.parse(it) }.getOrNull() }
            .distinct()
            .toSet()

        val loggedToday = today in parsed
        val startCursor = when {
            loggedToday -> today
            today.minusDays(1) in parsed -> today.minusDays(1)
            else -> null
        }

        var streak = 0
        if (startCursor != null) {
            var cursor: LocalDate = startCursor
            while (cursor in parsed) {
                streak++
                cursor = cursor.minusDays(1)
            }
        }

        val rank = when {
            streak >= 30 -> "Patron absolu"
            streak >= 14 -> "Machine de guerre"
            streak >= 7 -> "Solide sur les appuis"
            streak >= 3 -> "BG discipliné"
            parsed.isNotEmpty() -> "Sous surveillance"
            else -> "Bleu qui débute"
        }

        return StreakStats(
            currentStreakDays = streak,
            loggedToday = loggedToday,
            totalLoggedDays = parsed.size,
            rankLabel = rank
        )
    }

    fun determineDailyMood(
        summary: DailySummary,
        goals: DailyGoals,
        streak: StreakStats,
        hourOfDay: Int = LocalTime.now().hour
    ): CoachMood {
        if (summary.entries.isEmpty()) {
            return if (hourOfDay >= 11 || streak.currentStreakDays >= 2) CoachMood.STRICT else CoachMood.DEFAULT
        }
        val lowProteinLate = summary.totalProtein < goals.proteinGrams * 0.5 && hourOfDay >= 15
        val highSugar = summary.totalSugars > 55.0
        val lowFiberHighKcal = summary.totalCalories > 1100 && summary.totalFiber < 10.0

        if (lowProteinLate || highSugar || lowFiberHighKcal || summary.qualityScore < 52) {
            return CoachMood.STRICT
        }
        if (streak.currentStreakDays >= 5 && summary.qualityScore >= 70) {
            return CoachMood.FIRE
        }
        if (summary.qualityScore >= 74) {
            return CoachMood.PROUD
        }
        return CoachMood.DEFAULT
    }

    fun buildDailyCoachTip(
        summary: DailySummary,
        goals: DailyGoals,
        streak: StreakStats,
        flirtyPersona: Boolean,
        hourOfDay: Int = LocalTime.now().hour
    ): CoachTip {
        val mood = determineDailyMood(summary, goals, streak, hourOfDay)

        if (!flirtyPersona) {
            return when {
                summary.entries.isEmpty() -> CoachTip(
                    mood,
                    "Démarrage",
                    "Enregistre ton premier repas pour lancer le suivi nutritionnel et garder ta série (${streak.currentStreakDays}j)."
                )
                summary.totalSugars > 55.0 -> CoachTip(
                    mood,
                    "Focus sucres",
                    "${summary.totalSugars.roundToInt()}g de sucres déjà atteints : privilégie des glucides complexes et des fibres au prochain repas pour stabiliser ta glycémie."
                )
                summary.totalProtein < goals.proteinGrams * 0.5 && hourOfDay >= 15 -> CoachTip(
                    mood,
                    "Focus protéines",
                    "Tu es à ${summary.totalProtein.roundToInt()}g de protéines : vise une portion riche (viande maigre, poisson, œufs ou légumineuses) ce soir."
                )
                summary.totalCalories > 1100 && summary.totalFiber < 10.0 -> CoachTip(
                    mood,
                    "Focus fibres",
                    "Seulement ${summary.totalFiber.roundToInt()}g de fibres jusqu'ici : ajoute des légumes verts ou des céréales complètes pour la satiété."
                )
                else -> CoachTip(
                    mood,
                    "Équilibre",
                    "Score nutritionnel ${summary.qualityScore}/100. Demande l'analyse IA pour un conseil sur mesure."
                )
            }
        }

        return when {
            summary.entries.isEmpty() && streak.currentStreakDays >= 2 -> CoachTip(
                CoachMood.STRICT,
                "Série en jeu",
                "Tu comptes vraiment gâcher ${streak.currentStreakDays} jours d'efforts ? Pas de repas noté = pas de pilotage des macros. Allez beau gosse, envoie ton assiette."
            )
            summary.entries.isEmpty() && hourOfDay < 11 -> CoachTip(
                CoachMood.DEFAULT,
                "Mise en route",
                "Debout champion. Un bon petit-déj riche en protéines et fibres t'évite le coup de barre à 11h. Note-moi ça vite fait, je t'ai à l'œil."
            )
            summary.entries.isEmpty() -> CoachTip(
                CoachMood.STRICT,
                "Au rapport",
                "Il est ${hourOfDay}h et ton journal est vide ? Si tu mesures rien, tu progresses au hasard. Balance la photo de ton plat, je m'occupe du reste."
            )
            summary.totalSugars > 55.0 -> CoachTip(
                CoachMood.STRICT,
                "Pic de glycémie",
                "${summary.totalSugars.roundToInt()}g de sucres aujourd'hui — ton insuline fait des montagnes russes là. Au prochain repas, mise sur des légumes et des protéines pour casser ce pic, t'es prévenu 🤨"
            )
            summary.totalProtein < goals.proteinGrams * 0.5 && hourOfDay >= 15 -> CoachTip(
                CoachMood.STRICT,
                "Manque de protéines",
                "Seulement ${summary.totalProtein.roundToInt()}g de protéines sur tes ${goals.proteinGrams}g à ${hourOfDay}h ? Sans protéines, pas de satiété ni de muscle. Tu me blinde le dîner (poulet, poisson, skyr ou lentilles), j'accepte pas moins 💪"
            )
            summary.totalCalories > 1100 && summary.totalFiber < 10.0 -> CoachTip(
                CoachMood.STRICT,
                "Alerte fibres",
                "T'as déjà ${summary.totalCalories.roundToInt()} kcal au compteur mais à peine ${summary.totalFiber.roundToInt()}g de fibres : tu vas avoir la dalle dans deux heures. Rajoute des légumes verts ou du complet ce soir, fais-moi confiance."
            )
            summary.totalSaturatedFat > 24.0 -> CoachTip(
                CoachMood.STRICT,
                "Lipides saturés",
                "Doucement sur les graisses saturées (${summary.totalSaturatedFat.roundToInt()}g). Garde les lipides pour les bons oméga-3 (avocat, huile d'olive, poisson gras) — ton cœur et ta silhouette me diront merci."
            )
            streak.currentStreakDays >= 5 && summary.qualityScore >= 70 -> CoachTip(
                CoachMood.FIRE,
                "Rythme d'acier",
                "${streak.currentStreakDays} jours d'affilée avec ${summary.totalProtein.roundToInt()}g de prot et ${summary.totalFiber.roundToInt()}g de fibres… là tu bosses avec intelligence. Avoue que t'adores quand je te pousse au max 🔥"
            )
            summary.qualityScore >= 74 -> CoachTip(
                CoachMood.PROUD,
                "Bilan solide",
                "Beau travail : ${summary.qualityScore}/100 en équilibre nutritionnel, bons apports sans excès de sucre. Continue de m'écouter comme ça, la discipline te va trop bien 😏"
            )
            else -> CoachTip(
                CoachMood.DEFAULT,
                "Cap à ajuster",
                "${summary.totalCalories.roundToInt()} kcal enregistrées (${summary.totalProtein.roundToInt()}g prot, ${summary.totalFiber.roundToInt()}g fibres). Clique sur « Conseil IA » si tu veux mon plan exact pour finir ta journée proprement."
            )
        }
    }

    fun barcodeReaction(food: FoodItem, flirtyPersona: Boolean): Pair<CoachMood, String> {
        val highProtein = food.proteinPer100g >= 15.0
        val highFiber = food.fiberPer100g >= 5.0
        val highSugar = food.sugarsPer100g >= 18.0
        val highSatFat = food.saturatedFatPer100g >= 8.0
        val lowScore = food.nutriScore == NutriScore.D || food.nutriScore == NutriScore.E

        if (!flirtyPersona) {
            return when {
                highSugar && highSatFat -> CoachMood.STRICT to
                    "Riche en sucres (${food.sugarsPer100g.roundToInt()}g/100g) et graisses saturées : garde une petite portion."
                highProtein && !highSugar -> CoachMood.PROUD to
                    "Excellente densité protéique (${food.proteinPer100g.roundToInt()}g/100g) pour la satiété et les muscles."
                highFiber -> CoachMood.PROUD to
                    "Très bonne source de fibres (${food.fiberPer100g.roundToInt()}g/100g), idéal pour une énergie stable."
                else -> CoachMood.DEFAULT to
                    "Apport équilibré. Vérifie simplement la portion ci-dessous."
            }
        }

        return when {
            highSugar -> CoachMood.STRICT to
                "${food.sugarsPer100g.roundToInt()}g de sucres aux 100g… ça va te faire un pic de glycémie puis un gros coup de mou. Si tu le manges, associe-le à des protéines ou réduis la portion, je te préviens 🤨"
            highSatFat && lowScore -> CoachMood.STRICT to
                "Costaud en graisses saturées (${food.saturatedFatPer100g.roundToInt()}g/100g) pour peu de protéines. Plaisir ponctuel OK, mais me fais pas ça tous les jours beau gosse."
            highProtein -> CoachMood.PROUD to
                "Ah, ${food.proteinPer100g.roundToInt()}g de protéines aux 100g ! Ça cale bien et ça nourrit le muscle. Là tu réfléchis avant d'acheter, j'aime ça 💪"
            highFiber -> CoachMood.PROUD to
                "Bien joué sur les fibres (${food.fiberPer100g.roundToInt()}g/100g) : digestion fluide et zéro fringale derrière. Tu vois que mes leçons rentrent 😏"
            food.nutriScore == NutriScore.A || food.nutriScore == NutriScore.B -> CoachMood.PROUD to
                "Profil nutritionnel propre (Nutri ${food.nutriScore.grade}, ${food.caloriesPer100g.roundToInt()} kcal/100g). Ajuste la quantité et valide."
            else -> CoachMood.DEFAULT to
                "${food.caloriesPer100g.roundToInt()} kcal aux 100g, correct pour dépanner. Fais juste gaffe à la portion et complète avec un peu de frais."
        }
    }

    fun periodVerdict(
        avgQuality: Int,
        avgProtein: Double,
        goalProtein: Int,
        avgFiber: Double,
        goalFiber: Int,
        activeDaysCount: Int,
        flirtyPersona: Boolean
    ): Pair<CoachMood, String> {
        if (activeDaysCount == 0) {
            return CoachMood.STRICT to if (flirtyPersona) {
                "Zéro jour noté sur la période… tu veux qu'on se fâche ? Sans données, impossible d'ajuster tes macros. Allez, on démarre aujourd'hui."
            } else {
                "Commence à enregistrer tes repas pour suivre tes moyennes nutritionnelles."
            }
        }
        val protRatio = avgProtein / goalProtein.coerceAtLeast(40)
        val fiberRatio = avgFiber / goalFiber.coerceAtLeast(10)

        if (!flirtyPersona) {
            return when {
                avgQuality >= 75 -> CoachMood.FIRE to
                    "Super régularité ($avgQuality/100) avec ${avgProtein.roundToInt()}g de protéines et ${avgFiber.roundToInt()}g de fibres en moyenne."
                protRatio < 0.7 -> CoachMood.STRICT to
                    "Moyenne de ${avgProtein.roundToInt()}g de protéines/jour (objectif ${goalProtein}g) : augmente les apports protéiques pour optimiser ta satiété."
                else -> CoachMood.PROUD to
                    "Bilan moyen de $avgQuality/100 sur $activeDaysCount jour(s). Continue à soigner fibres et protéines."
            }
        }
        return when {
            avgQuality >= 75 && protRatio >= 0.8 -> CoachMood.FIRE to
                "Solide bilan : $avgQuality/100, ${avgProtein.roundToInt()}g de protéines et ${avgFiber.roundToInt()}g de fibres par jour. Ton corps récupère bien et ça se voit, lâche rien 🔥"
            protRatio < 0.7 -> CoachMood.STRICT to
                "On va bosser tes protéines sérieusement : ${avgProtein.roundToInt()}g/jour en moyenne contre ${goalProtein}g visés. C'est ce qui tient ta faim et ton métabolisme — on corrige dès ce soir."
            fiberRatio < 0.6 -> CoachMood.STRICT to
                "Tu manques de fibres (${avgFiber.roundToInt()}g/jour sur ${goalFiber}g). Rajoute des légumineuses, fruits entiers ou avoine : meilleure énergie, moins de fringales. Zéro excuse."
            else -> CoachMood.PROUD to
                "Bonne dynamique ($avgQuality/100 sur $activeDaysCount jours). Encore un petit coup de vis sur la régularité et tu passes au niveau supérieur 😏"
        }
    }
}
