package app.bouffetrack.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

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

private val BouffetrackTypography = Typography(
    headlineMedium = TextStyle(
        fontWeight = FontWeight.ExtraBold,
        fontSize = 26.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.5).sp
    ),
    headlineSmall = TextStyle(
        fontWeight = FontWeight.ExtraBold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.3).sp
    ),
    titleLarge = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.2).sp
    ),
    titleMedium = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    titleSmall = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodyLarge = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodySmall = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 12.5.sp,
        lineHeight = 18.sp
    ),
    labelLarge = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.5.sp,
        lineHeight = 18.sp
    ),
    labelMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelSmall = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp
    )
)

@Composable
fun BouffetrackTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = BouffetrackTypography,
        content = content
    )
}
