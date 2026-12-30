package app.bouffetrack.domain.util

import app.bouffetrack.domain.model.DailyGoals
import app.bouffetrack.domain.model.DailySummary
import app.bouffetrack.domain.model.FoodItem
import app.bouffetrack.domain.model.NovaGroup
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
            streak >= 30 -> "Boss absolu"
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
        if (summary.ultraProcessedSharePercent >= 35 || summary.qualityScore < 50) {
            return CoachMood.STRICT
        }
        if (summary.totalProtein < goals.proteinGrams * 0.5 && hourOfDay >= 16) {
            return CoachMood.STRICT
        }
        if (streak.currentStreakDays >= 5 && summary.qualityScore >= 65) {
            return CoachMood.FIRE
        }
        if (summary.qualityScore >= 75) {
            return CoachMood.PROUD
        }
        return CoachMood.DEFAULT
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
                "Wesh, tu comptes péter notre série de ${streak.currentStreakDays} jours là ? Me teste pas beau gosse, balance ton repas direct. J'attends."
            summary.entries.isEmpty() && hourOfDay < 11 ->
                "Debout là-dedans ! Les abdos vont pas se sculpter tout seuls. Tu me rentres ton p'tit dej propre et vite fait, allez."
            summary.entries.isEmpty() ->
                "Il est ${hourOfDay}h et t'as toujours rien saisi ? Tu crois que je te surveille pas ? Envoie la photo de ton assiette, maintenant."
            summary.ultraProcessedSharePercent >= 35 ->
                "C'est quoi ça, ${summary.ultraProcessedSharePercent}% d'ultra-transformé (NOVA 4) ? T'es sérieux devant moi ? Ce soir c'est du frais et du propre, sinon tu vas m'entendre 🤨"
            summary.qualityScore < 50 ->
                "Score qualité ${summary.qualityScore}/100… franchement tu peux faire tellement mieux. Allez, on se ressaisit au prochain repas, j'te lâche pas."
            summary.totalProtein < goals.proteinGrams * 0.5 && hourOfDay >= 15 ->
                "Seulement ${summary.totalProtein.roundToInt()}g de protéines à ${hourOfDay}h ? C'est une blague ? Tu vas me charger ce dîner en poulet, poisson ou œufs, j'te veux carré 💪"
            streak.currentStreakDays >= 5 && summary.qualityScore >= 65 ->
                "${streak.currentStreakDays} jours d'affilée au charbon et ${summary.qualityScore}/100… là tu bosses comme un vrai. Avoue que t'es encore plus sexy quand tu m'obéis 🔥"
            summary.qualityScore >= 75 ->
                "Carré. Propre. ${summary.qualityScore}/100 en qualité, là j'valide fort. Continue de m'impressionner comme ça mon beau 😏"
            else ->
                "${summary.totalCalories.roundToInt()} kcal notées. C'est correct mais reste vigilant. Appuie sur « Avis IA » si t'as le cran d'entendre ce que j'en pense."
        }
    }

    fun barcodeReaction(food: FoodItem, flirtyPersona: Boolean): Pair<CoachMood, String> {
        val isBad = food.novaGroup == NovaGroup.GROUP_4 || food.nutriScore == NutriScore.E || food.nutriScore == NutriScore.D
        val isGreat = (food.nutriScore == NutriScore.A || food.nutriScore == NutriScore.B) &&
            (food.novaGroup == NovaGroup.GROUP_1 || food.novaGroup == NovaGroup.GROUP_2)

        if (!flirtyPersona) {
            return when {
                isBad -> CoachMood.STRICT to "Produit assez riche ou ultra-transformé : veille à la portion."
                isGreat -> CoachMood.PROUD to "Excellent choix nutritionnel, peu transformé !"
                else -> CoachMood.DEFAULT to "Choix correct, ajuste simplement la quantité en grammes."
            }
        }

        return when {
            isBad -> CoachMood.STRICT to
                "Eh oh… tu scannes ça devant mes yeux ? Ultra-transformé ou Nutri ${food.nutriScore.grade} ! Tu limites la dose direct et tu te rattrapes ce soir, compris ?"
            isGreat -> CoachMood.PROUD to
                "Ah voilà ! Là tu fais plaisir à voir. Nutri ${food.nutriScore.grade}, propre, net. Tu vois que tu bosses bien quand je te tiens en laisse 😏"
            else -> CoachMood.DEFAULT to
                "Mouais, ça passe pour dépanner, mais fais pas le malin sur les grammes. Pèse-moi ça carré."
        }
    }

    fun periodVerdict(
        avgQuality: Int,
        avgUltraPct: Int,
        activeDaysCount: Int,
        flirtyPersona: Boolean
    ): Pair<CoachMood, String> {
        if (activeDaysCount == 0) {
            return CoachMood.STRICT to if (flirtyPersona) {
                "Zéro jour saisi sur la période… tu veux qu'on se fâche ou quoi ? Allez, au boulot dès aujourd'hui."
            } else {
                "Commence à enregistrer tes repas pour voir ton bilan qualité."
            }
        }
        if (!flirtyPersona) {
            return when {
                avgQuality >= 75 -> CoachMood.FIRE to "Excellente régularité et qualité moyenne de $avgQuality/100."
                avgQuality < 55 -> CoachMood.STRICT to "Qualité moyenne de $avgQuality/100 : privilégie les aliments bruts."
                else -> CoachMood.PROUD to "Bilan solide ($avgQuality/100), continue d'équilibrer tes apports."
            }
        }
        return when {
            avgQuality >= 75 && avgUltraPct <= 20 -> CoachMood.FIRE to
                "Lourd de fou : $avgQuality/100 en qualité et seulement $avgUltraPct% d'ultra-transformé. Là t'assures grave, j'suis fier de toi… relâche rien 🔥"
            avgQuality < 55 || avgUltraPct >= 35 -> CoachMood.STRICT to
                "On va pas se mentir : $avgQuality/100 en qualité et $avgUltraPct% de NOVA 4, c'est pas carré du tout. Cette semaine tu bosses propre, zéro excuse."
            else -> CoachMood.PROUD to
                "Pas mal ($avgQuality/100), tu tiens la route beau gosse. Encore un cran sur les aliments bruts et les protéines et tu deviens une vraie machine 😏"
        }
    }
}
