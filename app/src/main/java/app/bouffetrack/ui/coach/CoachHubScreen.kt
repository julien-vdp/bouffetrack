package app.bouffetrack.ui.coach

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.Photo
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.bouffetrack.domain.model.MealType
import app.bouffetrack.domain.util.CoachMood
import app.bouffetrack.domain.util.CoachRewardId
import app.bouffetrack.domain.util.CoachRewardRarity
import app.bouffetrack.domain.util.CoachRewardStatus
import app.bouffetrack.domain.util.CoachRewardsState
import app.bouffetrack.ui.components.CoachAdviceReaderDialog
import app.bouffetrack.ui.components.CoachRewardUnlockModal
import app.bouffetrack.ui.components.CoachScene
import app.bouffetrack.ui.components.CoachVideoRewardDialog
import app.bouffetrack.ui.components.MealSuggestionsModalSheet
import app.bouffetrack.ui.components.coachSceneForMood
import app.bouffetrack.ui.components.rarityAccentColor
import app.bouffetrack.ui.theme.CoralFlame
import app.bouffetrack.ui.theme.ElectricCyan
import app.bouffetrack.ui.theme.MintSpark
import app.bouffetrack.ui.theme.OnVoltLime
import app.bouffetrack.ui.theme.SolarAmber
import app.bouffetrack.ui.theme.VioletPulse
import app.bouffetrack.ui.theme.VoltLime
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

private val coachDateFormatter = DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.FRANCE)

private enum class RewardsGalleryTab {
    COLLECTION,
    TO_UNLOCK,
    DAILY_CHALLENGES
}

