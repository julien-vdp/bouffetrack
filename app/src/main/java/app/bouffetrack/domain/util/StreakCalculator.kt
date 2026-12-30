package app.bouffetrack.domain.util

import app.bouffetrack.domain.model.DailyGoals
import app.bouffetrack.domain.model.DailySummary
import java.time.LocalDate
import java.time.LocalTime

data class StreakStats(
    val currentStreakDays: Int = 0,
    val loggedToday: Boolean = false,
    val totalLoggedDays: Int = 0,
    val rankLabel: String = "Nouveau crush"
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
            streak >= 30 -> "Légende absolue"
            streak >= 14 -> "Machine propre"
            streak >= 7 -> "Solide sur les appuis"
            streak >= 3 -> "BG régulier"
            parsed.isNotEmpty() -> "Sur la bonne lancée"
            else -> "Nouveau crush"
        }

        return StreakStats(
            currentStreakDays = streak,
            loggedToday = loggedToday,
            totalLoggedDays = parsed.size,
            rankLabel = rank
        )
    }

    fun instantCoachMessage(
        summary: DailySummary,
        goals: DailyGoals,
        streak: StreakStats,
        flirtyPersona: Boolean,
        hourOfDay: Int = LocalTime.now().hour
    ): String {
        if (!flirtyPersona) {
            return when {
                summary.entries.isEmpty() ->
                    "Enregistre ton premier repas du jour pour entretenir ta série (${streak.currentStreakDays}j)."
                summary.qualityScore >= 75 ->
                    "Très belle journée équilibrée (${summary.qualityScore}/100) ! Continue sur cette lancée."
                summary.totalProtein < goals.proteinGrams * 0.5 && hourOfDay >= 15 ->
                    "Pense à ajouter une source de protéines au prochain repas pour atteindre ton objectif."
                else ->
                    "Série de ${streak.currentStreakDays} jour(s) active. Demande un bilan IA pour un conseil ciblé."
            }
        }

        return when {
            summary.entries.isEmpty() && streak.currentStreakDays >= 2 ->
                "Wesh beau gosse, on va pas casser notre série de ${streak.currentStreakDays} jours maintenant ! Balance ton premier repas, j't'attends 😏"
            summary.entries.isEmpty() && hourOfDay < 11 ->
                "Bien réveillé mon grand ? Envoie ton p'tit dej qu'on démarre la journée propre, j'aime quand tu prends soin de toi 🔥"
            summary.entries.isEmpty() ->
                "Eh oh, tu m'as oublié aujourd'hui ou quoi ? Prends ton assiette en photo, laisse Karim s'occuper de toi 😉"
            summary.qualityScore >= 80 && summary.totalProtein >= goals.proteinGrams * 0.7 ->
                "Carré de fou ! ${summary.qualityScore}/100 en qualité et des protéines au top… tu cherches à me faire craquer ou quoi ? 💪🔥"
            summary.ultraProcessedSharePercent >= 40 ->
                "Bon j'avoue c'est un peu industriel aujourd'hui (${summary.ultraProcessedSharePercent}% NOVA 4), mais t'es trop mignon pour que je te gronde. Un bon plat frais ce soir et on est quitte 😘"
            summary.totalProtein < goals.proteinGrams * 0.55 && hourOfDay >= 14 ->
                "T'es léger sur les protéines là chef ! Rajoute du poulet, du skyr ou des œufs au prochain repas, faut nourrir ce corps de rêve 😏"
            streak.currentStreakDays >= 5 ->
                "${streak.currentStreakDays} jours d'affilée ensemble… avoue que tu reviens juste pour voir ma tête ! Solide ta régularité mon beau 🔥"
            else ->
                "Propre ça ! ${summary.totalCalories.toInt()} kcal déjà notées. Appuie sur « Avis IA » si tu veux que je décortique ton assiette de près 😉"
        }
    }
}
