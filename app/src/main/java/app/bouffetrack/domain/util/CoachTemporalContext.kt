package app.bouffetrack.domain.util

import app.bouffetrack.domain.model.DailyGoals
import app.bouffetrack.domain.model.DailySummary
import app.bouffetrack.domain.model.MealType
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

enum class DayRelation {
    TODAY,
    YESTERDAY,
    PAST_DAY
}

enum class DayPhase(val labelFr: String) {
    EARLY_MORNING("Matinée"),
    LATE_MORNING("Fin de matinée"),
    MIDDAY("Mi-journée"),
    AFTERNOON("Après-midi"),
    EVENING("Soirée"),
    LATE_NIGHT("Fin de soirée"),
    COMPLETED_DAY("Journée passée")
}

data class CoachTemporalContext(
    val selectedDate: LocalDate,
    val nowDate: LocalDate,
    val nowTime: LocalTime,
    val dayRelation: DayRelation,
    val dayPhase: DayPhase,
    val loggedMealTypes: Set<MealType>,
    val expectedRemainingMeals: List<MealType>,
    val expectedProgressFraction: Double,
    val suggestedNextMeal: MealType?,
    val nextMealBudgetShare: Double
) {
    val isToday: Boolean get() = dayRelation == DayRelation.TODAY
    val isPastDay: Boolean get() = dayRelation != DayRelation.TODAY

    val formattedTimeFr: String
        get() = "%02dh%02d".format(nowTime.hour, nowTime.minute)

    val formattedDateFr: String
        get() = selectedDate.format(DATE_FULL_FR).replaceFirstChar { it.uppercase() }

    val shortDayLabelFr: String
        get() = when (dayRelation) {
            DayRelation.TODAY -> "Aujourd'hui"
            DayRelation.YESTERDAY -> "Hier"
            DayRelation.PAST_DAY -> formattedDateFr
        }

    val contextBadgeFr: String
        get() = when (dayRelation) {
            DayRelation.TODAY -> "Aujourd'hui · ${dayPhase.labelFr} ($formattedTimeFr)"
            DayRelation.YESTERDAY -> "Bilan d'hier · $formattedDateFr"
            DayRelation.PAST_DAY -> "Bilan du $formattedDateFr"
        }

    val loggedMealsSummaryFr: String
        get() = if (loggedMealTypes.isEmpty()) {
            "Aucun"
        } else {
            MealType.entries.filter { it in loggedMealTypes }.joinToString(", ") { it.labelFr }
        }

    val remainingMealsSummaryFr: String
        get() = when {
            isPastDay -> "Journée terminée"
            expectedRemainingMeals.isEmpty() -> "Plus de repas majeur attendu"
            else -> expectedRemainingMeals.joinToString(", ") { it.labelFr }
        }

    fun quickChatPrompts(): List<String> = when {
        isPastDay -> listOf(
            "Fais le bilan complet de cette journée",
            "Qu'est-ce qui a manqué ce jour-là ?",
            "Comment mieux équilibrer aujourd'hui ?",
            "Analyse mes protéines et fibres de ce jour"
        )
        dayPhase == DayPhase.EARLY_MORNING || dayPhase == DayPhase.LATE_MORNING -> listOf(
            "Point du matin : bien démarrer",
            "Idée déjeuner équilibré",
            "Comment répartir mes protéines aujourd'hui ?",
            "Collation saine ~200 kcal ?"
        )
        dayPhase == DayPhase.MIDDAY || dayPhase == DayPhase.AFTERNOON -> listOf(
            "Bilan à mi-journée",
            "Idée dîner pour boucler mes macros",
            "Collation adaptée avant ce soir ?",
            "Quoi manger après le sport ?"
        )
        else -> listOf(
            "Bilan de ma journée",
            "Idée dîner riche en protéines",
            "Comment ajuster mes fibres ce soir ?",
            "Verdict sel et récupération"
        )
    }

    fun debriefRequestPrompt(): String = when (dayRelation) {
        DayRelation.YESTERDAY ->
            "Fais-moi un bilan complet et honnête de ma journée d'hier ($formattedDateFr) : points forts, déséquilibres (calories, protéines, fibres, sucres, sel) et 1 ou 2 ajustements concrets à appliquer aujourd'hui."
        DayRelation.PAST_DAY ->
            "Fais-moi un bilan complet de ma journée du $formattedDateFr : ce qui était bien, ce qui manquait et ce que je peux en retenir."
        DayRelation.TODAY -> when (dayPhase) {
            DayPhase.EARLY_MORNING, DayPhase.LATE_MORNING ->
                "Il est $formattedTimeFr : fais-moi un point de début de journée en tenant compte des repas qui restent à venir (déjeuner, collation, dîner)."
            DayPhase.MIDDAY, DayPhase.AFTERNOON ->
                "Il est $formattedTimeFr : fais-moi un point à mi-journée en gardant bien en tête les repas qu'il me reste à prendre aujourd'hui ($remainingMealsSummaryFr)."
            DayPhase.EVENING ->
                "Il est $formattedTimeFr : fais-moi un point de fin de journée et dis-moi comment calibrer mon dîner ou ma soirée."
            DayPhase.LATE_NIGHT, DayPhase.COMPLETED_DAY ->
                "Fais-moi le bilan complet de ma journée d'aujourd'hui (calories, protéines, fibres, équilibre) et un conseil pour bien récupérer et préparer demain."
        }
    }

    fun buildPromptTimeBlock(goals: DailyGoals, summary: DailySummary): String {
        val remKcal = (goals.caloriesKcal - summary.totalCalories).roundToInt()
        val remProt = (goals.proteinGrams - summary.totalProtein).roundToInt()
        val remFiber = (goals.fiberGrams - summary.totalFiber).roundToInt()
        val remSalt = 5.0 - summary.totalSalt

        return if (isPastDay) {
            val relationLabel = if (dayRelation == DayRelation.YESTERDAY) {
                "HIER ($formattedDateFr)"
            } else {
                "UN JOUR PASSÉ ($formattedDateFr)"
            }
            """
                REPÈRES TEMPORELS (IMPÉRATIF) :
                - Date réelle d'aujourd'hui : ${nowDate.format(DATE_FULL_FR)} (il est $formattedTimeFr).
                - Journée consultée par l'utilisateur : $relationLabel — CETTE JOURNÉE EST TERMINÉE.
                - Repas enregistrés ce jour-là : $loggedMealsSummaryFr.
                - CONSIGNE TEMPORELLE STRICTE : Parle de cette journée AU PASSÉ ("hier", "ce jour-là"). Ne dis JAMAIS "ce soir" ou "pour la suite de ta journée" comme si on était encore ce jour-là. Fais le bilan complet de cette journée passée et conclus par 1 enseignement concret à appliquer aujourd'hui ou demain.
            """.trimIndent()
        } else {
            val expectedPct = (expectedProgressFraction * 100).roundToInt()
            val expectedKcalNow = (goals.caloriesKcal * expectedProgressFraction).roundToInt()
            val expectedProtNow = (goals.proteinGrams * expectedProgressFraction).roundToInt()
            """
                REPÈRES TEMPORELS (IMPÉRATIF) :
                - Journée consultée : AUJOURD'HUI ($formattedDateFr) — heure actuelle : $formattedTimeFr (${dayPhase.labelFr}).
                - Avancement théorique de la journée à cette heure : ~$expectedPct% (repère indicatif à cette heure : ~$expectedKcalNow kcal et ~$expectedProtNow g de protéines).
                - Repas DÉJÀ enregistrés aujourd'hui : $loggedMealsSummaryFr.
                - Repas PROBABLEMENT À VENIR aujourd'hui : $remainingMealsSummaryFr.
                - Marges restantes pour finir la journée : ${if (remKcal >= 0) "$remKcal kcal" else "dépassement de ${-remKcal} kcal"}, protéines restantes ${remProt.coerceAtLeast(0)} g, fibres restantes ${remFiber.coerceAtLeast(0)} g, marge sel (< 5 g/j) ${"%.1f".format(Locale.US, remSalt.coerceAtLeast(0.0))} g.
                - CONSIGNE TEMPORELLE STRICTE : Adapte ton jugement à l'heure exacte ($formattedTimeFr) et aux repas qu'il reste à prendre ! Ne reproche PAS à l'utilisateur un total calorique ou protéique partiel s'il reste encore des repas importants (ex. déjeuner ou dîner) — évalue plutôt son rythme par rapport à l'heure et aide-le à répartir intelligemment les repas restants. À l'inverse, s'il a déjà consommé une trop grosse part de son budget tôt dans la journée, préviens-le calmement pour ajuster les repas suivants.
            """.trimIndent()
        }
    }

    companion object {
        private val DATE_FULL_FR: DateTimeFormatter =
            DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.FRANCE)
    }
}

