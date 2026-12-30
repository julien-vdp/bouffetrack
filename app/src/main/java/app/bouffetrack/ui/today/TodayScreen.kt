package app.bouffetrack.ui.today

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BakeryDining
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Cookie
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DinnerDining
import androidx.compose.material.icons.filled.DirectionsWalk
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.LunchDining
import androidx.compose.material.icons.filled.MonitorHeart
import androidx.compose.material.icons.filled.MonitorWeight
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.health.connect.client.PermissionController
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.bouffetrack.data.health.HealthConnectManager
import app.bouffetrack.data.update.ApkDownloadState
import app.bouffetrack.domain.model.DailyHealthMetrics
import app.bouffetrack.domain.model.GitHubReleaseInfo
import app.bouffetrack.domain.model.HealthConnectStatus
import app.bouffetrack.domain.model.HealthLogEntry
import app.bouffetrack.domain.model.MealEntry
import app.bouffetrack.domain.model.MealType
import app.bouffetrack.domain.util.CoachMood
import app.bouffetrack.domain.util.CoachRewardId
import app.bouffetrack.domain.util.CoachRewardsState
import app.bouffetrack.ui.components.AddDishModalSheet
import app.bouffetrack.ui.components.CalorieProgressRing
import app.bouffetrack.ui.components.CoachCinematicBanner
import app.bouffetrack.ui.components.CoachScene
import app.bouffetrack.ui.components.CoachTrophyGallerySheet
import app.bouffetrack.ui.components.CoachVideoRewardDialog
import app.bouffetrack.ui.components.HealthLogModalSheet
import app.bouffetrack.ui.components.MacroProgressBar
import app.bouffetrack.ui.components.NovaBadge
import app.bouffetrack.ui.components.NutriScoreBadge
import app.bouffetrack.ui.components.bpCategoryColor
import app.bouffetrack.ui.components.coachSceneForMood
import app.bouffetrack.ui.theme.CoralFlame
import app.bouffetrack.ui.theme.ElectricCyan
import app.bouffetrack.ui.theme.MintSpark
import app.bouffetrack.ui.theme.OnVoltLime
import app.bouffetrack.ui.theme.SolarAmber
import app.bouffetrack.ui.theme.VoltLime
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

private val dateHeaderFormatter = DateTimeFormatter.ofPattern("EEE d MMM", Locale.FRANCE)

