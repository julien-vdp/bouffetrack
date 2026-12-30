package app.bouffetrack.ui.components

import androidx.annotation.DrawableRes
import androidx.annotation.RawRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import app.bouffetrack.R
import app.bouffetrack.domain.util.CoachMood
import app.bouffetrack.domain.util.CoachRewardId
import app.bouffetrack.domain.util.CoachRewardStatus
import app.bouffetrack.domain.util.CoachRewardsState
import app.bouffetrack.ui.theme.CoralFlame
import app.bouffetrack.ui.theme.MintSpark
import app.bouffetrack.ui.theme.OnVoltLime
import app.bouffetrack.ui.theme.SolarAmber
import app.bouffetrack.ui.theme.VoltLime

enum class CoachScene(
    @DrawableRes val drawableRes: Int,
    val labelFr: String,
    val moodTag: String,
    val rewardId: CoachRewardId? = null,
    @RawRes val videoRes: Int? = null,
    val rewardQuoteFr: String = ""
) {
    DEFAULT(R.drawable.img_coach_karim, "Coach Karim", "En poste"),
    STRICT(R.drawable.img_coach_karim_strict, "Recadrage", "Mode strict"),
    PROUD(R.drawable.img_coach_karim_proud, "Fier de toi", "Validé"),
    FIRE(R.drawable.img_coach_karim_fire, "En feu", "Série"),
    SHOWER(
        drawableRes = R.drawable.img_coach_karim_shower,
        labelFr = "Sortie de douche",
        moodTag = "Bonus Vestiaire",
        rewardId = CoachRewardId.SHOWER,
        videoRes = R.raw.video_coach_karim_shower,
        rewardQuoteFr = "Protéines ou régularité validées. Je sors à peine de la douche : continue comme ça et ton physique va suivre vite."
    ),
    FOOTBALL(
        drawableRes = R.drawable.img_coach_karim_football,
        labelFr = "Retour de foot",
        moodTag = "Bonus Après-match",
        rewardId = CoachRewardId.FOOTBALL,
        videoRes = R.raw.video_coach_karim_football,
        rewardQuoteFr = "Belle dépense sur le terrain ! Maintenant on soigne la récup : protéines, glucides complexes et vrai sommeil."
    ),
    RUNNING(
        drawableRes = R.drawable.img_coach_karim_running,
        labelFr = "Retour footing",
        moodTag = "Bonus Footing",
        rewardId = CoachRewardId.RUNNING_SWEAT,
        videoRes = R.raw.video_coach_karim_running,
        rewardQuoteFr = "Footing validé ! Attrape le t-shirt — maintenant recharge les batteries proprement avec des protéines et des légumes."
    ),
    GYM(
        drawableRes = R.drawable.img_coach_karim_gym,
        labelFr = "Torse nu salle",
        moodTag = "Bonus Muscu",
        rewardId = CoachRewardId.GYM_SHIRTLESS,
        rewardQuoteFr = "5 jours de régularité d'affilée : c'est cette constance qui forge les résultats."
    ),
    KITCHEN(
        drawableRes = R.drawable.img_coach_karim_kitchen,
        labelFr = "Chef en tablier",
        moodTag = "Bonus Cuisine",
        rewardId = CoachRewardId.KITCHEN_APRON,
        rewardQuoteFr = "Tes repas sont organisés et tes assiettes maîtrisées : la nutrition commence en cuisine."
    ),
    RECOVERY(
        drawableRes = R.drawable.img_coach_karim_recovery,
        labelFr = "Détente soir",
        moodTag = "Bonus Récup",
        rewardId = CoachRewardId.RECOVERY_NIGHT,
        rewardQuoteFr = "Fibres et score nutrition au sommet aujourd'hui. Pose-toi tranquille, tu l'as largement mérité."
    );

    companion object {
        fun unlockedScenes(unlockedRewards: Set<CoachRewardId>): List<CoachScene> =
            entries.filter { it.rewardId == null || it.rewardId in unlockedRewards }

        fun forReward(rewardId: CoachRewardId): CoachScene? =
            entries.firstOrNull { it.rewardId == rewardId }
    }
}

@DrawableRes
fun coachDrawableForMood(mood: CoachMood): Int = when (mood) {
    CoachMood.DEFAULT -> R.drawable.img_coach_karim
    CoachMood.STRICT -> R.drawable.img_coach_karim_strict
    CoachMood.PROUD -> R.drawable.img_coach_karim_proud
    CoachMood.FIRE -> R.drawable.img_coach_karim_fire
}

fun coachSceneForMood(mood: CoachMood): CoachScene = when (mood) {
    CoachMood.DEFAULT -> CoachScene.DEFAULT
    CoachMood.STRICT -> CoachScene.STRICT
    CoachMood.PROUD -> CoachScene.PROUD
    CoachMood.FIRE -> CoachScene.FIRE
}

