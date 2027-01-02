package app.bouffetrack.domain.util

import app.bouffetrack.domain.model.DailyGoals
import app.bouffetrack.domain.model.DailyHealthMetrics
import app.bouffetrack.domain.model.DailySummary
import app.bouffetrack.domain.model.MealType
import kotlin.math.roundToInt

/**
 * Gamified Coach Karim unlockable photo & video scenes.
 * Every scene can be unlocked through concrete achievements during the day (and stays saved in the collection).
 */
enum class CoachRewardId(
    val storageKey: String,
    val titleFr: String,
    val badgeFr: String,
    val challengeShortFr: String,
    val teaserTauntFr: String,
    val hasArtworkReady: Boolean,
    val hasVideoClip: Boolean = false
) {
    KITCHEN_APRON(
        storageKey = "KITCHEN_APRON",
        titleFr = "Chef en tablier (cuisine)",
        badgeFr = "Cuisine · Photo",
        challengeShortFr = "2 repas notés dans la journée (ou 3 Photo IA / 2 repas types)",
        teaserTauntFr = "Note 2 repas dans ta journée (ou 2 repas types) et je passe derrière les fourneaux en tablier.",
        hasArtworkReady = true,
        hasVideoClip = false
    ),
    SHOWER(
        storageKey = "SHOWER",
        titleFr = "Sortie de douche",
        badgeFr = "Vestiaire · Clip 16:9",
        challengeShortFr = "Protéines ≥ 85% du jour (ou série de 3 jours)",
        teaserTauntFr = "Tiens tes protéines du jour (85%) ou enchaîne 3 jours pour débloquer le clip sortie de douche.",
        hasArtworkReady = true,
        hasVideoClip = true
    ),
    FOOTBALL(
        storageKey = "FOOTBALL",
        titleFr = "Retour de foot (en sueur)",
        badgeFr = "Terrain · Clip 16:9",
        challengeShortFr = "Score nutrition ≥ 80/100 OU ≥ 6 000 pas / 250 kcal actives",
        teaserTauntFr = "Claque un score ≥ 80/100 aujourd'hui ou bouge (6 000 pas) et je reviens du terrain en sueur.",
        hasArtworkReady = true,
        hasVideoClip = true
    ),
    RUNNING_SWEAT(
        storageKey = "RUNNING_SWEAT",
        titleFr = "Retour de footing (t-shirt lancé)",
        badgeFr = "Footing · Clip 16:9",
        challengeShortFr = "≥ 8 000 pas / 300 kcal actives OU 3 repas maîtrisés (≤ 110% kcal)",
        teaserTauntFr = "Fais un bon footing (8 000 pas) ou boucle 3 repas propres dans tes calories et je balance le t-shirt.",
        hasArtworkReady = true,
        hasVideoClip = true
    ),
    GYM_SHIRTLESS(
        storageKey = "GYM_SHIRTLESS",
        titleFr = "Torse nu à la salle",
        badgeFr = "Salle · Photo",
        challengeShortFr = "Objectif protéines ≥ 95% aujourd'hui OU série de 5 jours",
        teaserTauntFr = "Atteins 95% de tes protéines aujourd'hui ou 5 jours d'affilée et je te retrouve devant les haltères.",
        hasArtworkReady = true,
        hasVideoClip = false
    ),
    RECOVERY_NIGHT(
        storageKey = "RECOVERY_NIGHT",
        titleFr = "Détente post-training",
        badgeFr = "Soirée · Photo",
        challengeShortFr = "Fibres ≥ 25 g et Score Nutrition ≥ 85/100 dans la journée",
        teaserTauntFr = "Fibres au top (25 g+) + score 85/100 : soirée chill bien méritée.",
        hasArtworkReady = true,
        hasVideoClip = false
    ),
    POOL_SWIM(
        storageKey = "POOL_SWIM",
        titleFr = "Sortie de piscine (mouillé)",
        badgeFr = "Piscine · Photo HD",
        challengeShortFr = "Sel < 5 g sur ≥ 2 repas OU Fibres ≥ 20 g dans la journée",
        teaserTauntFr = "Maîtrise ton sel (< 5 g) sur 2 repas ou tape 20 g de fibres et je sors de la piscine pour toi.",
        hasArtworkReady = true,
        hasVideoClip = false
    ),
    BOXING_RING(
        storageKey = "BOXING_RING",
        titleFr = "Combat au sac (boxe)",
        badgeFr = "Boxe · Photo HD",
        challengeShortFr = "3+ repas pile dans la zone calories (85%–105%) OU série de 7 jours",
        teaserTauntFr = "Cale 3 repas pile dans ta zone calories (85%–105%) ou enchaîne 7 jours et je t'attends au sac de frappe.",
        hasArtworkReady = true,
        hasVideoClip = false
    ),
    PULLUPS_PARK(
        storageKey = "PULLUPS_PARK",
        titleFr = "Street workout (tractions)",
        badgeFr = "Tractions · Photo HD",
        challengeShortFr = "Protéines ≥ 100% de ton objectif OU ≥ 10 000 pas / 400 kcal actives",
        teaserTauntFr = "Claque 100% de tes protéines ou 10 000 pas aujourd'hui et je te montre comment on bosse à la barre.",
        hasArtworkReady = true,
        hasVideoClip = false
    ),
    HAMMAM_STEAM(
        storageKey = "HAMMAM_STEAM",
        titleFr = "Hammam & vapeur",
        badgeFr = "Hammam · Photo HD",
        challengeShortFr = "Score nutrition ≥ 90/100 dans la journée OU série de 10 jours",
        teaserTauntFr = "Journée d'élite (score ≥ 90/100) ou 10 jours d'affilée : tu gagnes ta place au hammam avec moi.",
        hasArtworkReady = true,
        hasVideoClip = false
    ),
    MORNING_COFFEE(
        storageKey = "MORNING_COFFEE",
        titleFr = "Réveil café (en caleçon)",
        badgeFr = "Matin · Photo HD",
        challengeShortFr = "Petit-déjeuner ≥ 20 g de protéines OU 4 repas notés dans la journée",
        teaserTauntFr = "Balance au moins 20 g de protéines dès le petit-déj et je te sers le café en caleçon.",
        hasArtworkReady = true,
        hasVideoClip = false
    ),
    BEDROOM_STRETCH(
        storageKey = "BEDROOM_STRETCH",
        titleFr = "Étirement du matin (provoc')",
        badgeFr = "Réveil · Photo HD",
        challengeShortFr = "4 repas maîtrisés dans tes calories OU ≥ 12 000 pas",
        teaserTauntFr = "Enchaîne 4 repas propres dans ta cible ou 12 000 pas et je m'étire au soleil juste pour toi.",
        hasArtworkReady = true,
        hasVideoClip = false
    ),
    SOFA_TEASE(
        storageKey = "SOFA_TEASE",
        titleFr = "Canapé provocateur",
        badgeFr = "Soirée · Photo HD",
        challengeShortFr = "Dîner noté + Score ≥ 88/100 et calories ≤ 100 %",
        teaserTauntFr = "Dîner propre, score ≥ 88/100 sans dépasser tes calories : je t'attends sur le canapé.",
        hasArtworkReady = true,
        hasVideoClip = false
    ),
    MIRROR_FLEX(
        storageKey = "MIRROR_FLEX",
        titleFr = "Défi biceps (en caleçon)",
        badgeFr = "Vestiaire · Photo HD",
        challengeShortFr = "Protéines ≥ 110 % de ton objectif OU série de 14 jours",
        teaserTauntFr = "Explose 110 % de tes protéines aujourd'hui ou tiens 14 jours d'affilée et je te montre mes biceps en caleçon.",
        hasArtworkReady = true,
        hasVideoClip = false
    )
}

