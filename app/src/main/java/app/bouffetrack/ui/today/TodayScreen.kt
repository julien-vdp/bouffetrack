package app.bouffetrack.ui.today

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.BakeryDining
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Cookie
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DinnerDining
import androidx.compose.material.icons.filled.LunchDining
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.bouffetrack.R
import app.bouffetrack.domain.model.MealEntry
import app.bouffetrack.domain.model.MealType
import app.bouffetrack.ui.components.CalorieProgressRing
import app.bouffetrack.ui.components.MacroProgressBar
import app.bouffetrack.ui.components.NovaBadge
import app.bouffetrack.ui.components.NutriScoreBadge
import app.bouffetrack.ui.theme.AmberWarm
import app.bouffetrack.ui.theme.BerryPurple
import app.bouffetrack.ui.theme.Nova1Color
import app.bouffetrack.ui.theme.Nova3Color
import app.bouffetrack.ui.theme.Nova4Color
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
    viewModel: TodayViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val dateStr = state.selectedDate.toString()
    val isToday = state.selectedDate == LocalDate.now()
    val defaultMeal = defaultMealForCurrentHour()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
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
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp)),
                            contentScale = ContentScale.Crop
                        )
                        Text(
                            text = "Bouffetrack",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = viewModel::previousDay) {
                            Icon(Icons.Default.ChevronLeft, contentDescription = "Jour précédent")
                        }
                        Text(
                            text = if (isToday) "Aujourd'hui" else state.selectedDate.format(dateHeaderFormatter)
                                .replaceFirstChar { it.uppercase() },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        IconButton(onClick = viewModel::nextDay, enabled = !isToday) {
                            Icon(Icons.Default.ChevronRight, contentDescription = "Jour suivant")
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

        // Quick Add Action Strip (Photo IA / Scan / Chercher)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilledTonalButton(
                    onClick = { onOpenPhotoAi(dateStr, defaultMeal) },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 12.dp)
                ) {
                    Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Photo IA", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                FilledTonalButton(
                    onClick = { onOpenScanner(dateStr, defaultMeal) },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 12.dp)
                ) {
                    Icon(Icons.Default.QrCodeScanner, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Scanner", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                FilledTonalButton(
                    onClick = { onOpenSearch(dateStr, defaultMeal) },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 12.dp)
                ) {
                    Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Chercher", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }

        // Hero Summary Card (Calories + Quality + Macros)
        item {
            ElevatedCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f),
                                    MaterialTheme.colorScheme.surface
                                )
                            )
                        )
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        CalorieProgressRing(
                            consumedKcal = state.summary.totalCalories,
                            goalKcal = state.goals.caloriesKcal
                        )
                        Spacer(Modifier.width(16.dp))
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val remaining = (state.goals.caloriesKcal - state.summary.totalCalories).roundToInt()
                            Text(
                                text = if (remaining >= 0) "$remaining kcal restantes" else "${-remaining} kcal au-dessus",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            QualityPillRow(
                                qualityScore = state.summary.qualityScore,
                                ultraProcessedPercent = state.summary.ultraProcessedSharePercent,
                                hasEntries = state.summary.entries.isNotEmpty()
                            )
                            Text(
                                text = "Sucres ${state.summary.totalSugars.roundToInt()}g · Sel ${"%.1f".format(state.summary.totalSalt)}g",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        MacroProgressBar(
                            label = "Protéines",
                            currentGrams = state.summary.totalProtein,
                            goalGrams = state.goals.proteinGrams,
                            color = SlateBlue,
                            modifier = Modifier.weight(1f)
                        )
                        MacroProgressBar(
                            label = "Glucides",
                            currentGrams = state.summary.totalCarbs,
                            goalGrams = state.goals.carbsGrams,
                            color = AmberWarm,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        MacroProgressBar(
                            label = "Lipides",
                            currentGrams = state.summary.totalFat,
                            goalGrams = state.goals.fatGrams,
                            color = Terracotta,
                            modifier = Modifier.weight(1f)
                        )
                        MacroProgressBar(
                            label = "Fibres",
                            currentGrams = state.summary.totalFiber,
                            goalGrams = state.goals.fiberGrams,
                            color = SageGreen,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Illustrated welcome banner when day is empty
        if (state.summary.entries.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column {
                        Image(
                            painter = painterResource(id = R.drawable.img_meal_hero),
                            contentDescription = "Illustration assiette équilibrée",
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(145.dp),
                            contentScale = ContentScale.Crop
                        )
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Prêt à enregistrer ton premier repas ?",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Prends ton assiette en photo pour l'analyse IA, scanne un code-barres ou pioche dans la base Ciqual.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Meal Sections
        items(MealType.entries) { mealType ->
            val mealEntries = state.summary.entries.filter { it.mealType == mealType }
            MealSectionCard(
                mealType = mealType,
                entries = mealEntries,
                onAddClick = { onOpenSearch(dateStr, mealType) },
                onDuplicate = viewModel::duplicateEntryToToday,
                onDelete = { viewModel.deleteEntry(it.id) }
            )
        }

        item { Spacer(Modifier.height(24.dp)) }
    }
}

@Composable
private fun QualityPillRow(
    qualityScore: Int,
    ultraProcessedPercent: Int,
    hasEntries: Boolean
) {
    if (!hasEntries) {
        Text(
            text = "Qualité : ajoute un premier aliment",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        return
    }
    val scoreColor = when {
        qualityScore >= 75 -> Nova1Color
        qualityScore >= 50 -> Nova3Color
        else -> Nova4Color
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Surface(
            color = scoreColor.copy(alpha = 0.14f),
            shape = RoundedCornerShape(8.dp)
        ) {
            Text(
                text = "Qualité $qualityScore/100",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = scoreColor,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
        Surface(
            color = BerryPurple.copy(alpha = 0.12f),
            shape = RoundedCornerShape(8.dp)
        ) {
            Text(
                text = "NOVA 4 : $ultraProcessedPercent%",
                style = MaterialTheme.typography.labelMedium,
                color = BerryPurple,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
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
        shape = RoundedCornerShape(18.dp),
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
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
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
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "$sectionKcal kcal",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(onClick = onAddClick) {
                    Icon(Icons.Default.Add, contentDescription = "Ajouter à ${mealType.labelFr}")
                }
            }

            if (entries.isEmpty()) {
                Text(
                    text = "Rien enregistré pour ce repas.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 6.dp, start = 46.dp)
                )
            } else {
                entries.forEachIndexed { idx, entry ->
                    if (idx > 0) {
                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                    } else {
                        Spacer(Modifier.height(8.dp))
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
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                text = entry.foodName,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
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
                    shape = RoundedCornerShape(6.dp),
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
