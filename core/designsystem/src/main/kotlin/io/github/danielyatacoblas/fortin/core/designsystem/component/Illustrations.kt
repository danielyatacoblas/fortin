// Illustration geometry: proportions of the drawing, not tunable constants.
@file:Suppress("MagicNumber")

package io.github.danielyatacoblas.fortin.core.designsystem.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.danielyatacoblas.fortin.core.designsystem.theme.FortinTheme

/** Original vector illustrations for the onboarding (drawn in code, no external assets). */
enum class Illustration { CHIP, NO_CLOUD, ON_DEVICE_AI }

@Composable
fun OnboardingIllustration(kind: Illustration, modifier: Modifier = Modifier, size: Dp = 240.dp) {
    val c = FortinTheme.colors
    val gradient = brandGradient(c.meshViolet, c.meshBlue, c.meshPink)
    Canvas(modifier.size(size)) {
        drawCircle(c.meshViolet.copy(alpha = 0.10f), radius = this.size.minDimension * 0.48f)
        drawCircle(
            c.meshPink.copy(alpha = 0.10f),
            radius = this.size.minDimension * 0.2f,
            center = Offset(this.size.width * 0.82f, this.size.height * 0.2f),
        )
        when (kind) {
            Illustration.CHIP -> chip(gradient, c.card, c.ink)
            Illustration.NO_CLOUD -> noCloud(gradient, c.card, c.ink, c.danger)
            Illustration.ON_DEVICE_AI -> onDeviceAi(gradient, c.card, c.ink, c.meshViolet)
        }
    }
}

private fun DrawScope.chip(gradient: Brush, card: Color, ink: Color) {
    val s = size.minDimension
    val body = Size(s * 0.46f, s * 0.46f)
    val topLeft = Offset((size.width - body.width) / 2, (size.height - body.height) / 2)
    val pin = s * 0.05f
    for (i in 0..3) {
        val d = body.width * (0.17f + i * 0.22f)
        drawRoundRect(ink, Offset(topLeft.x + d - pin / 4, topLeft.y - pin), Size(pin / 2, pin), CornerRadius(4f))
        drawRoundRect(
            ink,
            Offset(topLeft.x + d - pin / 4, topLeft.y + body.height),
            Size(pin / 2, pin),
            CornerRadius(4f),
        )
        drawRoundRect(ink, Offset(topLeft.x - pin, topLeft.y + d - pin / 4), Size(pin, pin / 2), CornerRadius(4f))
        drawRoundRect(
            ink,
            Offset(topLeft.x + body.width, topLeft.y + d - pin / 4),
            Size(pin, pin / 2),
            CornerRadius(4f),
        )
    }
    drawRoundRect(gradient, topLeft, body, CornerRadius(s * 0.06f))
    val keyCenter = Offset(size.width / 2, size.height / 2 - s * 0.03f)
    drawCircle(card, radius = s * 0.07f, center = keyCenter)
    drawRoundRect(card, Offset(keyCenter.x - s * 0.025f, keyCenter.y), Size(s * 0.05f, s * 0.12f), CornerRadius(8f))
}

private fun DrawScope.noCloud(gradient: Brush, card: Color, ink: Color, danger: Color) {
    val s = size.minDimension
    val phone = Size(s * 0.34f, s * 0.6f)
    val tl = Offset(size.width * 0.18f, (size.height - phone.height) / 2 + s * 0.04f)
    drawRoundRect(ink, tl, phone, CornerRadius(s * 0.06f))
    drawRoundRect(
        gradient,
        Offset(tl.x + s * 0.02f, tl.y + s * 0.04f),
        Size(phone.width - s * 0.04f, phone.height - s * 0.08f),
        CornerRadius(s * 0.04f),
    )
    drawCircle(card, radius = s * 0.05f, center = Offset(tl.x + phone.width / 2, tl.y + phone.height / 2))
    val cloud = Offset(size.width * 0.72f, size.height * 0.32f)
    drawCircle(card, s * 0.08f, cloud)
    drawCircle(card, s * 0.06f, Offset(cloud.x - s * 0.08f, cloud.y + s * 0.03f))
    drawCircle(card, s * 0.06f, Offset(cloud.x + s * 0.08f, cloud.y + s * 0.03f))
    drawRoundRect(card, Offset(cloud.x - s * 0.13f, cloud.y + s * 0.02f), Size(s * 0.26f, s * 0.07f), CornerRadius(20f))
    drawLine(
        danger,
        Offset(cloud.x - s * 0.15f, cloud.y - s * 0.09f),
        Offset(cloud.x + s * 0.15f, cloud.y + s * 0.13f),
        strokeWidth = s * 0.02f,
    )
    drawLine(
        ink.copy(alpha = 0.25f),
        Offset(tl.x + phone.width + s * 0.03f, cloud.y + s * 0.06f),
        Offset(cloud.x - s * 0.16f, cloud.y + s * 0.06f),
        strokeWidth = s * 0.012f,
        pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(10f, 10f)),
    )
}

private fun DrawScope.onDeviceAi(gradient: Brush, card: Color, ink: Color, accent: Color) {
    val s = size.minDimension
    drawRoundRect(
        card,
        Offset(size.width * 0.14f, size.height * 0.26f),
        Size(s * 0.5f, s * 0.16f),
        CornerRadius(s * 0.06f),
    )
    drawRoundRect(
        gradient,
        Offset(size.width * 0.36f, size.height * 0.48f),
        Size(s * 0.5f, s * 0.2f),
        CornerRadius(s * 0.07f),
    )
    for (i in 0..2) {
        drawRoundRect(
            ink.copy(alpha = 0.2f),
            Offset(size.width * 0.2f, size.height * (0.3f + i * 0.035f)),
            Size(s * (0.36f - i * 0.08f), s * 0.016f),
            CornerRadius(6f),
        )
        drawRoundRect(
            card.copy(alpha = 0.85f),
            Offset(size.width * 0.42f, size.height * (0.53f + i * 0.04f)),
            Size(s * (0.36f - i * 0.06f), s * 0.018f),
            CornerRadius(6f),
        )
    }
    sparkle(Offset(size.width * 0.8f, size.height * 0.28f), s * 0.06f, accent)
    sparkle(Offset(size.width * 0.22f, size.height * 0.72f), s * 0.04f, accent)
    drawCircle(accent, s * 0.012f, Offset(size.width * 0.7f, size.height * 0.8f), style = Stroke(4f))
}

private fun DrawScope.sparkle(center: Offset, r: Float, color: Color) {
    drawLine(color, Offset(center.x - r, center.y), Offset(center.x + r, center.y), strokeWidth = r * 0.3f)
    drawLine(color, Offset(center.x, center.y - r), Offset(center.x, center.y + r), strokeWidth = r * 0.3f)
}
