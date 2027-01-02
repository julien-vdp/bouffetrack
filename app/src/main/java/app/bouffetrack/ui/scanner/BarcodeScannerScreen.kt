package app.bouffetrack.ui.scanner

import android.Manifest
import android.content.pm.PackageManager
import android.view.ViewGroup
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.WarningAmber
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
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.bouffetrack.domain.model.BarcodeCandidate
import app.bouffetrack.domain.model.BarcodeComparisonResult
import app.bouffetrack.domain.model.MealType
import app.bouffetrack.domain.model.NutriScore
import app.bouffetrack.domain.util.CoachMood
import app.bouffetrack.domain.util.StreakCalculator
import app.bouffetrack.ui.components.CoachSpeechStrip
import app.bouffetrack.ui.components.NovaBadge
import app.bouffetrack.ui.components.NutriScoreBadge
import app.bouffetrack.ui.theme.MintSpark
import app.bouffetrack.ui.theme.SolarAmber
import app.bouffetrack.ui.theme.VoltLime
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import java.util.concurrent.Executors
import kotlin.math.roundToInt

@kotlin.OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BarcodeScannerScreen(
    date: String,
    initialMealType: MealType,
    onBack: () -> Unit,
    onFallbackManual: () -> Unit,
    onFallbackPhotoAi: () -> Unit,
    viewModel: BarcodeScannerViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    var torchEnabled by remember { mutableStateOf(false) }
    var selectedMealType by remember(initialMealType) { mutableStateOf(initialMealType) }
    var cameraRef by remember { mutableStateOf<Camera?>(null) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Scanner · ${selectedMealType.labelFr}") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Retour")
                    }
                },
                actions = {
                    if (hasCameraPermission) {
                        IconButton(onClick = {
                            torchEnabled = !torchEnabled
                            cameraRef?.cameraControl?.enableTorch(torchEnabled)
                        }) {
                            Icon(
                                imageVector = if (torchEnabled) Icons.Default.FlashOn else Icons.Default.FlashOff,
                                contentDescription = "Torche"
                            )
                        }
                    }
                }
            )
        }
    ) { padding ->
        if (!hasCameraPermission) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("L'accès à la caméra est nécessaire pour scanner les codes-barres.")
                Spacer(Modifier.height(12.dp))
                Button(onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) }) {
                    Text("Autoriser la caméra")
                }
            }
            return@Scaffold
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            CameraBarcodePreview(
                onCameraReady = { cameraRef = it },
                onBarcodeScanned = viewModel::onBarcodeDetected
            )

            // Modern Android Pixel/Lens 4-corner Volt Lime viewfinder reticle
            if (uiState is ScannerUiState.Scanning) {
                Canvas(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(width = 276.dp, height = 166.dp)
                ) {
                    val corner = 28.dp.toPx()
                    val stroke = 4.dp.toPx()
                    val w = size.width
                    val h = size.height
                    // Top-left
                    drawLine(VoltLime, Offset(0f, corner), Offset(0f, 0f), stroke, StrokeCap.Round)
                    drawLine(VoltLime, Offset(0f, 0f), Offset(corner, 0f), stroke, StrokeCap.Round)
                    // Top-right
                    drawLine(VoltLime, Offset(w - corner, 0f), Offset(w, 0f), stroke, StrokeCap.Round)
                    drawLine(VoltLime, Offset(w, 0f), Offset(w, corner), stroke, StrokeCap.Round)
                    // Bottom-left
                    drawLine(VoltLime, Offset(0f, h - corner), Offset(0f, h), stroke, StrokeCap.Round)
                    drawLine(VoltLime, Offset(0f, h), Offset(corner, h), stroke, StrokeCap.Round)
                    // Bottom-right
                    drawLine(VoltLime, Offset(w - corner, h), Offset(w, h), stroke, StrokeCap.Round)
                    drawLine(VoltLime, Offset(w, h), Offset(w, h - corner), stroke, StrokeCap.Round)
                }
            }

            // Bottom state card
            Card(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(16.dp),
                shape = RoundedCornerShape(26.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
            ) {
                when (val state = uiState) {
                    is ScannerUiState.Scanning -> {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CoachSpeechStrip(
                                mood = CoachMood.STRICT,
                                title = "Karim inspecte l'étiquette",
                                message = "Vise le code-barres : je croise 4 bases en parallèle pour vérifier les macros et tu choisis la bonne fiche."
                            )
                        }
                    }

                    is ScannerUiState.Loading -> {
                        Row(
                            modifier = Modifier.padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(24.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "Confrontation multi-bases...",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Open Food Facts · Open Products · USDA · UPC (${state.barcode})",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    is ScannerUiState.Found -> {
                        val food = state.food
                        val comparison = state.comparison
                        val defaultGrams = food.defaultLogGrams().roundToInt()
                        var gramsText by remember(state.barcode, state.selectedIndex) {
                            mutableStateOf(defaultGrams.toString())
                        }
                        val grams = gramsText.replace(",", ".").toDoubleOrNull() ?: 0.0
                        val factor = grams / 100.0
                        val pkgGrams = food.packageQuantityGrams?.roundToInt()
                        val srvGrams = food.servingQuantityGrams?.roundToInt()

                        Column(
                            modifier = Modifier
                                .heightIn(max = 560.dp)
                                .verticalScroll(rememberScrollState())
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = food.name,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (food.brand.isNotBlank()) {
                                    Text(
                                        text = food.brand,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (food.packageLabel.isNotBlank()) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer
                                    ) {
                                        Text(
                                            text = "Pack : ${food.packageLabel}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                NutriScoreBadge(food.nutriScore)
                                Surface(
                                    shape = RoundedCornerShape(7.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant
                                ) {
                                    Text(
                                        text = state.selectedCandidate.sourceName,
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                                NovaBadge(food.novaGroup)
                            }

                            // Multi-source confrontation & user choice section
                            BarcodeSourceComparisonSection(
                                comparison = comparison,
                                selectedIndex = state.selectedIndex,
                                onSelectCandidate = viewModel::selectCandidate
                            )

                            val (karimMood, karimReaction) = remember(food) {
                                StreakCalculator.barcodeReaction(food, flirtyPersona = true)
                            }
                            CoachSpeechStrip(
                                mood = karimMood,
                                title = "Verdict de Karim",
                                message = karimReaction
                            )

                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                MealType.entries.forEach { meal ->
                                    FilterChip(
                                        selected = selectedMealType == meal,
                                        onClick = { selectedMealType = meal },
                                        label = { Text(meal.labelFr.replace("Petit-déjeuner", "Matin")) }
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = gramsText,
                                onValueChange = { gramsText = it },
                                label = {
                                    Text(
                                        if (pkgGrams != null) "Quantité (g) — packaging par défaut : ${pkgGrams}g"
                                        else "Quantité consommée (g)"
                                    )
                                },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )

                            // Smart Packaging & Portion Preset Chips
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (pkgGrams != null && pkgGrams > 0) {
                                    FilterChip(
                                        selected = grams.roundToInt() == pkgGrams,
                                        onClick = { gramsText = pkgGrams.toString() },
                                        label = { Text("Paquet (${pkgGrams}g)") }
                                    )
                                    val half = (pkgGrams / 2).coerceAtLeast(1)
                                    if (half != pkgGrams) {
                                        FilterChip(
                                            selected = grams.roundToInt() == half,
                                            onClick = { gramsText = half.toString() },
                                            label = { Text("½ (${half}g)") }
                                        )
                                    }
                                }
                                if (srvGrams != null && srvGrams > 0 && srvGrams != pkgGrams) {
                                    FilterChip(
                                        selected = grams.roundToInt() == srvGrams,
                                        onClick = { gramsText = srvGrams.toString() },
                                        label = { Text("Portion (${srvGrams}g)") }
                                    )
                                }
                                if (pkgGrams != 100) {
                                    FilterChip(
                                        selected = grams.roundToInt() == 100,
                                        onClick = { gramsText = "100" },
                                        label = { Text("100g") }
                                    )
                                }
                            }

                            if (food.caloriesPer100g <= 0.0) {
                                Text(
                                    text = "Produit identifié, mais valeurs nutritionnelles absentes des bases publiques. Prends son étiquette en photo IA !",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = viewModel::resumeScanning,
                                        modifier = Modifier.weight(1f)
                                    ) { Text("Re-scanner") }
                                    Button(
                                        onClick = onFallbackPhotoAi,
                                        modifier = Modifier.weight(1f)
                                    ) { Text("Photo IA étiquette") }
                                }
                            } else {
                                Text(
                                    text = "${(food.caloriesPer100g * factor).roundToInt()} kcal · P ${(food.proteinPer100g * factor).roundToInt()}g · G ${(food.carbsPer100g * factor).roundToInt()}g · L ${(food.fatPer100g * factor).roundToInt()}g · Fibres ${(food.fiberPer100g * factor).roundToInt()}g",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = viewModel::resumeScanning,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Re-scanner")
                                    }
                                    Button(
                                        onClick = {
                                            viewModel.logScannedFood(
                                                food = food,
                                                date = date,
                                                mealType = selectedMealType,
                                                quantityGrams = grams,
                                                onSaved = onBack
                                            )
                                        },
                                        enabled = grams > 0,
                                        modifier = Modifier.weight(1.25f)
                                    ) {
                                        Text("Ajouter · ${selectedMealType.labelFr.replace("Petit-déjeuner", "Matin")}")
                                    }
                                }
                            }
                        }
                    }

                    is ScannerUiState.NotFound -> {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Produit introuvable (${state.barcode})",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Absent d'Open Food Facts, Open Products Facts, USDA et UPCitemdb. Prends son étiquette nutritionnelle ou ton plat en photo IA !",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = onFallbackManual,
                                    modifier = Modifier.weight(1f)
                                ) { Text("Manuel") }
                                Button(
                                    onClick = onFallbackPhotoAi,
                                    modifier = Modifier.weight(1f)
                                ) { Text("Photo IA") }
                            }
                        }
                    }

                    is ScannerUiState.Error -> {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = state.message,
                                color = MaterialTheme.colorScheme.error
                            )
                            Button(onClick = viewModel::resumeScanning) {
                                Text("Réessayer")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BarcodeSourceComparisonSection(
    comparison: BarcodeComparisonResult,
    selectedIndex: Int,
    onSelectCandidate: (Int) -> Unit
) {
    if (!comparison.hasMultipleSources) {
        val single = comparison.candidates.firstOrNull() ?: return
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Verified,
                    contentDescription = null,
                    tint = MintSpark,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "${comparison.consultedSourcesCount} bases interrogées · 1 fiche trouvée (${single.sourceName})",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        return
    }

    val accent = if (comparison.isConsistent) MintSpark else SolarAmber
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = accent.copy(alpha = 0.14f),
            border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = if (comparison.isConsistent) Icons.Default.Verified else Icons.Default.WarningAmber,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier
                        .padding(top = 1.dp)
                        .size(18.dp)
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = if (comparison.isConsistent) {
                            "${comparison.candidates.size} sources concordantes"
                        } else {
                            "Écart entre ${comparison.candidates.size} sources — choisis ta fiche"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = accent
                    )
                    if (comparison.divergenceSummary.isNotBlank()) {
                        Text(
                            text = comparison.divergenceSummary,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        comparison.candidates.forEachIndexed { index, candidate ->
            BarcodeCandidateOptionCard(
                candidate = candidate,
                selected = index == selectedIndex,
                onClick = { onSelectCandidate(index) }
            )
        }
    }
}

@Composable
private fun BarcodeCandidateOptionCard(
    candidate: BarcodeCandidate,
    selected: Boolean,
    onClick: () -> Unit
) {
    val food = candidate.food
    val borderColor = if (selected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
    }
    val containerColor = if (selected) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = containerColor,
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = if (selected) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                contentDescription = null,
                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (selected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        }
                    ) {
                        Text(
                            text = candidate.sourceBadge,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (selected) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                        )
                    }
                    Text(
                        text = candidate.sourceName,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (food.nutriScore != NutriScore.UNKNOWN) {
                        NutriScoreBadge(food.nutriScore)
                    }
                }
                Text(
                    text = buildString {
                        append(food.name)
                        if (food.packageLabel.isNotBlank()) {
                            append(" · ")
                            append(food.packageLabel)
                        }
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (candidate.hasNutrition) {
                        "${food.caloriesPer100g.roundToInt()} kcal/100g · P ${food.proteinPer100g.roundToInt()}g · G ${food.carbsPer100g.roundToInt()}g · L ${food.fatPer100g.roundToInt()}g"
                    } else {
                        "Sans valeurs nutritionnelles"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@OptIn(ExperimentalGetImage::class)
@Composable
private fun CameraBarcodePreview(
    onCameraReady: (Camera) -> Unit,
    onBarcodeScanned: (String) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val executor = remember { Executors.newSingleThreadExecutor() }
    val barcodeScanner = remember {
        val options = BarcodeScannerOptions.Builder()
            .setBarcodeFormats(
                Barcode.FORMAT_EAN_13,
                Barcode.FORMAT_EAN_8,
                Barcode.FORMAT_UPC_A,
                Barcode.FORMAT_UPC_E
            )
            .build()
        BarcodeScanning.getClient(options)
    }

    DisposableEffect(Unit) {
        onDispose {
            barcodeScanner.close()
            executor.shutdown()
        }
    }

    AndroidView(
        modifier = Modifier.fillMaxSize(),
        factory = { ctx ->
            val previewView = PreviewView(ctx).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
            }
            val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
            cameraProviderFuture.addListener({
                val cameraProvider = cameraProviderFuture.get()
                val preview = Preview.Builder().build().also {
                    it.surfaceProvider = previewView.surfaceProvider
                }
                val analysis = ImageAnalysis.Builder()
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build()
                analysis.setAnalyzer(executor) { imageProxy ->
                    val mediaImage = imageProxy.image
                    if (mediaImage != null) {
                        val inputImage = InputImage.fromMediaImage(
                            mediaImage,
                            imageProxy.imageInfo.rotationDegrees
                        )
                        barcodeScanner.process(inputImage)
                            .addOnSuccessListener { barcodes ->
                                val rawValue = barcodes.firstOrNull()?.rawValue
                                if (!rawValue.isNullOrBlank()) {
                                    onBarcodeScanned(rawValue)
                                }
                            }
                            .addOnCompleteListener {
                                imageProxy.close()
                            }
                    } else {
                        imageProxy.close()
                    }
                }
                runCatching {
                    cameraProvider.unbindAll()
                    val camera = cameraProvider.bindToLifecycle(
                        lifecycleOwner,
                        CameraSelector.DEFAULT_BACK_CAMERA,
                        preview,
                        analysis
                    )
                    onCameraReady(camera)
                }
            }, ContextCompat.getMainExecutor(context))
            previewView
        }
    )
}
