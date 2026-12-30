package app.bouffetrack.domain.util

import app.bouffetrack.domain.model.DailyGoals
import app.bouffetrack.domain.model.DailyHealthMetrics
import app.bouffetrack.domain.model.DailySummary
import kotlin.math.roundToInt

/**
 * Gamified Coach Karim unlockable scenes & challenges.
 * Base coach scenes are always available; all 6 special athletic/lifestyle scenes unlock on real progress!
 */
enum class CoachRewardId(
    val storageKey: String,
    val titleFr: String,
    val badgeFr: String,
    val challengeShortFr: String,
    val teaserTauntFr: String,
    val hasArtworkReady: Boolean
) {
    SHOWER(
        storageKey = "SHOWER",
        titleFr = "Sortie de douche (torse nu)",
        badgeFr = "Vestiaire · Bonus",
        challengeShortFr = "Protéines ≥ 85% aujourd'hui ou 3 jours suivis",
        teaserTauntFr = "Tiens tes protéines ou enchaîne 3 jours et tu verras la sortie de douche.",
        hasArtworkReady = true
    ),
    FOOTBALL(
        storageKey = "FOOTBALL",
        titleFr = "Retour de foot (en sueur)",
        badgeFr = "Après-match · Bonus",
        challengeShortFr = "≥ 6 000 pas / 250 kcal actives OU Score ≥ 80/100",
        teaserTauntFr = "Bouge-toi (6 000 pas) ou claque un score nutrition ≥ 80 et je reviens du terrain en sueur.",
        hasArtworkReady = true
    ),
    RUNNING_SWEAT(
        storageKey = "RUNNING_SWEAT",
        titleFr = "Retour de footing (t-shirt lancé)",
        badgeFr = "Footing · Bonus",
        challengeShortFr = "≥ 8 000 pas ou ≥ 300 kcal actives (Google Health)",
        teaserTauntFr = "Envoie un bon footing (8 000 pas ou 300 kcal actives) et je balance mon t-shirt sur la caméra.",
        hasArtworkReady = true
    ),
    GYM_SHIRTLESS(
        storageKey = "GYM_SHIRTLESS",
        titleFr = "Torse nu à la salle",
        badgeFr = "Salle · Bonus",
        challengeShortFr = "Série de 5 jours d'affilée (streak 🔥 5j)",
        teaserTauntFr = "5 jours de régularité non-stop et je te retrouve torse nu devant les haltères.",
        hasArtworkReady = true
    ),
    KITCHEN_APRON(
        storageKey = "KITCHEN_APRON",
        titleFr = "Chef en tablier (cuisine)",
        badgeFr = "Cuisine · Bonus",
        challengeShortFr = "3 plats Photo IA ou 2 repas enregistrés",
        teaserTauntFr = "Prends 3 plats en Photo IA ou sauvegarde 2 repas types pour me voir cuisiner en tablier.",
        hasArtworkReady = true
    ),
    RECOVERY_NIGHT(
        storageKey = "RECOVERY_NIGHT",
        titleFr = "Détente post-training",
        badgeFr = "Récup · Bonus",
        challengeShortFr = "Fibres ≥ 25 g et Score Nutrition ≥ 85/100",
        teaserTauntFr = "Fibres au top (25 g+) + score 85/100 : soirée chill bien méritée.",
        hasArtworkReady = true
    )
}

data class CoachRewardStatus(
    val reward: CoachRewardId,
    val isUnlocked: Boolean,
    val unlockedNow: Boolean,
    val progress: Float,
    val progressLabel: String
)

data class CoachRewardsState(
    val rewards: List<CoachRewardStatus> = emptyList(),
    val newlyUnlocked: List<CoachRewardId> = emptyList()
) {
    val unlockedIds: Set<CoachRewardId>
        get() = rewards.filter { it.isUnlocked }.map { it.reward }.toSet()

    val unlockedCount: Int get() = unlockedIds.size
    val totalCount: Int get() = rewards.size

    fun isUnlocked(id: CoachRewardId): Boolean = id in unlockedIds
}

object CoachUnlockSystem {

