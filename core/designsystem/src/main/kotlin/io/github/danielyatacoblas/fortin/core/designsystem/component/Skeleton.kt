package io.github.danielyatacoblas.fortin.core.designsystem.component

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.danielyatacoblas.fortin.core.designsystem.theme.FortinRadius
import io.github.danielyatacoblas.fortin.core.designsystem.theme.FortinTheme

/** Spoken by TalkBack for any skeleton, so a loading screen is announced once, not as empty boxes. */
const val LOADING_DESCRIPTION = "Cargando"

/** Pulsing placeholder block. Shown while data loads instead of misleading zeros. */
@Composable
fun SkeletonBlock(height: Dp, modifier: Modifier = Modifier, width: Dp? = null, color: Color? = null) {
    val pulse by rememberInfiniteTransition(label = "skeleton").animateFloat(
        initialValue = PULSE_MIN,
        targetValue = PULSE_MAX,
        animationSpec = infiniteRepeatable(tween(PULSE_MS, easing = LinearEasing), RepeatMode.Reverse),
        label = "skeletonAlpha",
    )
    Box(
        (if (width != null) modifier.width(width) else modifier.fillMaxWidth())
            .height(height)
            .alpha(pulse)
            .background(color ?: FortinTheme.colors.hairline, RoundedCornerShape(FortinRadius.tile)),
    )
}

/** Placeholder shaped like a [TransactionTile]. */
@Composable
fun TransactionSkeleton(modifier: Modifier = Modifier) {
    Row(
        modifier
            .fillMaxWidth()
            .background(FortinTheme.colors.card, RoundedCornerShape(FortinRadius.card))
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .clearAndSetSemantics { contentDescription = LOADING_DESCRIPTION },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SkeletonBlock(height = 44.dp, width = 44.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SkeletonBlock(height = 14.dp, modifier = Modifier.fillMaxWidth(0.6f))
            SkeletonBlock(height = 12.dp, modifier = Modifier.fillMaxWidth(0.35f))
        }
    }
}

/** Something failed (for example the vault closed while a screen was reading it). */
@Composable
fun ErrorState(title: String, body: String, modifier: Modifier = Modifier, action: (@Composable () -> Unit)? = null) {
    val colors = FortinTheme.colors
    FortinCard(modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                Icons.Outlined.ErrorOutline,
                contentDescription = null,
                tint = colors.danger,
                modifier = Modifier.size(28.dp),
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.fillMaxWidth()) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(body, style = MaterialTheme.typography.bodySmall, color = colors.inkSoft)
            }
        }
        action?.let {
            Spacer(Modifier.height(8.dp))
            it()
        }
    }
}

private const val PULSE_MIN = 0.45f
private const val PULSE_MAX = 1f
private const val PULSE_MS = 800
