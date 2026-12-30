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
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.LunchDining
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MonitorHeart
import androidx.compose.material.icons.filled.MonitorWeight
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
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
import app.bouffetrack.ui.components.CompactMacroGauge
import app.bouffetrack.ui.components.HealthLogModalSheet
import app.bouffetrack.ui.components.MealSuggestionsModalSheet
import app.bouffetrack.ui.components.NutriScoreDot
import app.bouffetrack.ui.components.VoiceLogModalSheet
import app.bouffetrack.ui.components.bpCategoryColor
import app.bouffetrack.ui.components.coachSceneForMood
import app.bouffetrack.ui.theme.CoralFlame
import app.bouffetrack.ui.theme.ElectricCyan
import app.bouffetrack.ui.theme.MintSpark
import app.bouffetrack.ui.theme.OnVoltLime
import app.bouffetrack.ui.theme.SolarAmber
import app.bouffetrack.ui.theme.VioletPulse
import app.bouffetrack.ui.theme.VoltLime
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

private val dateHeaderFormatter = DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.FRANCE)

@Composable
fun TodayScreen(
    onOpenSearch: (date: String, mealType: MealType) -> Unit,
    onOpenScanner: (date: String, mealType: MealType) -> Unit,
    onOpenPhotoAi: (date: String, mealType: MealType) -> Unit,
    onOpenHistoryTab: () -> Unit,
    onOpenCoachChat: () -> Unit,
    openHealthLogSignal: Int = 0,
    viewModel: TodayViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val voiceLoading by viewModel.voiceLoading.collectAsStateWithLifecycle()
    val voiceAnalysis by viewModel.voiceAnalysis.collectAsStateWithLifecycle()
    val voiceError by viewModel.voiceError.collectAsStateWithLifecycle()
    val suggestionsLoading by viewModel.suggestionsLoading.collectAsStateWithLifecycle()
    val suggestionsResult by viewModel.suggestionsResult.collectAsStateWithLifecycle()
    val suggestionsError by viewModel.suggestionsError.collectAsStateWithLifecycle()

    val dateStr = state.selectedDate.toString()
    val isToday = state.selectedDate == LocalDate.now()
    val defaultMeal = defaultMealForCurrentHour()
    var addSheetMeal by remember { mutableStateOf<MealType?>(null) }
    var saveTemplateMeal by remember { mutableStateOf<MealType?>(null) }
    var showTrophyGallery by remember { mutableStateOf(false) }
    var showHealthLogSheet by remember { mutableStateOf(false) }
    var showVoiceSheet by remember { mutableStateOf(false) }
    var showSuggestionsSheet by remember { mutableStateOf(false) }
    var pinnedScene by remember { mutableStateOf<CoachScene?>(null) }
    var playingVideoScene by remember { mutableStateOf<CoachScene?>(null) }

    LaunchedEffect(openHealthLogSignal) {
        if (openHealthLogSignal > 0) {
            showHealthLogSheet = true
        }
    }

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

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    0.0f to MaterialTheme.colorScheme.primary.copy(alpha = 0.07f),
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
            // 1. Minimalist Editorial Header (Date + Streak + Day Switcher)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = state.selectedDate.format(dateHeaderFormatter)
                                    .replaceFirstChar { it.uppercase() },
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = if (isToday) "Aujourd'hui" else "Journal",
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
                                        text = "${state.coach.streak.currentStreakDays}",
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

            // Action feedback & Automatic Update Banner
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

            // 2. Flagship Unified Breathing Hero Card (Glowing Calorie Ring + Score/Salt/Health + 4 Compact Macros)
            item {
                val hasEntries = state.summary.entries.isNotEmpty()
                val score = state.summary.qualityScore
                val scoreColor = when {
                    !hasEntries -> MaterialTheme.colorScheme.onSurfaceVariant
                    score >= 75 -> MintSpark
                    score >= 55 -> SolarAmber
                    else -> CoralFlame
                }
                val saltOver = state.summary.totalSalt > 5.0

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(32.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(
                        1.dp,
                        Brush.verticalGradient(
                            listOf(
                                Color.White.copy(alpha = 0.09f),
                                Color.Transparent
                            )
                        )
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            CalorieProgressRing(
                                consumedKcal = state.summary.totalCalories,
                                goalKcal = state.goals.caloriesKcal,
                                size = 148.dp,
                                onDarkSurface = false,
                                showRemainingCenter = true
                            )

                            Spacer(Modifier.width(16.dp))

                            // Clean vertical stat column (Score, Salt OMS < 5g, Google Health)
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                HeroMiniMetric(
                                    label = "Qualité",
                                    value = if (hasEntries) "$score/100" else "—",
                                    accent = scoreColor
                                )
                                HeroMiniMetric(
                                    label = "Sel (repère < 5g)",
                                    value = "${"%.1f".format(Locale.FRANCE, state.summary.totalSalt)} g",
                                    accent = if (saltOver) CoralFlame else MaterialTheme.colorScheme.onSurface
                                )
                                val healthLabel = when {
                                    state.healthConnected && state.healthMetrics != null ->
                                        "%,d pas".format(Locale.FRANCE, state.healthMetrics!!.steps)
                                    state.healthStatus == HealthConnectStatus.AVAILABLE -> "Connecter"
                                    else -> "—"
                                }
                                HeroMiniMetric(
                                    label = "Google Health",
                                    value = healthLabel,
                                    accent = ElectricCyan,
                                    onClick = if (state.healthStatus == HealthConnectStatus.AVAILABLE) {
                                        {
                                            if (state.healthConnected) {
                                                viewModel.refreshHealthMetrics()
                                            } else {
                                                healthPermissionLauncher.launch(HealthConnectManager.ALL_PERMISSIONS)
                                            }
                                        }
                                    } else null
                                )
                            }
                        }

                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                        )

                        // All 4 macros in one sleek horizontal row (zero box clutter!)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CompactMacroGauge(
                                label = "Protéines",
                                currentGrams = state.summary.totalProtein,
                                goalGrams = state.goals.proteinGrams,
                                color = ElectricCyan,
                                modifier = Modifier.weight(1f)
                            )
                            CompactMacroGauge(
                                label = "Glucides",
                                currentGrams = state.summary.totalCarbs,
                                goalGrams = state.goals.carbsGrams,
                                color = SolarAmber,
                                modifier = Modifier.weight(1f)
                            )
                            CompactMacroGauge(
                                label = "Lipides",
                                currentGrams = state.summary.totalFat,
                                goalGrams = state.goals.fatGrams,
                                color = CoralFlame,
                                modifier = Modifier.weight(1f)
                            )
                            CompactMacroGauge(
                                label = "Fibres",
                                currentGrams = state.summary.totalFiber,
                                goalGrams = state.goals.fiberGrams,
                                color = MintSpark,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // 3. Sleek 4-Tile Quick Capture Bar (Photo IA · Voix IA · Scanner · Manuel)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QuickCaptureTile(
                        icon = Icons.Default.CameraAlt,
                        label = "Photo IA",
                        accent = MaterialTheme.colorScheme.primary,
                        highlighted = true,
                        onClick = { onOpenPhotoAi(dateStr, defaultMeal) },
                        modifier = Modifier.weight(1f)
                    )
                    QuickCaptureTile(
                        icon = Icons.Default.Mic,
                        label = "Voix IA",
                        accent = VioletPulse,
                        highlighted = false,
                        onClick = {
                            viewModel.resetVoiceState()
                            showVoiceSheet = true
                        },
                        modifier = Modifier.weight(1f)
                    )
                    QuickCaptureTile(
                        icon = Icons.Default.QrCodeScanner,
                        label = "Scan",
                        accent = ElectricCyan,
                        highlighted = false,
                        onClick = { onOpenScanner(dateStr, defaultMeal) },
                        modifier = Modifier.weight(1f)
                    )
                    QuickCaptureTile(
                        icon = Icons.Default.EditNote,
                        label = "Manuel",
                        accent = MintSpark,
                        highlighted = false,
                        onClick = { onOpenSearch(dateStr, defaultMeal) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // 4. Compact Vital Strip (Poids & Tension) + "Que manger ?" Quick Pill
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CompactVitalCard(
                        latestWeight = state.latestWeightLog,
                        latestBp = state.latestBpLog,
                        healthConnectWeight = state.healthMetrics?.latestWeightKg,
                        onClick = { showHealthLogSheet = true },
                        modifier = Modifier.weight(1.35f)
                    )
                    Surface(
                        onClick = {
                            showSuggestionsSheet = true
                            if (suggestionsResult == null && !suggestionsLoading) {
                                viewModel.generateMealSuggestions(defaultMeal)
                            }
                        },
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.weight(0.95f)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    Icons.Default.Lightbulb,
                                    contentDescription = null,
                                    tint = SolarAmber,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Idée repas",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SolarAmber,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = "Que manger ?",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Black,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // 5. Clean Editorial Coach Karim Card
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

            // 6. Airy Borderless Meal Sections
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
    }

    // Dialog to save a whole meal section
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
                        text = "Enregistre ces ${entries.size} aliment(s) ensemble pour les re-ajouter en 1 tap depuis Plats ou le bouton +.",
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

    // Unified Add Dish Sheet
    addSheetMeal?.let { meal ->
        AddDishModalSheet(
            initialMealType = meal,
            recentDishes = state.recentDishes,
            savedMeals = state.savedMeals,
            showerUnlocked = state.rewards.isUnlocked(CoachRewardId.SHOWER),
            onDismiss = { addSheetMeal = null },
            onPickPhotoAi = { chosenMeal -> onOpenPhotoAi(dateStr, chosenMeal) },
            onPickVoiceAi = {
                viewModel.resetVoiceState()
                showVoiceSheet = true
            },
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

    if (showVoiceSheet) {
        VoiceLogModalSheet(
            initialMealType = defaultMeal,
            isLoading = voiceLoading,
            parsedAnalysis = voiceAnalysis,
            errorMessage = voiceError,
            onDismiss = { showVoiceSheet = false },
            onAnalyzeTranscript = viewModel::parseVoiceMeal,
            onConfirmLog = viewModel::logVoiceItems
        )
    }

    if (showSuggestionsSheet) {
        MealSuggestionsModalSheet(
            initialMealType = defaultMeal,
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
private fun HeroMiniMetric(
    label: String,
    value: String,
    accent: Color,
    onClick: (() -> Unit)? = null
) {
    Column(
        modifier = if (onClick != null) Modifier.clip(RoundedCornerShape(10.dp)).clickable(onClick = onClick) else Modifier,
        verticalArrangement = Arrangement.spacedBy(1.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Black,
            color = accent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun QuickCaptureTile(
    icon: ImageVector,
    label: String,
    accent: Color,
    highlighted: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(68.dp),
        shape = RoundedCornerShape(22.dp),
        color = if (highlighted) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainer
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 6.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (highlighted) MaterialTheme.colorScheme.onPrimaryContainer else accent,
                modifier = Modifier.size(22.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.ExtraBold,
                color = if (highlighted) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun CompactVitalCard(
    latestWeight: HealthLogEntry?,
    latestBp: HealthLogEntry?,
    healthConnectWeight: Double?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val weightKg = latestWeight?.weightKg ?: healthConnectWeight
    val bpColor = latestBp?.let { bpCategoryColor(it.bpCategory) } ?: CoralFlame

    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainer
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    Icons.Default.MonitorHeart,
                    contentDescription = null,
                    tint = bpColor,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = latestBp?.let { "Tension · ${it.bpCategory.labelFr}" } ?: "Poids & Tension",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (latestBp != null) bpColor else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            val summaryText = buildList {
                latestBp?.formattedBp?.let { add(it.replace(" mmHg", "")) }
                weightKg?.let { add("%.1f kg".format(Locale.FRANCE, it)) }
            }.joinToString(" · ").ifBlank { "Saisir mesure" }
            Text(
                text = summaryText,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Black,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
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
            height = 214.dp,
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
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f))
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
                            text = "Discuter",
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
        color = MaterialTheme.colorScheme.primaryContainer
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
                        shape = RoundedCornerShape(100.dp)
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
                            shape = RoundedCornerShape(100.dp)
                        ) {
                            Text("Autoriser l'installation interne (1 fois)")
                        }
                    }
                    Button(
                        onClick = onInstallReady,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(100.dp)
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
                        shape = RoundedCornerShape(100.dp)
                    ) {
                        Text("Réessayer")
                    }
                }
            }
        }
    }
}

/**
 * Clean, airy borderless Meal Section (zero nested box clutter).
 */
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
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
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
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(mealTint.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = mealIcon,
                            contentDescription = null,
                            tint = mealTint,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column {
                        Text(
                            text = mealType.labelFr,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = if (entries.isEmpty()) "Rien de saisi" else "$sectionKcal kcal · ${entries.size} plat(s)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (entries.isNotEmpty()) {
                        Surface(
                            onClick = onSaveAsTemplate,
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Default.BookmarkAdd,
                                    contentDescription = "Sauvegarder ce repas",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                    Surface(
                        onClick = onAddClick,
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Default.Add,
                                contentDescription = "Ajouter à ${mealType.labelFr}",
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
            }

            if (entries.isNotEmpty()) {
                entries.forEachIndexed { idx, entry ->
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (idx == 0) 0.45f else 0.25f)
                    )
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
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                NutriScoreDot(entry.nutriScore)
                Text(
                    text = entry.foodName,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = "${entry.quantityGrams.roundToInt()}g · P ${entry.proteinGrams.roundToInt()}g · G ${entry.carbsGrams.roundToInt()}g · L ${entry.fatGrams.roundToInt()}g",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = "${entry.caloriesKcal.roundToInt()}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Black,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "kcal",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(Modifier.width(4.dp))
        IconButton(onClick = onDuplicate, modifier = Modifier.size(30.dp)) {
            Icon(
                Icons.Default.ContentCopy,
                contentDescription = "Dupliquer",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(15.dp)
            )
        }
        IconButton(onClick = onDelete, modifier = Modifier.size(30.dp)) {
            Icon(
                Icons.Default.DeleteOutline,
                contentDescription = "Supprimer",
                modifier = Modifier.size(16.dp),
                tint = MaterialTheme.colorScheme.error.copy(alpha = 0.85f)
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
