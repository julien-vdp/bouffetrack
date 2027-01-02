package app.bouffetrack.ui.photo

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.ui.res.painterResource
import app.bouffetrack.R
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.bouffetrack.domain.model.MealType
import app.bouffetrack.domain.model.NovaGroup
import app.bouffetrack.domain.util.CoachMood
import app.bouffetrack.ui.components.CoachCinematicBanner
import app.bouffetrack.ui.components.CoachScene
import app.bouffetrack.ui.components.CoachSpeechStrip
import app.bouffetrack.ui.theme.SolarAmber
import app.bouffetrack.ui.components.NovaBadge
import app.bouffetrack.ui.components.NutriScoreBadge
import coil3.compose.AsyncImage
import java.io.File
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhotoAnalysisScreen(
    date: String,
    initialMealType: MealType,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit,
    viewModel: PhotoAnalysisViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val hasApiKey by viewModel.hasApiKey.collectAsStateWithLifecycle()
    var selectedMealType by remember(initialMealType) { mutableStateOf(initialMealType) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

    val takePictureLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success ->
        if (success) {
            pendingCameraUri?.let { viewModel.onPhotoSelected(it) }
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val uri = createTempPhotoUri(context)
            pendingCameraUri = uri
            takePictureLauncher.launch(uri)
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.onPhotoSelected(uri)
        }
    }

    fun launchCamera() {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            val uri = createTempPhotoUri(context)
            pendingCameraUri = uri
            takePictureLauncher.launch(uri)
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Photo IA · ${selectedMealType.labelFr}") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Retour")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (!hasApiKey) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer
                        ),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Clé gratuite Gemini requise",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                            Text(
                                text = "Ajoute ta clé API gratuite Google AI Studio dans Réglages pour activer l'analyse photo.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                            TextButton(onClick = onOpenSettings) {
                                Text("Ouvrir les réglages")
                            }
                        }
                    }
                }
            }

            // Meal selector
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    MealType.entries.forEach { meal ->
                        FilterChip(
                            selected = selectedMealType == meal,
                            onClick = { selectedMealType = meal },
                            label = { Text(meal.labelFr.replace("Petit-déjeuner", "Matin")) }
                        )
                    }
                }
            }

            // Capture / Gallery Buttons
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = { launchCamera() },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Prendre photo")
                    }
                    OutlinedButton(
                        onClick = {
                            galleryLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Galerie")
                    }
                }
            }

            // Cinematic Coach Karim hero before a photo is picked
            if (state.selectedPhotoUri == null) {
                item {
                    CoachCinematicBanner(
                        scene = CoachScene.FIRE,
                        eyebrow = "Studio Photo IA · Gemini 3.5",
                        title = "Montre-moi ton assiette",
                        message = "Prends ton plat en photo : j'identifie chaque aliment, j'estime les grammes et je décortique tes macros avant de valider.",
                        height = 196.dp,
                        accentColor = SolarAmber
                    )
                }
            }

            // Image preview + Hint + Analyze CTA
            state.selectedPhotoUri?.let { uri ->
                item {
                    AsyncImage(
                        model = uri,
                        contentDescription = "Photo du repas",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp)
                            .clip(RoundedCornerShape(16.dp)),
                        contentScale = ContentScale.Crop
                    )
                }

                item {
                    OutlinedTextField(
                        value = state.userHint,
                        onValueChange = viewModel::updateHint,
                        label = { Text("Précision utile pour l'IA (optionnel)") },
                        placeholder = { Text("ex: riz complet, 1 c.à.s huile d'olive, sans sucre") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                }

                item {
                    Button(
                        onClick = viewModel::analyzeCurrentPhoto,
                        enabled = !state.isAnalyzing && hasApiKey,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (state.isAnalyzing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Analyse de l'assiette en cours...")
                        } else {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Analyser le plat avec l'IA")
                        }
                    }
                }
            }

            state.error?.let { err ->
                item {
                    Text(
                        text = err,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }

            if (state.items.isNotEmpty()) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = state.dishTitle.ifBlank { "Assiette détectée" },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            if (state.qualitySummary.isNotBlank()) {
                                val hasUltra = state.items.any { it.novaGroup == NovaGroup.GROUP_4 }
                                val mood = if (hasUltra) CoachMood.STRICT else CoachMood.PROUD
                                CoachSpeechStrip(
                                    mood = mood,
                                    title = "Avis de Karim",
                                    message = state.qualitySummary
                                )
                            }
                            val totalKcal = state.items.sumOf { it.caloriesKcal }.roundToInt()
                            val totalProt = state.items.sumOf { it.proteinGrams }.roundToInt()
                            val totalCarbs = state.items.sumOf { it.carbsGrams }.roundToInt()
                            val totalFat = state.items.sumOf { it.fatGrams }.roundToInt()
                            Text(
                                text = "Total estimé : $totalKcal kcal · P ${totalProt}g · G ${totalCarbs}g · L ${totalFat}g",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }

                items(state.items, key = { it.id }) { item ->
                    AiItemEditableCard(
                        item = item,
                        onGramsChanged = { newGrams -> viewModel.updateItemGrams(item.id, newGrams) },
                        onDelete = { viewModel.removeItem(item.id) }
                    )
                }

                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth()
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
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Sauvegarder comme repas réutilisable",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Garde la photo et tous les aliments dans Historique → Mes repas (1 tap).",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                Switch(
                                    checked = state.saveAsReusableMeal,
                                    onCheckedChange = viewModel::toggleSaveAsReusableMeal
                                )
                            }
                            if (state.saveAsReusableMeal) {
                                OutlinedTextField(
                                    value = state.dishTitle,
                                    onValueChange = viewModel::updateDishTitle,
                                    label = { Text("Nom du plat dans Mes repas") },
                                    placeholder = { Text("ex: Assiette saumon riz brocolis") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }

                item {
                    Button(
                        onClick = {
                            viewModel.saveAllItems(
                                date = date,
                                mealType = selectedMealType,
                                onSaved = onBack
                            )
                        },
                        shape = RoundedCornerShape(100.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (state.saveAsReusableMeal) {
                                "Enregistrer dans ${selectedMealType.labelFr} + Mes repas"
                            } else {
                                "Enregistrer ${state.items.size} aliment(s) dans ${selectedMealType.labelFr}"
                            },
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AiItemEditableCard(
    item: EditableAiItem,
    onGramsChanged: (Double) -> Unit,
    onDelete: () -> Unit
) {
    var gramsText by remember(item.id) { mutableStateOf(item.grams.roundToInt().toString()) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.name,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "${item.caloriesKcal.roundToInt()} kcal · P ${item.proteinGrams.roundToInt()}g · G ${item.carbsGrams.roundToInt()}g · L ${item.fatGrams.roundToInt()}g · Fibres ${item.fiberGrams.roundToInt()}g",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        Icons.Default.DeleteOutline,
                        contentDescription = "Retirer",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = gramsText,
                    onValueChange = { value ->
                        gramsText = value
                        value.replace(",", ".").toDoubleOrNull()?.let { parsed ->
                            if (parsed > 0) onGramsChanged(parsed)
                        }
                    },
                    label = { Text("Poids (g)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.width(120.dp)
                )
                NutriScoreBadge(item.nutriScore)
                NovaBadge(item.novaGroup)
            }
        }
    }
}

private fun createTempPhotoUri(context: Context): Uri {
    val dir = File(context.cacheDir, "meal_photos").apply { mkdirs() }
    val file = File(dir, "meal_${System.currentTimeMillis()}.jpg")
    return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
}