/**
 * Clean, editorial Material 3 Expressive Coach Karim hero banner.
 * Keeps the card serene with the crisp portrait (no distracting stretched background video);
 * if the scene has a video clip, an optional sleek "▶ Clip" trigger opens the true 16:9 cinema modal.
 */
@Composable
fun CoachCinematicBanner(
    scene: CoachScene,
    eyebrow: String,
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    height: Dp = 188.dp,
    accentColor: Color = VoltLime,
    onPlayClipClick: (() -> Unit)? = null,
    trailingTopContent: (@Composable () -> Unit)? = null,
    bottomActionContent: (@Composable () -> Unit)? = null
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(height),
        shape = RoundedCornerShape(28.dp),
        color = Color(0xFF0E1311),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.28f))
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Image(
                painter = painterResource(id = scene.drawableRes),
                contentDescription = title,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
                alignment = Alignment.TopEnd
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            0.0f to Color(0xF2090C0B),
                            0.48f to Color(0xCC0B100E),
                            0.74f to Color(0x4D0B100E),
                            1.0f to Color(0x180B100E)
                        )
                    )
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to Color.Transparent,
                            0.65f to Color(0x33090C0B),
                            1.0f to Color(0xD9090C0B)
                        )
                    )
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = accentColor.copy(alpha = 0.20f),
                        shape = RoundedCornerShape(100.dp),
                        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = eyebrow.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = accentColor,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (scene.videoRes != null && onPlayClipClick != null) {
                            Surface(
                                onClick = onPlayClipClick,
                                shape = RoundedCornerShape(100.dp),
                                color = Color(0xCC0A0D0C),
                                border = BorderStroke(1.dp, VoltLime.copy(alpha = 0.65f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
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
                        trailingTopContent?.invoke()
                    }
                }

                Column(
                    modifier = Modifier.fillMaxWidth(0.76f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Black,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.90f),
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                bottomActionContent?.let {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        it()
                    }
                }
            }
        }
    }
}

/**
 * Harmonious, dedicated 16:9 Cinema Reward Player Modal.
 * Plays Coach Karim's unlocked video clip in its native 16:9 frame with zero awkward cropping,
 * soft editorial framing, and Karim's reward quote right beneath.
 */
@Composable
fun CoachVideoRewardDialog(
    scene: CoachScene,
    onDismiss: () -> Unit,
    onEquipScene: (() -> Unit)? = null
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp),
            shape = RoundedCornerShape(30.dp),
            color = Color(0xFF101513),
            border = BorderStroke(1.dp, VoltLime.copy(alpha = 0.40f)),
            shadowElevation = 18.dp
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header: Reward badge + Close button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(100.dp),
                        color = VoltLime.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, VoltLime.copy(alpha = 0.45f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                Icons.Default.EmojiEvents,
                                contentDescription = null,
                                tint = VoltLime,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = scene.moodTag.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Black,
                                color = VoltLime
                            )
                        }
                    }

                    Surface(
                        onClick = onDismiss,
                        shape = CircleShape,
                        color = Color(0xFF1D2622)
                    ) {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = "Fermer",
                            tint = Color.White,
                            modifier = Modifier.padding(7.dp).size(18.dp)
                        )
                    }
                }

                // True native 16:9 Cinema Frame (zero distortion, zero background clutter!)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .clip(RoundedCornerShape(22.dp))
                        .background(Color(0xFF070A09))
                        .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(22.dp))
                ) {
                    Image(
                        painter = painterResource(id = scene.drawableRes),
                        contentDescription = scene.labelFr,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                    scene.videoRes?.let { resId ->
                        LoopingRawVideoBackground(
                            rawResId = resId,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    // Subtle bottom vignette for cinema polish
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    0.0f to Color.Transparent,
                                    0.78f to Color.Transparent,
                                    1.0f to Color(0x66070A09)
                                )
                            )
                    )
                }

                // Reward title + Karim's quote
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(
                        text = scene.rewardId?.titleFr ?: scene.labelFr,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Black,
                        color = Color.White
                    )
                    if (scene.rewardQuoteFr.isNotBlank()) {
                        Text(
                            text = scene.rewardQuoteFr,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.84f)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (onEquipScene != null) {
                        OutlinedButton(
                            onClick = {
                                onEquipScene()
                                onDismiss()
                            },
                            shape = RoundedCornerShape(100.dp),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Épingler", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                    Button(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(100.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = VoltLime,
                            contentColor = OnVoltLime
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Fermer", fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }
    }
}

@Composable
fun CoachSpeechStrip(
    mood: CoachMood,
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    sceneOverride: CoachScene? = null
) {
    val accent = when (mood) {
        CoachMood.STRICT -> CoralFlame
        CoachMood.FIRE -> SolarAmber
        CoachMood.PROUD -> MintSpark
        CoachMood.DEFAULT -> MaterialTheme.colorScheme.primary
    }
    val drawable = sceneOverride?.drawableRes ?: coachDrawableForMood(mood)

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.30f))
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Image(
                painter = painterResource(id = drawable),
                contentDescription = title,
                modifier = Modifier
                    .size(54.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .border(1.5.dp, accent, RoundedCornerShape(16.dp)),
                contentScale = ContentScale.Crop,
                alignment = Alignment.TopCenter
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(accent)
                    )
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = accent
                    )
                }
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

