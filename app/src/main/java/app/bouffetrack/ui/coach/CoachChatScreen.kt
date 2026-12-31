package app.bouffetrack.ui.coach

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.bouffetrack.domain.model.CoachChatMessage
import app.bouffetrack.domain.util.CoachRewardId
import app.bouffetrack.ui.components.CoachAdviceReaderDialog
import app.bouffetrack.ui.components.CoachScene
import app.bouffetrack.ui.components.CoachTrophyGallerySheet
import app.bouffetrack.ui.components.CoachVideoRewardDialog
import app.bouffetrack.ui.components.coachSceneForMood
import app.bouffetrack.ui.theme.ElectricCyan
import app.bouffetrack.ui.theme.MintSpark
import app.bouffetrack.ui.theme.OnVoltLime
import app.bouffetrack.ui.theme.SolarAmber
import app.bouffetrack.ui.theme.VoltLime
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun CoachChatScreen(
    onBack: () -> Unit,
    onOpenSettings: () -> Unit,
    viewModel: CoachChatViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var inputText by remember { mutableStateOf("") }
    var pinnedScene by remember { mutableStateOf<CoachScene?>(null) }
    var showTrophyGallery by remember { mutableStateOf(false) }
    var showAdviceReader by remember { mutableStateOf(false) }
    var playingVideoScene by remember { mutableStateOf<CoachScene?>(null) }
    val listState = rememberLazyListState()
    val quickPrompts = remember(state.temporal) { state.temporal.quickChatPrompts() }

    val unlockedScenes = remember(state.rewards.unlockedIds) {
        CoachScene.unlockedScenes(state.rewards.unlockedIds)
    }

    val autoScene = remember(state.mood, state.healthMetrics, state.rewards.unlockedIds) {
        val active = state.healthMetrics?.activeCaloriesBurned ?: 0.0
        val footballUnlocked = state.rewards.isUnlocked(CoachRewardId.FOOTBALL)
        val showerUnlocked = state.rewards.isUnlocked(CoachRewardId.SHOWER)
        when {
            footballUnlocked && active >= 200.0 -> CoachScene.FOOTBALL
            showerUnlocked && java.time.LocalTime.now().hour in 5..11 -> CoachScene.SHOWER
            else -> coachSceneForMood(state.mood)
        }
    }
    val currentScene = pinnedScene?.takeIf { it in unlockedScenes } ?: autoScene

    LaunchedEffect(state.messages.size, state.isSending) {
        val totalItems = state.messages.size + 2
        if (totalItems > 0) {
            listState.animateScrollToItem(totalItems - 1)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .imePadding()
    ) {
        // Full-bleed Cinematic Header with Coach Karim + Back + Scene Switcher + Clear Chat
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(176.dp)
        ) {
            Image(
                painter = painterResource(id = currentScene.drawableRes),
                contentDescription = "Coach Karim",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
                alignment = Alignment.TopEnd
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            0.0f to Color(0xF20A0D0C),
                            0.55f to Color(0xCC0A0D0C),
                            1.0f to Color(0x280A0D0C)
                        )
                    )
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to Color(0x990A0D0C),
                            0.55f to Color.Transparent,
                            1.0f to MaterialTheme.colorScheme.background
                        )
                    )
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = onBack,
                        shape = CircleShape,
                        color = Color(0xAA0A0D0C)
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Retour",
                            tint = Color.White,
                            modifier = Modifier.padding(8.dp)
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (currentScene.videoRes != null) {
                            Surface(
                                onClick = { playingVideoScene = currentScene },
                                shape = RoundedCornerShape(100.dp),
                                color = Color(0xCC0A0D0C),
                                border = BorderStroke(1.dp, VoltLime.copy(alpha = 0.65f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        Icons.Default.PlayArrow,
                                        contentDescription = "Voir le clip",
                                        tint = VoltLime,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "Clip",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = VoltLime
                                    )
                                }
                            }
                        }

                        Surface(
                            onClick = { showTrophyGallery = true },
                            shape = RoundedCornerShape(100.dp),
                            color = Color(0xCC0A0D0C),
                            border = BorderStroke(1.dp, SolarAmber.copy(alpha = 0.55f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    Icons.Default.EmojiEvents,
                                    contentDescription = "Scènes bonus",
                                    tint = SolarAmber,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "${state.rewards.unlockedCount}/${state.rewards.totalCount}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = SolarAmber
                                )
                            }
                        }

                        Surface(
                            onClick = {
                                val idx = unlockedScenes.indexOf(currentScene).coerceAtLeast(0)
                                pinnedScene = unlockedScenes[(idx + 1) % unlockedScenes.size]
                            },
                            shape = RoundedCornerShape(100.dp),
                            color = Color(0xAA0A0D0C),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    Icons.Default.Shuffle,
                                    contentDescription = "Changer de scène",
                                    tint = Color.White,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = currentScene.labelFr,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White
                                )
                            }
                        }

                        if (state.messages.isNotEmpty()) {
                            Surface(
                                onClick = viewModel::clearConversation,
                                shape = CircleShape,
                                color = Color(0xAA0A0D0C)
                            ) {
                                Icon(
                                    Icons.Default.DeleteSweep,
                                    contentDescription = "Effacer la discussion",
                                    tint = Color.White,
                                    modifier = Modifier.padding(8.dp).size(18.dp)
                                )
                            }
                        }
                    }
                }

                Column(
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            Icons.Default.FitnessCenter,
                            contentDescription = null,
                            tint = VoltLime,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "COACH SPORT & NUTRITION",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Black,
                            color = VoltLime
                        )
                    }
                    Text(
                        text = if (state.flirtyMode) "Coach Karim" else "Coach Nutrition",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Black,
                        color = Color.White
                    )
                }
            }
        }

        // Live daily context ribbon
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ContextPill("${state.summary.totalCalories.roundToInt()}/${state.goals.caloriesKcal} kcal", MaterialTheme.colorScheme.primary)
            ContextPill("Prot ${state.summary.totalProtein.roundToInt()}/${state.goals.proteinGrams}g", ElectricCyan)
            ContextPill("Fibres ${state.summary.totalFiber.roundToInt()}/${state.goals.fiberGrams}g", MintSpark)
            state.healthMetrics?.let { h ->
                ContextPill("${h.steps} pas · ${h.activeCaloriesBurned.roundToInt()} kcal act.", VoltLime)
            }
        }

        // Scrollable Full Advice + Chat Messages
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Full un-truncated daily pedagogical advice card
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(100.dp),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = "${state.temporal.contextBadgeFr} · ${state.focusBadge}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Surface(
                                    onClick = { showAdviceReader = true },
                                    shape = RoundedCornerShape(100.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.OpenInFull,
                                            contentDescription = "Lire en grand",
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Text(
                                            text = "Agrandir",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                                Text(
                                    text = "🔥 ${state.streak.currentStreakDays}j",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Text(
                            text = state.dailyTip,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        Button(
                            onClick = viewModel::requestDailyDebrief,
                            enabled = !state.isSending && state.hasApiKey,
                            shape = RoundedCornerShape(100.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = VoltLime,
                                contentColor = OnVoltLime
                            )
                        ) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Lancer un débrief IA complet", fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }

            if (!state.hasApiKey) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.errorContainer
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Clé gratuite Gemini requise pour le chat",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                            Text(
                                text = "Ajoute ta clé Google AI Studio dans Réglages pour discuter en direct avec Karim.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                            TextButton(onClick = onOpenSettings) {
                                Text("Ouvrir les réglages", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            items(state.messages, key = { it.id }) { msg ->
                ChatBubbleRow(message = msg, scene = currentScene)
            }

            if (state.isSending) {
                item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(vertical = 4.dp)
                    ) {
                        Image(
                            painter = painterResource(id = currentScene.drawableRes),
                            contentDescription = null,
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape),
                            contentScale = ContentScale.Crop,
                            alignment = Alignment.TopCenter
                        )
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                                Text(
                                    text = "Karim te répond...",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            state.error?.let { err ->
                item {
                    Text(
                        text = err,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }

        // Quick-prompt chips (contextualized to day & time of day)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            quickPrompts.forEach { prompt ->
                AssistChip(
                    onClick = { viewModel.sendMessage(prompt) },
                    enabled = !state.isSending && state.hasApiKey,
                    shape = RoundedCornerShape(100.dp),
                    label = { Text(prompt, style = MaterialTheme.typography.labelSmall) }
                )
            }
        }

        // Message composer bar
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            tonalElevation = 4.dp,
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    placeholder = { Text("Pose une question sport ou nutrition à Karim...") },
                    shape = RoundedCornerShape(24.dp),
                    maxLines = 3,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    onClick = {
                        val toSend = inputText
                        inputText = ""
                        viewModel.sendMessage(toSend)
                    },
                    enabled = inputText.isNotBlank() && !state.isSending && state.hasApiKey,
                    shape = CircleShape,
                    color = if (inputText.isNotBlank() && !state.isSending) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHighest
                    },
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.AutoMirrored.Filled.Send,
                            contentDescription = "Envoyer",
                            tint = if (inputText.isNotBlank() && !state.isSending) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }

    if (showAdviceReader) {
        CoachAdviceReaderDialog(
            scene = currentScene,
            coachName = if (state.flirtyMode) "Coach Karim" else "Coach Nutrition",
            mood = state.mood,
            contextBadge = state.temporal.contextBadgeFr,
            focusBadge = state.focusBadge,
            isAiGenerated = false,
            adviceText = state.dailyTip,
            loggedMealsLabel = state.temporal.loggedMealsSummaryFr,
            remainingMealsLabel = state.temporal.remainingMealsSummaryFr,
            isToday = state.temporal.isToday,
            caloriesLabel = "${state.summary.totalCalories.roundToInt()}/${state.goals.caloriesKcal}",
            proteinLabel = "${state.summary.totalProtein.roundToInt()}/${state.goals.proteinGrams}g",
            fiberLabel = "${state.summary.totalFiber.roundToInt()}/${state.goals.fiberGrams}g",
            saltLabel = "${"%.1f".format(Locale.FRANCE, state.summary.totalSalt)}g",
            isLoadingAi = state.isSending,
            aiError = state.error,
            hasApiKey = state.hasApiKey,
            onRefreshAi = {
                showAdviceReader = false
                viewModel.requestDailyDebrief()
            },
            onDismiss = { showAdviceReader = false }
        )
    }

    if (showTrophyGallery) {
        CoachTrophyGallerySheet(
            rewardsState = state.rewards,
            onDismiss = { showTrophyGallery = false },
            onSelectUnlockedScene = { chosen -> pinnedScene = chosen },
            onPlaySceneClip = { chosen -> playingVideoScene = chosen }
        )
    }

    playingVideoScene?.let { videoScene ->
        CoachVideoRewardDialog(
            scene = videoScene,
            onDismiss = { playingVideoScene = null },
            onEquipScene = { pinnedScene = videoScene }
        )
    }
}

@Composable
private fun ContextPill(label: String, accent: Color) {
    Surface(
        shape = RoundedCornerShape(100.dp),
        color = accent.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = accent,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        )
    }
}

@Composable
private fun ChatBubbleRow(
    message: CoachChatMessage,
    scene: CoachScene
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (message.isFromUser) Arrangement.End else Arrangement.Start,
        verticalAlignment = Alignment.Bottom
    ) {
        if (!message.isFromUser) {
            Image(
                painter = painterResource(id = scene.drawableRes),
                contentDescription = "Coach Karim",
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .border(1.5.dp, MaterialTheme.colorScheme.primary, CircleShape),
                contentScale = ContentScale.Crop,
                alignment = Alignment.TopCenter
            )
            Spacer(Modifier.width(8.dp))
        }

        Surface(
            shape = if (message.isFromUser) {
                RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStart = 20.dp, bottomEnd = 6.dp)
            } else {
                RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomEnd = 20.dp, bottomStart = 6.dp)
            },
            color = if (message.isFromUser) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.surfaceContainerHigh
            },
            modifier = Modifier.widthIn(max = 290.dp)
        ) {
            Text(
                text = message.content,
                style = MaterialTheme.typography.bodyMedium,
                color = if (message.isFromUser) {
                    MaterialTheme.colorScheme.onPrimary
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
            )
        }
    }
}
