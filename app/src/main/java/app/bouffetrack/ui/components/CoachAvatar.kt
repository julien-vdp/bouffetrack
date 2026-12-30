package app.bouffetrack.ui.components

import androidx.annotation.DrawableRes
import androidx.annotation.RawRes
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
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
    @RawRes val videoRes: Int? = null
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
        videoRes = R.raw.video_coach_karim_shower
    ),
    FOOTBALL(
        drawableRes = R.drawable.img_coach_karim_football,
        labelFr = "Retour de foot",
        moodTag = "Bonus Après-match",
        rewardId = CoachRewardId.FOOTBALL,
        videoRes = R.raw.video_coach_karim_football
    ),
    RUNNING(R.drawable.img_coach_karim_running, "Retour footing", "Bonus Footing", CoachRewardId.RUNNING_SWEAT),
    GYM(R.drawable.img_coach_karim_gym, "Torse nu salle", "Bonus Muscu", CoachRewardId.GYM_SHIRTLESS),
    KITCHEN(R.drawable.img_coach_karim_kitchen, "Chef en tablier", "Bonus Cuisine", CoachRewardId.KITCHEN_APRON),
    RECOVERY(R.drawable.img_coach_karim_recovery, "Détente soir", "Bonus Récup", CoachRewardId.RECOVERY_NIGHT);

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
 * Full-bleed Material 3 Expressive cinematic Coach Karim hero banner.
 * The dark directional scrim keeps text ultra-legible on the left while Karim shines on the right.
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
            // Static poster image underneath (instant render + smooth Ken Burns fallback when no video)
            val useKenBurns = scene.rewardId != null && scene.videoRes == null
            val imageScale = if (useKenBurns) {
                val transition = rememberInfiniteTransition(label = "karimCinemagraph")
                val scale by transition.animateFloat(
                    initialValue = 1.0f,
                    targetValue = 1.07f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(durationMillis = 7500, easing = LinearEasing),
                        repeatMode = RepeatMode.Reverse
                    ),
                    label = "karimScale"
                )
                scale
            } else {
                1.0f
            }

            Image(
                painter = painterResource(id = scene.drawableRes),
                contentDescription = title,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer(scaleX = imageScale, scaleY = imageScale),
                contentScale = ContentScale.Crop,
                alignment = Alignment.TopEnd
            )

            // Real Runway silent looping video seamlessly fading in over the poster!
            scene.videoRes?.let { resId ->
                LoopingRawVideoBackground(
                    rawResId = resId,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            0.0f to Color(0xF0090C0B),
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
                    trailingTopContent?.invoke()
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
    onSelectUnlockedScene: (CoachScene) -> Unit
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
                            text = "Réussis tes objectifs pour débloquer ses photos spéciales.",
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
                    }
                )
            }
        }
    }
}

@Composable
private fun RewardSceneCard(
    status: CoachRewardStatus,
    onEquip: (CoachScene) -> Unit
) {
    val reward = status.reward
    val scene = CoachScene.forReward(reward)

    if (status.isUnlocked && reward.hasArtworkReady && scene != null) {
        // Unlocked & playable reward scene card!
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(152.dp),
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
                scene.videoRes?.let { resId ->
                    LoopingRawVideoBackground(
                        rawResId = resId,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                0.0f to Color(0xF0090C0B),
                                0.55f to Color(0xBF090C0B),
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
                                        text = "VIDÉO",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Black,
                                        color = VoltLime
                                    )
                                }
                            }
                        }
                    }

                    Column(
                        modifier = Modifier.fillMaxWidth(0.75f),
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

                    Button(
                        onClick = { onEquip(scene) },
                        shape = RoundedCornerShape(100.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = VoltLime,
                            contentColor = OnVoltLime
                        ),
                        modifier = Modifier.height(34.dp)
                    ) {
                        Text(
                            text = "Afficher Karim",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }
    } else {
        // Locked (or pre-unlocked upcoming photo) mystery card with live progress bar!
        val accent = when {
            status.isUnlocked -> MintSpark
            else -> SolarAmber
        }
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
                            text = if (status.isUnlocked) "Photo bientôt ✓" else "${(status.progress * 100).toInt()}%",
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

                // Progress bar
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
