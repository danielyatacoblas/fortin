package io.github.danielyatacoblas.fortin.core.designsystem.component

import android.os.Build
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.danielyatacoblas.fortin.core.designsystem.theme.FortinRadius
import io.github.danielyatacoblas.fortin.core.designsystem.theme.FortinTheme

/**
 * Mesh-like gradient: a deep base plus large radial blobs (violet, blue, pink, peach) that drift
 * slowly. On Android 12+ the blob layer is blurred with a RenderEffect for a softer mesh; on
 * Android 11 the radial falloff alone carries the look (graceful fallback).
 */
@Composable
fun MeshGradientCard(
    modifier: Modifier = Modifier,
    radius: Dp = FortinRadius.hero,
    animate: Boolean = true,
    content: @Composable BoxScope.() -> Unit,
) {
    val colors = FortinTheme.colors
    val drift = if (animate) {
        val transition = rememberInfiniteTransition(label = "mesh")
        val value by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(DRIFT_MS), RepeatMode.Reverse),
            label = "drift",
        )
        value
    } else {
        0f
    }
    Box(modifier.clip(RoundedCornerShape(radius))) {
        val blur = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) Modifier.blur(28.dp) else Modifier
        Canvas(Modifier.matchParentSize().then(blur)) {
            drawRect(colors.meshBase)
            blob(colors.meshViolet, 0.12f + 0.08f * drift, 0.15f, 0.85f)
            blob(colors.meshBlue, 0.95f, 0.05f + 0.1f * drift, 0.75f)
            blob(colors.meshPink, 0.78f - 0.1f * drift, 1.05f, 0.8f)
            blob(Color(0xFFFFB36B).copy(alpha = 0.55f), 0.05f, 1.0f - 0.08f * drift, 0.45f)
            blob(Color.White.copy(alpha = 0.18f), 0.3f, -0.1f, 0.5f)
            // Ink veil: keeps white text at AA (>= 3:1 large, >= 4.5:1 on most of the card) on every blob.
            drawRect(MESH_SCRIM)
        }
        content()
    }
}

/** Alpha of the dark veil drawn over the mesh blobs; checked by `ContrastTest`. */
const val MESH_SCRIM_ALPHA = 0.25f
private val MESH_SCRIM = Color.Black.copy(alpha = MESH_SCRIM_ALPHA)

private fun DrawScope.blob(color: Color, x: Float, y: Float, radiusFraction: Float) {
    val center = Offset(size.width * x, size.height * y)
    val radius = size.maxDimension * radiusFraction
    drawCircle(
        Brush.radialGradient(listOf(color, color.copy(alpha = 0f)), center = center, radius = radius),
        radius,
        center,
    )
}

/** Linear brand gradient for small accents (shield, avatars, progress). */
fun brandGradient(violet: Color, blue: Color, pink: Color): Brush = Brush.linearGradient(listOf(violet, blue, pink))

private const val DRIFT_MS = 9_000
