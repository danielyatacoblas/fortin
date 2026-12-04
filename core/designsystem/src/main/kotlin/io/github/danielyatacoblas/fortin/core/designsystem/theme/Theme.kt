package io.github.danielyatacoblas.fortin.core.designsystem.theme

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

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

internal val LightFortin = FortinColors(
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

internal val DarkFortin = FortinColors(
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

internal val LightScheme = lightColorScheme(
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

internal val DarkScheme = darkColorScheme(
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

/**
 * Fortín theme. [darkTheme] comes from the user's choice (system, light or dark). With [dynamicColor]
 * on Android 12+, Material You colors from the wallpaper replace the brand palette. Every color animates
 * when the theme changes, so switching in Settings cross-fades instead of flashing.
 */
@Composable
fun FortinTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val useDynamic = dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val context = LocalContext.current
    val scheme = when {
        useDynamic && darkTheme -> dynamicDarkColorScheme(context)
        useDynamic -> dynamicLightColorScheme(context)
        darkTheme -> DarkScheme
        else -> LightScheme
    }
    val brand = when {
        useDynamic -> fortinColorsFrom(scheme, darkTheme)
        darkTheme -> DarkFortin
        else -> LightFortin
    }
    val colors = brand.animated()
    CompositionLocalProvider(LocalFortinColors provides colors) {
        MaterialTheme(
            colorScheme = scheme.animated(),
            typography = FortinTypography,
            shapes = FortinShapes,
        ) {
            // Text outside a Surface reads LocalContentColor, which defaults to black: set it to the
            // theme's ink so every screen is legible in dark mode without wrapping it in a Surface.
            CompositionLocalProvider(LocalContentColor provides colors.ink, content = content)
        }
    }
}

/** Brand slots derived from a Material You scheme, so the mesh card and tiles follow the wallpaper too. */
internal fun fortinColorsFrom(scheme: ColorScheme, dark: Boolean): FortinColors {
    val base = if (dark) DarkFortin else LightFortin
    return base.copy(
        canvas = scheme.background,
        card = if (dark) scheme.surfaceContainer else scheme.surfaceContainerLowest,
        ink = scheme.onSurface,
        inkSoft = scheme.onSurfaceVariant,
        hairline = scheme.outlineVariant,
        primaryButton = scheme.onSurface,
        onPrimaryButton = scheme.surface,
        meshViolet = if (dark) scheme.inversePrimary else scheme.primary,
        meshBlue = if (dark) scheme.primaryContainer else scheme.secondary,
        meshPink = if (dark) scheme.tertiaryContainer else scheme.tertiary,
        meshBase = if (dark) scheme.primaryContainer else scheme.primary,
        danger = scheme.error,
    )
}

@Composable
private fun Color.animated(): Color = animateColorAsState(this, tween(THEME_FADE_MS), label = "theme").value

@Composable
private fun FortinColors.animated() = copy(
    canvas = canvas.animated(),
    card = card.animated(),
    ink = ink.animated(),
    inkSoft = inkSoft.animated(),
    hairline = hairline.animated(),
    primaryButton = primaryButton.animated(),
    onPrimaryButton = onPrimaryButton.animated(),
    meshViolet = meshViolet.animated(),
    meshBlue = meshBlue.animated(),
    meshPink = meshPink.animated(),
    meshBase = meshBase.animated(),
    success = success.animated(),
    warning = warning.animated(),
    danger = danger.animated(),
)

@Composable
private fun ColorScheme.animated() = copy(
    primary = primary.animated(),
    onPrimary = onPrimary.animated(),
    primaryContainer = primaryContainer.animated(),
    onPrimaryContainer = onPrimaryContainer.animated(),
    secondary = secondary.animated(),
    onSecondary = onSecondary.animated(),
    secondaryContainer = secondaryContainer.animated(),
    onSecondaryContainer = onSecondaryContainer.animated(),
    tertiary = tertiary.animated(),
    tertiaryContainer = tertiaryContainer.animated(),
    onTertiaryContainer = onTertiaryContainer.animated(),
    background = background.animated(),
    onBackground = onBackground.animated(),
    surface = surface.animated(),
    onSurface = onSurface.animated(),
    surfaceVariant = surfaceVariant.animated(),
    onSurfaceVariant = onSurfaceVariant.animated(),
    surfaceContainerLowest = surfaceContainerLowest.animated(),
    surfaceContainerLow = surfaceContainerLow.animated(),
    surfaceContainer = surfaceContainer.animated(),
    surfaceContainerHigh = surfaceContainerHigh.animated(),
    surfaceContainerHighest = surfaceContainerHighest.animated(),
    outline = outline.animated(),
    outlineVariant = outlineVariant.animated(),
    error = error.animated(),
    errorContainer = errorContainer.animated(),
    onErrorContainer = onErrorContainer.animated(),
)

private const val THEME_FADE_MS = 450

object FortinTheme {
    val colors: FortinColors
        @Composable get() = LocalFortinColors.current
}
