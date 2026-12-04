package io.github.danielyatacoblas.fortin.core.designsystem.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.googlefonts.Font
import androidx.compose.ui.text.googlefonts.GoogleFont
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.googlefonts.R as GoogleFontsR

/**
 * Plus Jakarta Sans through Google Play services' downloadable fonts provider. Play services
 * fetches and caches the font: the app itself still has no INTERNET permission. If the provider
 * is missing (no Play services) Compose falls back to the system sans-serif.
 */
private val provider = GoogleFont.Provider(
    providerAuthority = "com.google.android.gms.fonts",
    providerPackage = "com.google.android.gms",
    certificates = GoogleFontsR.array.com_google_android_gms_fonts_certs,
)

private val jakarta = GoogleFont("Plus Jakarta Sans")

val PlusJakartaSans = FontFamily(
    Font(jakarta, provider, FontWeight.Normal),
    Font(jakarta, provider, FontWeight.Medium),
    Font(jakarta, provider, FontWeight.SemiBold),
    Font(jakarta, provider, FontWeight.Bold),
    Font(jakarta, provider, FontWeight.ExtraBold),
)

private fun style(size: Int, weight: FontWeight, line: Int, tracking: Float = 0f) = TextStyle(
    fontFamily = PlusJakartaSans,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = line.sp,
    letterSpacing = tracking.sp,
)

val FortinTypography = Typography(
    displayLarge = style(52, FontWeight.ExtraBold, 58, -1.5f),
    displayMedium = style(42, FontWeight.ExtraBold, 48, -1f),
    displaySmall = style(34, FontWeight.Bold, 40, -0.8f),
    headlineLarge = style(30, FontWeight.Bold, 36, -0.6f),
    headlineMedium = style(26, FontWeight.Bold, 32, -0.4f),
    headlineSmall = style(22, FontWeight.Bold, 28, -0.2f),
    titleLarge = style(20, FontWeight.Bold, 26),
    titleMedium = style(16, FontWeight.SemiBold, 22),
    titleSmall = style(14, FontWeight.SemiBold, 20),
    bodyLarge = style(16, FontWeight.Normal, 24),
    bodyMedium = style(14, FontWeight.Normal, 20),
    bodySmall = style(12, FontWeight.Normal, 16),
    labelLarge = style(14, FontWeight.SemiBold, 20, 0.1f),
    labelMedium = style(12, FontWeight.SemiBold, 16, 0.2f),
    labelSmall = style(11, FontWeight.Medium, 14, 0.3f),
)
