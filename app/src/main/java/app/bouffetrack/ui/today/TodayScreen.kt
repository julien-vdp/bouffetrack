package app.bouffetrack.ui.today

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Cookie
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DinnerDining
import androidx.compose.material.icons.filled.DirectionsWalk
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.LunchDining
import androidx.compose.material.icons.filled.MonitorWeight
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.health.connect.client.PermissionController
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.bouffetrack.R
import app.bouffetrack.data.health.HealthConnectManager
import app.bouffetrack.data.update.ApkDownloadState
import app.bouffetrack.domain.model.DailyHealthMetrics
import app.bouffetrack.domain.model.GitHubReleaseInfo
import app.bouffetrack.domain.model.HealthConnectStatus
import app.bouffetrack.domain.model.MealEntry
import app.bouffetrack.domain.model.MealType
import app.bouffetrack.domain.util.CoachMood
import app.bouffetrack.ui.components.AddDishModalSheet
import app.bouffetrack.ui.components.CalorieProgressRing
import app.bouffetrack.ui.components.MacroProgressBar
import app.bouffetrack.ui.components.NovaBadge
import app.bouffetrack.ui.components.NutriScoreBadge
import app.bouffetrack.ui.components.coachDrawableForMood
import app.bouffetrack.ui.theme.AmberWarm
import app.bouffetrack.ui.theme.ForestDeep
import app.bouffetrack.ui.theme.ForestMid
import app.bouffetrack.ui.theme.SageGreen
import app.bouffetrack.ui.theme.SlateBlue
import app.bouffetrack.ui.theme.Terracotta
import java.time.LocalDate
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
    viewModel: TodayViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val dateStr = state.selectedDate.toString()
    val isToday = state.selectedDate == LocalDate.now()
    val defaultMeal = defaultMealForCurrentHour()
    var addSheetMeal by remember { mutableStateOf<MealType?>(null) }

    val healthPermissionLauncher = rememberLauncherForActivityResult(
        contract = PermissionController.createRequestPermissionResultContract()
    ) {
        viewModel.refreshHealthMetrics()
    }

    LaunchedEffect(Unit) {
        viewModel.refreshHealthMetrics()
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Brand & Date Header
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_brand_badge),
                                contentDescription = "Bouffetrack",
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(12.dp)),
                                contentScale = ContentScale.Crop
                            )
                            Column {
                                Text(
                                    text = "Bouffetrack",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "Suivi global & qualité",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            tonalElevation = 1.dp
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = viewModel::previousDay,
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(Icons.Default.ChevronLeft, contentDescription = "Jour précédent")
                                }
                                Text(
                                    text = if (isToday) "Aujourd'hui" else state.selectedDate.format(dateHeaderFormatter)
                                        .replaceFirstChar { it.uppercase() },
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 4.dp)
                                )
                                IconButton(
                                    onClick = viewModel::nextDay,
                                    enabled = !isToday,
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(Icons.Default.ChevronRight, contentDescription = "Jour suivant")
                                }
                            }
                        }
                    }
                    if (!isToday) {
                        AssistChip(
                            onClick = viewModel::selectToday,
                            label = { Text("Revenir à aujourd'hui") }
                        )
                    }
                }
            }

            // Automatic in-app update banner when a newer GitHub release is detected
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

            // Botanical Dark-Forest Hero Card (Calories + Quality + Macros)
            item {
                ElevatedCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(28.dp),
                    elevation = CardDefaults.elevatedCardElevation(defaultElevation = 4.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(ForestDeep, ForestMid)
                                )
                            )
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CalorieProgressRing(
                                consumedKcal = state.summary.totalCalories,
                                goalKcal = state.goals.caloriesKcal,
                                size = 118.dp,
                                onDarkSurface = true
                            )
                            Spacer(Modifier.width(16.dp))
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                val remaining = (state.goals.caloriesKcal - state.summary.totalCalories).roundToInt()
                                Text(
                                    text = if (remaining >= 0) "$remaining kcal" else "+${-remaining} kcal",
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White
                                )
                                Text(
                                    text = if (remaining >= 0) "restantes aujourd'hui" else "au-dessus de l'objectif",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White.copy(alpha = 0.8f)
                                )
                                HeroQualityBadges(
                                    qualityScore = state.summary.qualityScore,
                                    totalSugars = state.summary.totalSugars,
                                    totalSalt = state.summary.totalSalt,
                                    hasEntries = state.summary.entries.isNotEmpty()
                                )
                            }
                        }

                        HorizontalDivider(color = Color.White.copy(alpha = 0.16f))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            MacroProgressBar(
                                label = "Protéines",
                                currentGrams = state.summary.totalProtein,
                                goalGrams = state.goals.proteinGrams,
                                color = Color(0xFF9CD4FF),
                                onDarkSurface = true,
                                modifier = Modifier.weight(1f)
                            )
                            MacroProgressBar(
                                label = "Glucides",
                                currentGrams = state.summary.totalCarbs,
                                goalGrams = state.goals.carbsGrams,
                                color = Color(0xFFFFD178),
                                onDarkSurface = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            MacroProgressBar(
                                label = "Lipides",
                                currentGrams = state.summary.totalFat,
                                goalGrams = state.goals.fatGrams,
                                color = Color(0xFFFFA88C),
                                onDarkSurface = true,
                                modifier = Modifier.weight(1f)
                            )
                            MacroProgressBar(
                                label = "Fibres",
                                currentGrams = state.summary.totalFiber,
                                goalGrams = state.goals.fiberGrams,
                                color = Color(0xFFA7F0B5),
                                onDarkSurface = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Coach Karim Gamification & AI Feedback Card
            item {
                CoachKarimCard(
                    coach = state.coach,
                    onAskAi = viewModel::askCoachAiFeedback
                )
            }

            // Google Health (Health Connect) compact activity & weight card
            if (state.healthStatus == HealthConnectStatus.AVAILABLE) {
                item {
                    if (state.healthConnected && state.healthMetrics != null) {
                        HealthConnectDailyCard(
                            metrics = state.healthMetrics!!,
                            consumedCalories = state.summary.totalCalories,
                            onRefresh = viewModel::refreshHealthMetrics
                        )
                    } else if (!state.healthConnected) {
                        HealthConnectConnectBanner(
                            onConnectClick = {
                                healthPermissionLauncher.launch(HealthConnectManager.ALL_PERMISSIONS)
                            }
                        )
                    }
                }
            }

            // 3 Illustrated Quick-Action Cards (Photo IA / Scanner / Saisir)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickAddVisualCard(
                        title = "Photo IA",
                        subtitle = "Analyser le plat",
                        imageRes = R.drawable.img_card_photo_ai,
                        onClick = { onOpenPhotoAi(dateStr, defaultMeal) },
                        modifier = Modifier.weight(1f)
                    )
                    QuickAddVisualCard(
                        title = "Scanner",
                        subtitle = "Code-barres",
                        imageRes = R.drawable.img_card_barcode,
                        onClick = { onOpenScanner(dateStr, defaultMeal) },
                        modifier = Modifier.weight(1f)
                    )
                    QuickAddVisualCard(
                        title = "À la main",
                        subtitle = "Saisie & Ciqual",
                        imageRes = R.drawable.img_card_manual,
                        onClick = { onOpenSearch(dateStr, defaultMeal) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Meal Sections (each '+' opens the unified AddDishModalSheet!)
            items(MealType.entries) { mealType ->
                val mealEntries = state.summary.entries.filter { it.mealType == mealType }
                MealSectionCard(
                    mealType = mealType,
                    entries = mealEntries,
                    onAddClick = { addSheetMeal = mealType },
                    onDuplicate = viewModel::duplicateEntryToToday,
                    onDelete = { viewModel.deleteEntry(it.id) }
                )
            }
        }

        // Prominent Floating CTA to add a dish with all 3 modes + History
        ExtendedFloatingActionButton(
            onClick = { addSheetMeal = defaultMeal },
            icon = { Icon(Icons.Default.Add, contentDescription = null) },
            text = { Text("Ajouter un plat", fontWeight = FontWeight.Bold) },
            containerColor = Terracotta,
            contentColor = Color.White,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
        )
    }

    // Unified Add Dish Sheet (Photo IA / Code-barres / Saisie à la main + Historique 1 tap)
    addSheetMeal?.let { meal ->
        AddDishModalSheet(
            initialMealType = meal,
            recentDishes = state.recentDishes,
            onDismiss = { addSheetMeal = null },
            onPickPhotoAi = { chosenMeal -> onOpenPhotoAi(dateStr, chosenMeal) },
            onPickBarcode = { chosenMeal -> onOpenScanner(dateStr, chosenMeal) },
            onPickManualOrSearch = { chosenMeal -> onOpenSearch(dateStr, chosenMeal) },
            onQuickAddHistoryDish = { dish, chosenMeal ->
                viewModel.quickLogHistoryDish(dish, chosenMeal)
            },
            onOpenFullHistory = onOpenHistoryTab
        )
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
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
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
                        text = "Mise à jour ${release.tagName} dispo",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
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
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Mettre à jour en 1 tap")
                    }
                }

                is ApkDownloadState.Downloading -> {
                    Text(
                        text = "Téléchargement en cours… ${downloadState.progressPercent}%",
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
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Autoriser l'installation interne (1 fois)")
                        }
                    }
                    Button(
                        onClick = onInstallReady,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Installer ${downloadState.tagName} maintenant")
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
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Réessayer")
                    }
                }
            }
        }
    }
}

