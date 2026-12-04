package io.github.danielyatacoblas.fortin.core.designsystem.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/** Brand colors that Material 3 has no slot for. Read with `FortinTheme.colors`. */
@Immutable
data class FortinColors(
    val canvas: Color,
    val card: Color,
    val ink: Color,
    val inkSoft: Color,
    val hairline: Color,
    val primaryButton: Color,
    val onPrimaryButton: Color,
    val meshViolet: Color,
    val meshBlue: Color,
    val meshPink: Color,
    val meshBase: Color,
    val success: Color,
    val warning: Color,
    val danger: Color,
    val isDark: Boolean,
)

private val LightFortin = FortinColors(
    canvas = FortinPalette.Canvas,
    card = FortinPalette.Surface,
    ink = FortinPalette.Ink,
    inkSoft = FortinPalette.InkSoft,
    hairline = FortinPalette.Hairline,
    primaryButton = FortinPalette.Ink,
    onPrimaryButton = Color.White,
    meshViolet = FortinPalette.Violet,
    meshBlue = FortinPalette.Blue,
    meshPink = FortinPalette.Pink,
    meshBase = Color(0xFF5B3FE0),
    success = FortinPalette.Success,
    warning = FortinPalette.Warning,
    danger = FortinPalette.Danger,
    isDark = false,
)

private val DarkFortin = FortinColors(
    canvas = FortinPalette.NightCanvas,
    card = FortinPalette.NightSurface,
    ink = FortinPalette.NightInk,
    inkSoft = FortinPalette.NightInkSoft,
    hairline = FortinPalette.NightHairline,
    primaryButton = Color.White,
    onPrimaryButton = FortinPalette.Ink,
    meshViolet = Color(0xFF6A4BF0),
    meshBlue = Color(0xFF3A74E8),
    meshPink = Color(0xFFE0559A),
    meshBase = Color(0xFF2A1E73),
    success = Color(0xFF4FD08A),
    warning = Color(0xFFFFB35C),
    danger = Color(0xFFFF6B78),
    isDark = true,
)

private val LightScheme = lightColorScheme(
    primary = FortinPalette.Violet,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFEAE4FF),
    onPrimaryContainer = Color(0xFF24145F),
    secondary = FortinPalette.Blue,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE1ECFF),
    onSecondaryContainer = Color(0xFF0E2A5C),
    tertiary = FortinPalette.Pink,
    tertiaryContainer = Color(0xFFFFE3F0),
    onTertiaryContainer = Color(0xFF5C0D33),
    background = FortinPalette.Canvas,
    onBackground = FortinPalette.Ink,
    surface = FortinPalette.Canvas,
    onSurface = FortinPalette.Ink,
    surfaceVariant = Color(0xFFECEEF5),
    onSurfaceVariant = FortinPalette.InkSoft,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color.White,
    surfaceContainer = Color.White,
    surfaceContainerHigh = Color(0xFFF0F1F7),
    surfaceContainerHighest = Color(0xFFE8EAF2),
    outline = Color(0xFFCDD0DD),
    outlineVariant = FortinPalette.Hairline,
    error = FortinPalette.Danger,
    errorContainer = Color(0xFFFFE1E4),
    onErrorContainer = Color(0xFF5C0A14),
)

private val DarkScheme = darkColorScheme(
    primary = Color(0xFFB7A6FF),
    onPrimary = Color(0xFF24145F),
    primaryContainer = Color(0xFF3A2A8F),
    onPrimaryContainer = Color(0xFFEAE4FF),
    secondary = Color(0xFF9DBEFF),
    secondaryContainer = Color(0xFF1C3A73),
    onSecondaryContainer = Color(0xFFE1ECFF),
    tertiary = Color(0xFFFF9CCB),
    tertiaryContainer = Color(0xFF6B1F45),
    onTertiaryContainer = Color(0xFFFFE3F0),
    background = FortinPalette.NightCanvas,
    onBackground = FortinPalette.NightInk,
    surface = FortinPalette.NightCanvas,
    onSurface = FortinPalette.NightInk,
    surfaceVariant = FortinPalette.NightSurfaceHigh,
    onSurfaceVariant = FortinPalette.NightInkSoft,
    surfaceContainerLowest = FortinPalette.NightSurface,
    surfaceContainerLow = FortinPalette.NightSurface,
    surfaceContainer = FortinPalette.NightSurface,
    surfaceContainerHigh = FortinPalette.NightSurfaceHigh,
    surfaceContainerHighest = Color(0xFF2C3042),
    outline = Color(0xFF4A4E63),
    outlineVariant = FortinPalette.NightHairline,
    error = Color(0xFFFF6B78),
    errorContainer = Color(0xFF5C1520),
    onErrorContainer = Color(0xFFFFE1E4),
)

private val LocalFortinColors = staticCompositionLocalOf { LightFortin }

@Composable
fun FortinTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalFortinColors provides if (darkTheme) DarkFortin else LightFortin) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkScheme else LightScheme,
            typography = FortinTypography,
            shapes = FortinShapes,
            content = content,
        )
    }
}

object FortinTheme {
    val colors: FortinColors
        @Composable get() = LocalFortinColors.current
}
