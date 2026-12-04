package io.github.danielyatacoblas.fortin.core.designsystem.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/** Raw palette. Screens never use these directly: they go through [FortinColors] or the M3 scheme. */
object FortinPalette {
    val Canvas = Color(0xFFF4F5FA)
    val Surface = Color(0xFFFFFFFF)
    val Ink = Color(0xFF0E0F1A)
    val InkSoft = Color(0xFF5B5F73)
    val Hairline = Color(0xFFE6E8F0)

    val Violet = Color(0xFF7050F5) // 5.05:1 with white text (AA)
    val Blue = Color(0xFF4C8DFF)
    val Pink = Color(0xFFFF6FB1)
    val Peach = Color(0xFFFFB36B)
    val Mint = Color(0xFF3DD6A3)

    val Success = Color(0xFF16804A) // 4.57:1 on canvas (AA)
    val Warning = Color(0xFF9A5800) // 5.12:1 on canvas (AA)
    val Danger = Color(0xFFD93A4A)

    val NightCanvas = Color(0xFF0E0F16)
    val NightSurface = Color(0xFF181A24)
    val NightSurfaceHigh = Color(0xFF222534)
    val NightInk = Color(0xFFF2F3F8)
    val NightInkSoft = Color(0xFFA3A7BC)
    val NightHairline = Color(0xFF2B2E3E)
}

object FortinSpacing {
    val xs = 4.dp
    val s = 8.dp
    val m = 12.dp
    val l = 16.dp
    val xl = 24.dp
    val xxl = 32.dp
    val screen = 20.dp
}

object FortinRadius {
    val tile = 14.dp
    val button = 18.dp
    val card = 24.dp
    val hero = 32.dp
}

val FortinShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(FortinRadius.tile),
    medium = RoundedCornerShape(FortinRadius.button),
    large = RoundedCornerShape(FortinRadius.card),
    extraLarge = RoundedCornerShape(FortinRadius.hero),
)
