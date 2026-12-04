package io.github.danielyatacoblas.fortin.feature.transactions

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.danielyatacoblas.fortin.core.designsystem.Formatters
import io.github.danielyatacoblas.fortin.core.designsystem.component.TransactionTile
import io.github.danielyatacoblas.fortin.core.designsystem.component.categoryIcon
import io.github.danielyatacoblas.fortin.core.designsystem.theme.FortinTheme
import io.github.danielyatacoblas.fortin.core.model.CategorizedBy
import io.github.danielyatacoblas.fortin.core.model.SystemCategories
import io.github.danielyatacoblas.fortin.core.model.Transaction

fun CategorizedBy.label(): String = when (this) {
    CategorizedBy.RULE -> "Reglas"
    CategorizedBy.NANO -> "Gemini Nano"
    CategorizedBy.USER -> "Tú"
}

@Composable
fun TransactionRow(tx: Transaction, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val category = SystemCategories.byId(tx.categoryId)
    TransactionTile(
        title = tx.merchant.ifBlank { category.name },
        subtitle = "${category.name} · ${Formatters.dayTime(tx.occurredAt)}",
        amount = tx.amount,
        categoryId = tx.categoryId,
        badge = if (tx.categorizedBy == CategorizedBy.NANO) "Nano" else null,
        onClick = onClick,
        modifier = modifier,
    )
}

@Composable
fun CategoryChips(selected: String?, onSelect: (String?) -> Unit, allowNone: Boolean, modifier: Modifier = Modifier) {
    val colors = FortinTheme.colors
    val chipColors = FilterChipDefaults.filterChipColors(
        containerColor = colors.card,
        selectedContainerColor = colors.primaryButton,
        selectedLabelColor = colors.onPrimaryButton,
        selectedLeadingIconColor = colors.onPrimaryButton,
    )
    Row(modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (allowNone) {
            FilterChip(
                selected = selected == null,
                onClick = { onSelect(null) },
                label = { Text("Todas") },
                colors = chipColors,
                border = null,
            )
        }
        SystemCategories.all.forEach { category ->
            FilterChip(
                selected = selected == category.id,
                onClick = { onSelect(category.id) },
                label = { Text(category.name) },
                leadingIcon = { Icon(categoryIcon(category.id), contentDescription = null) },
                colors = chipColors,
                border = null,
            )
        }
    }
}
