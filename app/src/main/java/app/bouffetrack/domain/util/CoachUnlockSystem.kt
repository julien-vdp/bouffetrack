package app.bouffetrack.domain.util

import app.bouffetrack.domain.model.DailyGoals
import app.bouffetrack.domain.model.DailyHealthMetrics
import app.bouffetrack.domain.model.DailySummary
import app.bouffetrack.domain.model.MealType
import java.time.LocalDate
import java.time.MonthDay
import kotlin.math.roundToInt

enum class CoachRewardRarity(
    val labelFr: String,
    val isMysteryWhenLocked: Boolean
) {
    COMMON("Commune", isMysteryWhenLocked = false),
    RARE("Rare", isMysteryWhenLocked = false),
    EPIC("Épique", isMysteryWhenLocked = false),
    SECRET("Secrète", isMysteryWhenLocked = true),
    SEASONAL("Événement", isMysteryWhenLocked = true)
}

data class CoachCollectorRank(
    val titleFr: String,
    val currentCount: Int,
    val nextThreshold: Int?,
    val tierIndex: Int
)

/**
 * Gamified Coach Karim collectible photo & video library.
 * - Common / Rare / Epic cards reward regular app usage, macros, activity, and streaks.
 * - Secret & Seasonal cards stay hidden ("???") with teasing clues until unlocked!
 */
