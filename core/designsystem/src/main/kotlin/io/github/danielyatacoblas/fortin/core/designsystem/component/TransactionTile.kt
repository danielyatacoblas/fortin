package io.github.danielyatacoblas.fortin.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.filled.CallMade
import androidx.compose.material.icons.automirrored.filled.CallReceived
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.danielyatacoblas.fortin.core.designsystem.theme.FortinRadius
import io.github.danielyatacoblas.fortin.core.designsystem.theme.FortinTheme
import io.github.danielyatacoblas.fortin.core.model.Money

/** White rounded movement row: pastel category tile, two lines of text, amount and in/out arrow. */
@Composable
fun TransactionTile(
    title: String,
    subtitle: String,
    amount: Money,
    categoryId: String,
    modifier: Modifier = Modifier,
    outgoing: Boolean = true,
    badge: String? = null,
    onClick: (() -> Unit)? = null,
    trailing: @Composable () -> Unit = {},
) {
    val colors = FortinTheme.colors
    Row(
        modifier
            .fillMaxWidth()
            .background(colors.card, RoundedCornerShape(FortinRadius.card))
            .then(
                if (onClick != null) Modifier.clickable(onClickLabel = "Ver detalle", onClick = onClick) else Modifier,
            )
            .semantics(mergeDescendants = true) {}
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CategoryTile(categoryId)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.inkSoft,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (badge != null) {
                    Spacer(Modifier.width(6.dp))
                    Pill(
                        badge,
                        MaterialTheme.colorScheme.primaryContainer,
                        MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
            }
        }
        Spacer(Modifier.width(8.dp))
        Column(horizontalAlignment = Alignment.End) {
            MoneyText(amount, style = MaterialTheme.typography.titleSmall, prefix = if (outgoing) "−" else "+")
        }
        Spacer(Modifier.width(8.dp))
        Box(
            Modifier.size(
                26.dp,
            ).background(
                if (outgoing) colors.danger.copy(alpha = 0.12f) else colors.success.copy(alpha = 0.14f),
                CircleShape,
            ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                if (outgoing) Icons.AutoMirrored.Filled.CallMade else Icons.AutoMirrored.Filled.CallReceived,
                contentDescription = if (outgoing) "Salida" else "Entrada",
                tint = if (outgoing) colors.danger else colors.success,
                modifier = Modifier.size(14.dp),
            )
        }
        trailing()
    }
}
