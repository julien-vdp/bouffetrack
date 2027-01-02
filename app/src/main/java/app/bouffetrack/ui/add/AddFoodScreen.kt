package app.bouffetrack.ui.add

import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.bouffetrack.domain.model.FoodItem
import app.bouffetrack.domain.model.MealType
import app.bouffetrack.domain.model.NovaGroup
import app.bouffetrack.domain.model.NutriScore
import app.bouffetrack.ui.components.NovaBadge
import app.bouffetrack.ui.components.NutriScoreBadge
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddFoodScreen(
    date: String,
    initialMealType: MealType,
    onBack: () -> Unit,
    viewModel: AddFoodViewModel = hiltViewModel()
) {
    val query by viewModel.query.collectAsStateWithLifecycle()
    val localResults by viewModel.localResults.collectAsStateWithLifecycle()
    val dishHistory by viewModel.dishHistory.collectAsStateWithLifecycle()
    val onlineState by viewModel.onlineState.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableIntStateOf(0) }
    var selectedMealType by remember(initialMealType) { mutableStateOf(initialMealType) }
    var pickedFood by remember { mutableStateOf<FoodItem?>(null) }

    val mealSpecificHistory = remember(dishHistory, selectedMealType) {
        dishHistory
            .filter { it.countForMeal(selectedMealType) > 0 }
            .sortedWith(
                compareByDescending<app.bouffetrack.domain.model.DishHistoryItem> { it.countForMeal(selectedMealType) }
                    .thenByDescending { it.lastTimestampMillis }
            )
            .take(6)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Ajouter · ${selectedMealType.labelFr}") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Retour")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // Meal type selector
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                MealType.entries.forEach { meal ->
                    FilterChip(
                        selected = selectedMealType == meal,
                        onClick = { selectedMealType = meal },
                        label = { Text(meal.labelFr.replace("Petit-déjeuner", "Matin"), maxLines = 1) }
                    )
                }
            }

            TabRow(selectedTabIndex = selectedTab) {
                Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Ciqual / Local") })
                Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("En ligne") })
                Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("Manuel") })
            }

            when (selectedTab) {
                0 -> {
                    OutlinedTextField(
                        value = query,
                        onValueChange = viewModel::updateQuery,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        placeholder = { Text("Rechercher (ex: poulet, pomme, riz...)") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        singleLine = true
                    )
                    LazyColumn(
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (query.isBlank() && mealSpecificHistory.isNotEmpty()) {
                            item {
                                Text(
                                    text = "Tes habitudes · ${selectedMealType.labelFr}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(top = 4.dp, bottom = 2.dp)
                                )
                            }
                            items(mealSpecificHistory, key = { "hist_${it.foodName}_${it.brand}" }) { dish ->
                                Surface(
                                    onClick = {
                                        viewModel.quickLogHistoryDish(
                                            dish = dish,
                                            date = date,
                                            mealType = selectedMealType,
                                            onSaved = onBack
                                        )
                                    },
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = dish.foodName,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = "${dish.lastQuantityGrams.roundToInt()}g · ${dish.lastCaloriesKcal.roundToInt()} kcal · ×${dish.countForMeal(selectedMealType)} en ${selectedMealType.labelFr.lowercase()}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Icon(
                                            Icons.Default.Add,
                                            contentDescription = "Ajouter en 1 tap",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                            item {
                                Text(
                                    text = "Catalogue Ciqual & favoris",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(top = 8.dp, bottom = 2.dp)
                                )
                            }
                        }

                        items(localResults, key = { it.id }) { food ->
                            FoodResultCard(
                                food = food,
                                onClick = { pickedFood = food },
                                onToggleFavorite = { viewModel.toggleFavorite(food) }
                            )
                        }
                    }
                }

                1 -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = query,
                            onValueChange = viewModel::updateQuery,
                            modifier = Modifier.weight(1f),
                            placeholder = { Text("Produit Open Food Facts...") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(onSearch = { viewModel.searchOpenFoodFacts() })
                        )
                        Button(onClick = viewModel::searchOpenFoodFacts) {
                            Text("Chercher")
                        }
                    }
                    when {
                        onlineState.isLoading -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(32.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                CircularProgressIndicator()
                                Spacer(Modifier.height(8.dp))
                                Text("Recherche sur Open Food Facts...")
                            }
                        }

                        onlineState.error != null -> {
                            Text(
                                text = onlineState.error ?: "",
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.padding(16.dp)
                            )
                        }

                        else -> {
                            LazyColumn(
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(onlineState.results) { food ->
                                    FoodResultCard(
                                        food = food,
                                        onClick = { pickedFood = food },
                                        onToggleFavorite = null
                                    )
                                }
                            }
                        }
                    }
                }

                2 -> {
                    ManualFoodForm(
                        onSubmit = { name, brand, qty, kcal, prot, carbs, fat, fiber, nutri, nova, saveLib ->
                            viewModel.saveAndLogManualFood(
                                name = name,
                                brand = brand,
                                quantityGrams = qty,
                                caloriesPer100g = kcal,
                                proteinPer100g = prot,
                                carbsPer100g = carbs,
                                fatPer100g = fat,
                                fiberPer100g = fiber,
                                nutriScore = nutri,
                                novaGroup = nova,
                                date = date,
                                mealType = selectedMealType,
                                saveToLibrary = saveLib,
                                onSaved = onBack
                            )
                        }
                    )
                }
            }
        }
    }

    pickedFood?.let { food ->
        QuantityPickerDialog(
            food = food,
            mealType = selectedMealType,
            onDismiss = { pickedFood = null },
            onConfirm = { grams ->
                viewModel.logFood(
                    food = food,
                    date = date,
                    mealType = selectedMealType,
                    quantityGrams = grams,
                    onSaved = {
                        pickedFood = null
                        onBack()
                    }
                )
            }
        )
    }
}