@Composable
fun TodayScreen(
    onOpenSearch: (date: String, mealType: MealType) -> Unit,
    onOpenScanner: (date: String, mealType: MealType) -> Unit,
    onOpenPhotoAi: (date: String, mealType: MealType) -> Unit,
    onOpenHistoryTab: () -> Unit,
    onOpenCoachChat: () -> Unit,
    viewModel: TodayViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val dateStr = state.selectedDate.toString()
    val isToday = state.selectedDate == LocalDate.now()
    val defaultMeal = defaultMealForCurrentHour()
    var addSheetMeal by remember { mutableStateOf<MealType?>(null) }
    var saveTemplateMeal by remember { mutableStateOf<MealType?>(null) }
    var showTrophyGallery by remember { mutableStateOf(false) }
    var showHealthLogSheet by remember { mutableStateOf(false) }
    var pinnedScene by remember { mutableStateOf<CoachScene?>(null) }
    var playingVideoScene by remember { mutableStateOf<CoachScene?>(null) }

    LaunchedEffect(state.actionFeedback) {
        if (state.actionFeedback != null) {
            kotlinx.coroutines.delay(2600)
            viewModel.clearActionFeedback()
        }
    }

    val healthPermissionLauncher = rememberLauncherForActivityResult(
        contract = PermissionController.createRequestPermissionResultContract()
    ) {
        viewModel.refreshHealthMetrics()
    }

    LaunchedEffect(Unit) {
        viewModel.refreshHealthMetrics()
    }

    val unlockedScenes = remember(state.rewards.unlockedIds) {
        CoachScene.unlockedScenes(state.rewards.unlockedIds)
    }

    // Contextual Coach Karim scene: ONLY uses special bonus scenes once unlocked by real goals!
    val autoCoachScene = remember(
        state.coach.mood,
        state.summary.entries.size,
        state.healthMetrics,
        state.rewards.unlockedIds
    ) {
        val hour = LocalTime.now().hour
        val activeBurned = state.healthMetrics?.activeCaloriesBurned ?: 0.0
        val steps = state.healthMetrics?.steps ?: 0L
        val showerUnlocked = state.rewards.isUnlocked(CoachRewardId.SHOWER)
        val footballUnlocked = state.rewards.isUnlocked(CoachRewardId.FOOTBALL)
        val runningUnlocked = state.rewards.isUnlocked(CoachRewardId.RUNNING_SWEAT)
        val gymUnlocked = state.rewards.isUnlocked(CoachRewardId.GYM_SHIRTLESS)
        when {
            runningUnlocked && (activeBurned >= 300.0 || steps >= 8000L) -> CoachScene.RUNNING
            footballUnlocked && (activeBurned >= 250.0 || steps >= 6000L || state.summary.qualityScore >= 80) -> CoachScene.FOOTBALL
            gymUnlocked && state.coach.streak.currentStreakDays >= 5 -> CoachScene.GYM
            showerUnlocked && (hour in 5..11 || state.summary.totalProtein >= state.goals.proteinGrams * 0.85) -> CoachScene.SHOWER
            state.coach.mood == CoachMood.STRICT -> CoachScene.STRICT
            state.coach.mood == CoachMood.FIRE -> CoachScene.FIRE
            state.coach.mood == CoachMood.PROUD -> CoachScene.PROUD
            else -> coachSceneForMood(state.coach.mood)
        }
    }
    val displayedScene = pinnedScene?.takeIf { it in unlockedScenes } ?: autoCoachScene

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 116.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Expressive Android Top Header (Date + Streak Pill + Day Switcher)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "BOUFFETRACK",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Black,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = if (isToday) "Aujourd'hui" else state.selectedDate.format(dateHeaderFormatter)
                                .replaceFirstChar { it.uppercase() },
                            style = MaterialTheme.typography.headlineLarge,
                            fontWeight = FontWeight.Black
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Streak flame badge
                        Surface(
                            shape = RoundedCornerShape(100.dp),
                            color = CoralFlame.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, CoralFlame.copy(alpha = 0.35f))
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
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "${state.coach.streak.currentStreakDays}j",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Black,
                                    color = CoralFlame
                                )
                            }
                        }

                        // Compact day switcher pill
                        Surface(
                            shape = RoundedCornerShape(100.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = viewModel::previousDay,
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        Icons.Default.ChevronLeft,
                                        contentDescription = "Jour précédent",
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                IconButton(
                                    onClick = viewModel::nextDay,
                                    enabled = !isToday,
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        Icons.Default.ChevronRight,
                                        contentDescription = "Jour suivant",
                                        modifier = Modifier.size(20.dp)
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

        // 2. Automatic 1-tap In-App Update Banner & Action Feedback
        state.actionFeedback?.let { msg ->
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
            }
        }

        state.availableUpdate?.let { release ->
            item {
                InAppUpdateBanner(
                    release = release,
                    downloadState = state.updateDownloadState,
                    onStartUpdate = viewModel::startAvailableUpdate,
                    onInstallReady = viewModel::installDownloadedUpdate,
                    onOpenPermission = viewModel::openInstallPermissionSettings,
                    onDismiss = viewModel::dismissUpdateBanner
                )
            }
        }

        // 3. Asymmetric Material 3 Expressive Bento Dashboard (Calories Gauge + Nutrition Score + Google Health)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(216.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Left Large Bento Tile: Expressive Calorie Arc
                Surface(
                    modifier = Modifier
                        .weight(1.18f)
                        .fillMaxHeight(),
                    shape = RoundedCornerShape(28.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(
                        1.dp,
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                    )
                ) {
                    val remaining = (state.goals.caloriesKcal - state.summary.totalCalories).roundToInt()
                    val isOver = remaining < 0
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Énergie",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Surface(
                                shape = RoundedCornerShape(100.dp),
                                color = if (isOver) CoralFlame.copy(alpha = 0.16f) else MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = if (isOver) "+${-remaining}" else "$remaining rest.",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (isOver) CoralFlame else MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }

                        CalorieProgressRing(
                            consumedKcal = state.summary.totalCalories,
                            goalKcal = state.goals.caloriesKcal,
                            size = 128.dp,
                            onDarkSurface = false
                        )

                        Text(
                            text = "Sucres ${state.summary.totalSugars.roundToInt()}g · Sel ${"%.1f".format(state.summary.totalSalt)}g",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Right Stacked Bento Column: Nutrition Score + Google Health
                Column(
                    modifier = Modifier
                        .weight(0.92f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Top Right Tile: Nutrition Score /100
                    val hasEntries = state.summary.entries.isNotEmpty()
                    val score = state.summary.qualityScore
                    val scoreAccent = when {
                        !hasEntries -> MaterialTheme.colorScheme.onSurfaceVariant
                        score >= 75 -> MintSpark
                        score >= 55 -> SolarAmber
                        else -> CoralFlame
                    }
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, scoreAccent.copy(alpha = 0.30f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(13.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Score nutrition",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(verticalAlignment = Alignment.Bottom) {
                                Text(
                                    text = if (hasEntries) "$score" else "—",
                                    style = MaterialTheme.typography.displaySmall,
                                    fontWeight = FontWeight.Black,
                                    color = scoreAccent
                                )
                                if (hasEntries) {
                                    Text(
                                        text = "/100",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(bottom = 5.dp, start = 2.dp)
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(100.dp))
                                    .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                            ) {
                                if (hasEntries) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth((score / 100f).coerceIn(0.05f, 1f))
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(100.dp))
                                            .background(scoreAccent)
                                    )
                                }
                            }
                        }
                    }

                    // Bottom Right Tile: Google Health Activity (or 1-tap connect)
                    HealthBentoTile(
                        status = state.healthStatus,
                        connected = state.healthConnected,
                        metrics = state.healthMetrics,
                        onConnect = {
                            healthPermissionLauncher.launch(HealthConnectManager.ALL_PERMISSIONS)
                        },
                        onRefresh = viewModel::refreshHealthMetrics,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    )
                }
            }
        }

        // 4. Expressive 2x2 Macro Bento Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MacroBentoTile(
                        label = "Protéines",
                        currentGrams = state.summary.totalProtein,
                        goalGrams = state.goals.proteinGrams,
                        color = ElectricCyan,
                        modifier = Modifier.weight(1f)
                    )
                    MacroBentoTile(
                        label = "Glucides",
                        currentGrams = state.summary.totalCarbs,
                        goalGrams = state.goals.carbsGrams,
                        color = SolarAmber,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MacroBentoTile(
                        label = "Lipides",
                        currentGrams = state.summary.totalFat,
                        goalGrams = state.goals.fatGrams,
                        color = CoralFlame,
                        modifier = Modifier.weight(1f)
                    )
                    MacroBentoTile(
                        label = "Fibres",
                        currentGrams = state.summary.totalFiber,
                        goalGrams = state.goals.fiberGrams,
                        color = MintSpark,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // 4b. Daily Weight & Blood Pressure Quick Strip
        item {
            WeightAndBloodPressureStrip(
                latestWeight = state.latestWeightLog,
                latestBp = state.latestBpLog,
                healthConnectWeight = state.healthMetrics?.latestWeightKg,
                onLogClick = { showHealthLogSheet = true }
            )
        }

        // 5. Full-Bleed Cinematic Coach Karim Card (Tap to open Full-Screen Advice & Chat!)
        item {
            CoachKarimCinematicSection(
                coach = state.coach,
                rewards = state.rewards,
                scene = displayedScene,
                onCycleScene = {
                    val currentIndex = unlockedScenes.indexOf(displayedScene).coerceAtLeast(0)
                    pinnedScene = unlockedScenes[(currentIndex + 1) % unlockedScenes.size]
                },
                onOpenTrophies = { showTrophyGallery = true },
                onPlayClip = { playingVideoScene = displayedScene },
                onOpenCoachChat = onOpenCoachChat,
                onAskAi = viewModel::askCoachAiFeedback
            )
        }

        // 6. Compact Express Quick-Add Pill Strip (Photo IA / Scanner / Manuel)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ExpressActionPill(
                    icon = Icons.Default.CameraAlt,
                    label = "Photo IA",
                    accent = MaterialTheme.colorScheme.primary,
                    highlighted = true,
                    onClick = { onOpenPhotoAi(dateStr, defaultMeal) },
                    modifier = Modifier.weight(1.1f)
                )
                ExpressActionPill(
                    icon = Icons.Default.QrCodeScanner,
                    label = "Scanner",
                    accent = ElectricCyan,
                    highlighted = false,
                    onClick = { onOpenScanner(dateStr, defaultMeal) },
                    modifier = Modifier.weight(1f)
                )
                ExpressActionPill(
                    icon = Icons.Default.EditNote,
                    label = "Manuel",
                    accent = MintSpark,
                    highlighted = false,
                    onClick = { onOpenSearch(dateStr, defaultMeal) },
                    modifier = Modifier.weight(0.95f)
                )
            }
        }

        // 7. Meal Sections
        items(MealType.entries) { mealType ->
            val mealEntries = state.summary.entries.filter { it.mealType == mealType }
            MealSectionCard(
                mealType = mealType,
                entries = mealEntries,
                onAddClick = { addSheetMeal = mealType },
                onSaveAsTemplate = { saveTemplateMeal = mealType },
                onDuplicate = viewModel::duplicateEntryToToday,
                onDelete = { viewModel.deleteEntry(it.id) }
            )
        }
    }

    // Dialog to save a whole meal section (e.g. "Mon petit-déjeuner habituel")
    saveTemplateMeal?.let { mealType ->
        val entries = state.summary.entries.filter { it.mealType == mealType }
        var mealName by remember(mealType) { mutableStateOf("Mon ${mealType.labelFr.lowercase()}") }
        AlertDialog(
            onDismissRequest = { saveTemplateMeal = null },
            shape = RoundedCornerShape(28.dp),
            title = { Text("Sauvegarder ce repas", fontWeight = FontWeight.ExtraBold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Enregistre ces ${entries.size} aliment(s) ensemble pour les re-ajouter en 1 tap depuis l'Historique ou le bouton +.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = mealName,
                        onValueChange = { mealName = it },
                        label = { Text("Nom du repas") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.saveMealSectionAsTemplate(mealType, mealName)
                        saveTemplateMeal = null
                    },
                    shape = RoundedCornerShape(100.dp)
                ) {
                    Text("Enregistrer", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { saveTemplateMeal = null }) { Text("Annuler") }
            }
        )
    }

    // Unified Add Dish Sheet (triggered by any meal '+' button)
    addSheetMeal?.let { meal ->
        AddDishModalSheet(
            initialMealType = meal,
            recentDishes = state.recentDishes,
            savedMeals = state.savedMeals,
            showerUnlocked = state.rewards.isUnlocked(CoachRewardId.SHOWER),
            onDismiss = { addSheetMeal = null },
            onPickPhotoAi = { chosenMeal -> onOpenPhotoAi(dateStr, chosenMeal) },
            onPickBarcode = { chosenMeal -> onOpenScanner(dateStr, chosenMeal) },
            onPickManualOrSearch = { chosenMeal -> onOpenSearch(dateStr, chosenMeal) },
            onQuickAddHistoryDish = { dish, chosenMeal ->
                viewModel.quickLogHistoryDish(dish, chosenMeal)
            },
            onQuickAddSavedMeal = { savedMeal, chosenMeal ->
                viewModel.quickLogSavedMeal(savedMeal, chosenMeal)
            },
            onOpenFullHistory = onOpenHistoryTab
        )
    }

    if (showTrophyGallery) {
        CoachTrophyGallerySheet(
            rewardsState = state.rewards,
            onDismiss = { showTrophyGallery = false },
            onSelectUnlockedScene = { chosen -> pinnedScene = chosen },
            onPlaySceneClip = { chosen -> playingVideoScene = chosen }
        )
    }

    playingVideoScene?.let { videoScene ->
        CoachVideoRewardDialog(
            scene = videoScene,
            onDismiss = { playingVideoScene = null },
            onEquipScene = { pinnedScene = videoScene }
        )
    }

    if (showHealthLogSheet) {
        HealthLogModalSheet(
            initialWeightKg = state.latestWeightLog?.weightKg ?: state.healthMetrics?.latestWeightKg,
            initialSystolic = state.latestBpLog?.systolicMmHg,
            initialDiastolic = state.latestBpLog?.diastolicMmHg,
            onDismiss = { showHealthLogSheet = false },
            onSave = viewModel::logHealthMeasures
        )
    }
}

