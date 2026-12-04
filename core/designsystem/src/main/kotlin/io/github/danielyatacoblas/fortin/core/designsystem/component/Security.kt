package io.github.danielyatacoblas.fortin.core.designsystem.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.danielyatacoblas.fortin.core.designsystem.theme.FortinPalette
import io.github.danielyatacoblas.fortin.core.designsystem.theme.FortinRadius
import io.github.danielyatacoblas.fortin.core.designsystem.theme.FortinTheme
import io.github.danielyatacoblas.fortin.core.model.KeySecurityLevel

fun KeySecurityLevel.label(): String = when (this) {
    KeySecurityLevel.STRONGBOX -> "StrongBox (chip seguro)"
    KeySecurityLevel.TEE -> "TEE (entorno de ejecución confiable)"
    KeySecurityLevel.SOFTWARE -> "Software (sin hardware seguro)"
    KeySecurityLevel.UNKNOWN -> "Desconocido"
}

fun KeySecurityLevel.shortLabel(): String = when (this) {
    KeySecurityLevel.STRONGBOX -> "StrongBox"
    KeySecurityLevel.TEE -> "TEE"
    KeySecurityLevel.SOFTWARE -> "software"
    KeySecurityLevel.UNKNOWN -> "nivel desconocido"
}

fun KeySecurityLevel.color(): Color = when (this) {
    KeySecurityLevel.STRONGBOX -> FortinPalette.Success
    KeySecurityLevel.TEE -> FortinPalette.Blue
    KeySecurityLevel.SOFTWARE -> FortinPalette.Danger
    KeySecurityLevel.UNKNOWN -> FortinPalette.Warning
}

@Composable
fun SecurityLevelBadge(level: KeySecurityLevel, modifier: Modifier = Modifier) {
    Pill(level.label(), level.color().copy(alpha = 0.14f), level.color(), modifier)
}

/**
 * Shield with pulsing rings and a check mark that draws itself. Ring color follows the key level:
 * green for StrongBox, blue for TEE, red for software.
 */
@Composable
fun AnimatedShield(level: KeySecurityLevel?, modifier: Modifier = Modifier, size: Dp = 148.dp) {
    val colors = FortinTheme.colors
    val ring = level?.color() ?: colors.inkSoft
    val pulse by rememberInfiniteTransition(label = "shield").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(PULSE_MS, easing = LinearEasing), RepeatMode.Restart),
        label = "pulse",
    )
    val check = remember { Animatable(0f) }
    LaunchedEffect(level) {
        check.snapTo(0f)
        if (level != null && level != KeySecurityLevel.SOFTWARE) check.animateTo(1f, tween(CHECK_MS))
    }
    val description = level?.let { "Escudo: llave en ${it.label()}" } ?: "Escudo: comprobando el hardware"
    Canvas(modifier.size(size).semantics { contentDescription = description }) {
        val c = Offset(this.size.width / 2, this.size.height / 2)
        for (i in 0..1) {
            val p = (pulse + i * 0.5f) % 1f
            drawCircle(
                ring.copy(alpha = (1f - p) * 0.35f),
                radius = this.size.minDimension * (0.3f + 0.2f * p),
                center = c,
                style = Stroke(3f),
            )
        }
        val w = this.size.width * 0.46f
        val h = this.size.height * 0.54f
        val left = c.x - w / 2
        val top = c.y - h / 2
        val shield = Path().apply {
            moveTo(c.x, top)
            cubicTo(c.x + w * 0.25f, top + h * 0.08f, left + w, top + h * 0.08f, left + w, top + h * 0.12f)
            lineTo(left + w, top + h * 0.48f)
            cubicTo(left + w, top + h * 0.78f, c.x + w * 0.2f, top + h * 0.94f, c.x, top + h)
            cubicTo(c.x - w * 0.2f, top + h * 0.94f, left, top + h * 0.78f, left, top + h * 0.48f)
            lineTo(left, top + h * 0.12f)
            cubicTo(left, top + h * 0.08f, c.x - w * 0.25f, top + h * 0.08f, c.x, top)
            close()
        }
        drawPath(shield, brandGradient(colors.meshViolet, colors.meshBlue, colors.meshPink))
        val tick = Path().apply {
            moveTo(c.x - w * 0.2f, c.y + h * 0.02f)
            lineTo(c.x - w * 0.04f, c.y + h * 0.16f)
            lineTo(c.x + w * 0.22f, c.y - h * 0.12f)
        }
        val measure = PathMeasure().apply { setPath(tick, false) }
        val partial = Path()
        measure.getSegment(0f, measure.length * check.value, partial, true)
        drawPath(partial, Color.White, style = Stroke(width = 9f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

/** Attestation result presented as a certificate: level, facts, dashed tear line and issue date. */
@Composable
fun CertificateCard(
    level: KeySecurityLevel?,
    rows: List<Pair<String, String>>,
    issuedAt: String,
    footnote: String,
    modifier: Modifier = Modifier,
) {
    val colors = FortinTheme.colors
    FortinCard(modifier, padding = 20.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(
                    40.dp,
                ).background(brandGradient(colors.meshViolet, colors.meshBlue, colors.meshPink), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Outlined.Verified, contentDescription = null, tint = Color.White)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("CERTIFICADO DE HARDWARE", style = MaterialTheme.typography.labelSmall, color = colors.inkSoft)
                Text(level?.label() ?: "Sin llave todavía", style = MaterialTheme.typography.titleMedium)
            }
        }
        Spacer(Modifier.height(14.dp))
        DashedDivider()
        Spacer(Modifier.height(8.dp))
        rows.forEach { (k, v) -> KeyValueRow(k, v) }
        Spacer(Modifier.height(8.dp))
        DashedDivider()
        Spacer(Modifier.height(10.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("Emitido $issuedAt", style = MaterialTheme.typography.labelMedium, color = colors.inkSoft)
            Pill("información, no prueba", MaterialTheme.colorScheme.surfaceContainerHigh, colors.inkSoft)
        }
        Spacer(Modifier.height(6.dp))
        Text(footnote, style = MaterialTheme.typography.bodySmall, color = colors.inkSoft)
    }
}

@Composable
private fun DashedDivider() {
    val color = FortinTheme.colors.hairline
    Canvas(Modifier.fillMaxWidth().height(2.dp)) {
        drawLine(
            color,
            Offset(0f, 1f),
            Offset(size.width, 1f),
            strokeWidth = 3f,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f)),
        )
    }
}

/** Small rounded "key card" for K_vault / K_action. */
@Composable
fun KeyChip(title: String, subtitle: String, level: KeySecurityLevel?, modifier: Modifier = Modifier) {
    val colors = FortinTheme.colors
    Row(
        modifier.background(colors.card, RoundedCornerShape(FortinRadius.card)).padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(10.dp).background(level?.color() ?: colors.inkSoft, CircleShape))
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = colors.inkSoft)
        }
        Text(
            level?.shortLabel() ?: "—",
            style = MaterialTheme.typography.labelLarge,
            color = level?.color() ?: colors.inkSoft,
        )
    }
}

private const val PULSE_MS = 2_400
private const val CHECK_MS = 900
