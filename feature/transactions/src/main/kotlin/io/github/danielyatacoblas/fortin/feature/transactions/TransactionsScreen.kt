package io.github.danielyatacoblas.fortin.feature.transactions

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.danielyatacoblas.fortin.core.designsystem.Formatters
import io.github.danielyatacoblas.fortin.core.designsystem.component.EmptyState
import io.github.danielyatacoblas.fortin.core.designsystem.component.FilterPillRow
import io.github.danielyatacoblas.fortin.core.designsystem.component.MoneyText
import io.github.danielyatacoblas.fortin.core.designsystem.component.ScreenTitle
import io.github.danielyatacoblas.fortin.core.designsystem.component.TransactionSkeleton
import io.github.danielyatacoblas.fortin.core.designsystem.component.TransactionTile
import io.github.danielyatacoblas.fortin.core.designsystem.theme.FortinTheme
import io.github.danielyatacoblas.fortin.core.model.CategorizedBy
import io.github.danielyatacoblas.fortin.core.model.SystemCategories

@Composable
fun TransactionsRoute(onOpen: (Long) -> Unit, viewModel: TransactionsViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    TransactionsScreen(state, viewModel::onIntent, onOpen)
}

private val origins = listOf<CategorizedBy?>(null, CategorizedBy.NANO, CategorizedBy.RULE, CategorizedBy.USER)

@Composable
fun TransactionsScreen(state: TransactionsUiState, onIntent: (TransactionsIntent) -> Unit, onOpen: (Long) -> Unit) {
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            ScreenTitle("Movimientos", subtitle = Formatters.month(state.month)) {
                IconButton(onClick = { onIntent(TransactionsIntent.PreviousMonth) }) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Mes anterior")
                }
                IconButton(onClick = { onIntent(TransactionsIntent.NextMonth) }) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Mes siguiente")
                }
            }
        }
        item {
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    "Total filtrado  ",
                    style = MaterialTheme.typography.bodyMedium,
                    color = FortinTheme.colors.inkSoft,
                )
                MoneyText(state.total, style = MaterialTheme.typography.headlineSmall)
            }
        }
        item {
            FilterPillRow(
                options = listOf("Todo", "Nano", "Reglas", "Tú"),
                selected = origins.indexOf(state.originFilter),
                onSelect = { onIntent(TransactionsIntent.FilterOrigin(origins[it])) },
            )
        }
        item {
            CategoryChips(
                selected = state.categoryFilter,
                onSelect = { onIntent(TransactionsIntent.FilterCategory(it)) },
                allowNone = true,
            )
        }
        if (state.loading) {
            items(SKELETON_ROWS) { TransactionSkeleton() }
        } else if (state.items.isEmpty()) {
            item { EmptyState("Sin movimientos", "No hay gastos con estos filtros.") }
        }
        items(state.items, key = { it.id }) { tx ->
            val category = SystemCategories.byId(tx.categoryId)
            TransactionTile(
                title = tx.merchant.ifBlank { category.name },
                subtitle = "${tx.categorizedBy.label()} · ${Formatters.dayTime(tx.occurredAt)}",
                amount = tx.amount,
                categoryId = tx.categoryId,
                onClick = { onOpen(tx.id) },
                trailing = {
                    IconButton(onClick = { onIntent(TransactionsIntent.Delete(tx.id)) }) {
                        Icon(
                            Icons.Outlined.DeleteOutline,
                            contentDescription = "Borrar ${tx.merchant}",
                            tint = FortinTheme.colors.inkSoft,
                        )
                    }
                },
            )
        }
        item { Spacer(Modifier.height(16.dp)) }
    }
}

private const val SKELETON_ROWS = 4
