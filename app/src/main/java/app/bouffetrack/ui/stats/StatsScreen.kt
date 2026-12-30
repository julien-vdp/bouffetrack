package app.bouffetrack.ui.stats

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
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
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.bouffetrack.domain.model.DailySummary
import app.bouffetrack.domain.model.NutriScore
import app.bouffetrack.ui.components.NutriScoreBadge
import app.bouffetrack.ui.theme.Nova1Color
import app.bouffetrack.ui.theme.Nova3Color
import app.bouffetrack.ui.theme.Nova4Color
import java.time.LocalDate
import kotlin.math.roundToInt

@Composable
fun StatsScreen(
    viewModel: StatsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val exportMessage by viewModel.exportMessage.collectAsStateWithLifecycle()
    var pendingExportDays by remember { mutableStateOf<Int?>(null) }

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
            Text(
                text = "Bilan & Qualité",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = state.selectedDays == 7,
                    onClick = { viewModel.selectPeriod(7) },
                    label = { Text("7 jours") }
                )
                FilterChip(
                    selected = state.selectedDays == 30,
                    onClick = { viewModel.selectPeriod(30) },
                    label = { Text("30 jours") }
                )
            }
        }

        // Calorie bar chart
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Évolution des calories (${state.selectedDays}j)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Moyenne : ${state.avgCalories.roundToInt()} kcal / jour actif (objectif ${state.goals.caloriesKcal} kcal)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    CalorieTrendChart(
                        summaries = state.summaries,
                        goalKcal = state.goals.caloriesKcal,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(150.dp)
                    )
                }
            }
        }

        // Quality & Macros averages
        item {
            val qualityColor = when {
                state.avgQualityScore >= 75 -> Nova1Color
                state.avgQualityScore >= 50 -> Nova3Color
                else -> Nova4Color
            }
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Qualité moyenne & Macros",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Score qualité", style = MaterialTheme.typography.labelMedium)
                            Text(
                                text = "${state.avgQualityScore} / 100",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = qualityColor
                            )
                        }
                        Column {
                            Text("Ultra-transformés (NOVA 4)", style = MaterialTheme.typography.labelMedium)
                            Text(
                                text = "${state.avgUltraProcessedPercent}%",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Text(
                        text = "Moyennes / jour : P ${state.avgProtein.roundToInt()}g · G ${state.avgCarbs.roundToInt()}g · L ${state.avgFat.roundToInt()}g · Fibres ${state.avgFiber.roundToInt()}g",
                        style = MaterialTheme.typography.bodyMedium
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
                                    Text("×$count", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Simple CSV Export Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Export CSV simple",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Exporte ton journal (macros, calories, Nutri-Score, NOVA, source) au format CSV compatible Excel / LibreOffice.",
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
                            modifier = Modifier.weight(1f)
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
                            modifier = Modifier.weight(1f)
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
                            color = MaterialTheme.colorScheme.primary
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
    val overColor = MaterialTheme.colorScheme.error
    val goalLineColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
    val trackColor = MaterialTheme.colorScheme.surfaceVariant

    Canvas(modifier = modifier) {
        if (summaries.isEmpty()) return@Canvas
        val maxVal = maxOf(
            goalKcal.toDouble() * 1.15,
            summaries.maxOfOrNull { it.totalCalories } ?: 1.0,
            500.0
        )
        val count = summaries.size
        val spacing = if (count > 14) 3.dp.toPx() else 8.dp.toPx()
        val barWidth = ((size.width - spacing * (count - 1)) / count).coerceAtLeast(4f)

        summaries.forEachIndexed { idx, summary ->
            val left = idx * (barWidth + spacing)
            val heightRatio = (summary.totalCalories / maxVal).toFloat().coerceIn(0f, 1f)
            val barHeight = size.height * heightRatio

            // Background slot
            drawRoundRect(
                color = trackColor,
                topLeft = Offset(left, 0f),
                size = Size(barWidth, size.height),
                cornerRadius = CornerRadius(6f, 6f)
            )
            if (barHeight > 0f) {
                drawRoundRect(
                    color = if (summary.totalCalories > goalKcal) overColor else barColor,
                    topLeft = Offset(left, size.height - barHeight),
                    size = Size(barWidth, barHeight),
                    cornerRadius = CornerRadius(6f, 6f)
                )
            }
        }

        // Goal dashed reference line
        val goalY = size.height - (size.height * (goalKcal / maxVal).toFloat().coerceIn(0f, 1f))
        drawLine(
            color = goalLineColor,
            start = Offset(0f, goalY),
            end = Offset(size.width, goalY),
            strokeWidth = 2f,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f))
        )
    }
}