@Composable
fun CoachHubScreen(
    onOpenCoachChat: () -> Unit,
    onOpenSettings: () -> Unit,
    viewModel: CoachHubViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val suggestionsLoading by viewModel.suggestionsLoading.collectAsStateWithLifecycle()
    val suggestionsResult by viewModel.suggestionsResult.collectAsStateWithLifecycle()
    val suggestionsError by viewModel.suggestionsError.collectAsStateWithLifecycle()
    val pendingRevealReward by viewModel.pendingRevealReward.collectAsStateWithLifecycle()

    val isToday = state.selectedDate == LocalDate.now()
    val coachName = if (state.flirtyMode) "Coach Karim" else "Coach Nutrition"
    val accent = when (state.mood) {
        CoachMood.STRICT -> CoralFlame
        CoachMood.FIRE -> SolarAmber
        CoachMood.PROUD -> MintSpark
        CoachMood.DEFAULT -> VoltLime
    }

    var pinnedScene by remember { mutableStateOf<CoachScene?>(null) }
    var showAdviceReader by remember { mutableStateOf(false) }
    var showSuggestionsSheet by remember { mutableStateOf(false) }
    var viewingMediaScene by remember { mutableStateOf<CoachScene?>(null) }
    var selectedGalleryTab by remember { mutableStateOf(RewardsGalleryTab.COLLECTION) }

    LaunchedEffect(Unit) {
        viewModel.refreshHealthMetrics()
    }

    LaunchedEffect(state.actionFeedback) {
        if (state.actionFeedback != null) {
            kotlinx.coroutines.delay(2600)
            viewModel.clearActionFeedback()
        }
    }

    val unlockedScenes = remember(state.rewards.unlockedIds) {
        CoachScene.unlockedScenes(state.rewards.unlockedIds)
    }

    val autoScene = remember(
        state.mood,
        state.rewards.dayUnlockedIds,
        state.rewards.unlockedIds,
        state.selectedDate
    ) {
        val dayIds = state.rewards.dayUnlockedIds
        when {
            CoachRewardId.VALENTINE_ROSE in dayIds -> CoachScene.VALENTINE
            CoachRewardId.MIRROR_FLEX in dayIds -> CoachScene.FLEX
            CoachRewardId.HAMMAM_STEAM in dayIds -> CoachScene.HAMMAM
            CoachRewardId.SOFA_TEASE in dayIds -> CoachScene.SOFA
            CoachRewardId.BEDROOM_STRETCH in dayIds -> CoachScene.STRETCH
            CoachRewardId.PULLUPS_PARK in dayIds -> CoachScene.PULLUPS
            CoachRewardId.BOXING_RING in dayIds -> CoachScene.BOXING
            CoachRewardId.RECOVERY_NIGHT in dayIds -> CoachScene.RECOVERY
            CoachRewardId.RUNNING_SWEAT in dayIds -> CoachScene.RUNNING
            CoachRewardId.FOOTBALL in dayIds -> CoachScene.FOOTBALL
            CoachRewardId.GYM_SHIRTLESS in dayIds -> CoachScene.GYM
            CoachRewardId.POOL_SWIM in dayIds -> CoachScene.POOL
            CoachRewardId.MORNING_COFFEE in dayIds -> CoachScene.MORNING
            CoachRewardId.SHOWER in dayIds -> CoachScene.SHOWER
            CoachRewardId.KITCHEN_APRON in dayIds -> CoachScene.KITCHEN
            else -> coachSceneForMood(state.mood)
        }
    }
    val displayedScene = pinnedScene?.takeIf { it in unlockedScenes } ?: autoScene
    val displayedAdviceText = state.aiAdvice?.text ?: state.instantMessage
    val defaultMealForSuggestions = state.temporal.suggestedNextMeal ?: MealType.DINNER

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    0.0f to accent.copy(alpha = 0.08f),
                    0.28f to MaterialTheme.colorScheme.background,
                    1.0f to MaterialTheme.colorScheme.background
                )
            )
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Editorial Header + Synchronized Day Switcher + Streak
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = state.selectedDate.format(coachDateFormatter)
                                    .replaceFirstChar { it.uppercase() },
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = coachName,
                                style = MaterialTheme.typography.headlineLarge,
                                fontWeight = FontWeight.Black
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(100.dp),
                                color = CoralFlame.copy(alpha = 0.14f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        Icons.Default.LocalFireDepartment,
                                        contentDescription = null,
                                        tint = CoralFlame,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = "${state.streak.currentStreakDays}",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Black,
                                        color = CoralFlame
                                    )
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(100.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = viewModel::previousDay,
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.ChevronLeft,
                                            contentDescription = "Jour précédent",
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = viewModel::nextDay,
                                        enabled = !isToday,
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.ChevronRight,
                                            contentDescription = "Jour suivant",
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (!isToday) {
                        AssistChip(
                            onClick = viewModel::selectToday,
                            shape = RoundedCornerShape(100.dp),
                            label = { Text("Revenir à aujourd'hui") }
                        )
                    }
                }
            }

            // Action feedback toast banner
            state.actionFeedback?.let { msg ->
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 11.dp)
                        )
                    }
                }
            }

            // 2. Hero Portrait Card of Coach Karim (visual showcase + media trigger + daily unlock progress)
            item {
                CoachHeroShowcaseCard(
                    scene = displayedScene,
                    contextBadge = state.temporal.contextBadgeFr,
                    focusBadge = state.focusBadge,
                    dayUnlockedCount = state.rewards.dayUnlockedCount,
                    totalRewardsCount = state.rewards.totalCount,
                    isToday = isToday,
                    accentColor = accent,
                    onViewMedia = { viewingMediaScene = displayedScene },
                    onCycleScene = {
                        val currentIndex = unlockedScenes.indexOf(displayedScene).coerceAtLeast(0)
                        pinnedScene = unlockedScenes[(currentIndex + 1) % unlockedScenes.size]
                    }
                )
            }

            // 3. Dedicated Coach Advice Card — Explicit "Agrandir" button opens full-size reader (NEVER chat!)
            item {
                CoachAdviceSectionCard(
                    coachName = coachName,
                    contextBadge = state.temporal.contextBadgeFr,
                    focusBadge = state.focusBadge,
                    loggedMealsLabel = state.temporal.loggedMealsSummaryFr,
                    remainingMealsLabel = state.temporal.remainingMealsSummaryFr,
                    isToday = isToday,
                    adviceText = displayedAdviceText,
                    aiAdvice = state.aiAdvice,
                    isAiStale = state.isAiAdviceStale,
                    isLoadingAi = state.isLoadingAi,
                    aiError = state.aiError,
                    hasApiKey = state.hasApiKey,
                    accentColor = accent,
                    onExpandAdvice = { showAdviceReader = true },
                    onAskAi = viewModel::askCoachAiFeedback,
                    onOpenSettings = onOpenSettings
                )
            }

            // 4. Live Context Strip (Numbers Karim is analyzing for this day)
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HubMetricPill(
                        label = "${state.summary.totalCalories.roundToInt()}/${state.goals.caloriesKcal} kcal",
                        accent = MaterialTheme.colorScheme.primary
                    )
                    HubMetricPill(
                        label = "Prot ${state.summary.totalProtein.roundToInt()}/${state.goals.proteinGrams}g",
                        accent = ElectricCyan
                    )
                    HubMetricPill(
                        label = "Fibres ${state.summary.totalFiber.roundToInt()}/${state.goals.fiberGrams}g",
                        accent = MintSpark
                    )
                    HubMetricPill(
                        label = "Sel ${"%.1f".format(Locale.FRANCE, state.summary.totalSalt)}g",
                        accent = if (state.summary.totalSalt > 5.0) CoralFlame else SolarAmber
                    )
                    state.healthMetrics?.let { h ->
                        HubMetricPill(
                            label = "%,d pas · %d kcal act.".format(
                                Locale.FRANCE,
                                h.steps,
                                h.activeCaloriesBurned.roundToInt()
                            ),
                            accent = VoltLime
                        )
                    }
                }
            }

            // 5. Coach Tools Row: Chat with Karim (explicitly separate!) & Meal Suggestions AI
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        onClick = onOpenCoachChat,
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, VoltLime.copy(alpha = 0.35f)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    Icons.Default.ChatBubbleOutline,
                                    contentDescription = null,
                                    tint = VoltLime,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Chat IA",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = VoltLime
                                )
                            }
                            Text(
                                text = "Discuter",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Black
                            )
                            Text(
                                text = if (state.chatMessagesCount > 0) {
                                    "${state.chatMessagesCount} message(s) · Contexte ${state.temporal.shortDayLabelFr.lowercase()}"
                                } else {
                                    "Questions sport, macros & recettes"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Surface(
                        onClick = {
                            showSuggestionsSheet = true
                            if (suggestionsResult == null && !suggestionsLoading) {
                                viewModel.generateMealSuggestions(defaultMealForSuggestions)
                            }
                        },
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, SolarAmber.copy(alpha = 0.35f)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    Icons.Default.Lightbulb,
                                    contentDescription = null,
                                    tint = SolarAmber,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Idées repas",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = SolarAmber
                                )
                            }
                            Text(
                                text = "Que manger ?",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Black
                            )
                            Text(
                                text = if (isToday) {
                                    "Calibré pour ${defaultMealForSuggestions.labelFr.lowercase()}"
                                } else {
                                    "3 plats équilibrés selon tes macros"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // 6. Dedicated Gamified Collector's Library ("Bibliothèque de Karim")
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Default.EmojiEvents,
                                contentDescription = null,
                                tint = SolarAmber,
                                modifier = Modifier.size(22.dp)
                            )
                            Column {
                                Text(
                                    text = "Bibliothèque de Karim",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Black
                                )
                                Text(
                                    text = "Collectionne ses photos, clips & cartes secrètes en utilisant l'app.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    // Collector Rank & Mystery Progress Banner
                    CoachCollectorRankCard(rewards = state.rewards)

                    // 3 Collector Tabs: Bibliothèque | À découvrir | Du jour
                    val lockedCount = state.rewards.totalCount - state.rewards.unlockedCount
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        GalleryModePill(
                            label = "Album (${state.rewards.unlockedCount}/${state.rewards.totalCount})",
                            selected = selectedGalleryTab == RewardsGalleryTab.COLLECTION,
                            onClick = { selectedGalleryTab = RewardsGalleryTab.COLLECTION },
                            modifier = Modifier.weight(1.1f)
                        )
                        GalleryModePill(
                            label = "Cachées ($lockedCount)",
                            selected = selectedGalleryTab == RewardsGalleryTab.TO_UNLOCK,
                            onClick = { selectedGalleryTab = RewardsGalleryTab.TO_UNLOCK },
                            modifier = Modifier.weight(1f)
                        )
                        GalleryModePill(
                            label = "Jour (${state.rewards.dayUnlockedCount})",
                            selected = selectedGalleryTab == RewardsGalleryTab.DAILY_CHALLENGES,
                            onClick = { selectedGalleryTab = RewardsGalleryTab.DAILY_CHALLENGES },
                            modifier = Modifier.weight(0.9f)
                        )
                    }
                }
            }

            if (selectedGalleryTab == RewardsGalleryTab.COLLECTION) {
                val unlockedItems = state.rewards.rewards.filter { it.isUnlocked }
                val lockedItems = state.rewards.rewards.filter { !it.isUnlocked }

                if (unlockedItems.isEmpty()) {
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(22.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "Ton album est encore scellé 🔒",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = "Note tes repas, atteins tes protéines ou enregistre un repas type pour révéler ta toute première carte Karim !",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    val rows = unlockedItems.chunked(2)
                    items(rows, key = { pair -> "album_${pair.joinToString("_") { it.reward.storageKey }}" }) { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            pair.forEach { status ->
                                CollectorAlbumTile(
                                    status = status,
                                    onOpenMedia = { scene -> viewingMediaScene = scene },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (pair.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }

                if (lockedItems.isNotEmpty()) {
                    item {
                        Text(
                            text = "Encore à débloquer (${lockedItems.size})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 6.dp)
                        )
                    }
                    items(lockedItems, key = { "locked_${it.reward.storageKey}" }) { status ->
                        CoachRewardGalleryCard(
                            status = status,
                            unlockedInView = false,
                            alreadyInCollection = false,
                            progress = status.progress,
                            progressLabel = status.progressLabel,
                            onOpenMedia = { scene -> viewingMediaScene = scene },
                            onEquipScene = { scene -> pinnedScene = scene }
                        )
                    }
                }
            } else if (selectedGalleryTab == RewardsGalleryTab.TO_UNLOCK) {
                val lockedItems = state.rewards.rewards
                    .filter { !it.isUnlocked }
                    .sortedByDescending { it.progress }

                if (lockedItems.isEmpty()) {
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(22.dp),
                            color = VoltLime.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, VoltLime.copy(alpha = 0.45f))
                        ) {
                            Text(
                                text = "Incroyable ! Tu as débloqué 100 % de la bibliothèque Karim 🏆",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = VoltLime,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                } else {
                    items(lockedItems, key = { "discover_${it.reward.storageKey}" }) { status ->
                        CoachRewardGalleryCard(
                            status = status,
                            unlockedInView = false,
                            alreadyInCollection = false,
                            progress = status.progress,
                            progressLabel = status.progressLabel,
                            onOpenMedia = { scene -> viewingMediaScene = scene },
                            onEquipScene = { scene -> pinnedScene = scene }
                        )
                    }
                }
            } else {
                items(state.rewards.rewards, key = { "day_${it.reward.storageKey}" }) { status ->
                    CoachRewardGalleryCard(
                        status = status,
                        unlockedInView = status.isUnlockedForDay,
                        alreadyInCollection = status.isUnlocked && !status.isUnlockedForDay,
                        progress = status.dayProgress,
                        progressLabel = status.dayProgressLabel,
                        onOpenMedia = { scene -> viewingMediaScene = scene },
                        onEquipScene = { scene -> pinnedScene = scene }
                    )
                }
            }
        }
    }

    // Full-size Advice Reader Dialog (opened by "Agrandir" or tapping the advice card — NEVER redirects to chat!)
    if (showAdviceReader) {
        CoachAdviceReaderDialog(
            scene = displayedScene,
            coachName = coachName,
            mood = state.mood,
            contextBadge = state.temporal.contextBadgeFr,
            focusBadge = state.focusBadge,
            isAiGenerated = state.aiAdvice != null,
            adviceText = displayedAdviceText,
            loggedMealsLabel = state.temporal.loggedMealsSummaryFr,
            remainingMealsLabel = state.temporal.remainingMealsSummaryFr,
            isToday = isToday,
            caloriesLabel = "${state.summary.totalCalories.roundToInt()}/${state.goals.caloriesKcal}",
            proteinLabel = "${state.summary.totalProtein.roundToInt()}/${state.goals.proteinGrams}g",
            fiberLabel = "${state.summary.totalFiber.roundToInt()}/${state.goals.fiberGrams}g",
            saltLabel = "${"%.1f".format(Locale.FRANCE, state.summary.totalSalt)}g",
            isLoadingAi = state.isLoadingAi,
            aiError = state.aiError,
            hasApiKey = state.hasApiKey,
            onRefreshAi = viewModel::askCoachAiFeedback,
            onDismiss = { showAdviceReader = false }
        )
    }

    // Meal Suggestions Modal Sheet
    if (showSuggestionsSheet) {
        MealSuggestionsModalSheet(
            initialMealType = defaultMealForSuggestions,
            remainingKcal = (state.goals.caloriesKcal - state.summary.totalCalories).roundToInt(),
            remainingProtein = (state.goals.proteinGrams - state.summary.totalProtein).roundToInt(),
            remainingFiber = (state.goals.fiberGrams - state.summary.totalFiber).roundToInt(),
            remainingSalt = 5.0 - state.summary.totalSalt,
            isLoading = suggestionsLoading,
            result = suggestionsResult,
            errorMessage = suggestionsError,
            onDismiss = { showSuggestionsSheet = false },
            onGenerate = viewModel::generateMealSuggestions,
            onLogSuggestion = viewModel::logSuggestedMeal
        )
    }

    // Fullscreen Photo / 16:9 Video Reward Viewer
    viewingMediaScene?.let { scene ->
        CoachVideoRewardDialog(
            scene = scene,
            onDismiss = { viewingMediaScene = null },
            onEquipScene = { pinnedScene = scene }
        )
    }

    // Surprise Reveal Popup when a brand-new card is unlocked
    pendingRevealReward?.let { unlockedReward ->
        CoachRewardUnlockModal(
            reward = unlockedReward,
            onDismiss = viewModel::dismissRevealReward,
            onViewFullMedia = { scene -> viewingMediaScene = scene }
        )
    }
}

@Composable
private fun CoachHeroShowcaseCard(
    scene: CoachScene,
    contextBadge: String,
    focusBadge: String,
    dayUnlockedCount: Int,
    totalRewardsCount: Int,
    isToday: Boolean,
    accentColor: Color,
    onViewMedia: () -> Unit,
    onCycleScene: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(206.dp),
        shape = RoundedCornerShape(30.dp),
        color = Color(0xFF0E1311),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f))
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Image(
                painter = painterResource(id = scene.drawableRes),
                contentDescription = scene.labelFr,
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(onClick = onViewMedia),
                contentScale = ContentScale.Crop,
                alignment = Alignment.TopEnd
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            0.0f to Color(0xF0090C0B),
                            0.50f to Color(0xBE0B100E),
                            0.78f to Color(0x400B100E),
                            1.0f to Color(0x160B100E)
                        )
                    )
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to Color.Transparent,
                            0.62f to Color(0x33090C0B),
                            1.0f to Color(0xE0090C0B)
                        )
                    )
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = accentColor.copy(alpha = 0.22f),
                        shape = RoundedCornerShape(100.dp),
                        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.48f))
                    ) {
                        Text(
                            text = contextBadge.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Black,
                            color = accentColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (scene.videoRes != null) {
                            Surface(
                                onClick = onViewMedia,
                                shape = RoundedCornerShape(100.dp),
                                color = Color(0xCC0A0D0C),
                                border = BorderStroke(1.dp, VoltLime.copy(alpha = 0.65f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        Icons.Default.PlayArrow,
                                        contentDescription = "Voir le clip",
                                        tint = VoltLime,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "Clip",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = VoltLime
                                    )
                                }
                            }
                        }

                        Surface(
                            onClick = onCycleScene,
                            shape = CircleShape,
                            color = Color(0xAA0B0E0D),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f))
                        ) {
                            Icon(
                                Icons.Default.Shuffle,
                                contentDescription = "Changer de scène",
                                tint = Color.White,
                                modifier = Modifier.padding(6.dp).size(14.dp)
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier.fillMaxWidth(0.76f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "${scene.labelFr} · $focusBadge",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Black,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (isToday) {
                            "$dayUnlockedCount / $totalRewardsCount réussite(s) débloquée(s) aujourd'hui"
                        } else {
                            "$dayUnlockedCount / $totalRewardsCount réussite(s) validée(s) ce jour-là"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = SolarAmber
                    )
                }
            }
        }
    }
}

