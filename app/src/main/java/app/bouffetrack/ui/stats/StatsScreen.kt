package app.bouffetrack.ui.stats

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.MonitorHeart
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.bouffetrack.domain.model.BloodPressureCategory
import app.bouffetrack.domain.model.DailySummary
import app.bouffetrack.domain.model.HealthLogEntry
import app.bouffetrack.domain.model.NutriScore
import app.bouffetrack.domain.util.CoachMood
import app.bouffetrack.domain.util.CoachRewardId
import app.bouffetrack.domain.util.StreakCalculator
import app.bouffetrack.ui.components.CoachCinematicBanner
import app.bouffetrack.ui.components.CoachScene
import app.bouffetrack.ui.components.CoachVideoRewardDialog
import app.bouffetrack.ui.components.HealthLogModalSheet
import app.bouffetrack.ui.components.NutriScoreBadge
import app.bouffetrack.ui.components.bpCategoryColor
import app.bouffetrack.ui.components.coachSceneForMood
import app.bouffetrack.ui.theme.CoralFlame
import app.bouffetrack.ui.theme.ElectricCyan
import app.bouffetrack.ui.theme.MintSpark
import app.bouffetrack.ui.theme.SolarAmber
import app.bouffetrack.ui.theme.VoltLime
import java.time.LocalDate
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun StatsScreen(
    viewModel: StatsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val exportMessage by viewModel.exportMessage.collectAsStateWithLifecycle()
    var pendingExportDays by remember { mutableStateOf<Int?>(null) }
    var showHealthLogSheet by remember { mutableStateOf(false) }
    var playingVideoScene by remember { mutableStateOf<CoachScene?>(null) }

    LaunchedEffect(Unit) {
        viewModel.refreshHealthSummary()
    }

    val createCsvLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            viewModel.exportCsvToUri(uri, pendingExportDays)
        }
    }

    val createHealthReportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            viewModel.exportHealthReportCsvToUri(uri)
        }
    }

    val (verdictMood, verdictText) = StreakCalculator.periodVerdict(
        avgQuality = state.avgQualityScore,
        avgProtein = state.avgProtein,
        goalProtein = state.goals.proteinGrams,
        avgFiber = state.avgFiber,
        goalFiber = state.goals.fiberGrams,
        activeDaysCount = state.activeDays.size,
        flirtyPersona = state.coachFlirtyMode
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 116.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header + 7j / 30j pill switcher
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "PERFORMANCE & QUALITÉ",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Black,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Bilan",
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Black
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = state.selectedDays == 7,
                        onClick = { viewModel.selectPeriod(7) },
                        shape = RoundedCornerShape(100.dp),
                        label = { Text("7j", fontWeight = FontWeight.Bold) }
                    )
                    FilterChip(
                        selected = state.selectedDays == 30,
                        onClick = { viewModel.selectPeriod(30) },
                        shape = RoundedCornerShape(100.dp),
                        label = { Text("30j", fontWeight = FontWeight.Bold) }
                    )
                    FilterChip(
                        selected = state.selectedDays == 90,
                        onClick = { viewModel.selectPeriod(90) },
                        shape = RoundedCornerShape(100.dp),
                        label = { Text("90j", fontWeight = FontWeight.Bold) }
                    )
                }
            }
        }

        // Cinematic Coach Karim Banner: Sweaty Football/Running scene once unlocked, with clean 16:9 Clip trigger!
        item {
            val runningUnlocked = CoachRewardId.RUNNING_SWEAT.storageKey in state.unlockedCoachScenes
            val footballUnlocked = CoachRewardId.FOOTBALL.storageKey in state.unlockedCoachScenes
            val statsScene = when {
                runningUnlocked -> CoachScene.RUNNING
                footballUnlocked -> CoachScene.FOOTBALL
                else -> coachSceneForMood(verdictMood)
            }
            val accent = when (verdictMood) {
                CoachMood.STRICT -> CoralFlame
                CoachMood.PROUD -> MintSpark
                CoachMood.FIRE -> SolarAmber
                CoachMood.DEFAULT -> VoltLime
            }
            CoachCinematicBanner(
                scene = statsScene,
                eyebrow = when {
                    runningUnlocked -> "Débrief footing · ${state.selectedDays}j"
                    footballUnlocked -> "Débrief après-match · ${state.selectedDays}j"
                    else -> "Bilan ${state.selectedDays}j · 🔒 Foot à 6 000 pas ou Score 80+"
                },
                title = if (state.coachFlirtyMode) "Le bilan de Karim" else "Bilan nutrition (${state.selectedDays}j)",
                message = verdictText,
                height = 196.dp,
                accentColor = accent,
                onPlayClipClick = if (statsScene.videoRes != null) {
                    { playingVideoScene = statsScene }
                } else null
            )
        }

        // Asymmetric Bento KPI Grid: Score Nutrition (Left) + Protéines & Fibres (Right)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(178.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Big Left Score Tile
                Surface(
                    modifier = Modifier
                        .weight(1.15f)
                        .fillMaxHeight(),
                    shape = RoundedCornerShape(26.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Score nutrition",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                text = "${state.avgQualityScore}",
                                style = MaterialTheme.typography.displayMedium,
                                fontWeight = FontWeight.Black,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "/100",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(bottom = 6.dp, start = 3.dp)
                            )
                        }
                        Text(
                            text = "Moy. ${state.avgCalories.roundToInt()} kcal · G ${state.avgCarbs.roundToInt()}g · L ${state.avgFat.roundToInt()}g",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Right Stacked Macro Tiles
                Column(
                    modifier = Modifier
                        .weight(0.95f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.30f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(13.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Protéines / jour",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${state.avgProtein.roundToInt()} g",
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Black,
                                color = ElectricCyan
                            )
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MintSpark.copy(alpha = 0.30f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(13.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Fibres / jour",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${state.avgFiber.roundToInt()} g",
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Black,
                                color = MintSpark
                            )
                        }
                    }
                }
            }
        }

        // Nutri-Score distribution pills if available
        val nutriTotals = NutriScore.entries
            .filter { it != NutriScore.UNKNOWN }
            .associateWith { grade ->
                state.summaries.sumOf { it.nutriScoreCounts[grade] ?: 0 }
            }
            .filterValues { it > 0 }

        if (nutriTotals.isNotEmpty()) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Répartition Nutri-Score (${state.selectedDays}j)",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            nutriTotals.forEach { (grade, count) ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    NutriScoreBadge(grade)
                                    Text(
                                        text = "×$count",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Calorie bar chart
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(26.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Évolution calories",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Surface(
                            shape = RoundedCornerShape(100.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh
                        ) {
                            Text(
                                text = "Objectif ${state.goals.caloriesKcal} kcal",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                    }
                    CalorieTrendChart(
                        summaries = state.summaries,
                        goalKcal = state.goals.caloriesKcal,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(168.dp)
                    )
                }
            }
        }

        // Weight & Blood Pressure Tracking Card (7j / 30j)
        item {
            val bpLogs = state.healthLogs.filter { it.hasBloodPressure }
            val weightLogs = state.healthLogs.filter { it.weightKg != null }
            val avgSys = bpLogs.takeIf { it.isNotEmpty() }?.mapNotNull { it.systolicMmHg }?.average()?.roundToInt()
            val avgDia = bpLogs.takeIf { it.isNotEmpty() }?.mapNotNull { it.diastolicMmHg }?.average()?.roundToInt()
            val avgCat = BloodPressureCategory.classify(avgSys, avgDia)

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(26.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.MonitorHeart, contentDescription = null, tint = CoralFlame)
                            Text(
                                text = "Poids & Tension (${state.selectedDays}j)",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        Surface(
                            onClick = { showHealthLogSheet = true },
                            shape = RoundedCornerShape(100.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    Icons.Default.Add,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "Saisir",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Tension moy.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = if (avgSys != null && avgDia != null) "$avgSys/$avgDia" else "—",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Black,
                                color = if (avgSys != null) bpCategoryColor(avgCat) else MaterialTheme.colorScheme.onSurface
                            )
                            if (avgCat != BloodPressureCategory.UNKNOWN) {
                                Text(
                                    text = avgCat.labelFr,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = bpCategoryColor(avgCat),
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        Column {
                            Text("Dernier poids", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = weightLogs.firstOrNull()?.weightKg?.let { "%.1f kg".format(Locale.FRANCE, it) } ?: "—",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Black,
                                color = ElectricCyan
                            )
                        }
                        Column {
                            Text("Mesures", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = "${state.healthLogs.size}",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Black
                            )
                        }
                    }

                    if (bpLogs.size >= 2) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Courbe tension (SYS corail · DIA cyan · zone verte < 130/85)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            BloodPressureTrendChart(
                                logs = bpLogs.reversed(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(132.dp)
                            )
                        }
                    }

                    if (weightLogs.size >= 2) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Courbe poids (${state.selectedDays}j)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            WeightTrendChart(
                                logs = weightLogs.reversed(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(110.dp)
                            )
                        }
                    }

                    if (state.healthLogs.isNotEmpty()) {
                        OutlinedButton(
                            onClick = {
                                createHealthReportLauncher.launch("bouffetrack_tension_poids_${LocalDate.now()}.csv")
                            },
                            shape = RoundedCornerShape(100.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Exporter rapport médecin (CSV)", fontWeight = FontWeight.Bold)
                        }
                    }

                    if (state.healthLogs.isEmpty()) {
                        Text(
                            text = "Aucune mesure sur les ${state.selectedDays} derniers jours. Appuie sur « + Saisir » pour suivre ta tension et ton poids.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            state.healthLogs.take(5).forEach { log ->
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            val parts = buildList {
                                                log.weightKg?.let { add("%.1f kg".format(Locale.FRANCE, it)) }
                                                log.formattedBp?.let { add(it) }
                                                log.pulseBpm?.let { add("$it bpm") }
                                            }.joinToString(" · ")
                                            Text(
                                                text = parts,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = listOf(log.date, log.notes).filter { it.isNotBlank() }.joinToString(" · "),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        IconButton(
                                            onClick = { viewModel.deleteHealthLog(log.id) },
                                            modifier = Modifier.size(28.dp)
                                        ) {
                                            Icon(
                                                Icons.Default.DeleteOutline,
                                                contentDescription = "Supprimer",
                                                tint = MaterialTheme.colorScheme.error,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Google Health period summary card
        state.healthSummary?.let { health ->
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(26.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, CoralFlame.copy(alpha = 0.28f))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.Favorite, contentDescription = null, tint = CoralFlame)
                            Text(
                                text = "Google Health · ${health.days} jours",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text("Pas / jour", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    text = "%,d".format(Locale.FRANCE, health.avgDailySteps),
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Black,
                                    color = ElectricCyan
                                )
                            }
                            Column {
                                Text("Actives / jour", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    text = "${health.avgActiveCaloriesBurned.roundToInt()} kcal",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Black,
                                    color = CoralFlame
                                )
                            }
                            Column {
                                Text("Poids", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    text = health.latestWeightKg?.let { "%.1f kg".format(Locale.FRANCE, it) } ?: "—",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Black
                                )
                            }
                        }
                        health.weightDeltaKg?.let { delta ->
                            val sign = if (delta >= 0) "+" else ""
                            Text(
                                text = "Variation sur ${health.days}j : $sign${"%.1f".format(Locale.FRANCE, delta)} kg",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Export CSV Card
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(26.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Export CSV simple",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "Exporte ton journal complet (macros, calories, Nutri-Score, NOVA, source) compatible Excel et LibreOffice.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                pendingExportDays = 30
                                createCsvLauncher.launch("bouffetrack_30j_${LocalDate.now()}.csv")
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(100.dp)
                        ) {
                            Icon(Icons.Default.Download, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text("30 jours", fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = {
                                pendingExportDays = null
                                createCsvLauncher.launch("bouffetrack_complet_${LocalDate.now()}.csv")
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(100.dp)
                        ) {
                            Icon(Icons.Default.Download, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text("Tout exporter", fontWeight = FontWeight.Bold)
                        }
                    }
                    exportMessage?.let { msg ->
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }

    if (showHealthLogSheet) {
        val latestWeight = state.healthLogs.firstOrNull { it.weightKg != null }?.weightKg
        val latestBp = state.healthLogs.firstOrNull { it.hasBloodPressure }
        HealthLogModalSheet(
            initialWeightKg = latestWeight,
            initialSystolic = latestBp?.systolicMmHg,
            initialDiastolic = latestBp?.diastolicMmHg,
            onDismiss = { showHealthLogSheet = false },
            onSave = viewModel::logHealthMeasure
        )
    }

    playingVideoScene?.let { videoScene ->
        CoachVideoRewardDialog(
            scene = videoScene,
            onDismiss = { playingVideoScene = null }
        )
    }
}

@Composable
private fun CalorieTrendChart(
    summaries: List<DailySummary>,
    goalKcal: Int,
    modifier: Modifier = Modifier
) {
    val barColor = MaterialTheme.colorScheme.primary
    val overColor = CoralFlame
    val goalLineColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHigh

    Canvas(modifier = modifier) {
        if (summaries.isEmpty()) return@Canvas
        val maxVal = maxOf(
            goalKcal.toDouble() * 1.15,
            summaries.maxOfOrNull { it.totalCalories } ?: 1.0,
            500.0
        )
        val count = summaries.size
        val spacing = if (count > 14) 3.dp.toPx() else 10.dp.toPx()
        val barWidth = ((size.width - spacing * (count - 1)) / count).coerceAtLeast(4f)
        val radius = CornerRadius(barWidth / 2f, barWidth / 2f)

        summaries.forEachIndexed { idx, summary ->
            val left = idx * (barWidth + spacing)
            val heightRatio = (summary.totalCalories / maxVal).toFloat().coerceIn(0f, 1f)
            val barHeight = size.height * heightRatio

            drawRoundRect(
                color = trackColor,
                topLeft = Offset(left, 0f),
                size = Size(barWidth, size.height),
                cornerRadius = radius
            )
            if (barHeight > 0f) {
                drawRoundRect(
                    color = if (summary.totalCalories > goalKcal) overColor else barColor,
                    topLeft = Offset(left, size.height - barHeight),
                    size = Size(barWidth, barHeight),
                    cornerRadius = radius
                )
            }
        }

        val goalY = size.height - (size.height * (goalKcal / maxVal).toFloat().coerceIn(0f, 1f))
        drawLine(
            color = goalLineColor,
            start = Offset(0f, goalY),
            end = Offset(size.width, goalY),
            strokeWidth = 2.5f,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f))
        )
    }
}

@Composable
private fun BloodPressureTrendChart(
    logs: List<HealthLogEntry>,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        if (logs.size < 2) return@Canvas
        val minVal = 55f
        val maxVal = maxOf(165f, (logs.maxOfOrNull { it.systolicMmHg ?: 120 } ?: 120) + 10f)
        fun yFor(v: Float): Float = size.height * (1f - ((v - minVal) / (maxVal - minVal)).coerceIn(0f, 1f))

        // Soft green reference band between 70 and 130 mmHg
        val topGreen = yFor(130f)
        val bottomGreen = yFor(70f)
        drawRect(
            color = MintSpark.copy(alpha = 0.10f),
            topLeft = Offset(0f, topGreen),
            size = Size(size.width, (bottomGreen - topGreen).coerceAtLeast(1f))
        )

        // Dashed 140 mmHg alert reference line
        val alertY = yFor(140f)
        drawLine(
            color = CoralFlame.copy(alpha = 0.55f),
            start = Offset(0f, alertY),
            end = Offset(size.width, alertY),
            strokeWidth = 2f,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))
        )

        val stepX = size.width / (logs.size - 1).coerceAtLeast(1)
        val sysPath = Path()
        val diaPath = Path()

        logs.forEachIndexed { idx, log ->
            val x = idx * stepX
            val ySys = yFor((log.systolicMmHg ?: 120).toFloat())
            val yDia = yFor((log.diastolicMmHg ?: 80).toFloat())
            if (idx == 0) {
                sysPath.moveTo(x, ySys)
                diaPath.moveTo(x, yDia)
            } else {
                sysPath.lineTo(x, ySys)
                diaPath.lineTo(x, yDia)
            }
        }

        drawPath(sysPath, color = CoralFlame, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round))
        drawPath(diaPath, color = ElectricCyan, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round))

        logs.forEachIndexed { idx, log ->
            val x = idx * stepX
            val ySys = yFor((log.systolicMmHg ?: 120).toFloat())
            val yDia = yFor((log.diastolicMmHg ?: 80).toFloat())
            drawCircle(CoralFlame, radius = 4.5.dp.toPx(), center = Offset(x, ySys))
            drawCircle(ElectricCyan, radius = 4.dp.toPx(), center = Offset(x, yDia))
        }
    }
}

@Composable
private fun WeightTrendChart(
    logs: List<HealthLogEntry>,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val weights = logs.mapNotNull { it.weightKg?.toFloat() }
        if (weights.size < 2) return@Canvas
        val minW = (weights.minOrNull() ?: 60f) - 1.5f
        val maxW = (weights.maxOrNull() ?: 80f) + 1.5f
        val range = (maxW - minW).coerceAtLeast(2f)
        val stepX = size.width / (weights.size - 1).coerceAtLeast(1)

        val linePath = Path()
        val fillPath = Path()
        weights.forEachIndexed { idx, w ->
            val x = idx * stepX
            val y = size.height * (1f - ((w - minW) / range).coerceIn(0f, 1f))
            if (idx == 0) {
                linePath.moveTo(x, y)
                fillPath.moveTo(x, size.height)
                fillPath.lineTo(x, y)
            } else {
                linePath.lineTo(x, y)
                fillPath.lineTo(x, y)
            }
            if (idx == weights.lastIndex) {
                fillPath.lineTo(x, size.height)
                fillPath.close()
            }
        }

        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                listOf(ElectricCyan.copy(alpha = 0.25f), ElectricCyan.copy(alpha = 0.0f))
            )
        )
        drawPath(linePath, color = ElectricCyan, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round))

        weights.forEachIndexed { idx, w ->
            val x = idx * stepX
            val y = size.height * (1f - ((w - minW) / range).coerceIn(0f, 1f))
            drawCircle(ElectricCyan, radius = 4.dp.toPx(), center = Offset(x, y))
        }
    }
}