@Composable
private fun WeightAndBloodPressureStrip(
    latestWeight: HealthLogEntry?,
    latestBp: HealthLogEntry?,
    healthConnectWeight: Double?,
    onLogClick: () -> Unit
) {
    val weightKg = latestWeight?.weightKg ?: healthConnectWeight
    Surface(
        onClick = onLogClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    Icons.Default.MonitorWeight,
                    contentDescription = null,
                    tint = ElectricCyan,
                    modifier = Modifier.size(18.dp)
                )
                Column {
                    Text(
                        text = "Poids",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = weightKg?.let { "%.1f kg".format(Locale.FRANCE, it) } ?: "Saisir",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Black
                    )
                }
            }

            Row(
                modifier = Modifier.weight(1.25f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val bpColor = latestBp?.let { bpCategoryColor(it.bpCategory) } ?: CoralFlame
                Icon(
                    Icons.Default.MonitorHeart,
                    contentDescription = null,
                    tint = bpColor,
                    modifier = Modifier.size(18.dp)
                )
                Column {
                    Text(
                        text = latestBp?.let { "Tension · ${it.bpCategory.labelFr}" } ?: "Tension",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (latestBp != null) bpColor else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = latestBp?.formattedBp ?: "Saisir",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Black
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Text(
                    text = "+ Mesure",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }
    }
}

@Composable
private fun MacroBentoTile(
    label: String,
    currentGrams: Double,
    goalGrams: Int,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
    ) {
        Box(modifier = Modifier.padding(horizontal = 13.dp, vertical = 11.dp)) {
            MacroProgressBar(
                label = label,
                currentGrams = currentGrams,
                goalGrams = goalGrams,
                color = color,
                onDarkSurface = false
            )
        }
    }
}

@Composable
private fun HealthBentoTile(
    status: HealthConnectStatus,
    connected: Boolean,
    metrics: DailyHealthMetrics?,
    onConnect: () -> Unit,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.clickable(enabled = status == HealthConnectStatus.AVAILABLE) {
            if (connected) onRefresh() else onConnect()
        },
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.28f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(13.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        Icons.Default.Favorite,
                        contentDescription = null,
                        tint = CoralFlame,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "Santé",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (connected) {
                    Icon(
                        Icons.Default.Refresh,
                        contentDescription = "Actualiser",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }

            if (connected && metrics != null) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            Icons.Default.DirectionsWalk,
                            contentDescription = null,
                            tint = ElectricCyan,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "%,d".format(Locale.FRANCE, metrics.steps),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Black,
                            maxLines = 1
                        )
                    }
                    Text(
                        text = "${metrics.activeCaloriesBurned.roundToInt()} kcal act." +
                            (metrics.latestWeightKg?.let { " · ${"%.1f".format(Locale.FRANCE, it)}kg" } ?: ""),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            } else if (status == HealthConnectStatus.AVAILABLE) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Connecter",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = ElectricCyan
                    )
                    Text(
                        text = "Google Health",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                Text(
                    text = "Non dispo",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun CoachKarimCinematicSection(
    coach: CoachUiState,
    rewards: CoachRewardsState,
    scene: CoachScene,
    onCycleScene: () -> Unit,
    onOpenTrophies: () -> Unit,
    onPlayClip: () -> Unit,
    onOpenCoachChat: () -> Unit,
    onAskAi: () -> Unit
) {
    val message = coach.aiFeedback ?: coach.instantMessage
    val coachTitle = if (coach.flirtyMode) "Coach Karim" else "Coach Nutrition"
    val accent = when (coach.mood) {
        CoachMood.STRICT -> CoralFlame
        CoachMood.FIRE -> SolarAmber
        CoachMood.PROUD -> MintSpark
        CoachMood.DEFAULT -> VoltLime
    }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        CoachCinematicBanner(
            scene = scene,
            eyebrow = "${scene.moodTag} · ${coach.focusBadge}",
            title = coachTitle,
            message = message,
            height = 226.dp,
            accentColor = accent,
            onPlayClipClick = if (scene.videoRes != null) onPlayClip else null,
            modifier = Modifier.clickable(onClick = onOpenCoachChat),
            trailingTopContent = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        onClick = onOpenTrophies,
                        shape = RoundedCornerShape(100.dp),
                        color = Color(0xCC0B0E0D),
                        border = BorderStroke(1.dp, SolarAmber.copy(alpha = 0.55f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                Icons.Default.EmojiEvents,
                                contentDescription = "Scènes bonus",
                                tint = SolarAmber,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "${rewards.unlockedCount}/${rewards.totalCount}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = SolarAmber
                            )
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
            },
            bottomActionContent = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = onAskAi,
                        enabled = !coach.isLoadingAi,
                        color = Color(0xBB0B0E0D),
                        shape = RoundedCornerShape(100.dp),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.24f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            if (coach.isLoadingAi) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(12.dp),
                                    strokeWidth = 2.dp,
                                    color = VoltLime
                                )
                            } else {
                                Icon(
                                    Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    tint = VoltLime,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                            Text(
                                text = "Avis rapide",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }

                    Button(
                        onClick = onOpenCoachChat,
                        shape = RoundedCornerShape(100.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = VoltLime,
                            contentColor = OnVoltLime
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                        modifier = Modifier.height(36.dp)
                    ) {
                        Icon(
                            Icons.Default.ChatBubbleOutline,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = "Discuter · Plein écran",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        )

        coach.aiError?.let { err ->
            Text(
                text = err,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(horizontal = 6.dp)
            )
        }
    }
}

@Composable
private fun ExpressActionPill(
    icon: ImageVector,
    label: String,
    accent: Color,
    highlighted: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(50.dp),
        shape = RoundedCornerShape(18.dp),
        color = if (highlighted) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
        border = BorderStroke(
            1.dp,
            if (highlighted) accent.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (highlighted) MaterialTheme.colorScheme.onPrimaryContainer else accent,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.ExtraBold,
                color = if (highlighted) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun InAppUpdateBanner(
    release: GitHubReleaseInfo,
    downloadState: ApkDownloadState,
    onStartUpdate: () -> Unit,
    onInstallReady: () -> Unit,
    onOpenPermission: () -> Unit,
    onDismiss: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        Icons.Default.SystemUpdate,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = "Mise à jour ${release.tagName} prête",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(26.dp)) {
                    Icon(
                        Icons.Default.Close,
                        contentDescription = "Fermer",
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            when (downloadState) {
                is ApkDownloadState.Idle -> {
                    Button(
                        onClick = onStartUpdate,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("Mettre à jour en 1 tap", fontWeight = FontWeight.Bold)
                    }
                }

                is ApkDownloadState.Downloading -> {
                    Text(
                        text = "Téléchargement… ${downloadState.progressPercent}%",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    LinearProgressIndicator(
                        progress = { downloadState.progressPercent / 100f },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                is ApkDownloadState.ReadyToInstall -> {
                    if (downloadState.needsUnknownSourcesPermission) {
                        OutlinedButton(
                            onClick = onOpenPermission,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text("Autoriser l'installation interne (1 fois)")
                        }
                    }
                    Button(
                        onClick = onInstallReady,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("Installer ${downloadState.tagName} maintenant", fontWeight = FontWeight.Bold)
                    }
                }

                is ApkDownloadState.Error -> {
                    Text(
                        text = downloadState.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                    OutlinedButton(
                        onClick = onStartUpdate,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("Réessayer")
                    }
                }
            }
        }
    }
}

@Composable
private fun MealSectionCard(
    mealType: MealType,
    entries: List<MealEntry>,
    onAddClick: () -> Unit,
    onSaveAsTemplate: () -> Unit,
    onDuplicate: (MealEntry) -> Unit,
    onDelete: (MealEntry) -> Unit
) {
    val sectionKcal = entries.sumOf { it.caloriesKcal }.roundToInt()
    val (mealIcon, mealTint) = mealVisual(mealType)

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(mealTint.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = mealIcon,
                            contentDescription = null,
                            tint = mealTint,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column {
                        Text(
                            text = mealType.labelFr,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = if (entries.isEmpty()) "Aucun plat" else "${entries.size} élément(s) · $sectionKcal kcal",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (entries.isNotEmpty()) {
                        Surface(
                            onClick = onSaveAsTemplate,
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.size(38.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Default.BookmarkAdd,
                                    contentDescription = "Sauvegarder ce repas",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                    Surface(
                        onClick = onAddClick,
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Default.Add,
                                contentDescription = "Ajouter à ${mealType.labelFr}",
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            if (entries.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    entries.forEachIndexed { idx, entry ->
                        val shape = when {
                            entries.size == 1 -> RoundedCornerShape(18.dp)
                            idx == 0 -> RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 6.dp, bottomEnd = 6.dp)
                            idx == entries.lastIndex -> RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp, bottomStart = 18.dp, bottomEnd = 18.dp)
                            else -> RoundedCornerShape(6.dp)
                        }
                        Surface(
                            shape = shape,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            MealEntryRow(
                                entry = entry,
                                onDuplicate = { onDuplicate(entry) },
                                onDelete = { onDelete(entry) }
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun mealVisual(mealType: MealType): Pair<ImageVector, Color> = when (mealType) {
    MealType.BREAKFAST -> Icons.Default.BakeryDining to SolarAmber
    MealType.LUNCH -> Icons.Default.LunchDining to MintSpark
    MealType.DINNER -> Icons.Default.DinnerDining to ElectricCyan
    MealType.SNACK -> Icons.Default.Cookie to CoralFlame
}

@Composable
private fun MealEntryRow(
    entry: MealEntry,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = entry.foodName,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${entry.quantityGrams.roundToInt()}g · P ${entry.proteinGrams.roundToInt()}g · G ${entry.carbsGrams.roundToInt()}g · L ${entry.fatGrams.roundToInt()}g",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                NutriScoreBadge(entry.nutriScore)
                NovaBadge(entry.novaGroup)
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHighest
                ) {
                    Text(
                        text = entry.source.labelFr,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
        }

        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = "${entry.caloriesKcal.roundToInt()}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Black,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "kcal",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(Modifier.width(4.dp))
        IconButton(onClick = onDuplicate, modifier = Modifier.size(32.dp)) {
            Icon(
                Icons.Default.ContentCopy,
                contentDescription = "Dupliquer",
                modifier = Modifier.size(16.dp)
            )
        }
        IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
            Icon(
                Icons.Default.DeleteOutline,
                contentDescription = "Supprimer",
                modifier = Modifier.size(16.dp),
                tint = MaterialTheme.colorScheme.error
            )
        }
    }
}

private fun defaultMealForCurrentHour(): MealType {
    val hour = LocalTime.now().hour
    return when (hour) {
        in 5..10 -> MealType.BREAKFAST
        in 11..15 -> MealType.LUNCH
        in 18..22 -> MealType.DINNER
        else -> MealType.SNACK
    }
}
