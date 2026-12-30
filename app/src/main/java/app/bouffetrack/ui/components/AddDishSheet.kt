package app.bouffetrack.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.bouffetrack.R
import app.bouffetrack.domain.model.DishHistoryItem
import app.bouffetrack.domain.model.MealType
import app.bouffetrack.domain.util.CoachMood
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddDishModalSheet(
    initialMealType: MealType,
    recentDishes: List<DishHistoryItem>,
    onDismiss: () -> Unit,
    onPickPhotoAi: (MealType) -> Unit,
    onPickBarcode: (MealType) -> Unit,
    onPickManualOrSearch: (MealType) -> Unit,
    onQuickAddHistoryDish: (DishHistoryItem, MealType) -> Unit,
    onOpenFullHistory: () -> Unit
) {
    var selectedMeal by remember(initialMealType) { mutableStateOf(initialMealType) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Ajouter un plat",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold
            )

            CoachSpeechStrip(
                mood = CoachMood.STRICT,
                title = "Karim te surveille",
                message = "Allez, balance ce que t'as mangé. Photo, code-barres ou à la main — et on ment pas sur les grammes."
            )

            // Meal selector chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                MealType.entries.forEach { meal ->
                    FilterChip(
                        selected = selectedMeal == meal,
                        onClick = { selectedMeal = meal },
                        label = { Text(meal.labelFr.replace("Petit-déjeuner", "Matin")) }
                    )
                }
            }

            // 3 Illustrated Visual Choices: Photo IA / Code-barres / Saisie & Ciqual
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                IllustratedActionTile(
                    title = "Photo IA",
                    subtitle = "Analyser le plat",
                    imageRes = R.drawable.img_card_photo_ai,
                    onClick = {
                        onDismiss()
                        onPickPhotoAi(selectedMeal)
                    },
                    modifier = Modifier.weight(1f)
                )
                IllustratedActionTile(
                    title = "Scanner",
                    subtitle = "Code-barres",
                    imageRes = R.drawable.img_card_barcode,
                    onClick = {
                        onDismiss()
                        onPickBarcode(selectedMeal)
                    },
                    modifier = Modifier.weight(1f)
                )
                IllustratedActionTile(
                    title = "À la main",
                    subtitle = "Saisie & Ciqual",
                    imageRes = R.drawable.img_card_manual,
                    onClick = {
                        onDismiss()
                        onPickManualOrSearch(selectedMeal)
                    },
                    modifier = Modifier.weight(1f)
                )
            }

            // Recent Dish History quick-relog inside the sheet
            if (recentDishes.isNotEmpty()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Tes plats récents (1 tap)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    TextButton(onClick = {
                        onDismiss()
                        onOpenFullHistory()
                    }) {
                        Text("Tout voir")
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    recentDishes.take(4).forEach { dish ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    onQuickAddHistoryDish(dish, selectedMeal)
                                    onDismiss()
                                }
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = dish.foodName,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${dish.lastQuantityGrams.roundToInt()}g · ${dish.lastCaloriesKcal.roundToInt()} kcal · ${dish.source.labelFr}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = {
                                onQuickAddHistoryDish(dish, selectedMeal)
                                onDismiss()
                            }) {
                                Icon(
                                    Icons.Default.AddCircle,
                                    contentDescription = "Re-ajouter",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun IllustratedActionTile(
    title: String,
    subtitle: String,
    @DrawableRes imageRes: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Image(
                painter = painterResource(id = imageRes),
                contentDescription = title,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(82.dp),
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
