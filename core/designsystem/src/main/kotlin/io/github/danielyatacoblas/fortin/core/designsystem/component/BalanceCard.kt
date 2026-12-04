package io.github.danielyatacoblas.fortin.core.designsystem.component

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import io.github.danielyatacoblas.fortin.core.designsystem.privacy.LocalAmountsHidden
import io.github.danielyatacoblas.fortin.core.model.Money

/** Hero card on Home: month spend over the animated mesh gradient. */
@Composable
fun BalanceCard(
    monthLabel: String,
    total: Money,
    count: Int,
    changePercent: Int?,
    footer: String,
    onToggleHidden: () -> Unit,
    modifier: Modifier = Modifier,
    loading: Boolean = false,
) {
    val hidden = LocalAmountsHidden.current
    MeshGradientCard(modifier.fillMaxWidth()) {
        Column(Modifier.padding(22.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Gastado en $monthLabel",
                    style = MaterialTheme.typography.titleSmall,
                    color = Color.White.copy(alpha = 0.9f),
                    modifier = Modifier.weight(1f),
                )
                IconButton(
                    onClick = onToggleHidden,
                    modifier = Modifier.size(36.dp).background(Color.White.copy(alpha = 0.18f), CircleShape),
                ) {
                    Icon(
                        if (hidden) Icons.Outlined.Visibility else Icons.Outlined.VisibilityOff,
                        contentDescription = if (hidden) "Mostrar montos" else "Ocultar montos",
                        tint = Color.White,
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            if (loading) {
                BalanceSkeleton()
                return@Column
            }
            AnimatedContent(
                targetState = hidden,
                transitionSpec = {
                    (slideInVertically { it / 2 } + fadeIn()) togetherWith
                        (slideOutVertically { -it / 2 } + fadeOut())
                },
                label = "balance",
            ) { isHidden ->
                CompositionLocalProvider(LocalAmountsHidden provides isHidden) {
                    MoneyText(total, style = MaterialTheme.typography.displayMedium, color = Color.White)
                }
            }
            Spacer(Modifier.height(18.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                GlassChip("$count movimientos")
                if (changePercent != null) {
                    GlassChip(
                        if (changePercent >=
                            0
                        ) {
                            "▲ $changePercent% vs mes pasado"
                        } else {
                            "▼ ${-changePercent}% vs mes pasado"
                        },
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Outlined.Lock,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.85f),
                    modifier = Modifier.size(14.dp),
                )
                Text(
                    "  $footer",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.85f),
                )
            }
        }
    }
}

@Composable
private fun GlassChip(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelMedium,
        color = Color.White,
        modifier = Modifier.background(
            Color.White.copy(alpha = 0.2f),
            RoundedCornerShape(50),
        ).padding(horizontal = 12.dp, vertical = 6.dp),
    )
}

@Composable
private fun BalanceSkeleton() {
    val glass = Color.White.copy(alpha = 0.35f)
    Column(
        Modifier.clearAndSetSemantics { contentDescription = LOADING_DESCRIPTION },
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        SkeletonBlock(height = 44.dp, width = 190.dp, color = glass)
        SkeletonBlock(height = 26.dp, width = 120.dp, color = glass)
    }
}
