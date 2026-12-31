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
        hourOfDay: Int = LocalTime.now().hour,
        temporal: CoachTemporalContext? = null
    ): CoachMood {
        val ctx = temporal ?: CoachTemporalContextBuilder.build(
            summary = summary,
            nowTime = LocalTime.of(hourOfDay.coerceIn(0, 23), 0)
        )

        if (summary.entries.isEmpty()) {
            return when {
                ctx.isPastDay -> CoachMood.DEFAULT
                ctx.nowTime.hour >= 11 || streak.currentStreakDays >= 2 -> CoachMood.STRICT
                else -> CoachMood.DEFAULT
            }
        }

        val highSugar = summary.totalSugars > 55.0
        val highSatFat = summary.totalSaturatedFat > 24.0
        val highSalt = summary.totalSalt > 5.5

        if (ctx.isPastDay) {
            val lowProteinFullDay = summary.totalProtein < goals.proteinGrams * 0.72
            val lowFiberFullDay = summary.totalCalories > 1100 && summary.totalFiber < goals.fiberGrams * 0.5
            if (lowProteinFullDay || lowFiberFullDay || highSugar || highSatFat || highSalt || summary.qualityScore < 55) {
                return CoachMood.STRICT
            }
            if (summary.qualityScore >= 78 && summary.totalProtein >= goals.proteinGrams * 0.85) {
                return CoachMood.FIRE
            }
            if (summary.qualityScore >= 70) {
                return CoachMood.PROUD
            }
            return CoachMood.DEFAULT
        }

        // Today: evaluate relative to current time of day & remaining meals
        val expectedProtByNow = goals.proteinGrams * (ctx.expectedProgressFraction * 0.72)
        val lowProteinForTime = ctx.dayPhase in setOf(DayPhase.EVENING, DayPhase.LATE_NIGHT) &&
            summary.totalProtein < expectedProtByNow
        val lowFiberHighKcal = summary.totalCalories > 1100 && summary.totalFiber < 10.0
        val heavyEarlyBudget = ctx.expectedRemainingMeals.any { it == app.bouffetrack.domain.model.MealType.DINNER } &&
            summary.totalCalories > goals.caloriesKcal * 0.82

        if (lowProteinForTime || highSugar || highSalt || lowFiberHighKcal || heavyEarlyBudget || summary.qualityScore < 52) {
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
        hourOfDay: Int = LocalTime.now().hour,
        temporal: CoachTemporalContext? = null
    ): CoachTip {
        val ctx = temporal ?: CoachTemporalContextBuilder.build(
            summary = summary,
            nowTime = LocalTime.of(hourOfDay.coerceIn(0, 23), 0)
        )
        val mood = determineDailyMood(summary, goals, streak, ctx.nowTime.hour, ctx)

        if (ctx.isPastDay) {
            return buildPastDayCoachTip(summary, goals, ctx, mood, flirtyPersona)
        }

        val remKcal = (goals.caloriesKcal - summary.totalCalories).roundToInt()
        val remProt = (goals.proteinGrams - summary.totalProtein).roundToInt().coerceAtLeast(0)
        val hasDinnerAhead = app.bouffetrack.domain.model.MealType.DINNER in ctx.expectedRemainingMeals
        val hasLunchAhead = app.bouffetrack.domain.model.MealType.LUNCH in ctx.expectedRemainingMeals
        val hasMealsAhead = ctx.expectedRemainingMeals.isNotEmpty()
        val remainingText = ctx.remainingMealsSummaryFr.lowercase()

        if (!flirtyPersona) {
            return when {
                summary.entries.isEmpty() -> CoachTip(
                    mood,
                    "Démarrage",
                    "Il est ${ctx.formattedTimeFr} : enregistre ton premier repas pour lancer le suivi nutritionnel et garder ta série (${streak.currentStreakDays}j)."
                )
                hasDinnerAhead && summary.totalCalories > goals.caloriesKcal * 0.82 -> CoachTip(
                    mood,
                    "Cap calories",
                    "À ${ctx.formattedTimeFr}, tu as déjà atteint ${summary.totalCalories.roundToInt()} / ${goals.caloriesKcal} kcal alors qu'il reste encore à prévoir ($remainingText). Privilégie un repas léger riche en légumes et protéines maigres."
                )
                summary.totalSugars > 55.0 -> CoachTip(
                    mood,
                    "Focus sucres",
                    "${summary.totalSugars.roundToInt()}g de sucres déjà atteints à ${ctx.formattedTimeFr} : mise sur des glucides complexes, protéines et fibres pour la suite ($remainingText) afin de stabiliser ta glycémie."
                )
                summary.totalSalt > 5.0 -> CoachTip(
                    mood,
                    "Vigilance sel",
                    "Déjà ${"%.1f".format(summary.totalSalt)}g de sel (repère OMS < 5g/j) : privilégie des aliments bruts, herbes et légumes riches en potassium pour la suite."
                )
                ctx.dayPhase in setOf(DayPhase.EVENING, DayPhase.LATE_NIGHT) && summary.totalProtein < goals.proteinGrams * 0.65 -> CoachTip(
                    mood,
                    "Focus protéines",
                    "À ${ctx.formattedTimeFr}, tu es à ${summary.totalProtein.roundToInt()}/${goals.proteinGrams}g de protéines : vise une portion riche (poisson, volaille, œufs, tofu ou légumineuses) pour boucler ta journée."
                )
                summary.totalCalories > 1100 && summary.totalFiber < 10.0 -> CoachTip(
                    mood,
                    "Focus fibres",
                    "Seulement ${summary.totalFiber.roundToInt()}g de fibres jusqu'ici : ajoute des légumes verts, légumineuses ou céréales complètes sur la suite ($remainingText) pour la satiété."
                )
                hasMealsAhead && (hasLunchAhead || hasDinnerAhead) -> CoachTip(
                    mood,
                    "Point ${ctx.dayPhase.labelFr.lowercase()}",
                    "À ${ctx.formattedTimeFr}, tu es à ${summary.totalCalories.roundToInt()} kcal (${summary.totalProtein.roundToInt()}g prot, score ${summary.qualityScore}/100). Il te reste ~${remKcal.coerceAtLeast(0)} kcal et ${remProt}g de protéines à répartir sur : $remainingText."
                )
                else -> CoachTip(
                    mood,
                    "Équilibre",
                    "Bilan du jour à ${ctx.formattedTimeFr} : ${summary.totalCalories.roundToInt()}/${goals.caloriesKcal} kcal, score ${summary.qualityScore}/100. Lance l'analyse IA pour un retour détaillé."
                )
            }
        }

        // Flirty / Coach Karim persona, strictly aware of time of day & remaining meals
        return when {
            summary.entries.isEmpty() && streak.currentStreakDays >= 2 -> CoachTip(
                CoachMood.STRICT,
                "Série en jeu",
                "Il est ${ctx.formattedTimeFr} : tu comptes vraiment gâcher ${streak.currentStreakDays} jours d'efforts ? Pas de repas noté = pas de pilotage des macros. Allez beau gosse, envoie ton assiette."
            )
            summary.entries.isEmpty() && ctx.nowTime.hour < 11 -> CoachTip(
                CoachMood.DEFAULT,
                "Mise en route",
                "Debout champion (${ctx.formattedTimeFr}). Un bon petit-déj riche en protéines et fibres t'évite le coup de barre à 11h et lance la machine pour la journée. Note-moi ça vite fait, je t'ai à l'œil."
            )
            summary.entries.isEmpty() -> CoachTip(
                CoachMood.STRICT,
                "Au rapport",
                "Il est ${ctx.formattedTimeFr} et ton journal est encore vide ? Si tu mesures rien, tu progresses au hasard. Balance la photo ou la dictée de ton plat, je m'occupe du reste."
            )
            hasDinnerAhead && summary.totalCalories > goals.caloriesKcal * 0.82 -> CoachTip(
                CoachMood.STRICT,
                "Budget serré",
                "À ${ctx.formattedTimeFr}, t'as déjà cramé ${summary.totalCalories.roundToInt()} kcal sur ${goals.caloriesKcal} alors qu'il reste encore à manger ($remainingText) ! Ce soir on joue malin : légumes verts + protéines maigres (poisson, volaille ou œufs) pour finir propre sans exploser le compteur."
            )
            summary.totalSugars > 55.0 -> CoachTip(
                CoachMood.STRICT,
                "Pic de glycémie",
                "${summary.totalSugars.roundToInt()}g de sucres déjà à ${ctx.formattedTimeFr} — ton insuline fait des montagnes russes là. Pour la suite ($remainingText), tu mises sur protéines + fibres pour calmer le jeu, t'es prévenu 🤨"
            )
            summary.totalSalt > 5.0 -> CoachTip(
                CoachMood.STRICT,
                "Frein sur le sel",
                "T'es déjà à ${"%.1f".format(summary.totalSalt)}g de sel à ${ctx.formattedTimeFr} (le repère c'est < 5g/j). Pour les repas qui restent ($remainingText), on passe aux produits frais, épices et légumes riches en potassium : ton cœur et ta tension me remercieront."
            )
            ctx.dayPhase in setOf(DayPhase.EVENING, DayPhase.LATE_NIGHT) && summary.totalProtein < goals.proteinGrams * 0.65 -> CoachTip(
                CoachMood.STRICT,
                "Manque de protéines",
                "Il est ${ctx.formattedTimeFr} et t'es à ${summary.totalProtein.roundToInt()}g de protéines sur ${goals.proteinGrams}g ? Sans protéines, pas de satiété ni de muscle. Tu me blindes le dîner (poulet, poisson, skyr ou lentilles), j'accepte pas moins 💪"
            )
            summary.totalCalories > 1100 && summary.totalFiber < 10.0 -> CoachTip(
                CoachMood.STRICT,
                "Alerte fibres",
                "T'as déjà ${summary.totalCalories.roundToInt()} kcal au compteur à ${ctx.formattedTimeFr} mais à peine ${summary.totalFiber.roundToInt()}g de fibres : tu vas avoir la dalle dans deux heures. Rajoute des légumes verts ou du complet sur la suite ($remainingText), fais-moi confiance."
            )
            summary.totalSaturatedFat > 24.0 -> CoachTip(
                CoachMood.STRICT,
                "Lipides saturés",
                "Doucement sur les graisses saturées (${summary.totalSaturatedFat.roundToInt()}g). Pour la fin de journée, garde les lipides pour les bons oméga-3 (avocat, huile d'olive, poisson gras) — ton cœur et ta silhouette te diront merci."
            )
            hasMealsAhead && ctx.dayPhase in setOf(DayPhase.EARLY_MORNING, DayPhase.LATE_MORNING, DayPhase.MIDDAY, DayPhase.AFTERNOON) -> CoachTip(
                if (summary.qualityScore >= 72) CoachMood.PROUD else CoachMood.DEFAULT,
                "Point ${ctx.dayPhase.labelFr.lowercase()}",
                "À ${ctx.formattedTimeFr}, tu tiens un bon rythme : ${summary.totalCalories.roundToInt()} kcal, ${summary.totalProtein.roundToInt()}g de protéines et score ${summary.qualityScore}/100. Il te reste ~${remKcal.coerceAtLeast(0)} kcal et ${remProt}g de prot à répartir sereinement sur la suite ($remainingText) — lance mon analyse IA pour le plan exact 😏"
            )
            streak.currentStreakDays >= 5 && summary.qualityScore >= 70 -> CoachTip(
                CoachMood.FIRE,
                "Rythme d'acier",
                "${streak.currentStreakDays} jours d'affilée avec ${summary.totalProtein.roundToInt()}g de prot et ${summary.totalFiber.roundToInt()}g de fibres… là tu bosses avec intelligence. Avoue que t'adores quand je te pousse au max 🔥"
            )
            summary.qualityScore >= 74 -> CoachTip(
                CoachMood.PROUD,
                "Bilan solide",
                "Beau travail jusqu'ici (${ctx.formattedTimeFr}) : ${summary.qualityScore}/100 en équilibre nutritionnel, bons apports sans excès de sucre. Continue de m'écouter comme ça, la discipline te va trop bien 😏"
            )
            else -> CoachTip(
                CoachMood.DEFAULT,
                "Cap à ajuster",
                "À ${ctx.formattedTimeFr} : ${summary.totalCalories.roundToInt()} kcal enregistrées (${summary.totalProtein.roundToInt()}g prot, ${summary.totalFiber.roundToInt()}g fibres). Lance l'analyse IA pour mon plan exact sur la fin de journée."
            )
        }
    }

    private fun buildPastDayCoachTip(
        summary: DailySummary,
        goals: DailyGoals,
        ctx: CoachTemporalContext,
        mood: CoachMood,
        flirtyPersona: Boolean
    ): CoachTip {
        val dayPrefix = if (ctx.dayRelation == DayRelation.YESTERDAY) "Hier" else "Le ${ctx.formattedDateFr.lowercase()}"
        val deltaKcal = (summary.totalCalories - goals.caloriesKcal).roundToInt()

        if (summary.entries.isEmpty()) {
            return if (flirtyPersona) {
                CoachTip(
                    CoachMood.DEFAULT,
                    "Journée vide",
                    "$dayPrefix, aucun repas n'a été noté dans ton journal. Pas grave, on ne refait pas le passé — mais aujourd'hui on garde le cap et on note tout proprement."
                )
            } else {
                CoachTip(
                    CoachMood.DEFAULT,
                    "Journée vide",
                    "$dayPrefix, aucun repas n'a été enregistré. Tu peux revenir à aujourd'hui pour poursuivre ton suivi."
                )
            }
        }

        val kcalSummary = when {
            deltaKcal > 220 -> "${summary.totalCalories.roundToInt()} kcal (+$deltaKcal kcal au-dessus de ta cible)"
            deltaKcal < -350 -> "${summary.totalCalories.roundToInt()} kcal (${-deltaKcal} kcal sous ta cible)"
            else -> "${summary.totalCalories.roundToInt()} / ${goals.caloriesKcal} kcal (dans la cible)"
        }

        if (!flirtyPersona) {
            return when {
                summary.totalProtein < goals.proteinGrams * 0.72 -> CoachTip(
                    mood,
                    "Bilan protéines",
                    "$dayPrefix : $kcalSummary, mais seulement ${summary.totalProtein.roundToInt()}/${goals.proteinGrams}g de protéines. Pense à renforcer ta source protéique dès le déjeuner aujourd'hui."
                )
                summary.totalFiber < goals.fiberGrams * 0.5 -> CoachTip(
                    mood,
                    "Bilan fibres",
                    "$dayPrefix : $kcalSummary et ${summary.totalFiber.roundToInt()}/${goals.fiberGrams}g de fibres. Ajoute davantage de légumes ou de légumineuses sur ta journée d'aujourd'hui."
                )
                summary.qualityScore >= 74 -> CoachTip(
                    mood,
                    "Belle journée",
                    "$dayPrefix : bilan solide ($kcalSummary, ${summary.totalProtein.roundToInt()}g de protéines, score ${summary.qualityScore}/100). Reproduis cette régularité aujourd'hui."
                )
                else -> CoachTip(
                    mood,
                    "Bilan passé",
                    "$dayPrefix : $kcalSummary, ${summary.totalProtein.roundToInt()}g de protéines et score ${summary.qualityScore}/100. Lance l'analyse IA pour un débrief détaillé de cette journée."
                )
            }
        }

        return when {
            summary.totalSalt > 5.5 -> CoachTip(
                CoachMood.STRICT,
                "Sel élevé",
                "$dayPrefix, tu as fini à ${"%.1f".format(summary.totalSalt)}g de sel (repère < 5g/j) pour $kcalSummary. Aujourd'hui on allège la main sur le sel caché et on force sur les légumes frais et l'hydratation."
            )
            summary.totalSugars > 55.0 -> CoachTip(
                CoachMood.STRICT,
                "Trop sucré",
                "$dayPrefix, t'as bouclé à ${summary.totalSugars.roundToInt()}g de sucres ($kcalSummary). On garde la leçon : aujourd'hui, mise sur des glucides complexes et des fibres pour garder une énergie stable."
            )
            summary.totalProtein < goals.proteinGrams * 0.72 -> CoachTip(
                CoachMood.STRICT,
                "Protéines courtes",
                "$dayPrefix, t'as terminé à ${summary.totalProtein.roundToInt()}g de protéines sur ${goals.proteinGrams}g ($kcalSummary). Pas assez pour bien nourrir le muscle : aujourd'hui, assure une vraie portion protéinée dès le midi 💪"
            )
            summary.totalFiber < goals.fiberGrams * 0.5 -> CoachTip(
                CoachMood.STRICT,
                "Fibres légères",
                "$dayPrefix : $kcalSummary mais seulement ${summary.totalFiber.roundToInt()}g de fibres sur ${goals.fiberGrams}g. Aujourd'hui, glisse une bonne portion de légumes verts, fruits entiers ou légumineuses dans tes assiettes."
            )
            summary.qualityScore >= 78 && summary.totalProtein >= goals.proteinGrams * 0.85 -> CoachTip(
                CoachMood.FIRE,
                "Journée masterclass",
                "$dayPrefix, c'était du grand art : $kcalSummary, ${summary.totalProtein.roundToInt()}g de protéines, ${summary.totalFiber.roundToInt()}g de fibres et ${summary.qualityScore}/100 en qualité. Refais-moi la même aujourd'hui 🔥"
            )
            summary.qualityScore >= 70 -> CoachTip(
                CoachMood.PROUD,
                "Journée validée",
                "$dayPrefix, bilan propre : $kcalSummary, ${summary.totalProtein.roundToInt()}g de prot et score ${summary.qualityScore}/100. T'as tenu la barre, maintenant on confirme sur aujourd'hui 😏"
            )
            else -> CoachTip(
                CoachMood.DEFAULT,
                "Bilan passé",
                "$dayPrefix : $kcalSummary, ${summary.totalProtein.roundToInt()}g de protéines, ${summary.totalFiber.roundToInt()}g de fibres (score ${summary.qualityScore}/100). Demande mon analyse IA pour le débrief complet de cette journée."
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