@Composable
private fun FoodResultCard(
    food: FoodItem,
    onClick: () -> Unit,
    onToggleFavorite: (() -> Unit)?
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = food.name,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium
                )
                if (food.brand.isNotBlank()) {
                    Text(
                        text = food.brand,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = "Pour 100g : ${food.caloriesPer100g.roundToInt()} kcal · P ${food.proteinPer100g.roundToInt()}g · G ${food.carbsPer100g.roundToInt()}g · L ${food.fatPer100g.roundToInt()}g",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    NutriScoreBadge(food.nutriScore)
                    NovaBadge(food.novaGroup)
                }
            }
            if (onToggleFavorite != null) {
                IconButton(onClick = onToggleFavorite) {
                    Icon(
                        imageVector = if (food.isFavorite) Icons.Filled.Star else Icons.Outlined.StarBorder,
                        contentDescription = "Favori",
                        tint = if (food.isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun QuantityPickerDialog(
    food: FoodItem,
    mealType: MealType,
    onDismiss: () -> Unit,
    onConfirm: (Double) -> Unit
) {
    val pkgGrams = food.packageQuantityGrams?.roundToInt()
    val defaultGrams = food.defaultLogGrams().roundToInt()
    var gramsText by remember(food) { mutableStateOf(defaultGrams.toString()) }
    val grams = gramsText.replace(",", ".").toDoubleOrNull() ?: 0.0
    val factor = grams / 100.0

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(food.name) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Repas : ${mealType.labelFr}" + if (food.packageLabel.isNotBlank()) " · Pack ${food.packageLabel}" else "",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                OutlinedTextField(
                    value = gramsText,
                    onValueChange = { gramsText = it },
                    label = { Text("Quantité (g)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    val presets = buildList {
                        if (pkgGrams != null && pkgGrams > 0) add("Pack ${pkgGrams}g" to pkgGrams.toString())
                        listOf("50", "100", "150", "200").forEach { p ->
                            if (p != pkgGrams?.toString()) add("${p}g" to p)
                        }
                    }.take(4)
                    presets.forEach { (label, preset) ->
                        FilterChip(
                            selected = gramsText == preset,
                            onClick = { gramsText = preset },
                            label = { Text(label) }
                        )
                    }
                }
                Text(
                    text = "Total : ${(food.caloriesPer100g * factor).roundToInt()} kcal · P ${(food.proteinPer100g * factor).roundToInt()}g · G ${(food.carbsPer100g * factor).roundToInt()}g · L ${(food.fatPer100g * factor).roundToInt()}g",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { if (grams > 0) onConfirm(grams) },
                enabled = grams > 0
            ) {
                Text("Ajouter")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Annuler") }
        }
    )
}

@Composable
private fun ManualFoodForm(
    onSubmit: (
        name: String,
        brand: String,
        qty: Double,
        kcal: Double,
        prot: Double,
        carbs: Double,
        fat: Double,
        fiber: Double,
        nutri: NutriScore,
        nova: NovaGroup,
        saveToLib: Boolean
    ) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var brand by remember { mutableStateOf("") }
    var qty by remember { mutableStateOf("100") }
    var kcal by remember { mutableStateOf("") }
    var prot by remember { mutableStateOf("0") }
    var carbs by remember { mutableStateOf("0") }
    var fat by remember { mutableStateOf("0") }
    var fiber by remember { mutableStateOf("0") }
    var nutri by remember { mutableStateOf(NutriScore.UNKNOWN) }
    var nova by remember { mutableStateOf(NovaGroup.GROUP_1) }
    var saveToLib by remember { mutableStateOf(true) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text("Nom de l'aliment ou plat *") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
        OutlinedTextField(
            value = brand,
            onValueChange = { brand = it },
            label = { Text("Marque / Maison (optionnel)") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = qty,
                onValueChange = { qty = it },
                label = { Text("Portion (g)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.weight(1f),
                singleLine = true
            )
            OutlinedTextField(
                value = kcal,
                onValueChange = { kcal = it },
                label = { Text("kcal / 100g *") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.weight(1f),
                singleLine = true
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = prot,
                onValueChange = { prot = it },
                label = { Text("Prot / 100g") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.weight(1f),
                singleLine = true
            )
            OutlinedTextField(
                value = carbs,
                onValueChange = { carbs = it },
                label = { Text("Gluc / 100g") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.weight(1f),
                singleLine = true
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = fat,
                onValueChange = { fat = it },
                label = { Text("Lip / 100g") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.weight(1f),
                singleLine = true
            )
            OutlinedTextField(
                value = fiber,
                onValueChange = { fiber = it },
                label = { Text("Fibres / 100g") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.weight(1f),
                singleLine = true
            )
        }

        Text("Nutri-Score", style = MaterialTheme.typography.labelLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(NutriScore.A, NutriScore.B, NutriScore.C, NutriScore.D, NutriScore.E, NutriScore.UNKNOWN).forEach { s ->
                FilterChip(
                    selected = nutri == s,
                    onClick = { nutri = s },
                    label = { Text(s.grade) }
                )
            }
        }

        Text("Degré de transformation (NOVA)", style = MaterialTheme.typography.labelLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(NovaGroup.GROUP_1, NovaGroup.GROUP_2, NovaGroup.GROUP_3, NovaGroup.GROUP_4).forEach { g ->
                FilterChip(
                    selected = nova == g,
                    onClick = { nova = g },
                    label = { Text("NOVA ${g.number}") }
                )
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = saveToLib, onCheckedChange = { saveToLib = it })
            Spacer(Modifier.width(4.dp))
            Text("Enregistrer dans mes aliments locaux")
        }

        Button(
            onClick = {
                onSubmit(
                    name,
                    brand,
                    qty.replace(",", ".").toDoubleOrNull() ?: 100.0,
                    kcal.replace(",", ".").toDoubleOrNull() ?: 0.0,
                    prot.replace(",", ".").toDoubleOrNull() ?: 0.0,
                    carbs.replace(",", ".").toDoubleOrNull() ?: 0.0,
                    fat.replace(",", ".").toDoubleOrNull() ?: 0.0,
                    fiber.replace(",", ".").toDoubleOrNull() ?: 0.0,
                    nutri,
                    nova,
                    saveToLib
                )
            },
            enabled = name.isNotBlank() && kcal.replace(",", ".").toDoubleOrNull() != null,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Enregistrer au journal")
        }
    }
}
