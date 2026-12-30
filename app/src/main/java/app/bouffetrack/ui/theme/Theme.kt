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

private val ExpressiveDarkColors = darkColorScheme(
    primary = VoltLime,
    onPrimary = OnVoltLime,
    primaryContainer = VoltContainerDark,
    onPrimaryContainer = OnVoltContainerDark,
    secondary = ElectricCyan,
    onSecondary = Color(0xFF002633),
    secondaryContainer = Color(0xFF10303D),
    onSecondaryContainer = Color(0xFFC2EEFF),
    tertiary = CoralFlame,
    onTertiary = Color(0xFF2E0800),
    tertiaryContainer = Color(0xFF3E1810),
    onTertiaryContainer = Color(0xFFFFCFC4),
    background = ObsidianBg,
    onBackground = Color(0xFFF2F6F3),
    surface = ObsidianSurface,
    onSurface = Color(0xFFF2F6F3),
    surfaceVariant = ObsidianSurfaceHigh,
    onSurfaceVariant = Color(0xFF9EACA4),
    surfaceContainerLowest = ObsidianSurfaceLowest,
    surfaceContainerLow = ObsidianSurfaceLow,
    surfaceContainer = ObsidianSurface,
    surfaceContainerHigh = ObsidianSurfaceHigh,
    surfaceContainerHighest = ObsidianSurfaceHighest,
    outline = Color(0xFF44544C),
    outlineVariant = ObsidianOutline,
    error = Color(0xFFFF7A6E),
    onError = Color(0xFF3B0906),
    errorContainer = Color(0xFF4A1815),
    onErrorContainer = Color(0xFFFFDAD6)
)

private val ExpressiveLightColors = lightColorScheme(
    primary = EmeraldExpressive,
    onPrimary = Color.White,
    primaryContainer = EmeraldContainerLight,
    onPrimaryContainer = OnEmeraldContainerLight,
    secondary = Color(0xFF0D6E96),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD6F1FC),
    onSecondaryContainer = Color(0xFF052A3B),
    tertiary = Color(0xFFD94E30),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFE1DA),
    onTertiaryContainer = Color(0xFF3F0E04),
    background = MineralBg,
    onBackground = Color(0xFF111714),
    surface = MineralSurface,
    onSurface = Color(0xFF111714),
    surfaceVariant = MineralSurfaceHigh,
    onSurfaceVariant = Color(0xFF515E56),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = MineralSurfaceLow,
    surfaceContainer = MineralSurface,
    surfaceContainerHigh = MineralSurfaceHigh,
    surfaceContainerHighest = MineralSurfaceHighest,
    outline = Color(0xFF839289),
    outlineVariant = MineralOutline
)

private val ExpressiveTypography = Typography(
    displayMedium = TextStyle(
        fontWeight = FontWeight.Black,
        fontSize = 40.sp,
        lineHeight = 44.sp,
        letterSpacing = (-1.5).sp,
        fontFeatureSettings = "tnum"
    ),
    displaySmall = TextStyle(
        fontWeight = FontWeight.Black,
        fontSize = 32.sp,
        lineHeight = 36.sp,
        letterSpacing = (-1.0).sp,
        fontFeatureSettings = "tnum"
    ),
    headlineLarge = TextStyle(
        fontWeight = FontWeight.ExtraBold,
        fontSize = 28.sp,
        lineHeight = 33.sp,
        letterSpacing = (-0.7).sp
    ),
    headlineMedium = TextStyle(
        fontWeight = FontWeight.ExtraBold,
        fontSize = 24.sp,
        lineHeight = 29.sp,
        letterSpacing = (-0.5).sp,
        fontFeatureSettings = "tnum"
    ),
    headlineSmall = TextStyle(
        fontWeight = FontWeight.ExtraBold,
        fontSize = 21.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.3).sp
    ),
    titleLarge = TextStyle(
        fontWeight = FontWeight.ExtraBold,
        fontSize = 19.sp,
        lineHeight = 24.sp,
        letterSpacing = (-0.2).sp
    ),
    titleMedium = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 16.sp,
        lineHeight = 21.sp
    ),
    titleSmall = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 14.sp,
        lineHeight = 19.sp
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
        lineHeight = 17.sp
    ),
    labelLarge = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 13.5.sp,
        lineHeight = 18.sp
    ),
    labelMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelSmall = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.2.sp
    )
)

@Composable
fun BouffetrackTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) ExpressiveDarkColors else ExpressiveLightColors,
        typography = ExpressiveTypography,
        content = content
    )
}
