package app.bouffetrack.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.bouffetrack.domain.model.NovaGroup
import app.bouffetrack.domain.model.NutriScore
import app.bouffetrack.ui.theme.CoralFlame
import app.bouffetrack.ui.theme.Nova1Color
import app.bouffetrack.ui.theme.Nova2Color
import app.bouffetrack.ui.theme.Nova3Color
import app.bouffetrack.ui.theme.Nova4Color
import app.bouffetrack.ui.theme.NutriA
import app.bouffetrack.ui.theme.NutriB
import app.bouffetrack.ui.theme.NutriC
import app.bouffetrack.ui.theme.NutriD
import app.bouffetrack.ui.theme.NutriE
import app.bouffetrack.ui.theme.NutriUnknown
import app.bouffetrack.ui.theme.VoltLime
import kotlin.math.roundToInt

fun nutriScoreColor(score: NutriScore): Color = when (score) {
    NutriScore.A -> NutriA
    NutriScore.B -> NutriB
    NutriScore.C -> NutriC
    NutriScore.D -> NutriD
    NutriScore.E -> NutriE
    NutriScore.UNKNOWN -> NutriUnknown
}

fun novaColor(nova: NovaGroup): Color = when (nova) {
    NovaGroup.GROUP_1 -> Nova1Color
    NovaGroup.GROUP_2 -> Nova2Color
    NovaGroup.GROUP_3 -> Nova3Color
    NovaGroup.GROUP_4 -> Nova4Color
    NovaGroup.UNKNOWN -> NutriUnknown
}

@Composable
fun NutriScoreBadge(score: NutriScore, modifier: Modifier = Modifier) {
    if (score == NutriScore.UNKNOWN) return
    val bg = nutriScoreColor(score)
    val textColor = if (score == NutriScore.C) Color(0xFF141816) else Color.White
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(bg)
            .padding(horizontal = 7.dp, vertical = 2.5.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "Nutri ${score.grade}",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.ExtraBold,
            color = textColor
        )
    }
}

@Composable
fun NovaBadge(nova: NovaGroup, modifier: Modifier = Modifier) {
    val num = nova.number ?: return
    val bg = novaColor(nova)
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(bg.copy(alpha = 0.14f))
            .padding(horizontal = 7.dp, vertical = 2.5.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "NOVA $num",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = bg
        )
    }
}

/**
 * Material 3 Expressive spring-animated Calorie Gauge (260° athletic arc).
 */
@Composable
fun CalorieProgressRing(
    consumedKcal: Double,
    goalKcal: Int,
    size: Dp = 136.dp,
    onDarkSurface: Boolean = false,
    modifier: Modifier = Modifier
) {
    val rawProgress = (consumedKcal / goalKcal.coerceAtLeast(1)).toFloat().coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = rawProgress,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "calorieArcProgress"
    )
    val isOver = consumedKcal > goalKcal
    val trackColor = if (onDarkSurface) {
        Color.White.copy(alpha = 0.12f)
    } else {
        MaterialTheme.colorScheme.surfaceContainerHighest
    }
    val activeColor = when {
        isOver -> CoralFlame
        onDarkSurface -> VoltLime
        else -> MaterialTheme.colorScheme.primary
    }
    val mainTextColor = if (onDarkSurface) Color.White else MaterialTheme.colorScheme.onSurface
    val subTextColor = if (onDarkSurface) Color.White.copy(alpha = 0.72f) else MaterialTheme.colorScheme.onSurfaceVariant

    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.size(size)) {
            val stroke = Stroke(width = 13.dp.toPx(), cap = StrokeCap.Round)
            // 260-degree modern athletic gauge
            drawArc(
                color = trackColor,
                startAngle = 140f,
                sweepAngle = 260f,
                useCenter = false,
                style = stroke
            )
            if (animatedProgress > 0.005f) {
                drawArc(
                    color = activeColor,
                    startAngle = 140f,
                    sweepAngle = 260f * animatedProgress,
                    useCenter = false,
                    style = stroke
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "${consumedKcal.roundToInt()}",
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Black,
                color = mainTextColor
            )
            Text(
                text = "/ $goalKcal kcal",
                style = MaterialTheme.typography.labelSmall,
                color = subTextColor
            )
        }
    }
}

@Composable
fun MacroProgressBar(
    label: String,
    currentGrams: Double,
    goalGrams: Int,
    color: Color,
    onDarkSurface: Boolean = false,
    modifier: Modifier = Modifier
) {
    val targetRatio = (currentGrams / goalGrams.coerceAtLeast(1)).toFloat().coerceIn(0f, 1f)
    val animatedRatio by animateFloatAsState(
        targetValue = targetRatio,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "macroBar_$label"
    )
    val labelColor = if (onDarkSurface) Color.White else MaterialTheme.colorScheme.onSurface
    val valueColor = if (onDarkSurface) Color.White.copy(alpha = 0.78f) else MaterialTheme.colorScheme.onSurfaceVariant
    val trackColor = if (onDarkSurface) Color.White.copy(alpha = 0.14f) else color.copy(alpha = 0.16f)

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = labelColor
            )
            Text(
                text = "${currentGrams.roundToInt()}/${goalGrams}g",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = valueColor
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(100.dp))
                .background(trackColor)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animatedRatio)
                    .height(8.dp)
                    .clip(RoundedCornerShape(100.dp))
                    .background(color)
            )
        }
    }
}
