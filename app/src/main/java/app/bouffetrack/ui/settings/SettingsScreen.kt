package app.bouffetrack.ui.settings

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.health.connect.client.PermissionController
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.bouffetrack.BuildConfig
import app.bouffetrack.data.health.HealthConnectManager
import app.bouffetrack.data.local.AppThemeMode
import app.bouffetrack.data.update.ApkDownloadState
import app.bouffetrack.domain.model.ActivityLevel
import app.bouffetrack.domain.model.DailyGoals
import app.bouffetrack.domain.model.FitnessGoal
import app.bouffetrack.domain.model.HealthConnectStatus
import app.bouffetrack.domain.model.UserBodyProfile
import app.bouffetrack.domain.util.CoachRewardId
import app.bouffetrack.ui.components.CoachCinematicBanner
import app.bouffetrack.ui.components.CoachScene
import app.bouffetrack.ui.theme.CoralFlame
import app.bouffetrack.ui.theme.ElectricCyan
import app.bouffetrack.ui.theme.MintSpark
import app.bouffetrack.ui.theme.VoltLime

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val healthStatus by viewModel.healthStatus.collectAsStateWithLifecycle()
    val updateState by viewModel.updateState.collectAsStateWithLifecycle()
    val downloadState by viewModel.downloadState.collectAsStateWithLifecycle()
    val feedback by viewModel.savedFeedback.collectAsStateWithLifecycle()
    val goalCalcLoading by viewModel.goalCalcLoading.collectAsStateWithLifecycle()
    val goalCalcExplanation by viewModel.goalCalcExplanation.collectAsStateWithLifecycle()

    val healthPermissionLauncher = rememberLauncherForActivityResult(
        contract = PermissionController.createRequestPermissionResultContract()
    ) {
        viewModel.refreshHealthConnectStatus()
    }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* Permission granted or denied; toggles still store user choice cleanly */ }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) viewModel.exportFullBackup(uri)
    }

    val importBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.importFullBackup(uri)
    }

    var ageText by remember(settings.bodyProfile) { mutableStateOf(settings.bodyProfile.ageYears.toString()) }
    var isMale by remember(settings.bodyProfile) { mutableStateOf(settings.bodyProfile.isMale) }
    var heightText by remember(settings.bodyProfile) { mutableStateOf(settings.bodyProfile.heightCm.toString()) }
    var currentWeightText by remember(settings.bodyProfile) {
        mutableStateOf("%.1f".format(java.util.Locale.US, settings.bodyProfile.currentWeightKg))
    }
    var targetWeightText by remember(settings.bodyProfile) {
        mutableStateOf("%.1f".format(java.util.Locale.US, settings.bodyProfile.targetWeightKg))
    }
    var activityLevel by remember(settings.bodyProfile) { mutableStateOf(settings.bodyProfile.activityLevel) }
    var fitnessGoal by remember(settings.bodyProfile) { mutableStateOf(settings.bodyProfile.fitnessGoal) }
    var monitorsBp by remember(settings.bodyProfile) { mutableStateOf(settings.bodyProfile.monitorsBloodPressure) }

    fun currentEditedProfile(): UserBodyProfile = UserBodyProfile(
        ageYears = ageText.toIntOrNull() ?: settings.bodyProfile.ageYears,
        isMale = isMale,
        heightCm = heightText.toIntOrNull() ?: settings.bodyProfile.heightCm,
        currentWeightKg = currentWeightText.replace(",", ".").toDoubleOrNull() ?: settings.bodyProfile.currentWeightKg,
        targetWeightKg = targetWeightText.replace(",", ".").toDoubleOrNull() ?: settings.bodyProfile.targetWeightKg,
        activityLevel = activityLevel,
        fitnessGoal = fitnessGoal,
        monitorsBloodPressure = monitorsBp
    )

    var calories by remember(settings.goals) { mutableStateOf(settings.goals.caloriesKcal.toString()) }
    var protein by remember(settings.goals) { mutableStateOf(settings.goals.proteinGrams.toString()) }
    var carbs by remember(settings.goals) { mutableStateOf(settings.goals.carbsGrams.toString()) }
    var fat by remember(settings.goals) { mutableStateOf(settings.goals.fatGrams.toString()) }
    var fiber by remember(settings.goals) { mutableStateOf(settings.goals.fiberGrams.toString()) }

    var geminiKey by remember(settings.geminiApiKey) { mutableStateOf(settings.geminiApiKey) }
    var geminiModel by remember(settings.geminiModel) { mutableStateOf(settings.geminiModel) }
    var showApiKey by remember { mutableStateOf(false) }

    var githubRepo by remember(settings.githubRepo) { mutableStateOf(settings.githubRepo) }

    LaunchedEffect(Unit) {
        viewModel.refreshHealthConnectStatus()
    }

    LaunchedEffect(feedback) {
        if (feedback != null) {
            kotlinx.coroutines.delay(2500)
            viewModel.clearFeedback()
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 116.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Cinematic Coach Karim "Zone Vestiaire" Header (Shower unlocked once earned!)
        item {
            val showerUnlocked = CoachRewardId.SHOWER.storageKey in settings.unlockedCoachScenes
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                CoachCinematicBanner(
                    scene = if (showerUnlocked) CoachScene.SHOWER else CoachScene.DEFAULT,
                    eyebrow = if (showerUnlocked) {
                        "Zone Vestiaire · v${BuildConfig.VERSION_NAME}"
                    } else {
                        "Réglages · v${BuildConfig.VERSION_NAME}"
                    },
                    title = "Réglages & Coach",
                    message = if (showerUnlocked) {
                        "Je sors de la douche. Profites-en pour calibrer ton thème, tes macros, Google Health et ta clé Gemini."
                    } else {
                        "Calibre ton thème, tes objectifs et ta clé Gemini. Atteins tes protéines pour débloquer ma version vestiaire !"
                    },
                    height = 162.dp,
                    accentColor = VoltLime
                )
                feedback?.let {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = it,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                        )
                    }
                }
            }
        }

        // Theme Mode & Coach Personality Expressive Block
        item {
            SettingsBlockCard(title = "Apparence & Coach Karim") {
                Text(
                    text = "Thème Material 3 Expressive",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AppThemeMode.entries.forEach { mode ->
                        val icon = when (mode) {
                            AppThemeMode.DARK -> Icons.Default.DarkMode
                            AppThemeMode.LIGHT -> Icons.Default.LightMode
                            AppThemeMode.SYSTEM -> Icons.Default.PhoneAndroid
                        }
                        FilterChip(
                            selected = settings.themeMode == mode,
                            onClick = { viewModel.setThemeMode(mode) },
                            shape = RoundedCornerShape(100.dp),
                            leadingIcon = {
                                Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            label = { Text(mode.labelFr, fontWeight = FontWeight.Bold) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Personnalité Karim (taquin & exigeant)",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Conseils nutrition pédagogiques avec l'humour direct de Karim. Widgets disponibles sur l'écran d'accueil : Coach 1×1 & Barre rapide 4×1.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Switch(
                            checked = settings.coachFlirtyMode,
                            onCheckedChange = viewModel::setCoachFlirtyMode
                        )
                    }
                }
            }
        }

        // Google Health (Health Connect)
        item {
            SettingsBlockCard(
                title = "Google Health (Health Connect)",
                trailingBadge = {
                    val statusLabel = when {
                        healthStatus.availability == HealthConnectStatus.UNAVAILABLE -> "Indisponible"
                        healthStatus.availability == HealthConnectStatus.INSTALL_REQUIRED -> "À installer"
                        healthStatus.hasReadAccess -> "Connecté"
                        else -> "Non connecté"
                    }
                    val badgeColor = if (healthStatus.hasReadAccess) MintSpark else CoralFlame
                    Surface(
                        color = badgeColor.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(100.dp)
                    ) {
                        Text(
                            text = statusLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = badgeColor,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                }
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.Favorite, contentDescription = null, tint = CoralFlame, modifier = Modifier.size(18.dp))
                    Text(
                        text = "Remonte tes pas, calories actives brûlées et poids depuis Google Fit, montre ou balance.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                when (healthStatus.availability) {
                    HealthConnectStatus.AVAILABLE -> {
                        Button(
                            onClick = {
                                healthPermissionLauncher.launch(HealthConnectManager.ALL_PERMISSIONS)
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(100.dp)
                        ) {
                            Text(
                                text = if (healthStatus.hasReadAccess) "Gérer les autorisations Health Connect"
                                else "Connecter Google Health",
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Envoyer mes repas vers Health Connect",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Partage calories et macros avec tes autres applis santé.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = settings.syncNutritionToHealthConnect,
                                    onCheckedChange = { enabled ->
                                        viewModel.setSyncNutritionToHealthConnect(enabled)
                                        if (enabled && !healthStatus.hasWriteNutritionAccess) {
                                            healthPermissionLauncher.launch(HealthConnectManager.ALL_PERMISSIONS)
                                        }
                                    }
                                )
                            }
                        }
                    }

                    HealthConnectStatus.INSTALL_REQUIRED -> {
                        OutlinedButton(
                            onClick = {
                                val uri = Uri.parse("market://details?id=${HealthConnectManager.PROVIDER_PACKAGE_NAME}")
                                val intent = Intent(Intent.ACTION_VIEW, uri)
                                runCatching { context.startActivity(intent) }.onFailure {
                                    context.startActivity(
                                        Intent(
                                            Intent.ACTION_VIEW,
                                            Uri.parse("https://play.google.com/store/apps/details?id=${HealthConnectManager.PROVIDER_PACKAGE_NAME}")
                                        )
                                    )
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(100.dp)
                        ) {
                            Text("Installer Health Connect sur le Play Store")
                        }
                    }

                    HealthConnectStatus.UNAVAILABLE -> {
                        Text(
                            text = "Health Connect n'est pas supporté sur cette version d'Android.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }

        // Body Profile & AI Calorie Calculator
        item {
            SettingsBlockCard(title = "Mon Profil & Calculateur de calories") {
                Text(
                    text = "Renseigne ta morpho et ton objectif : l'appli (ou Coach Karim en IA) calcule automatiquement tes calories, protéines et macros.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = isMale,
                        onClick = { isMale = true },
                        shape = RoundedCornerShape(100.dp),
                        label = { Text("Homme", fontWeight = FontWeight.Bold) },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = !isMale,
                        onClick = { isMale = false },
                        shape = RoundedCornerShape(100.dp),
                        label = { Text("Femme", fontWeight = FontWeight.Bold) },
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = ageText,
                        onValueChange = { ageText = it },
                        label = { Text("Âge") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = heightText,
                        onValueChange = { heightText = it },
                        label = { Text("Taille (cm)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = currentWeightText,
                        onValueChange = { currentWeightText = it },
                        label = { Text("Poids actuel (kg)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = targetWeightText,
                        onValueChange = { targetWeightText = it },
                        label = { Text("Poids cible (kg)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.weight(1f)
                    )
                }

                Text(
                    text = "Niveau d'activité",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ActivityLevel.entries.forEach { level ->
                        FilterChip(
                            selected = activityLevel == level,
                            onClick = { activityLevel = level },
                            shape = RoundedCornerShape(100.dp),
                            label = { Text(level.labelFr, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                Text(
                    text = "Objectif principal",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FitnessGoal.entries.forEach { g ->
                        FilterChip(
                            selected = fitnessGoal == g,
                            onClick = { fitnessGoal = g },
                            shape = RoundedCornerShape(100.dp),
                            label = { Text(g.labelFr, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Suivi tension artérielle",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Karim adapte ses conseils (sel < 5 g/j, fibres & potassium).",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = monitorsBp,
                            onCheckedChange = { monitorsBp = it }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { viewModel.calculateGoalsScientifically(currentEditedProfile()) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(100.dp)
                    ) {
                        Icon(Icons.Default.Calculate, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Calcul auto", fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = { viewModel.calculateGoalsWithAi(currentEditedProfile()) },
                        enabled = !goalCalcLoading,
                        modifier = Modifier.weight(1.1f),
                        shape = RoundedCornerShape(100.dp)
                    ) {
                        if (goalCalcLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Calcul IA...")
                        } else {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("Calculer via IA", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                goalCalcExplanation?.let { explanation ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = explanation,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }
        }

        // Daily Goals
        item {
            SettingsBlockCard(title = "Objectifs journaliers") {
                OutlinedTextField(
                    value = calories,
                    onValueChange = { calories = it },
                    label = { Text("Calories (kcal)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = protein,
                        onValueChange = { protein = it },
                        label = { Text("Protéines (g)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = carbs,
                        onValueChange = { carbs = it },
                        label = { Text("Glucides (g)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = fat,
                        onValueChange = { fat = it },
                        label = { Text("Lipides (g)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = fiber,
                        onValueChange = { fiber = it },
                        label = { Text("Fibres (g)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.weight(1f)
                    )
                }
                Button(
                    onClick = {
                        viewModel.saveGoals(
                            DailyGoals(
                                caloriesKcal = calories.toIntOrNull() ?: settings.goals.caloriesKcal,
                                proteinGrams = protein.toIntOrNull() ?: settings.goals.proteinGrams,
                                carbsGrams = carbs.toIntOrNull() ?: settings.goals.carbsGrams,
                                fatGrams = fat.toIntOrNull() ?: settings.goals.fatGrams,
                                fiberGrams = fiber.toIntOrNull() ?: settings.goals.fiberGrams
                            )
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(100.dp)
                ) {
                    Text("Enregistrer les objectifs", fontWeight = FontWeight.Bold)
                }
            }
        }

        // AI Vision Configuration (Gemini 3.5 Flash-Lite BYOK)
        item {
            SettingsBlockCard(title = "IA Photo & Coach (Gemini gratuit)") {
                Text(
                    text = "Clé API gratuite sur Google AI Studio (aistudio.google.com) sans carte bancaire. Stockée uniquement sur ton téléphone.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = geminiKey,
                    onValueChange = { geminiKey = it },
                    label = { Text("Clé API Google AI Studio") },
                    visualTransformation = if (showApiKey) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showApiKey = !showApiKey }) {
                            Icon(
                                imageVector = if (showApiKey) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = "Afficher/Masquer"
                            )
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = geminiModel,
                    onValueChange = { geminiModel = it },
                    label = { Text("Modèle Gemini") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        "gemini-3.5-flash-lite",
                        "gemini-flash-lite-latest",
                        "gemini-flash-latest"
                    ).forEach { preset ->
                        FilterChip(
                            selected = geminiModel == preset,
                            onClick = { geminiModel = preset },
                            shape = RoundedCornerShape(100.dp),
                            label = { Text(preset, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://aistudio.google.com/apikey"))
                            context.startActivity(intent)
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(100.dp)
                    ) {
                        Text("Obtenir une clé", fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = { viewModel.saveGeminiConfig(geminiKey, geminiModel) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(100.dp)
                    ) {
                        Text("Enregistrer", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Local Notifications (Blood Pressure + Coach Karim Evening Streak Nudge)
        item {
            SettingsBlockCard(title = "Rappels locaux (Notifications)") {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.NotificationsActive, contentDescription = null, tint = VoltLime, modifier = Modifier.size(18.dp))
                    Text(
                        text = "100 % locaux sur ton téléphone (aucun serveur).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Rappel Tension (08h30 & 20h00)",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Rappel matin et soir au repos pour noter ta tension.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = settings.bpReminderEnabled,
                            onCheckedChange = { enabled ->
                                if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                                viewModel.setBpReminderEnabled(enabled)
                            }
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Relance Coach Karim (20h30)",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "T'alerte uniquement si tu n'as rien logué aujourd'hui pour sauver ta série 🔥.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = settings.coachEveningReminderEnabled,
                            onCheckedChange = { enabled ->
                                if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                                viewModel.setCoachEveningReminderEnabled(enabled)
                            }
                        )
                    }
                }
            }
        }

        // Full Portable JSON Backup & Restore
        item {
            SettingsBlockCard(title = "Sauvegarde & Restauration (JSON)") {
                Text(
                    text = "Sauvegarde tout ton historique, repas types, mesures poids/tension, objectifs et scènes Karim débloquées dans un seul fichier JSON (clé API exclue).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            exportBackupLauncher.launch("bouffetrack_backup_${java.time.LocalDate.now()}.json")
                        },
                        shape = RoundedCornerShape(100.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Backup, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Sauvegarder", fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = {
                            importBackupLauncher.launch(arrayOf("application/json", "*/*"))
                        },
                        shape = RoundedCornerShape(100.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Restaurer", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // GitHub Releases 1-Tap Updater
        item {
            SettingsBlockCard(
                title = "Mises à jour APK (GitHub)",
                trailingBadge = {
                    Surface(
                        color = ElectricCyan.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(100.dp)
                    ) {
                        Text(
                            text = "v${BuildConfig.VERSION_NAME}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = ElectricCyan,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                }
            ) {
                OutlinedTextField(
                    value = githubRepo,
                    onValueChange = { githubRepo = it },
                    label = { Text("Dépôt GitHub (utilisateur/depot)") },
                    placeholder = { Text("ex: julien-vdp/bouffetrack") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = { viewModel.saveGithubRepoAndCheck(githubRepo) },
                    enabled = updateState !is UpdateCheckState.Checking && githubRepo.contains("/"),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(100.dp)
                ) {
                    if (updateState is UpdateCheckState.Checking) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Vérification...")
                    } else {
                        Icon(Icons.Default.SystemUpdate, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Vérifier les mises à jour", fontWeight = FontWeight.Bold)
                    }
                }

                when (val state = updateState) {
                    is UpdateCheckState.Success -> {
                        val rel = state.release
                        if (rel.isNewerThanCurrent) {
                            Text(
                                text = "Nouvelle version disponible : ${rel.tagName}",
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.ExtraBold
                            )
                            when (val dl = downloadState) {
                                is ApkDownloadState.Idle -> {
                                    Button(
                                        onClick = { viewModel.startInAppUpdate(rel) },
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(100.dp)
                                    ) {
                                        Text("Mettre à jour directement (${rel.tagName})", fontWeight = FontWeight.Bold)
                                    }
                                }

                                is ApkDownloadState.Downloading -> {
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(
                                            text = "Préparation de ${dl.tagName}… ${dl.progressPercent}% (${"%.1f".format(dl.downloadedMb)} / ${"%.1f".format(dl.totalMb)} Mo)",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Medium
                                        )
                                        LinearProgressIndicator(
                                            progress = { dl.progressPercent / 100f },
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }

                                is ApkDownloadState.ReadyToInstall -> {
                                    if (dl.needsUnknownSourcesPermission) {
                                        Text(
                                            text = "Autorise une seule fois Bouffetrack à installer ses propres mises à jour, puis clique sur Installer.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        OutlinedButton(
                                            onClick = viewModel::openInstallPermissionSettings,
                                            modifier = Modifier.fillMaxWidth(),
                                            shape = RoundedCornerShape(100.dp)
                                        ) {
                                            Text("1. Autoriser les mises à jour internes")
                                        }
                                    }
                                    Button(
                                        onClick = viewModel::installDownloadedUpdate,
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(100.dp)
                                    ) {
                                        Text("Installer ${dl.tagName} maintenant", fontWeight = FontWeight.Bold)
                                    }
                                }

                                is ApkDownloadState.Error -> {
                                    Text(
                                        text = dl.message,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                    OutlinedButton(
                                        onClick = { viewModel.startInAppUpdate(rel) },
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(100.dp)
                                    ) {
                                        Text("Réessayer la mise à jour")
                                    }
                                }
                            }
                        } else {
                            Text(
                                text = "Tu utilises déjà la dernière version (${rel.tagName}).",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    is UpdateCheckState.Error -> {
                        Text(
                            text = state.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }

                    else -> Unit
                }
            }
        }
    }
}

@Composable
private fun SettingsBlockCard(
    title: String,
    trailingBadge: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.surfaceContainer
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
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold
                )
                trailingBadge?.invoke()
            }
            content()
        }
    }
}
