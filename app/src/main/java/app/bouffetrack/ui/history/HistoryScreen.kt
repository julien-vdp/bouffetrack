package app.bouffetrack.ui.history

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.bouffetrack.domain.model.DishHistoryItem
import app.bouffetrack.domain.model.FoodSource
import app.bouffetrack.domain.model.MealType
import app.bouffetrack.ui.components.CoachCinematicBanner
import app.bouffetrack.ui.components.CoachScene
import app.bouffetrack.ui.components.NovaBadge
import app.bouffetrack.ui.components.NutriScoreBadge
import app.bouffetrack.ui.theme.MintSpark
import java.time.LocalTime
import kotlin.math.roundToInt

@Composable
fun HistoryScreen(
    onOpenAddDish: () -> Unit,
    viewModel: HistoryViewModel = hiltViewModel()
) {
    val query by viewModel.query.collectAsStateWithLifecycle()
    val sourceFilter by viewModel.sourceFilter.collectAsStateWithLifecycle()
    val items by viewModel.historyItems.collectAsStateWithLifecycle()
    val feedback by viewModel.feedback.collectAsStateWithLifecycle()
    var pickedDish by remember { mutableStateOf<DishHistoryItem?>(null) }

    val defaultMeal = remember {
        when (LocalTime.now().hour) {
            in 5..10 -> MealType.BREAKFAST
            in 11..15 -> MealType.LUNCH
            in 18..22 -> MealType.DINNER
            else -> MealType.SNACK
        }
    }

    LaunchedEffect(feedback) {
        if (feedback != null) {
            kotlinx.coroutines.delay(2400)
            viewModel.clearFeedback()
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 116.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Cinematic Coach Karim Header Banner
        item {
            CoachCinematicBanner(
                scene = CoachScene.PROUD,
                eyebrow = "Tes classiques · ${items.size} plats",
                title = "Historique express",
                message = "Tes plats Photo IA, codes-barres et Ciqual mémorisés. Re-ajoute tes meilleures sources de protéines et fibres en 1 tap.",
                height = 158.dp,
                accentColor = MintSpark
            )
        }

        feedback?.let { msg ->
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
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp)
                    )
                }
            }
        }

        // Pill Search & Source Filter Chips
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = viewModel::updateQuery,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    placeholder = { Text("Rechercher un plat (ex: saumon, skyr...)") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = sourceFilter == null,
                        onClick = { viewModel.selectSourceFilter(null) },
                        shape = RoundedCornerShape(100.dp),
                        label = { Text("Tous") }
                    )
                    FoodSource.entries.forEach { source ->
                        FilterChip(
                            selected = sourceFilter == source,
                            onClick = {
                                viewModel.selectSourceFilter(if (sourceFilter == source) null else source)
                            },
                            shape = RoundedCornerShape(100.dp),
                            label = { Text(source.labelFr) }
                        )
                    }
                }
            }
        }

        if (items.isEmpty()) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(26.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Aucun plat dans ton historique",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "Chaque repas scanné, photographié ou saisi à la main apparaît automatiquement ici.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(6.dp))
                        Button(
                            onClick = onOpenAddDish,
                            shape = RoundedCornerShape(100.dp)
                        ) {
                            Text("Ajouter mon premier plat", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        } else {
            items(items, key = { "${it.foodName}|${it.brand}" }) { dish ->
                HistoryDishCard(
                    dish = dish,
                    onClick = { pickedDish = dish },
                    onQuickAdd = { viewModel.quickLogDish(dish, defaultMeal) }
                )
            }
        }
    }

    pickedDish?.let { dish ->
        RelogDishDialog(
            dish = dish,
            initialMealType = defaultMeal,
            onDismiss = { pickedDish = null },
            onConfirm = { mealType, grams ->
                viewModel.quickLogDish(dish, mealType, grams)
                pickedDish = null
            }
        )
    }
}

@Composable
private fun HistoryDishCard(
    dish: DishHistoryItem,
    onClick: () -> Unit,
    onQuickAdd: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = dish.foodName,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Surface(
                        shape = RoundedCornerShape(100.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = "×${dish.timesLogged}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
                Text(
                    text = "${dish.lastQuantityGrams.roundToInt()}g · P ${dish.lastProteinGrams.roundToInt()}g · G ${dish.lastCarbsGrams.roundToInt()}g · L ${dish.lastFatGrams.roundToInt()}g",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    NutriScoreBadge(dish.nutriScore)
                    NovaBadge(dish.novaGroup)
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHighest
                    ) {
                        Text(
                            text = dish.source.labelFr,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
            Spacer(Modifier.width(10.dp))
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "${dish.lastCaloriesKcal.roundToInt()} kcal",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Black,
                    color = MaterialTheme.colorScheme.primary
                )
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                        .clickable(onClick = onQuickAdd),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Ajouter en 1 tap",
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun RelogDishDialog(
    dish: DishHistoryItem,
    initialMealType: MealType,
    onDismiss: () -> Unit,
    onConfirm: (MealType, Double) -> Unit
) {
    var selectedMeal by remember { mutableStateOf(initialMealType) }
    var gramsText by remember { mutableStateOf(dish.lastQuantityGrams.roundToInt().toString()) }
    val grams = gramsText.replace(",", ".").toDoubleOrNull() ?: 0.0
    val factor = grams / dish.lastQuantityGrams.coerceAtLeast(1.0)

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        title = { Text(dish.foodName, fontWeight = FontWeight.ExtraBold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MealType.entries.forEach { meal ->
                        FilterChip(
                            selected = selectedMeal == meal,
                            onClick = { selectedMeal = meal },
                            shape = RoundedCornerShape(100.dp),
                            label = { Text(meal.labelFr.replace("Petit-déjeuner", "Matin")) }
                        )
                    }
                }
                OutlinedTextField(
                    value = gramsText,
                    onValueChange = { gramsText = it },
                    label = { Text("Quantité (g)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp)
                )
                Text(
                    text = "${(dish.lastCaloriesKcal * factor).roundToInt()} kcal · P ${(dish.lastProteinGrams * factor).roundToInt()}g · G ${(dish.lastCarbsGrams * factor).roundToInt()}g · L ${(dish.lastFatGrams * factor).roundToInt()}g",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { if (grams > 0) onConfirm(selectedMeal, grams) },
                enabled = grams > 0,
                shape = RoundedCornerShape(100.dp)
            ) {
                Text("Ajouter", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Annuler") }
        }
    )
}
