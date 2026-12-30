package app.bouffetrack.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val LightColors = lightColorScheme(
    primary = SageGreen,
    onPrimary = Color.White,
    primaryContainer = SageContainer,
    onPrimaryContainer = OnSageContainer,
    secondary = SlateBlue,
    onSecondary = Color.White,
    tertiary = Terracotta,
    onTertiary = Color.White,
    background = Color(0xFFF7F9F6),
    surface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFFE9EFEA)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF8FD99F),
    onPrimary = Color(0xFF003917),
    primaryContainer = Color(0xFF14522B),
    onPrimaryContainer = Color(0xFFD7F2DC),
    secondary = Color(0xFFA7CBE5),
    onSecondary = Color(0xFF0D344A),
    tertiary = Color(0xFFFFB59C),
    onTertiary = Color(0xFF561F0B),
    background = Color(0xFF111412),
    surface = Color(0xFF181D19),
    surfaceVariant = Color(0xFF252D27)
)

@Composable
fun BouffetrackTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColors
        else -> LightColors
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography(),
        content = content
    )
}