enum class CoachRewardId(
    val storageKey: String,
    val rarity: CoachRewardRarity,
    val titleFr: String,
    val mysteryTitleFr: String,
    val badgeFr: String,
    val challengeShortFr: String,
    val teaserTauntFr: String,
    val hasArtworkReady: Boolean,
    val hasVideoClip: Boolean = false,
    val seasonWindowFr: String? = null
) {
    // ---- TIER 1 : COMMUNES (accroche dès les premiers jours) ----
    KITCHEN_APRON(
        storageKey = "KITCHEN_APRON",
        rarity = CoachRewardRarity.COMMON,
        titleFr = "Chef en tablier (cuisine)",
        mysteryTitleFr = "Carte Commune · Cuisine",
        badgeFr = "Cuisine · Photo",
        challengeShortFr = "3 repas notés sur la journée OU 1 repas type enregistré",
        teaserTauntFr = "Organise ta journée avec 3 vrais repas ou sauvegarde ton premier repas type pour me voir derrière les fourneaux.",
        hasArtworkReady = true,
        hasVideoClip = false
    ),
    SHOWER(
        storageKey = "SHOWER",
        rarity = CoachRewardRarity.COMMON,
        titleFr = "Sortie de douche",
        mysteryTitleFr = "Carte Commune · Vestiaire",
        badgeFr = "Vestiaire · Clip 16:9",
        challengeShortFr = "Protéines ≥ 85 % du jour (≥ 2 repas) OU 3 jours de suivi",
        teaserTauntFr = "Tiens 85 % de tes protéines sur une vraie journée ou cumule 3 jours de suivi pour débloquer le premier clip vidéo.",
        hasArtworkReady = true,
        hasVideoClip = true
    ),
    MORNING_COFFEE(
        storageKey = "MORNING_COFFEE",
        rarity = CoachRewardRarity.COMMON,
        titleFr = "Réveil café (en caleçon)",
        mysteryTitleFr = "Carte Commune · Réveil",
        badgeFr = "Matin · Photo HD",
        challengeShortFr = "Petit-déjeuner ≥ 20 g de protéines + ≥ 2 repas notés",
        teaserTauntFr = "Démarre fort dès le matin avec 20 g de protéines au petit-déj et une journée lancée : je t'offre le café.",
        hasArtworkReady = true,
        hasVideoClip = false
    ),

    // ---- TIER 2 : RARES (habitudes & exploration des fonctions) ----
    FOOTBALL(
        storageKey = "FOOTBALL",
        rarity = CoachRewardRarity.RARE,
        titleFr = "Retour de foot (en sueur)",
        mysteryTitleFr = "Carte Rare · Terrain",
        badgeFr = "Terrain · Clip 16:9",
        challengeShortFr = "≥ 7 000 pas / 300 kcal actives OU Score ≥ 82/100 (≥ 2 repas)",
        teaserTauntFr = "Bouge sur le terrain (7 000 pas) ou claque un score nutrition ≥ 82/100 et je reviens du match ruisselant.",
        hasArtworkReady = true,
        hasVideoClip = true
    ),
    POOL_SWIM(
        storageKey = "POOL_SWIM",
        rarity = CoachRewardRarity.RARE,
        titleFr = "Sortie de piscine (mouillé)",
        mysteryTitleFr = "Carte Rare · Bassin",
        badgeFr = "Piscine · Photo HD",
        challengeShortFr = "Sel < 4,5 g sur ≥ 3 repas OU poids/tension noté + 2 repas",
        teaserTauntFr = "Maîtrise ton sel (< 4,5 g sur 3 repas) ou note ton suivi santé (poids/tension) et je sors du bassin.",
        hasArtworkReady = true,
        hasVideoClip = false
    ),
    GYM_SHIRTLESS(
        storageKey = "GYM_SHIRTLESS",
        rarity = CoachRewardRarity.RARE,
        titleFr = "Torse nu à la salle",
        mysteryTitleFr = "Carte Rare · Haltères",
        badgeFr = "Salle · Photo",
        challengeShortFr = "Série de 5 jours d'affilée OU Protéines ≥ 100 % (≥ 3 repas)",
        teaserTauntFr = "Tiens 5 jours d'affilée ou boucle 100 % de tes protéines sur une journée complète devant les haltères.",
        hasArtworkReady = true,
        hasVideoClip = false
    ),
    RUNNING_SWEAT(
        storageKey = "RUNNING_SWEAT",
        rarity = CoachRewardRarity.RARE,
        titleFr = "Retour de footing (t-shirt lancé)",
        mysteryTitleFr = "Carte Rare · Footing",
        badgeFr = "Footing · Clip 16:9",
        challengeShortFr = "≥ 9 500 pas / 350 kcal actives OU 3 plats analysés en Photo IA",
        teaserTauntFr = "Enchaîne 9 500 pas ou utilise la Photo IA sur 3 plats différents et je balance le t-shirt sur la caméra.",
        hasArtworkReady = true,
        hasVideoClip = true
    ),

    // ---- TIER 3 : ÉPIQUES (régularité & maîtrise nutritionnelle) ----
    BOXING_RING(
        storageKey = "BOXING_RING",
        rarity = CoachRewardRarity.EPIC,
        titleFr = "Combat au sac (boxe)",
        mysteryTitleFr = "Carte Épique · Ring",
        badgeFr = "Boxe · Photo HD",
        challengeShortFr = "Série de 7 jours OU 3+ repas dans 90 %–105 % kcal + Score ≥ 80",
        teaserTauntFr = "Tiens une semaine complète ou cale 3 repas pile dans ta zone calories avec un score 80+ : rendez-vous au sac.",
        hasArtworkReady = true,
        hasVideoClip = false
    ),
    PULLUPS_PARK(
        storageKey = "PULLUPS_PARK",
        rarity = CoachRewardRarity.EPIC,
        titleFr = "Street workout (tractions)",
        mysteryTitleFr = "Carte Épique · Barre fixe",
        badgeFr = "Tractions · Photo HD",
        challengeShortFr = "≥ 11 000 pas / 450 kcal actives OU Protéines ≥ 105 % + Fibres ≥ 25 g",
        teaserTauntFr = "Grosse séance (11 000 pas) ou combo protéines 105 % + fibres 25 g : je te montre comment on bosse à la barre.",
        hasArtworkReady = true,
        hasVideoClip = false
    ),
    RECOVERY_NIGHT(
        storageKey = "RECOVERY_NIGHT",
        rarity = CoachRewardRarity.EPIC,
        titleFr = "Détente post-training",
        mysteryTitleFr = "Carte Épique · Récupération",
        badgeFr = "Soirée · Photo",
        challengeShortFr = "Fibres ≥ 28 g et Score Nutrition ≥ 86/100 sur ≥ 3 repas",
        teaserTauntFr = "28 g de fibres + score 86/100 sur une vraie journée : soirée détente bien méritée.",
        hasArtworkReady = true,
        hasVideoClip = false
    ),
    BEDROOM_STRETCH(
        storageKey = "BEDROOM_STRETCH",
        rarity = CoachRewardRarity.EPIC,
        titleFr = "Étirement du matin (provoc')",
        mysteryTitleFr = "Carte Épique · Rayon de soleil",
        badgeFr = "Réveil · Photo HD",
        challengeShortFr = "4 repas maîtrisés dans ta cible calories OU 10 jours cumulés",
        teaserTauntFr = "Boucle les 4 temps de la journée sans dépasser tes calories (ou 10 jours dans l'app) pour ce réveil au soleil.",
        hasArtworkReady = true,
        hasVideoClip = false
    ),

    // ---- TIER 4 : SECRÈTES (100 % cachées "???" jusqu'au déblocage !) ----
    SOFA_TEASE(
        storageKey = "SOFA_TEASE",
        rarity = CoachRewardRarity.SECRET,
        titleFr = "Canapé provocateur",
        mysteryTitleFr = "Carte Secrète #1 · Soirée privée",
        badgeFr = "Secrète · Photo HD",
        challengeShortFr = "Dîner noté + ≥ 3 repas + Score ≥ 88/100 + calories ≤ 100 %",
        teaserTauntFr = "Indice secret : boucle une vraie journée jusqu'au dîner sans dépasser tes calories, avec un score au sommet… et viens voir où je t'attends.",
        hasArtworkReady = true,
        hasVideoClip = false
    ),
    MIRROR_FLEX(
        storageKey = "MIRROR_FLEX",
        rarity = CoachRewardRarity.SECRET,
        titleFr = "Défi biceps (en caleçon)",
        mysteryTitleFr = "Carte Secrète #2 · Vestiaire fermé",
        badgeFr = "Secrète · Photo HD",
        challengeShortFr = "Protéines ≥ 115 % (≥ 3 repas) OU série de 14 jours",
        teaserTauntFr = "Indice secret : explose largement ton quota de protéines ou tiens deux semaines sans rien lâcher… je te réserve un clin d'œil au vestiaire.",
        hasArtworkReady = true,
        hasVideoClip = false
    ),
    HAMMAM_STEAM(
        storageKey = "HAMMAM_STEAM",
        rarity = CoachRewardRarity.SECRET,
        titleFr = "Hammam & vapeur",
        mysteryTitleFr = "Carte Secrète #3 · Sanctuaire d'élite",
        badgeFr = "Secrète · Photo HD",
        challengeShortFr = "Score ≥ 90/100 (≥ 3 repas) OU série 21 jours / 30 jours cumulés",
        teaserTauntFr = "Indice secret : atteins l'excellence nutritionnelle (90+) ou prouve un mental d'acier sur la durée pour recevoir l'invitation vapeur.",
        hasArtworkReady = true,
        hasVideoClip = false
    ),

    // ---- TIER 5 : ÉVÉNEMENTS SAISONNIERS (cachés jusqu'à l'événement ou défi fidélité) ----
    VALENTINE_ROSE(
        storageKey = "VALENTINE_ROSE",
        rarity = CoachRewardRarity.SEASONAL,
        titleFr = "Saint-Valentin (rose & regard)",
        mysteryTitleFr = "Événement caché · Février",
        badgeFr = "Saint-Valentin · Photo HD",
        challengeShortFr = "Note un repas entre le 10 et le 16 février OU série de 12 jours",
        teaserTauntFr = "Indice saisonnier : passe me voir autour de la Saint-Valentin (10–16 fév.), ou prouve ta fidélité sur 12 jours d'affilée pour ouvrir la surprise en avance…",
        hasArtworkReady = true,
        hasVideoClip = false,
        seasonWindowFr = "10 – 16 fév."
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

    val secretUnlockedCount: Int
        get() = rewards.count { it.isUnlocked && it.reward.rarity == CoachRewardRarity.SECRET }
    val secretTotalCount: Int
        get() = rewards.count { it.reward.rarity == CoachRewardRarity.SECRET }

    val seasonalUnlockedCount: Int
        get() = rewards.count { it.isUnlocked && it.reward.rarity == CoachRewardRarity.SEASONAL }
    val seasonalTotalCount: Int
        get() = rewards.count { it.reward.rarity == CoachRewardRarity.SEASONAL }

    val collectorRank: CoachCollectorRank
        get() = when {
            unlockedCount >= 14 -> CoachCollectorRank("Légende de Karim", unlockedCount, null, 5)
            unlockedCount >= 10 -> CoachCollectorRank("Chouchou du vestiaire", unlockedCount, 14, 4)
            unlockedCount >= 6 -> CoachCollectorRank("Collectionneur assidu", unlockedCount, 10, 3)
            unlockedCount >= 3 -> CoachCollectorRank("Élève prometteur", unlockedCount, 6, 2)
            else -> CoachCollectorRank("Nouvelle recrue", unlockedCount, 3, 1)
        }

    fun isUnlocked(id: CoachRewardId): Boolean = id in unlockedIds
    fun isUnlockedForDay(id: CoachRewardId): Boolean = id in dayUnlockedIds
}

object CoachUnlockSystem {

    fun isDateInSeasonWindow(
        date: LocalDate,
        start: MonthDay,
        end: MonthDay
    ): Boolean {
        val current = MonthDay.from(date)
        return if (!start.isAfter(end)) {
            !current.isBefore(start) && !current.isAfter(end)
        } else {
            // Year-wrap window (e.g. Dec 31 -> Jan 5)
            !current.isBefore(start) || !current.isAfter(end)
        }
    }

    fun evaluate(
        summary: DailySummary,
        goals: DailyGoals,
        streak: StreakStats,
        healthMetrics: DailyHealthMetrics?,
        savedMealsCount: Int,
        aiPhotoDishesCount: Int,
        persistedUnlockedKeys: Set<String>,
        hasHealthLog: Boolean = false
    ): CoachRewardsState {
        val summaryDate = runCatching { LocalDate.parse(summary.date) }.getOrElse { LocalDate.now() }
        val protein85 = (goals.proteinGrams * 0.85).coerceAtLeast(50.0)
        val protein100 = goals.proteinGrams.toDouble().coerceAtLeast(60.0)
        val protein105 = (goals.proteinGrams * 1.05).coerceAtLeast(65.0)
        val protein115 = (goals.proteinGrams * 1.15).coerceAtLeast(75.0)
        val steps = healthMetrics?.steps ?: 0L
        val activeBurned = healthMetrics?.activeCaloriesBurned ?: 0.0
        val hasEntries = summary.entries.isNotEmpty()
        val distinctMealsLogged = summary.entries.map { it.mealType }.distinct().size
        val caloriesInControl = hasEntries && summary.totalCalories <= goals.caloriesKcal * 1.10

        val statuses = CoachRewardId.entries.map { reward ->
            val alreadyPersisted = reward.storageKey in persistedUnlockedKeys
            val (earnedForDay, rawDayProgress, rawDayLabel) = when (reward) {
                CoachRewardId.KITCHEN_APRON -> {
                    val mealsRatio = (distinctMealsLogged / 3f).coerceIn(0f, 1f)
                    val savedRatio = if (savedMealsCount >= 1) 1f else 0f
                    val met = distinctMealsLogged >= 3 || savedMealsCount >= 1
                    val text = when {
                        distinctMealsLogged >= 3 -> "$distinctMealsLogged repas notés ce jour ✓"
                        savedMealsCount >= 1 -> "Repas type enregistré ✓"
                        else -> "Repas notés ce jour : $distinctMealsLogged / 3"
                    }
                    Triple(met, maxOf(mealsRatio, savedRatio), text)
                }

                CoachRewardId.SHOWER -> {
                    val protRatio = if (distinctMealsLogged >= 2) {
                        (summary.totalProtein / protein85).toFloat().coerceIn(0f, 1f)
                    } else {
                        ((summary.totalProtein / protein85).toFloat() * 0.65f).coerceIn(0f, 0.65f)
                    }
                    val daysRatio = (maxOf(streak.currentStreakDays, streak.totalLoggedDays) / 3f).coerceIn(0f, 1f)
                    val met = (distinctMealsLogged >= 2 && summary.totalProtein >= protein85) ||
                        streak.currentStreakDays >= 3 ||
                        streak.totalLoggedDays >= 3
                    val text = if (protRatio >= daysRatio && hasEntries) {
                        "Protéines : ${summary.totalProtein.roundToInt()} / ${protein85.roundToInt()} g ($distinctMealsLogged/2 repas)"
                    } else {
                        "Jours suivis : ${maxOf(streak.currentStreakDays, streak.totalLoggedDays)} / 3"
                    }
                    Triple(met, maxOf(protRatio, daysRatio), text)
                }

                CoachRewardId.MORNING_COFFEE -> {
                    val breakfastProtein = summary.entries
                        .filter { it.mealType == MealType.BREAKFAST }
                        .sumOf { it.proteinGrams }
                    val breakfastRatio = (breakfastProtein / 20.0).toFloat().coerceIn(0f, 1f)
                    val mealsBonus = if (distinctMealsLogged >= 2) 1f else (distinctMealsLogged / 2f)
                    val met = breakfastProtein >= 20.0 && distinctMealsLogged >= 2
                    val progress = if (met) 1f else (breakfastRatio * 0.7f + mealsBonus * 0.3f).coerceIn(0f, 0.95f)
                    val text = "Petit-déj : ${breakfastProtein.roundToInt()}/20 g prot. · $distinctMealsLogged/2 repas"
                    Triple(met, progress, text)
                }

                CoachRewardId.FOOTBALL -> {
                    val stepsRatio = (steps / 7000f).coerceIn(0f, 1f)
                    val burnRatio = (activeBurned / 300.0).toFloat().coerceIn(0f, 1f)
                    val scoreRatio = if (distinctMealsLogged >= 2) {
                        (summary.qualityScore / 82f).coerceIn(0f, 1f)
                    } else {
                        0f
                    }
                    val met = steps >= 7000L || activeBurned >= 300.0 ||
                        (distinctMealsLogged >= 2 && summary.qualityScore >= 82)
                    val text = when {
                        steps > 0L && stepsRatio >= scoreRatio -> "Activité : $steps / 7 000 pas"
                        activeBurned > 0.0 && burnRatio >= scoreRatio -> "Calories actives : ${activeBurned.roundToInt()} / 300 kcal"
                        else -> "Score : ${if (hasEntries) summary.qualityScore else 0}/82 ($distinctMealsLogged/2 repas)"
                    }
                    Triple(met, maxOf(stepsRatio, burnRatio, scoreRatio), text)
                }

                CoachRewardId.POOL_SWIM -> {
                    val lowSaltMet = distinctMealsLogged >= 3 && summary.totalSalt < 4.5
                    val healthMet = hasHealthLog && distinctMealsLogged >= 2
                    val saltMealsRatio = if (summary.totalSalt < 4.5) (distinctMealsLogged / 3f).coerceIn(0f, 1f) else 0f
                    val healthRatio = if (hasHealthLog) (distinctMealsLogged / 2f).coerceIn(0f, 1f) else 0f
                    val met = lowSaltMet || healthMet
                    val text = when {
                        healthRatio > saltMealsRatio -> "Mesure santé ✓ · $distinctMealsLogged/2 repas"
                        hasEntries -> "Sel ${"%.1f".format(summary.totalSalt)}g (<4,5g) · $distinctMealsLogged/3 repas"
                        else -> "Note poids/tension ou maîtrise le sel (<4,5 g)"
                    }
                    Triple(met, maxOf(saltMealsRatio, healthRatio), text)
                }

                CoachRewardId.GYM_SHIRTLESS -> {
                    val protRatio = if (distinctMealsLogged >= 3) {
                        (summary.totalProtein / protein100).toFloat().coerceIn(0f, 1f)
                    } else {
                        ((summary.totalProtein / protein100).toFloat() * 0.7f).coerceIn(0f, 0.7f)
                    }
                    val streakRatio = (streak.currentStreakDays / 5f).coerceIn(0f, 1f)
                    val met = (distinctMealsLogged >= 3 && summary.totalProtein >= protein100) ||
                        streak.currentStreakDays >= 5
                    val text = if (streakRatio > protRatio) {
                        "Série en cours : ${streak.currentStreakDays} / 5 jours"
                    } else {
                        "Protéines : ${summary.totalProtein.roundToInt()}/${protein100.roundToInt()} g ($distinctMealsLogged/3 repas)"
                    }
                    Triple(met, maxOf(protRatio, streakRatio), text)
                }

                CoachRewardId.RUNNING_SWEAT -> {
                    val stepsRatio = (steps / 9500f).coerceIn(0f, 1f)
                    val burnRatio = (activeBurned / 350.0).toFloat().coerceIn(0f, 1f)
                    val photoRatio = (aiPhotoDishesCount / 3f).coerceIn(0f, 1f)
                    val met = steps >= 9500L || activeBurned >= 350.0 || aiPhotoDishesCount >= 3
                    val text = when {
                        photoRatio >= stepsRatio && photoRatio >= burnRatio && aiPhotoDishesCount > 0 ->
                            "Plats Photo IA : $aiPhotoDishesCount / 3"
                        burnRatio >= stepsRatio && activeBurned > 0.0 ->
                            "Actives : ${activeBurned.roundToInt()} / 350 kcal"
                        else ->
                            "Activité : $steps / 9 500 pas"
                    }
                    Triple(met, maxOf(stepsRatio, burnRatio, photoRatio), text)
                }

                CoachRewardId.BOXING_RING -> {
                    val minKcal = goals.caloriesKcal * 0.90
                    val maxKcal = goals.caloriesKcal * 1.05
                    val inZone = hasEntries && summary.totalCalories in minKcal..maxKcal
                    val zoneMet = distinctMealsLogged >= 3 && inZone && summary.qualityScore >= 80
                    val streakRatio = (streak.currentStreakDays / 7f).coerceIn(0f, 1f)
                    val zoneRatio = if (summary.totalCalories <= maxKcal) {
                        ((distinctMealsLogged / 3f).coerceIn(0f, 1f) * 0.5f +
                            (summary.qualityScore / 80f).coerceIn(0f, 1f) * 0.5f)
                    } else {
                        0f
                    }
                    val met = zoneMet || streak.currentStreakDays >= 7
                    val text = if (streakRatio > zoneRatio && streak.currentStreakDays >= 2) {
                        "Série en cours : ${streak.currentStreakDays} / 7 jours"
                    } else {
                        "Zone ${minKcal.roundToInt()}–${maxKcal.roundToInt()} kcal · Score ${if (hasEntries) summary.qualityScore else 0}/80"
                    }
                    Triple(met, if (met) 1f else maxOf(streakRatio, zoneRatio * 0.9f), text)
                }

                CoachRewardId.PULLUPS_PARK -> {
                    val stepsRatio = (steps / 11000f).coerceIn(0f, 1f)
                    val burnRatio = (activeBurned / 450.0).toFloat().coerceIn(0f, 1f)
                    val comboMet = summary.totalProtein >= protein105 && summary.totalFiber >= 25.0
                    val comboRatio = (
                        (summary.totalProtein / protein105).toFloat().coerceIn(0f, 1f) +
                            (summary.totalFiber / 25.0).toFloat().coerceIn(0f, 1f)
                        ) / 2f
                    val met = steps >= 11000L || activeBurned >= 450.0 || comboMet
                    val text = when {
                        comboRatio >= stepsRatio && comboRatio >= burnRatio && hasEntries ->
                            "Prot. ${summary.totalProtein.roundToInt()}/${protein105.roundToInt()}g · Fibres ${summary.totalFiber.roundToInt()}/25g"
                        stepsRatio >= burnRatio && steps > 0L ->
                            "Activité : $steps / 11 000 pas"
                        else ->
                            "Actives : ${activeBurned.roundToInt()} / 450 kcal"
                    }
                    Triple(met, maxOf(stepsRatio, burnRatio, comboRatio), text)
                }

                CoachRewardId.RECOVERY_NIGHT -> {
                    val fiberRatio = (summary.totalFiber / 28.0).toFloat().coerceIn(0f, 1f)
                    val scoreRatio = if (distinctMealsLogged >= 3) {
                        (summary.qualityScore / 86f).coerceIn(0f, 1f)
                    } else {
                        (distinctMealsLogged / 3f) * 0.6f
                    }
                    val met = distinctMealsLogged >= 3 && summary.totalFiber >= 28.0 && summary.qualityScore >= 86
                    Triple(
                        met,
                        if (met) 1f else ((fiberRatio + scoreRatio) / 2f).coerceIn(0f, 0.95f),
                        "Fibres ${summary.totalFiber.roundToInt()}/28g · Score ${if (hasEntries) summary.qualityScore else 0}/86"
                    )
                }

                CoachRewardId.BEDROOM_STRETCH -> {
                    val allFourMet = distinctMealsLogged >= 4 && caloriesInControl
                    val totalDaysRatio = (streak.totalLoggedDays / 10f).coerceIn(0f, 1f)
                    val mealsRatio = if (caloriesInControl) (distinctMealsLogged / 4f).coerceIn(0f, 1f) else 0f
                    val met = allFourMet || streak.totalLoggedDays >= 10
                    val text = if (totalDaysRatio > mealsRatio && streak.totalLoggedDays >= 2) {
                        "Jours cumulés : ${streak.totalLoggedDays} / 10"
                    } else {
                        "4 créneaux maîtrisés : $distinctMealsLogged / 4"
                    }
                    Triple(met, maxOf(totalDaysRatio, mealsRatio), text)
                }

                CoachRewardId.SOFA_TEASE -> {
                    val hasDinner = summary.entries.any { it.mealType == MealType.DINNER }
                    val withinBudget = hasEntries && summary.totalCalories <= goals.caloriesKcal.toDouble()
                    val scoreRatio = if (hasEntries) (summary.qualityScore / 88f).coerceIn(0f, 1f) else 0f
                    val met = hasDinner && distinctMealsLogged >= 3 && withinBudget && summary.qualityScore >= 88
                    val progressVal = if (met) {
                        1f
                    } else {
                        (scoreRatio * 0.55f + (distinctMealsLogged / 3f).coerceIn(0f, 1f) * 0.35f).coerceIn(0f, 0.92f)
                    }
                    val text = if (met) "Secret révélé ✓" else "Progression secrète : ${(progressVal * 100).roundToInt()}%"
                    Triple(met, progressVal, text)
                }

                CoachRewardId.MIRROR_FLEX -> {
                    val protRatio = if (distinctMealsLogged >= 3) {
                        (summary.totalProtein / protein115).toFloat().coerceIn(0f, 1f)
                    } else {
                        ((summary.totalProtein / protein115).toFloat() * 0.65f).coerceIn(0f, 0.65f)
                    }
                    val streakRatio = (streak.currentStreakDays / 14f).coerceIn(0f, 1f)
                    val met = (distinctMealsLogged >= 3 && summary.totalProtein >= protein115) ||
                        streak.currentStreakDays >= 14
                    val best = maxOf(protRatio, streakRatio)
                    val text = if (met) "Secret révélé ✓" else "Progression secrète : ${(best * 100).roundToInt()}%"
                    Triple(met, best, text)
                }

                CoachRewardId.HAMMAM_STEAM -> {
                    val scoreRatio = if (distinctMealsLogged >= 3) {
                        (summary.qualityScore / 90f).coerceIn(0f, 1f)
                    } else {
                        (distinctMealsLogged / 3f) * 0.55f
                    }
                    val streakRatio = (streak.currentStreakDays / 21f).coerceIn(0f, 1f)
                    val totalDaysRatio = (streak.totalLoggedDays / 30f).coerceIn(0f, 1f)
                    val met = (distinctMealsLogged >= 3 && summary.qualityScore >= 90) ||
                        streak.currentStreakDays >= 21 ||
                        streak.totalLoggedDays >= 30
                    val best = maxOf(scoreRatio, streakRatio, totalDaysRatio)
                    val text = if (met) "Secret révélé ✓" else "Progression secrète : ${(best * 100).roundToInt()}%"
                    Triple(met, best, text)
                }

                CoachRewardId.VALENTINE_ROSE -> {
                    val inSeason = isDateInSeasonWindow(
                        date = summaryDate,
                        start = MonthDay.of(2, 10),
                        end = MonthDay.of(2, 16)
                    )
                    val seasonMet = inSeason && hasEntries
                    val streakRatio = (streak.currentStreakDays / 12f).coerceIn(0f, 1f)
                    val met = seasonMet || streak.currentStreakDays >= 12
                    val best = if (met) 1f else if (inSeason) 0.5f else streakRatio
                    val text = when {
                        met -> "Événement débloqué ✓"
                        inSeason -> "Événement actif ! Note 1 repas aujourd'hui"
                        else -> "Événement 10–16 fév. · Fidélité ${streak.currentStreakDays}/12 j"
                    }
                    Triple(met, best, text)
                }
            }

            CoachRewardStatus(
                reward = reward,
                isUnlocked = alreadyPersisted || earnedForDay,
                isUnlockedForDay = earnedForDay,
                unlockedNow = earnedForDay && !alreadyPersisted,
                progress = if (alreadyPersisted || earnedForDay) 1f else rawDayProgress,
                progressLabel = if (alreadyPersisted || earnedForDay) "Dans ta collection ✓" else rawDayLabel,
                dayProgress = if (earnedForDay) 1f else rawDayProgress,
                dayProgressLabel = if (earnedForDay) "Validé sur cette journée ✓" else rawDayLabel
            )
        }

        return CoachRewardsState(
            rewards = statuses,
            newlyUnlocked = statuses.filter { it.unlockedNow }.map { it.reward }
        )
    }
}
