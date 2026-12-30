package app.bouffetrack.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = ForestDeep,
    onPrimary = Color.White,
    primaryContainer = SageContainer,
    onPrimaryContainer = OnSageContainer,
    secondary = SlateBlue,
    onSecondary = Color.White,
    tertiary = Terracotta,
    onTertiary = Color.White,
    background = WarmCream,
    onBackground = Color(0xFF161D18),
    surface = WarmSurface,
    onSurface = Color(0xFF161D18),
    surfaceVariant = WarmSurfaceVariant,
    onSurfaceVariant = Color(0xFF566057),
    outlineVariant = WarmOutline
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF8FD99F),
    onPrimary = Color(0xFF003917),
    primaryContainer = Color(0xFF1B4D2E),
    onPrimaryContainer = Color(0xFFDDF3E4),
    secondary = Color(0xFFA7CBE5),
    onSecondary = Color(0xFF0D344A),
    tertiary = Color(0xFFFFB59C),
    onTertiary = Color(0xFF561F0B),
    background = DarkForestBg,
    onBackground = Color(0xFFEEF3EF),
    surface = DarkForestSurface,
    onSurface = Color(0xFFEEF3EF),
    surfaceVariant = DarkForestSurfaceVar,
    onSurfaceVariant = Color(0xFFA3B0A7),
    outlineVariant = Color(0xFF2D3A31)
)

@Composable
fun BouffetrackTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = Typography(),
        content = content
    )
}