@Composable
private fun CoachAdviceSectionCard(
    coachName: String,
    contextBadge: String,
    focusBadge: String,
    loggedMealsLabel: String,
    remainingMealsLabel: String,
    isToday: Boolean,
    adviceText: String,
    aiAdvice: CachedAiAdvice?,
    isAiStale: Boolean,
    isLoadingAi: Boolean,
    aiError: String?,
    hasApiKey: Boolean,
    accentColor: Color,
    onExpandAdvice: () -> Unit,
    onAskAi: () -> Unit,
    onOpenSettings: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.32f))
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Card top row: title/badge + explicit "Agrandir" icon button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = if (aiAdvice != null) {
                            "ANALYSE IA · ${aiAdvice.generatedTimeLabel.uppercase()}"
                        } else {
                            "CONSEIL INSTANTANÉ · ${focusBadge.uppercase()}"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = accentColor
                    )
                    Text(
                        text = "Conseils de $coachName",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Black
                    )
                }

                Surface(
                    onClick = onExpandAdvice,
                    shape = RoundedCornerShape(100.dp),
                    color = accentColor.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            Icons.Default.OpenInFull,
                            contentDescription = "Agrandir les conseils",
                            tint = accentColor,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Agrandir",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = accentColor
                        )
                    }
                }
            }

            // Temporal meal awareness pill
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "Saisis : $loggedMealsLabel",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (isToday) {
                            "À venir : $remainingMealsLabel"
                        } else {
                            contextBadge
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = accentColor
                    )
                }
            }

            // Advice preview body — tapping expands into the full-size reader (NEVER chat!)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(onClick = onExpandAdvice)
                    .padding(vertical = 2.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = adviceText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 6,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Appuyer pour lire en grand →",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = accentColor
                )
            }

            if (isAiStale) {
                Text(
                    text = "Tes repas ont évolué depuis cette analyse — actualise pour un avis à jour.",
                    style = MaterialTheme.typography.labelSmall,
                    color = SolarAmber,
                    fontWeight = FontWeight.SemiBold
                )
            }

            aiError?.let { err ->
                Text(
                    text = err,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
            )

            // Bottom action row: Agrandir (full reader) + Analyser IA
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onExpandAdvice,
                    shape = RoundedCornerShape(100.dp),
                    modifier = Modifier.weight(0.9f)
                ) {
                    Icon(
                        Icons.Default.OpenInFull,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(5.dp))
                    Text("En grand", fontWeight = FontWeight.Bold, maxLines = 1)
                }

                if (hasApiKey) {
                    Button(
                        onClick = onAskAi,
                        enabled = !isLoadingAi,
                        shape = RoundedCornerShape(100.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = VoltLime,
                            contentColor = OnVoltLime
                        ),
                        modifier = Modifier.weight(1.1f)
                    ) {
                        if (isLoadingAi) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(15.dp),
                                strokeWidth = 2.dp,
                                color = OnVoltLime
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Analyse…", fontWeight = FontWeight.ExtraBold, maxLines = 1)
                        } else {
                            Icon(
                                Icons.Default.AutoAwesome,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = if (aiAdvice != null) "Actualiser IA" else "Analyse IA",
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1
                            )
                        }
                    }
                } else {
                    TextButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.weight(1.1f)
                    ) {
                        Text("Configurer clé IA", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun HubMetricPill(label: String, accent: Color) {
    Surface(
        shape = RoundedCornerShape(100.dp),
        color = accent.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.32f))
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = accent,
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun GalleryModePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(100.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(
            1.dp,
            if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
        )
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun CoachRewardGalleryCard(
    status: CoachRewardStatus,
    unlockedInView: Boolean,
    alreadyInCollection: Boolean,
    progress: Float,
    progressLabel: String,
    onOpenMedia: (CoachScene) -> Unit,
    onEquipScene: (CoachScene) -> Unit
) {
    val reward = status.reward
    val scene = CoachScene.forReward(reward)

    if (unlockedInView && reward.hasArtworkReady && scene != null) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(162.dp),
            shape = RoundedCornerShape(24.dp),
            color = Color(0xFF0E1311),
            border = BorderStroke(1.5.dp, VoltLime.copy(alpha = 0.55f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable { onOpenMedia(scene) }
            ) {
                Image(
                    painter = painterResource(id = scene.drawableRes),
                    contentDescription = reward.titleFr,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                    alignment = Alignment.TopEnd
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                0.0f to Color(0xF2090C0B),
                                0.58f to Color(0xC2090C0B),
                                1.0f to Color(0x18090C0B)
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = VoltLime,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "DÉBLOQUÉ · ${reward.badgeFr.uppercase()}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Black,
                                color = VoltLime
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(100.dp),
                            color = Color(0xCC0A0D0C),
                            border = BorderStroke(1.dp, VoltLime.copy(alpha = 0.6f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = if (scene.videoRes != null) Icons.Default.PlayArrow else Icons.Default.Photo,
                                    contentDescription = null,
                                    tint = VoltLime,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = if (scene.videoRes != null) "CLIP 16:9" else "PHOTO",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Black,
                                    color = VoltLime
                                )
                            }
                        }
                    }

                    Column(
                        modifier = Modifier.fillMaxWidth(0.76f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = reward.titleFr,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Black,
                            color = Color.White
                        )
                        Text(
                            text = reward.challengeShortFr,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.80f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { onOpenMedia(scene) },
                            shape = RoundedCornerShape(100.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = VoltLime,
                                contentColor = OnVoltLime
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                            modifier = Modifier.height(34.dp)
                        ) {
                            Icon(
                                imageVector = if (scene.videoRes != null) Icons.Default.PlayArrow else Icons.Default.Photo,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = if (scene.videoRes != null) "Voir le clip" else "Voir en grand",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }

                        Surface(
                            onClick = { onEquipScene(scene) },
                            shape = RoundedCornerShape(100.dp),
                            color = Color(0xCC16201B),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f))
                        ) {
                            Text(
                                text = "Épingler",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
            }
        }
    } else {
        val rarityAccent = rarityAccentColor(reward.rarity)
        val isMystery = reward.rarity.isMysteryWhenLocked && !alreadyInCollection
        val accent = if (alreadyInCollection) MintSpark else rarityAccent

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = if (isMystery) Color(0xFF101413) else MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(
                width = if (isMystery) 1.25.dp else 1.dp,
                color = if (isMystery) accent.copy(alpha = 0.45f)
                else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
            )
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(accent.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = when {
                                !reward.hasArtworkReady -> Icons.Default.Schedule
                                isMystery -> Icons.Default.HelpOutline
                                else -> Icons.Default.Lock
                            },
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(23.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(100.dp),
                                color = accent.copy(alpha = 0.18f)
                            ) {
                                Text(
                                    text = reward.rarity.labelFr.uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Black,
                                    color = accent,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                            if (reward.hasVideoClip && !isMystery) {
                                Surface(
                                    shape = RoundedCornerShape(100.dp),
                                    color = VoltLime.copy(alpha = 0.14f)
                                ) {
                                    Text(
                                        text = "VIDÉO",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Black,
                                        color = VoltLime,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            reward.seasonWindowFr?.let { window ->
                                Surface(
                                    shape = RoundedCornerShape(100.dp),
                                    color = CoralFlame.copy(alpha = 0.16f)
                                ) {
                                    Text(
                                        text = window,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = CoralFlame,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                        Text(
                            text = if (isMystery) "??? · ${reward.mysteryTitleFr}" else reward.titleFr,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (isMystery) Color.White else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!isMystery) {
                            Text(
                                text = reward.challengeShortFr,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(100.dp),
                        color = accent.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = "${(progress * 100).toInt()}%",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = accent,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }

                Text(
                    text = reward.teaserTauntFr,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isMystery) Color.White.copy(alpha = 0.80f)
                    else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f)
                )

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(RoundedCornerShape(100.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(progress.coerceIn(0.03f, 1f))
                                .height(7.dp)
                                .clip(RoundedCornerShape(100.dp))
                                .background(accent)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = progressLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = accent
                        )
                        if (alreadyInCollection) {
                            Text(
                                text = "Dans ta bibliothèque ✓",
                                style = MaterialTheme.typography.labelSmall,
                                color = MintSpark,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CoachCollectorRankCard(rewards: CoachRewardsState) {
    val rank = rewards.collectorRank
    val total = rewards.totalCount.coerceAtLeast(1)
    val ratio = (rewards.unlockedCount.toFloat() / total.toFloat()).coerceIn(0f, 1f)

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, SolarAmber.copy(alpha = 0.34f))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "RANG COLLECTIONNEUR · NIV. ${rank.tierIndex}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = SolarAmber
                    )
                    Text(
                        text = rank.titleFr,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Black
                    )
                }
                Surface(
                    shape = RoundedCornerShape(100.dp),
                    color = SolarAmber.copy(alpha = 0.16f)
                ) {
                    Text(
                        text = "${rewards.unlockedCount} / ${rewards.totalCount}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Black,
                        color = SolarAmber,
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(100.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(ratio.coerceAtLeast(0.03f))
                        .height(8.dp)
                        .clip(RoundedCornerShape(100.dp))
                        .background(
                            Brush.horizontalGradient(listOf(VoltLime, SolarAmber))
                        )
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    HubMetricPill(
                        label = "Secrètes ${rewards.secretUnlockedCount}/${rewards.secretTotalCount}",
                        accent = SolarAmber
                    )
                    HubMetricPill(
                        label = "Saisons ${rewards.seasonalUnlockedCount}/${rewards.seasonalTotalCount}",
                        accent = CoralFlame
                    )
                }
                rank.nextThreshold?.let { next ->
                    Text(
                        text = "Encore ${next - rewards.unlockedCount} carte(s)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun CollectorAlbumTile(
    status: CoachRewardStatus,
    onOpenMedia: (CoachScene) -> Unit,
    modifier: Modifier = Modifier
) {
    val reward = status.reward
    val scene = CoachScene.forReward(reward) ?: return
    val rarityAccent = rarityAccentColor(reward.rarity)

    Surface(
        onClick = { onOpenMedia(scene) },
        modifier = modifier.aspectRatio(1.12f),
        shape = RoundedCornerShape(22.dp),
        color = Color(0xFF0E1311),
        border = BorderStroke(1.25.dp, rarityAccent.copy(alpha = 0.55f))
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Image(
                painter = painterResource(id = scene.drawableRes),
                contentDescription = reward.titleFr,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
                alignment = Alignment.TopEnd
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to Color(0x55090C0B),
                            0.50f to Color.Transparent,
                            1.0f to Color(0xEE090C0B)
                        )
                    )
            )
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .fillMaxWidth()
                    .padding(8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(100.dp),
                    color = Color(0xCC0A0D0C),
                    border = BorderStroke(1.dp, rarityAccent.copy(alpha = 0.65f))
                ) {
                    Text(
                        text = reward.rarity.labelFr.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Black,
                        color = rarityAccent,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
                if (scene.videoRes != null) {
                    Surface(
                        shape = CircleShape,
                        color = VoltLime
                    ) {
                        Icon(
                            Icons.Default.PlayArrow,
                            contentDescription = "Clip vidéo",
                            tint = OnVoltLime,
                            modifier = Modifier.padding(3.dp).size(13.dp)
                        )
                    }
                }
            }
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = scene.labelFr,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Black,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = reward.badgeFr,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.78f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