data class CoachRewardStatus(
    val reward: CoachRewardId,
    /** Unlocked in the permanent collection (either previously or earned today). */
    val isUnlocked: Boolean,
    /** Unlocked specifically by achievements on the currently inspected day. */
    val isUnlockedForDay: Boolean,
    /** Newly added to the permanent collection right now. */
    val unlockedNow: Boolean,
    /** Collection-level progress (1f once permanently unlocked). */
    val progress: Float,
    /** Collection-level progress label. */
    val progressLabel: String,
    /** Live progress on the currently inspected day (resets every day for fresh daily challenges). */
    val dayProgress: Float,
    /** Live progress label for the currently inspected day. */
    val dayProgressLabel: String
)

data class CoachRewardsState(
    val rewards: List<CoachRewardStatus> = emptyList(),
    val newlyUnlocked: List<CoachRewardId> = emptyList()
) {
    val unlockedIds: Set<CoachRewardId>
        get() = rewards.filter { it.isUnlocked }.map { it.reward }.toSet()

    val dayUnlockedIds: Set<CoachRewardId>
        get() = rewards.filter { it.isUnlockedForDay }.map { it.reward }.toSet()

    val unlockedCount: Int get() = unlockedIds.size
    val dayUnlockedCount: Int get() = dayUnlockedIds.size
    val totalCount: Int get() = rewards.size

    fun isUnlocked(id: CoachRewardId): Boolean = id in unlockedIds
    fun isUnlockedForDay(id: CoachRewardId): Boolean = id in dayUnlockedIds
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
        val proteinFullTarget = (goals.proteinGrams * 0.95).coerceAtLeast(60.0)
        val steps = healthMetrics?.steps ?: 0L
        val activeBurned = healthMetrics?.activeCaloriesBurned ?: 0.0
        val hasEntries = summary.entries.isNotEmpty()
        val distinctMealsLogged = summary.entries.map { it.mealType }.distinct().size
        val caloriesInControl = hasEntries && summary.totalCalories <= goals.caloriesKcal * 1.10

        val statuses = CoachRewardId.entries.map { reward ->
            val alreadyPersisted = reward.storageKey in persistedUnlockedKeys
            val (earnedForDay, rawDayProgress, rawDayLabel) = when (reward) {
                CoachRewardId.KITCHEN_APRON -> {
                    val mealsRatio = (distinctMealsLogged / 2f).coerceIn(0f, 1f)
                    val photoRatio = (aiPhotoDishesCount / 3f).coerceIn(0f, 1f)
                    val savedRatio = (savedMealsCount / 2f).coerceIn(0f, 1f)
                    val met = distinctMealsLogged >= 2 || aiPhotoDishesCount >= 3 || savedMealsCount >= 2
                    val text = when {
                        distinctMealsLogged >= 2 -> "$distinctMealsLogged repas notés ce jour ✓"
                        savedRatio >= mealsRatio && savedMealsCount > 0 -> "Repas enregistrés : $savedMealsCount / 2"
                        photoRatio > mealsRatio && aiPhotoDishesCount > 0 -> "Plats Photo IA : $aiPhotoDishesCount / 3"
                        else -> "Repas notés ce jour : $distinctMealsLogged / 2"
                    }
                    Triple(met, maxOf(mealsRatio, photoRatio, savedRatio), text)
                }

                CoachRewardId.SHOWER -> {
                    val protRatio = (summary.totalProtein / proteinTarget).toFloat().coerceIn(0f, 1f)
                    val daysRatio = (maxOf(streak.currentStreakDays, streak.totalLoggedDays) / 3f).coerceIn(0f, 1f)
                    val met = summary.totalProtein >= proteinTarget || streak.currentStreakDays >= 3 || streak.totalLoggedDays >= 3
                    val text = if (protRatio >= daysRatio || hasEntries) {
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
                    val controlledMealsRatio = if (caloriesInControl) (distinctMealsLogged / 3f).coerceIn(0f, 1f) else 0f
                    val met = steps >= 8000L || activeBurned >= 300.0 || (distinctMealsLogged >= 3 && caloriesInControl)
                    val text = when {
                        burnRatio >= stepsRatio && burnRatio >= controlledMealsRatio && activeBurned > 0.0 ->
                            "Actives : ${activeBurned.roundToInt()} / 300 kcal"
                        stepsRatio >= controlledMealsRatio && steps > 0L ->
                            "Footing / marche : $steps / 8 000 pas"
                        else ->
                            "Repas maîtrisés ce jour : $distinctMealsLogged / 3"
                    }
                    Triple(met, maxOf(stepsRatio, burnRatio, controlledMealsRatio), text)
                }

                CoachRewardId.GYM_SHIRTLESS -> {
                    val protRatio = (summary.totalProtein / proteinFullTarget).toFloat().coerceIn(0f, 1f)
                    val streakRatio = (streak.currentStreakDays / 5f).coerceIn(0f, 1f)
                    val met = summary.totalProtein >= proteinFullTarget || streak.currentStreakDays >= 5
                    val text = if (protRatio >= streakRatio && hasEntries) {
                        "Protéines : ${summary.totalProtein.roundToInt()} / ${proteinFullTarget.roundToInt()} g"
                    } else {
                        "Série en cours : ${streak.currentStreakDays} / 5 jours"
                    }
                    Triple(met, maxOf(protRatio, streakRatio), text)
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

                CoachRewardId.POOL_SWIM -> {
                    val lowSaltMet = distinctMealsLogged >= 2 && summary.totalSalt < 5.0
                    val fiberRatio = (summary.totalFiber / 20.0).toFloat().coerceIn(0f, 1f)
                    val saltMealsRatio = if (summary.totalSalt < 5.0) (distinctMealsLogged / 2f).coerceIn(0f, 1f) else 0f
                    val met = lowSaltMet || summary.totalFiber >= 20.0
                    val text = if (saltMealsRatio >= fiberRatio && hasEntries) {
                        "Sel ${"%.1f".format(summary.totalSalt)}g (<5g) · $distinctMealsLogged/2 repas"
                    } else {
                        "Fibres : ${summary.totalFiber.roundToInt()} / 20 g"
                    }
                    Triple(met, maxOf(saltMealsRatio, fiberRatio), text)
                }

                CoachRewardId.BOXING_RING -> {
                    val minKcal = goals.caloriesKcal * 0.85
                    val maxKcal = goals.caloriesKcal * 1.05
                    val inZone = hasEntries && summary.totalCalories in minKcal..maxKcal
                    val zoneMet = distinctMealsLogged >= 3 && inZone
                    val streakRatio = (streak.currentStreakDays / 7f).coerceIn(0f, 1f)
                    val mealsRatio = if (summary.totalCalories <= maxKcal) {
                        (distinctMealsLogged / 3f).coerceIn(0f, 1f)
                    } else {
                        0f
                    }
                    val met = zoneMet || streak.currentStreakDays >= 7
                    val text = if (streakRatio > mealsRatio && streak.currentStreakDays >= 2) {
                        "Série en cours : ${streak.currentStreakDays} / 7 jours"
                    } else {
                        "Zone kcal (${minKcal.roundToInt()}–${maxKcal.roundToInt()}) · $distinctMealsLogged/3 repas"
                    }
                    Triple(met, if (met) 1f else maxOf(streakRatio, mealsRatio * 0.85f), text)
                }

                CoachRewardId.PULLUPS_PARK -> {
                    val fullProtGoal = goals.proteinGrams.toDouble().coerceAtLeast(60.0)
                    val protRatio = (summary.totalProtein / fullProtGoal).toFloat().coerceIn(0f, 1f)
                    val stepsRatio = (steps / 10000f).coerceIn(0f, 1f)
                    val burnRatio = (activeBurned / 400.0).toFloat().coerceIn(0f, 1f)
                    val met = summary.totalProtein >= fullProtGoal || steps >= 10000L || activeBurned >= 400.0
                    val text = when {
                        protRatio >= stepsRatio && protRatio >= burnRatio && hasEntries ->
                            "Protéines : ${summary.totalProtein.roundToInt()} / ${fullProtGoal.roundToInt()} g"
                        stepsRatio >= burnRatio && steps > 0L ->
                            "Activité : $steps / 10 000 pas"
                        activeBurned > 0.0 ->
                            "Actives : ${activeBurned.roundToInt()} / 400 kcal"
                        else ->
                            "Protéines : 0 / ${fullProtGoal.roundToInt()} g"
                    }
                    Triple(met, maxOf(protRatio, stepsRatio, burnRatio), text)
                }

                CoachRewardId.HAMMAM_STEAM -> {
                    val scoreRatio = if (hasEntries) (summary.qualityScore / 90f).coerceIn(0f, 1f) else 0f
                    val streakRatio = (streak.currentStreakDays / 10f).coerceIn(0f, 1f)
                    val met = (hasEntries && summary.qualityScore >= 90) || streak.currentStreakDays >= 10
                    val text = if (streakRatio > scoreRatio && streak.currentStreakDays >= 2) {
                        "Série en cours : ${streak.currentStreakDays} / 10 jours"
                    } else {
                        "Score nutrition : ${if (hasEntries) summary.qualityScore else 0} / 90"
                    }
                    Triple(met, maxOf(scoreRatio, streakRatio), text)
                }

                CoachRewardId.MORNING_COFFEE -> {
                    val breakfastProtein = summary.entries
                        .filter { it.mealType == MealType.BREAKFAST }
                        .sumOf { it.proteinGrams }
                    val breakfastRatio = (breakfastProtein / 20.0).toFloat().coerceIn(0f, 1f)
                    val mealsRatio = (distinctMealsLogged / 4f).coerceIn(0f, 1f)
                    val met = breakfastProtein >= 20.0 || distinctMealsLogged >= 4
                    val text = if (breakfastRatio >= mealsRatio) {
                        "Prot. petit-déj : ${breakfastProtein.roundToInt()} / 20 g"
                    } else {
                        "Repas notés ce jour : $distinctMealsLogged / 4"
                    }
                    Triple(met, maxOf(breakfastRatio, mealsRatio), text)
                }

                CoachRewardId.BEDROOM_STRETCH -> {
                    val stepsRatio = (steps / 12000f).coerceIn(0f, 1f)
                    val controlledAllFour = distinctMealsLogged >= 4 && caloriesInControl
                    val mealsRatio = if (caloriesInControl) (distinctMealsLogged / 4f).coerceIn(0f, 1f) else 0f
                    val met = controlledAllFour || steps >= 12000L
                    val text = if (stepsRatio > mealsRatio && steps > 0L) {
                        "Activité : $steps / 12 000 pas"
                    } else {
                        "Repas maîtrisés : $distinctMealsLogged / 4"
                    }
                    Triple(met, maxOf(stepsRatio, mealsRatio), text)
                }

                CoachRewardId.SOFA_TEASE -> {
                    val hasDinner = summary.entries.any { it.mealType == MealType.DINNER }
                    val withinBudget = hasEntries && summary.totalCalories <= goals.caloriesKcal.toDouble()
                    val scoreRatio = if (hasEntries) (summary.qualityScore / 88f).coerceIn(0f, 1f) else 0f
                    val met = hasDinner && withinBudget && summary.qualityScore >= 88
                    val progressVal = if (met) {
                        1f
                    } else {
                        (scoreRatio * 0.7f + if (hasDinner && withinBudget) 0.25f else 0f).coerceIn(0f, 0.95f)
                    }
                    val text = if (!hasDinner) {
                        "Ajoute un dîner propre · Score ${if (hasEntries) summary.qualityScore else 0}/88"
                    } else {
                        "Dîner ✓ · Score ${summary.qualityScore}/88 · ${summary.totalCalories.roundToInt()}/${goals.caloriesKcal} kcal"
                    }
                    Triple(met, progressVal, text)
                }

                CoachRewardId.MIRROR_FLEX -> {
                    val superProtTarget = (goals.proteinGrams * 1.10).coerceAtLeast(70.0)
                    val protRatio = (summary.totalProtein / superProtTarget).toFloat().coerceIn(0f, 1f)
                    val streakRatio = (streak.currentStreakDays / 14f).coerceIn(0f, 1f)
                    val met = summary.totalProtein >= superProtTarget || streak.currentStreakDays >= 14
                    val text = if (streakRatio > protRatio && streak.currentStreakDays >= 3) {
                        "Série en cours : ${streak.currentStreakDays} / 14 jours"
                    } else {
                        "Protéines : ${summary.totalProtein.roundToInt()} / ${superProtTarget.roundToInt()} g"
                    }
                    Triple(met, maxOf(protRatio, streakRatio), text)
                }
            }

            CoachRewardStatus(
                reward = reward,
                isUnlocked = alreadyPersisted || earnedForDay,
                isUnlockedForDay = earnedForDay,
                unlockedNow = earnedForDay && !alreadyPersisted,
                progress = if (alreadyPersisted || earnedForDay) 1f else rawDayProgress,
                progressLabel = if (alreadyPersisted || earnedForDay) "Défi validé ✓" else rawDayLabel,
                dayProgress = if (earnedForDay) 1f else rawDayProgress,
                dayProgressLabel = if (earnedForDay) "Réussi sur cette journée ✓" else rawDayLabel
            )
        }

        return CoachRewardsState(
            rewards = statuses,
            newlyUnlocked = statuses.filter { it.unlockedNow }.map { it.reward }
        )
    }
}
