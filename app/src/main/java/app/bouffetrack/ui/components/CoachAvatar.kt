package app.bouffetrack.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.bouffetrack.R
import app.bouffetrack.domain.util.CoachMood
import app.bouffetrack.ui.theme.Nova1Color
import app.bouffetrack.ui.theme.Terracotta

@DrawableRes
fun coachDrawableForMood(mood: CoachMood): Int = when (mood) {
    CoachMood.DEFAULT -> R.drawable.img_coach_karim
    CoachMood.STRICT -> R.drawable.img_coach_karim_strict
    CoachMood.PROUD -> R.drawable.img_coach_karim_proud
    CoachMood.FIRE -> R.drawable.img_coach_karim_fire
}

@Composable
fun CoachSpeechStrip(
    mood: CoachMood,
    title: String,
    message: String,
    modifier: Modifier = Modifier
) {
    val bgTint = when (mood) {
        CoachMood.STRICT -> Terracotta.copy(alpha = 0.12f)
        CoachMood.PROUD, CoachMood.FIRE -> Nova1Color.copy(alpha = 0.12f)
        CoachMood.DEFAULT -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = bgTint
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Image(
                painter = painterResource(id = coachDrawableForMood(mood)),
                contentDescription = title,
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp)),
                contentScale = ContentScale.Crop
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (mood == CoachMood.STRICT) Terracotta else MaterialTheme.colorScheme.primary
                )
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}