@Composable
private fun CoachKarimCard(
    coach: CoachUiState,
    onAskAi: () -> Unit
) {
    val message = coach.aiFeedback ?: coach.instantMessage
    val coachTitle = if (coach.flirtyMode) "Coach Karim" else "Coach Nutrition"
    val moodRingColor = when (coach.mood) {
        CoachMood.STRICT -> Terracotta
        CoachMood.FIRE -> AmberWarm
        CoachMood.PROUD -> SageGreen
        CoachMood.DEFAULT -> MaterialTheme.colorScheme.outlineVariant
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box {
                    Image(
                        painter = painterResource(id = coachDrawableForMood(coach.mood)),
                        contentDescription = coachTitle,
                        modifier = Modifier
                            .size(66.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .border(2.dp, moodRingColor, RoundedCornerShape(20.dp)),
                        contentScale = ContentScale.Crop
                    )
                    Surface(
                        color = Terracotta,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.align(Alignment.BottomEnd)
                    ) {
                        Text(
                            text = "🔥${coach.streak.currentStreakDays}j",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = coachTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            color = moodRingColor.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = coach.focusBadge,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (coach.mood == CoachMood.STRICT) Terracotta else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = coach.streak.rankLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }

            // Editorial speech bubble container
            Surface(
                shape = RoundedCornerShape(topStart = 4.dp, topEnd = 16.dp, bottomEnd = 16.dp, bottomStart = 16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp)
                )
            }

            coach.aiError?.let { err ->
                Text(
                    text = err,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (coach.aiFeedback != null) "Analyse nutrition IA" else "${coach.streak.totalLoggedDays} jour(s) suivis",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FilledTonalButton(
                    onClick = onAskAi,
                    enabled = !coach.isLoadingAi,
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    if (coach.isLoadingAi) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(14.dp),
                            strokeWidth = 2.dp
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Karim analyse...", style = MaterialTheme.typography.labelMedium)
                    } else {
                        Icon(
                            Icons.Default.AutoAwesome,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            if (coach.aiFeedback != null) "Nouveau conseil IA" else "Conseil IA de Karim",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HealthConnectConnectBanner(onConnectClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(Terracotta.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.Favorite,
                    contentDescription = null,
                    tint = Terracotta,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Google Health (Health Connect)",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Remonte tes pas, calories actives et poids.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            FilledTonalButton(
                onClick = onConnectClick,
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text("Connecter", style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

@Composable
private fun HealthConnectDailyCard(
    metrics: DailyHealthMetrics,
    consumedCalories: Double,
    onRefresh: () -> Unit
) {
    val activeBurned = metrics.activeCaloriesBurned.roundToInt()
    val netBalance = (consumedCalories - metrics.activeCaloriesBurned).roundToInt()

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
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
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        Icons.Default.Favorite,
                        contentDescription = null,
                        tint = Terracotta,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Google Health · Activité",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
                IconButton(onClick = onRefresh, modifier = Modifier.size(30.dp)) {
                    Icon(
                        Icons.Default.Refresh,
                        contentDescription = "Actualiser Health Connect",
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HealthMetricPill(
                    icon = Icons.Default.DirectionsWalk,
                    label = "Pas",
                    value = "%,d".format(Locale.FRANCE, metrics.steps),
                    tint = SageGreen,
                    modifier = Modifier.weight(1f)
                )
                HealthMetricPill(
                    icon = Icons.Default.LocalFireDepartment,
                    label = "Actives",
                    value = "$activeBurned kcal",
                    tint = Terracotta,
                    modifier = Modifier.weight(1f)
                )
                HealthMetricPill(
                    icon = Icons.Default.MonitorWeight,
                    label = "Poids",
                    value = metrics.latestWeightKg?.let { "%.1f kg".format(Locale.FRANCE, it) } ?: "—",
                    tint = SlateBlue,
                    modifier = Modifier.weight(1f)
                )
            }

            if (activeBurned > 0) {
                Text(
                    text = "Solde net (apports − actives) : $netBalance kcal",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun HealthMetricPill(
    icon: ImageVector,
    label: String,
    value: String,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = tint.copy(alpha = 0.10f)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun HeroQualityBadges(
    qualityScore: Int,
    totalSugars: Double,
    totalSalt: Double,
    hasEntries: Boolean
) {
    if (!hasEntries) {
        Surface(
            color = Color.White.copy(alpha = 0.14f),
            shape = RoundedCornerShape(10.dp)
        ) {
            Text(
                text = "Ajoute un premier repas",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.9f),
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
            )
        }
        return
    }
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Surface(
            color = Color(0xFFA7F0B5).copy(alpha = 0.22f),
            shape = RoundedCornerShape(10.dp)
        ) {
            Text(
                text = "Nutrition $qualityScore/100",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = Color(0xFFDDFCE3),
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
        Surface(
            color = Color.White.copy(alpha = 0.16f),
            shape = RoundedCornerShape(10.dp)
        ) {
            Text(
                text = "Sucres ${totalSugars.roundToInt()}g · Sel ${"%.1f".format(totalSalt)}g",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
    }
}

@Composable
private fun QuickAddVisualCard(
    title: String,
    subtitle: String,
    @DrawableRes imageRes: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Image(
                painter = painterResource(id = imageRes),
                contentDescription = title,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(78.dp),
                contentScale = ContentScale.Crop
            )
            Column(
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun MealSectionCard(
    mealType: MealType,
    entries: List<MealEntry>,
    onAddClick: () -> Unit,
    onDuplicate: (MealEntry) -> Unit,
    onDelete: (MealEntry) -> Unit
) {
    val sectionKcal = entries.sumOf { it.caloriesKcal }.roundToInt()
    val (mealIcon, mealTint) = mealVisual(mealType)

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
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
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(mealTint.copy(alpha = 0.15f)),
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
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "$sectionKcal kcal",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onAddClick)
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

            if (entries.isEmpty()) {
                Text(
                    text = "Appuie sur + pour scanner, photographier ou saisir.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp, start = 52.dp)
                )
            } else {
                entries.forEachIndexed { idx, entry ->
                    if (idx > 0) {
                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 8.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                        )
                    } else {
                        Spacer(Modifier.height(10.dp))
                    }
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
    MealType.BREAKFAST -> Icons.Default.BakeryDining to AmberWarm
    MealType.LUNCH -> Icons.Default.LunchDining to SageGreen
    MealType.DINNER -> Icons.Default.DinnerDining to SlateBlue
    MealType.SNACK -> Icons.Default.Cookie to Terracotta
}

@Composable
private fun MealEntryRow(
    entry: MealEntry,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = entry.foodName,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${entry.quantityGrams.roundToInt()}g · ${entry.caloriesKcal.roundToInt()} kcal · P ${entry.proteinGrams.roundToInt()}g · G ${entry.carbsGrams.roundToInt()}g · L ${entry.fatGrams.roundToInt()}g",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                NutriScoreBadge(entry.nutriScore)
                NovaBadge(entry.novaGroup)
                Surface(
                    shape = RoundedCornerShape(7.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Text(
                        text = entry.source.labelFr,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
        }
        IconButton(onClick = onDuplicate) {
            Icon(
                Icons.Default.ContentCopy,
                contentDescription = "Dupliquer",
                modifier = Modifier.size(18.dp)
            )
        }
        IconButton(onClick = onDelete) {
            Icon(
                Icons.Default.DeleteOutline,
                contentDescription = "Supprimer",
                modifier = Modifier.size(18.dp),
                tint = MaterialTheme.colorScheme.error
            )
        }
    }
}

private fun defaultMealForCurrentHour(): MealType {
    val hour = java.time.LocalTime.now().hour
    return when (hour) {
        in 5..10 -> MealType.BREAKFAST
        in 11..15 -> MealType.LUNCH
        in 18..22 -> MealType.DINNER
        else -> MealType.SNACK
    }
}
