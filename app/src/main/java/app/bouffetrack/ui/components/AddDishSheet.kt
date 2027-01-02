package app.bouffetrack.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.bouffetrack.domain.model.DishHistoryItem
import app.bouffetrack.domain.model.MealType
import app.bouffetrack.domain.model.SavedMeal
import app.bouffetrack.ui.theme.ElectricCyan
import app.bouffetrack.ui.theme.MintSpark
import app.bouffetrack.ui.theme.VioletPulse
import app.bouffetrack.ui.theme.VoltLime
import coil3.compose.AsyncImage
import java.io.File
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddDishModalSheet(
    initialMealType: MealType,
    recentDishes: List<DishHistoryItem>,
    savedMeals: List<SavedMeal> = emptyList(),
    showerUnlocked: Boolean = false,
    onDismiss: () -> Unit,
    onPickPhotoAi: (MealType) -> Unit,
    onPickVoiceAi: ((MealType) -> Unit)? = null,
    onPickBarcode: (MealType) -> Unit,
    onPickManualOrSearch: (MealType) -> Unit,
    onQuickAddHistoryDish: (DishHistoryItem, MealType) -> Unit,
    onQuickAddSavedMeal: (SavedMeal, MealType) -> Unit = { _, _ -> },
    onOpenFullHistory: () -> Unit
) {
    var selectedMeal by remember(initialMealType) { mutableStateOf(initialMealType) }
    var showAllMealsHistory by remember(selectedMeal) { mutableStateOf(false) }

    // Meal-type-aware filtering: show breakfast items at breakfast, never yesterday's white wine!
    val mealSpecificSavedMeals = remember(savedMeals, selectedMeal) {
        savedMeals.filter { it.defaultMealType == selectedMeal }
    }
    val displayedSavedMeals = if (showAllMealsHistory) {
        savedMeals.sortedByDescending { it.defaultMealType == selectedMeal }
    } else {
        mealSpecificSavedMeals
    }

    val mealSpecificDishes = remember(recentDishes, selectedMeal) {
        recentDishes
            .filter { it.countForMeal(selectedMeal) > 0 }
            .sortedWith(
                compareByDescending<DishHistoryItem> { it.countForMeal(selectedMeal) }
                    .thenByDescending { it.lastTimestampMillis }
            )
    }
    val hasMealSpecificHistory = mealSpecificDishes.isNotEmpty()
    val displayedDishes = if (showAllMealsHistory) {
        recentDishes.take(10)
    } else {
        mealSpecificDishes.take(8)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Cinematic Coach Karim header locked clearly to the selected meal category
            CoachCinematicBanner(
                scene = if (showerUnlocked) CoachScene.SHOWER else CoachScene.STRICT,
                eyebrow = "Catégorie · ${selectedMeal.labelFr}",
                title = "Ajouter · ${selectedMeal.labelFr}",
                message = "Tout ce que tu ajoutes ici ira directement dans ${selectedMeal.labelFr.lowercase()}.",
                height = 118.dp,
                accentColor = VoltLime
            )

            // Meal selector pills (pre-selected to the exact meal the user tapped!)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MealType.entries.forEach { meal ->
                    FilterChip(
                        selected = selectedMeal == meal,
                        onClick = { selectedMeal = meal },
                        shape = RoundedCornerShape(100.dp),
                        label = {
                            Text(
                                text = meal.labelFr.replace("Petit-déjeuner", "Matin"),
                                fontWeight = if (selectedMeal == meal) FontWeight.ExtraBold else FontWeight.Medium
                            )
                        }
                    )
                }
            }

            // Asymmetric Bento Action Grid: Featured Full-Width Photo IA + Scanner & Manuel + Voice IA
            Surface(
                onClick = {
                    val chosen = selectedMeal
                    onDismiss()
                    onPickPhotoAi(chosen)
                },
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.CameraAlt,
                            contentDescription = null,
                            modifier = Modifier.size(23.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Photo IA du plat",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Black
                            )
                            Surface(
                                shape = RoundedCornerShape(100.dp),
                                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.15f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        Icons.Default.AutoAwesome,
                                        contentDescription = null,
                                        modifier = Modifier.size(11.dp)
                                    )
                                    Text(
                                        text = "Sauvegardé",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                        }
                        Text(
                            text = "Analyse l'assiette pour ${selectedMeal.labelFr.lowercase()}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                BentoAddTile(
                    icon = Icons.Default.QrCodeScanner,
                    title = "Scanner",
                    subtitle = "Multi-sources",
                    accent = ElectricCyan,
                    onClick = {
                        val chosen = selectedMeal
                        onDismiss()
                        onPickBarcode(chosen)
                    },
                    modifier = Modifier.weight(1f)
                )
                BentoAddTile(
                    icon = Icons.Default.EditNote,
                    title = "À la main",
                    subtitle = "Ciqual & saisie",
                    accent = MintSpark,
                    onClick = {
                        val chosen = selectedMeal
                        onDismiss()
                        onPickManualOrSearch(chosen)
                    },
                    modifier = Modifier.weight(1f)
                )
            }

            if (onPickVoiceAi != null) {
                BentoAddTile(
                    icon = Icons.Default.Mic,
                    title = "Dicter à la voix (IA)",
                    subtitle = "Ajoute directement dans ${selectedMeal.labelFr.lowercase()}",
                    accent = VioletPulse,
                    onClick = {
                        val chosen = selectedMeal
                        onDismiss()
                        onPickVoiceAi(chosen)
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Meal-specific Saved Whole Meals carousel (1-tap re-log)
            if (displayedSavedMeals.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (mealSpecificSavedMeals.isNotEmpty() && !showAllMealsHistory) {
                            "Mes repas · ${selectedMeal.labelFr}"
                        } else {
                            "Mes repas enregistrés"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold
                    )
                    TextButton(onClick = {
                        onDismiss()
                        onOpenFullHistory()
                    }) {
                        Text("Tout voir", fontWeight = FontWeight.Bold)
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    displayedSavedMeals.take(8).forEach { meal ->
                        Surface(
                            onClick = {
                                onQuickAddSavedMeal(meal, selectedMeal)
                                onDismiss()
                            },
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                            modifier = Modifier.width(196.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                val photoFile = meal.photoPath?.let { File(it) }?.takeIf { it.exists() }
                                if (photoFile != null) {
                                    AsyncImage(
                                        model = photoFile,
                                        contentDescription = meal.name,
                                        modifier = Modifier
                                            .size(46.dp)
                                            .clip(RoundedCornerShape(13.dp)),
                                        contentScale = ContentScale.Crop
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(46.dp)
                                            .clip(RoundedCornerShape(13.dp))
                                            .background(MaterialTheme.colorScheme.primaryContainer),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Default.Bookmark,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = meal.name,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${meal.totalCalories.roundToInt()} kcal · ${meal.items.size} élém.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Meal-specific Recent Dishes (e.g. biscottes at breakfast, NOT yesterday's white wine!)
            if (recentDishes.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (!showAllMealsHistory) {
                            "Tes classiques · ${selectedMeal.labelFr}"
                        } else {
                            "Tous tes plats récents"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold
                    )
                    TextButton(onClick = { showAllMealsHistory = !showAllMealsHistory }) {
                        Text(
                            text = if (showAllMealsHistory) {
                                selectedMeal.labelFr.replace("Petit-déjeuner", "Matin")
                            } else {
                                "Autres repas"
                            },
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                if (displayedDishes.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Aucun ingrédient encore enregistré pour ${selectedMeal.labelFr.lowercase()}. Ajoute ton premier plat ou touche « Autres repas ».",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        displayedDishes.forEachIndexed { idx, dish ->
                            val shape = when {
                                displayedDishes.size == 1 -> RoundedCornerShape(20.dp)
                                idx == 0 -> RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStart = 6.dp, bottomEnd = 6.dp)
                                idx == displayedDishes.lastIndex -> RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp, bottomStart = 20.dp, bottomEnd = 20.dp)
                                else -> RoundedCornerShape(6.dp)
                            }
                            val slotCount = dish.countForMeal(selectedMeal)
                            Surface(
                                shape = shape,
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onQuickAddHistoryDish(dish, selectedMeal)
                                        onDismiss()
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = dish.foodName,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${dish.lastQuantityGrams.roundToInt()}g · P ${dish.lastProteinGrams.roundToInt()}g" +
                                                if (slotCount > 1 && !showAllMealsHistory) " · ×$slotCount" else " · ${dish.source.labelFr}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        text = "${dish.lastCaloriesKcal.roundToInt()} kcal",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primaryContainer),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Default.Add,
                                            contentDescription = "Ajouter",
                                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.size(18.dp)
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
}

@Composable
private fun BentoAddTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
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