object CoachTemporalContextBuilder {

    fun build(
        summary: DailySummary,
        nowDate: LocalDate = LocalDate.now(),
        nowTime: LocalTime = LocalTime.now()
    ): CoachTemporalContext {
        val selectedDate = runCatching { LocalDate.parse(summary.date) }.getOrElse { nowDate }
        val loggedMealTypes = summary.entries.map { it.mealType }.toSet()

        val dayRelation = when {
            selectedDate == nowDate -> DayRelation.TODAY
            selectedDate == nowDate.minusDays(1) -> DayRelation.YESTERDAY
            selectedDate.isBefore(nowDate) -> DayRelation.PAST_DAY
            else -> DayRelation.TODAY
        }

        if (dayRelation != DayRelation.TODAY) {
            return CoachTemporalContext(
                selectedDate = selectedDate,
                nowDate = nowDate,
                nowTime = nowTime,
                dayRelation = dayRelation,
                dayPhase = DayPhase.COMPLETED_DAY,
                loggedMealTypes = loggedMealTypes,
                expectedRemainingMeals = emptyList(),
                expectedProgressFraction = 1.0,
                suggestedNextMeal = null,
                nextMealBudgetShare = 1.0
            )
        }

        val minutes = nowTime.hour * 60 + nowTime.minute
        val dayPhase = when {
            minutes < 10 * 60 -> DayPhase.EARLY_MORNING
            minutes < 11 * 60 + 30 -> DayPhase.LATE_MORNING
            minutes < 14 * 60 + 30 -> DayPhase.MIDDAY
            minutes < 18 * 60 -> DayPhase.AFTERNOON
            minutes < 21 * 60 -> DayPhase.EVENING
            else -> DayPhase.LATE_NIGHT
        }

        val remaining = buildList {
            if (MealType.BREAKFAST !in loggedMealTypes && minutes < 11 * 60) {
                add(MealType.BREAKFAST)
            }
            if (MealType.LUNCH !in loggedMealTypes && minutes < 15 * 60) {
                add(MealType.LUNCH)
            }
            if (MealType.SNACK !in loggedMealTypes && minutes in (14 * 60)..(18 * 60)) {
                add(MealType.SNACK)
            }
            if (MealType.DINNER !in loggedMealTypes && minutes < 22 * 60 + 30) {
                add(MealType.DINNER)
            }
        }

        // Compute realistic expected completion fraction based on both time of day and meals already logged
        val baseTimeFraction = when (dayPhase) {
            DayPhase.EARLY_MORNING -> 0.22
            DayPhase.LATE_MORNING -> 0.28
            DayPhase.MIDDAY -> 0.55
            DayPhase.AFTERNOON -> 0.65
            DayPhase.EVENING -> 0.90
            DayPhase.LATE_NIGHT, DayPhase.COMPLETED_DAY -> 1.0
        }
        val mealFraction = when {
            MealType.DINNER in loggedMealTypes -> 0.95
            MealType.LUNCH in loggedMealTypes -> 0.60
            MealType.BREAKFAST in loggedMealTypes -> 0.28
            else -> 0.0
        }
        val expectedProgress = when {
            loggedMealTypes.isEmpty() -> baseTimeFraction
            else -> maxOf(baseTimeFraction, mealFraction).coerceIn(0.20, 1.0)
        }

        val suggestedNextMeal = when {
            remaining.isNotEmpty() -> remaining.first()
            dayPhase == DayPhase.LATE_NIGHT -> MealType.SNACK
            else -> MealType.DINNER
        }

        // How much of the remaining daily budget should go into the NEXT meal (avoid dumping 100% into lunch when dinner is still ahead!)
        val majorRemainingCount = remaining.count { it != MealType.SNACK }
        val nextMealBudgetShare = when {
            suggestedNextMeal == MealType.SNACK && MealType.DINNER in remaining -> 0.25
            majorRemainingCount >= 3 -> 0.35
            majorRemainingCount == 2 -> 0.52
            else -> 1.0
        }

        return CoachTemporalContext(
            selectedDate = selectedDate,
            nowDate = nowDate,
            nowTime = nowTime,
            dayRelation = dayRelation,
            dayPhase = dayPhase,
            loggedMealTypes = loggedMealTypes,
            expectedRemainingMeals = remaining,
            expectedProgressFraction = expectedProgress,
            suggestedNextMeal = suggestedNextMeal,
            nextMealBudgetShare = nextMealBudgetShare
        )
    }
}
