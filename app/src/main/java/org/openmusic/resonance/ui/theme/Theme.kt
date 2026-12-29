package org.openmusic.resonance.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import org.openmusic.resonance.data.model.ThemeMode

// Sharp rectangular paper-dossier shapes (0–2dp corners)
val DossierShapes = Shapes(
    extraSmall = RoundedCornerShape(0.dp),
    small = RoundedCornerShape(0.dp),
    medium = RoundedCornerShape(2.dp),
    large = RoundedCornerShape(2.dp),
    extraLarge = RoundedCornerShape(2.dp)
)

private fun buildDarkScheme(accent: Color) = darkColorScheme(
    primary = StampOrange,
    onPrimary = InkDark,
    primaryContainer = StampOrange.copy(alpha = 0.2f),
    onPrimaryContainer = StampOrange,
    secondary = StampSage,
    onSecondary = InkDark,
    tertiary = StampGreen,
    background = DeskCharcoal,
    onBackground = ChalkWhite,
    surface = DeskTealDeep,
    onSurface = ChalkWhite,
    surfaceVariant = PaperBase,
    onSurfaceVariant = InkDark,
    outline = ChalkWhite.copy(alpha = 0.28f),
    outlineVariant = InkMuted.copy(alpha = 0.55f)
)

private fun buildLightScheme(accent: Color) = lightColorScheme(
    primary = StampOrangeDeep,
    onPrimary = ChalkWhite,
    primaryContainer = StampOrange.copy(alpha = 0.18f),
    onPrimaryContainer = InkDark,
    secondary = StampGreen,
    onSecondary = ChalkWhite,
    tertiary = StampRed,
    background = PaperBase,
    onBackground = InkDark,
    surface = PaperBright,
    onSurface = InkDark,
    surfaceVariant = PaperDark,
    onSurfaceVariant = InkMuted,
    outline = InkDark,
    outlineVariant = InkMuted
)

@Composable
fun ResonanceTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    accentColor: Color = StampOrange,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val colors = if (isDark) buildDarkScheme(accentColor) else buildLightScheme(accentColor)

    MaterialTheme(
        colorScheme = colors,
        typography = ResonanceTypography,
        shapes = DossierShapes,
        content = content
    )
}
