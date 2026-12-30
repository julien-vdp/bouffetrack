package app.bouffetrack.ui.components

import androidx.annotation.DrawableRes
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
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
import app.bouffetrack.R
import app.bouffetrack.domain.util.CoachMood
import app.bouffetrack.ui.theme.CoralFlame
import app.bouffetrack.ui.theme.MintSpark
import app.bouffetrack.ui.theme.SolarAmber
import app.bouffetrack.ui.theme.VoltLime

enum class CoachScene(
    @DrawableRes val drawableRes: Int,
    val labelFr: String,
    val moodTag: String
) {
    SHOWER(R.drawable.img_coach_karim_shower, "Sortie de douche", "Vestiaire"),
    FOOTBALL(R.drawable.img_coach_karim_football, "Retour de foot", "Après-match"),
    DEFAULT(R.drawable.img_coach_karim, "Coach Karim", "En poste"),
    STRICT(R.drawable.img_coach_karim_strict, "Recadrage", "Mode strict"),
    PROUD(R.drawable.img_coach_karim_proud, "Fier de toi", "Validé"),
    FIRE(R.drawable.img_coach_karim_fire, "En feu", "Série")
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
            Image(
                painter = painterResource(id = scene.drawableRes),
                contentDescription = title,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
                alignment = Alignment.TopEnd
            )
            // Directional editorial scrim (left heavy dark -> right clear so Karim pops)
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
            // Subtle bottom scrim for bottom action readability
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