/**
 * Gamified Trophy Gallery Sheet displaying Karim's unlockable bonus scenes and live progress.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CoachTrophyGallerySheet(
    rewardsState: CoachRewardsState,
    onDismiss: () -> Unit,
    onSelectUnlockedScene: (CoachScene) -> Unit,
    onPlaySceneClip: ((CoachScene) -> Unit)? = null
) {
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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        Icons.Default.EmojiEvents,
                        contentDescription = null,
                        tint = SolarAmber,
                        modifier = Modifier.size(24.dp)
                    )
                    Column {
                        Text(
                            text = "Scènes bonus de Karim",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Black
                        )
                        Text(
                            text = "Réussis tes objectifs pour débloquer ses photos & clips.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(100.dp),
                    color = SolarAmber.copy(alpha = 0.16f)
                ) {
                    Text(
                        text = "${rewardsState.unlockedCount}/${rewardsState.totalCount}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Black,
                        color = SolarAmber,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            rewardsState.rewards.forEach { status ->
                RewardSceneCard(
                    status = status,
                    onEquip = { scene ->
                        onSelectUnlockedScene(scene)
                        onDismiss()
                    },
                    onPlayClip = { scene ->
                        onDismiss()
                        onPlaySceneClip?.invoke(scene)
                    }
                )
            }
        }
    }
}

@Composable
private fun RewardSceneCard(
    status: CoachRewardStatus,
    onEquip: (CoachScene) -> Unit,
    onPlayClip: (CoachScene) -> Unit
) {
    val reward = status.reward
    val scene = CoachScene.forReward(reward)

    if (status.isUnlocked && reward.hasArtworkReady && scene != null) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(156.dp),
            shape = RoundedCornerShape(24.dp),
            color = Color(0xFF0E1311),
            border = BorderStroke(1.5.dp, VoltLime.copy(alpha = 0.55f))
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Image(
                    painter = painterResource(id = scene.drawableRes),
                    contentDescription = reward.titleFr,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                    alignment = Alignment.TopEnd
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                0.0f to Color(0xF2090C0B),
                                0.56f to Color(0xBF090C0B),
                                1.0f to Color(0x18090C0B)
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = VoltLime,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "DÉBLOQUÉ · ${reward.badgeFr.uppercase()}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Black,
                                color = VoltLime
                            )
                        }
                        if (scene.videoRes != null) {
                            Surface(
                                shape = RoundedCornerShape(100.dp),
                                color = Color(0xCC0A0D0C),
                                border = BorderStroke(1.dp, VoltLime.copy(alpha = 0.6f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Icon(
                                        Icons.Default.PlayArrow,
                                        contentDescription = null,
                                        tint = VoltLime,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Text(
                                        text = "CLIP 16:9",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Black,
                                        color = VoltLime
                                    )
                                }
                            }
                        }
                    }

                    Column(
                        modifier = Modifier.fillMaxWidth(0.76f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = reward.titleFr,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Black,
                            color = Color.White
                        )
                        Text(
                            text = reward.challengeShortFr,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.80f)
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (scene.videoRes != null) {
                            Button(
                                onClick = { onPlayClip(scene) },
                                shape = RoundedCornerShape(100.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = VoltLime,
                                    contentColor = OnVoltLime
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                modifier = Modifier.height(34.dp)
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(3.dp))
                                Text(
                                    text = "Voir le clip",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                        Surface(
                            onClick = { onEquip(scene) },
                            shape = RoundedCornerShape(100.dp),
                            color = if (scene.videoRes == null) VoltLime else Color(0xCC16201B),
                            border = if (scene.videoRes != null) BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)) else null
                        ) {
                            Text(
                                text = "Afficher",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (scene.videoRes == null) OnVoltLime else Color.White,
                                modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
            }
        }
    } else {
        val accent = if (status.isUnlocked) MintSpark else SolarAmber
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(
                1.dp,
                if (status.isUnlocked) MintSpark.copy(alpha = 0.45f)
                else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
            )
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(accent.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = when {
                                status.isUnlocked && !reward.hasArtworkReady -> Icons.Default.Schedule
                                else -> Icons.Default.Lock
                            },
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = reward.titleFr,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = reward.challengeShortFr,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(100.dp),
                        color = accent.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = if (status.isUnlocked) "Débloqué ✓" else "${(status.progress * 100).toInt()}%",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = accent,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }

                Text(
                    text = reward.teaserTauntFr,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f)
                )

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(RoundedCornerShape(100.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(status.progress.coerceIn(0.03f, 1f))
                                .height(7.dp)
                                .clip(RoundedCornerShape(100.dp))
                                .background(accent)
                        )
                    }
                    Text(
                        text = status.progressLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = accent
                    )
                }
            }
        }
    }
}
