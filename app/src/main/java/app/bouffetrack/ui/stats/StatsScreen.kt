package app.bouffetrack.ui.stats

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.bouffetrack.domain.model.DailySummary
import app.bouffetrack.domain.model.NutriScore
import app.bouffetrack.domain.util.StreakCalculator
import app.bouffetrack.ui.components.CoachSpeechStrip
import app.bouffetrack.ui.components.NutriScoreBadge
import app.bouffetrack.ui.theme.ForestDeep
import app.bouffetrack.ui.theme.ForestMid
import app.bouffetrack.ui.theme.Terracotta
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

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Bilan & Qualité",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = state.selectedDays == 7,
                        onClick = { viewModel.selectPeriod(7) },
                        label = { Text("7j") }
                    )
                    FilterChip(
                        selected = state.selectedDays == 30,
                        onClick = { viewModel.selectPeriod(30) },
                        label = { Text("30j") }
                    )
                }
            }
        }

        // Karim's nutrition-focused verdict on the selected period
        item {
            val (verdictMood, verdictText) = StreakCalculator.periodVerdict(
                avgQuality = state.avgQualityScore,
                avgProtein = state.avgProtein,
                goalProtein = state.goals.proteinGrams,
                avgFiber = state.avgFiber,
                goalFiber = state.goals.fiberGrams,
                activeDaysCount = state.activeDays.size,
                flirtyPersona = state.coachFlirtyMode
            )
            CoachSpeechStrip(
                mood = verdictMood,
                title = if (state.coachFlirtyMode) "Le verdict de Karim (${state.selectedDays}j)" else "Bilan Coach (${state.selectedDays}j)",
                message = verdictText
            )
        }

        // Botanical Gradient Quality Hero Card
        item {
            ElevatedCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                elevation = CardDefaults.elevatedCardElevation(defaultElevation = 3.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.linearGradient(listOf(ForestDeep, ForestMid)))
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Qualité moyenne (${state.selectedDays} jours)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = "Score nutrition",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White.copy(alpha = 0.78f)
                            )
                            Text(
                                text = "${state.avgQualityScore} / 100",
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFFA7F0B5)
                            )
                        }
                        Column {
                            Text(
                                text = "Protéines / jour",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White.copy(alpha = 0.78f)
                            )
                            Text(
                                text = "${state.avgProtein.roundToInt()} g",
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                        }
                    }

                    Text(
                        text = "Moyennes / jour : P ${state.avgProtein.roundToInt()}g · G ${state.avgCarbs.roundToInt()}g · L ${state.avgFat.roundToInt()}g · Fibres ${state.avgFiber.roundToInt()}g",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.88f)
                    )

                    val nutriTotals = NutriScore.entries
                        .filter { it != NutriScore.UNKNOWN }
                        .associateWith { grade ->
                            state.summaries.sumOf { it.nutriScoreCounts[grade] ?: 0 }
                        }
                        .filterValues { it > 0 }

                    if (nutriTotals.isNotEmpty()) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            nutriTotals.forEach { (grade, count) ->
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    NutriScoreBadge(grade)
                                    Text(
                                        text = "×$count",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White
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
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Évolution des calories (${state.selectedDays}j)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Moyenne : ${state.avgCalories.roundToInt()} kcal / jour actif · objectif ${state.goals.caloriesKcal} kcal",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    CalorieTrendChart(
                        summaries = state.summaries,
                        goalKcal = state.goals.caloriesKcal,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(160.dp)
                    )
                }
            }
        }

        // Google Health (Health Connect) period summary card
        state.healthSummary?.let { health ->
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.Favorite, contentDescription = null, tint = Terracotta)
                            Text(
                                text = "Google Health · ${health.days} jours",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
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
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                            Column {
                                Text("Actives / jour", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    text = "${health.avgActiveCaloriesBurned.roundToInt()} kcal",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                            Column {
                                Text("Poids", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    text = health.latestWeightKg?.let { "%.1f kg".format(Locale.FRANCE, it) } ?: "—",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                        health.weightDeltaKg?.let { delta ->
                            val sign = if (delta >= 0) "+" else ""
                            Text(
                                text = "Variation de poids sur ${health.days}j : $sign${"%.1f".format(Locale.FRANCE, delta)} kg",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Simple CSV Export Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Export CSV simple",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Exporte ton journal complet (macros, calories, Nutri-Score, NOVA, source) au format CSV compatible Excel et LibreOffice.",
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
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Default.Download, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text("30 jours")
                        }
                        Button(
                            onClick = {
                                pendingExportDays = null
                                createCsvLauncher.launch("bouffetrack_complet_${LocalDate.now()}.csv")
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Default.Download, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text("Tout exporter")
                        }
                    }
                    exportMessage?.let { msg ->
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CalorieTrendChart(
    summaries: List<DailySummary>,
    goalKcal: Int,
    modifier: Modifier = Modifier
) {
    val barColor = MaterialTheme.colorScheme.primary
    val overColor = Terracotta
    val goalLineColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
    val trackColor = MaterialTheme.colorScheme.surfaceVariant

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

        summaries.forEachIndexed { idx, summary ->
            val left = idx * (barWidth + spacing)
            val heightRatio = (summary.totalCalories / maxVal).toFloat().coerceIn(0f, 1f)
            val barHeight = size.height * heightRatio

            drawRoundRect(
                color = trackColor,
                topLeft = Offset(left, 0f),
                size = Size(barWidth, size.height),
                cornerRadius = CornerRadius(10f, 10f)
            )
            if (barHeight > 0f) {
                drawRoundRect(
                    color = if (summary.totalCalories > goalKcal) overColor else barColor,
                    topLeft = Offset(left, size.height - barHeight),
                    size = Size(barWidth, barHeight),
                    cornerRadius = CornerRadius(10f, 10f)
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
