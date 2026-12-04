package io.github.danielyatacoblas.fortin.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import io.github.danielyatacoblas.fortin.core.designsystem.theme.FortinTheme

@Composable
fun OnDeviceBadge(modifier: Modifier = Modifier, text: String = "on-device") {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier.background(
            scheme.primaryContainer,
            RoundedCornerShape(50),
        ).padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            Icons.Outlined.Memory,
            contentDescription = null,
            tint = scheme.onPrimaryContainer,
            modifier = Modifier.size(12.dp),
        )
        Spacer(Modifier.width(4.dp))
        Text(text, style = MaterialTheme.typography.labelSmall, color = scheme.onPrimaryContainer)
    }
}

/**
 * Chat-style insight: gradient avatar, rounded bubble (sharp top-left corner like a message)
 * and the engine that wrote it ("Gemini Nano" or "Plantilla"), always marked on-device.
 */
@Composable
fun InsightBubble(text: String, engine: String, modifier: Modifier = Modifier, caption: String? = null) {
    val colors = FortinTheme.colors
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
        Box(
            Modifier.size(
                34.dp,
            ).background(brandGradient(colors.meshViolet, colors.meshBlue, colors.meshPink), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.Outlined.AutoAwesome,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(18.dp),
            )
        }
        Spacer(Modifier.width(10.dp))
        Column(
            Modifier
                .weight(1f)
                .background(
                    colors.card,
                    RoundedCornerShape(topStart = 6.dp, topEnd = 22.dp, bottomEnd = 22.dp, bottomStart = 22.dp),
                )
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(engine, style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
                OnDeviceBadge()
            }
            Text(text, style = MaterialTheme.typography.bodyMedium)
            if (caption != null) Text(caption, style = MaterialTheme.typography.labelSmall, color = colors.inkSoft)
        }
    }
}