    fun evaluate(
        summary: DailySummary,
        goals: DailyGoals,
        streak: StreakStats,
        healthMetrics: DailyHealthMetrics?,
        savedMealsCount: Int,
        aiPhotoDishesCount: Int,
        persistedUnlockedKeys: Set<String>
    ): CoachRewardsState {
        val proteinTarget = (goals.proteinGrams * 0.85).coerceAtLeast(50.0)
        val steps = healthMetrics?.steps ?: 0L
        val activeBurned = healthMetrics?.activeCaloriesBurned ?: 0.0
        val hasEntries = summary.entries.isNotEmpty()

        val statuses = CoachRewardId.entries.map { reward ->
            val alreadyPersisted = reward.storageKey in persistedUnlockedKeys
            val (earnedNow, rawProgress, label) = when (reward) {
                CoachRewardId.SHOWER -> {
                    val protRatio = (summary.totalProtein / proteinTarget).toFloat().coerceIn(0f, 1f)
                    val daysRatio = (maxOf(streak.currentStreakDays, streak.totalLoggedDays) / 3f).coerceIn(0f, 1f)
                    val met = summary.totalProtein >= proteinTarget || streak.currentStreakDays >= 3 || streak.totalLoggedDays >= 3
                    val text = if (protRatio >= daysRatio) {
                        "Protéines : ${summary.totalProtein.roundToInt()} / ${proteinTarget.roundToInt()} g"
                    } else {
                        "Régularité : ${maxOf(streak.currentStreakDays, streak.totalLoggedDays)} / 3 jours"
                    }
                    Triple(met, maxOf(protRatio, daysRatio), text)
                }

                CoachRewardId.FOOTBALL -> {
                    val stepsRatio = (steps / 6000f).coerceIn(0f, 1f)
                    val burnRatio = (activeBurned / 250.0).toFloat().coerceIn(0f, 1f)
                    val scoreRatio = if (hasEntries) (summary.qualityScore / 80f).coerceIn(0f, 1f) else 0f
                    val met = steps >= 6000L || activeBurned >= 250.0 || (hasEntries && summary.qualityScore >= 80)
                    val text = when {
                        steps > 0L && stepsRatio >= scoreRatio -> "Activité : $steps / 6 000 pas"
                        activeBurned > 0.0 && burnRatio >= scoreRatio -> "Calories actives : ${activeBurned.roundToInt()} / 250 kcal"
                        else -> "Score nutrition : ${if (hasEntries) summary.qualityScore else 0} / 80"
                    }
                    Triple(met, maxOf(stepsRatio, burnRatio, scoreRatio), text)
                }

                CoachRewardId.RUNNING_SWEAT -> {
                    val stepsRatio = (steps / 8000f).coerceIn(0f, 1f)
                    val burnRatio = (activeBurned / 300.0).toFloat().coerceIn(0f, 1f)
                    val met = steps >= 8000L || activeBurned >= 300.0
                    val text = if (burnRatio > stepsRatio) {
                        "Actives : ${activeBurned.roundToInt()} / 300 kcal"
                    } else {
                        "Footing / marche : $steps / 8 000 pas"
                    }
                    Triple(met, maxOf(stepsRatio, burnRatio), text)
                }

                CoachRewardId.GYM_SHIRTLESS -> {
                    val ratio = (streak.currentStreakDays / 5f).coerceIn(0f, 1f)
                    val met = streak.currentStreakDays >= 5
                    Triple(met, ratio, "Série en cours : ${streak.currentStreakDays} / 5 jours")
                }

                CoachRewardId.KITCHEN_APRON -> {
                    val photoRatio = (aiPhotoDishesCount / 3f).coerceIn(0f, 1f)
                    val savedRatio = (savedMealsCount / 2f).coerceIn(0f, 1f)
                    val met = aiPhotoDishesCount >= 3 || savedMealsCount >= 2
                    val text = if (savedRatio >= photoRatio) {
                        "Repas enregistrés : $savedMealsCount / 2"
                    } else {
                        "Plats Photo IA : $aiPhotoDishesCount / 3"
                    }
                    Triple(met, maxOf(photoRatio, savedRatio), text)
                }

                CoachRewardId.RECOVERY_NIGHT -> {
                    val fiberRatio = (summary.totalFiber / 25.0).toFloat().coerceIn(0f, 1f)
                    val scoreRatio = if (hasEntries) (summary.qualityScore / 85f).coerceIn(0f, 1f) else 0f
                    val met = hasEntries && summary.totalFiber >= 25.0 && summary.qualityScore >= 85
                    Triple(
                        met,
                        ((fiberRatio + scoreRatio) / 2f).coerceIn(0f, 1f),
                        "Fibres ${summary.totalFiber.roundToInt()}/25g · Score ${if (hasEntries) summary.qualityScore else 0}/85"
                    )
                }
            }

            CoachRewardStatus(
                reward = reward,
                isUnlocked = alreadyPersisted || earnedNow,
                unlockedNow = earnedNow && !alreadyPersisted,
                progress = if (alreadyPersisted || earnedNow) 1f else rawProgress,
                progressLabel = if (alreadyPersisted || earnedNow) "Défi validé ✓" else label
            )
        }

        return CoachRewardsState(
            rewards = statuses,
            newlyUnlocked = statuses.filter { it.unlockedNow }.map { it.reward }
        )
    }
}
