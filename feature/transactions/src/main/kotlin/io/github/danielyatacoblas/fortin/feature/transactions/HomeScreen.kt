package io.github.danielyatacoblas.fortin.feature.transactions

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.danielyatacoblas.fortin.core.designsystem.Formatters
import io.github.danielyatacoblas.fortin.core.designsystem.component.BalanceCard
import io.github.danielyatacoblas.fortin.core.designsystem.component.CategoryTile
import io.github.danielyatacoblas.fortin.core.designsystem.component.EmptyState
import io.github.danielyatacoblas.fortin.core.designsystem.component.ErrorState
import io.github.danielyatacoblas.fortin.core.designsystem.component.FortinCard
import io.github.danielyatacoblas.fortin.core.designsystem.component.MoneyText
import io.github.danielyatacoblas.fortin.core.designsystem.component.QuickAction
import io.github.danielyatacoblas.fortin.core.designsystem.component.ScreenTitle
import io.github.danielyatacoblas.fortin.core.designsystem.component.SectionHeader
import io.github.danielyatacoblas.fortin.core.designsystem.component.TransactionSkeleton
import io.github.danielyatacoblas.fortin.core.designsystem.component.shortLabel
import io.github.danielyatacoblas.fortin.core.designsystem.theme.FortinTheme
import io.github.danielyatacoblas.fortin.core.model.SystemCategories

data class HomeActions(
    val onAdd: () -> Unit,
    val onOpen: (Long) -> Unit,
    val onToggleHidden: () -> Unit,
    val onSeeAll: () -> Unit = {},
    val onInsights: () -> Unit = {},
    val onSecurity: () -> Unit = {},
)

@Composable
fun HomeRoute(actions: HomeActions, viewModel: HomeViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    HomeScreen(state, actions)
}

@Composable
fun HomeScreen(state: HomeUiState, actions: HomeActions) {
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            ScreenTitle(
                "Hola 👋",
                subtitle = if (state.demo) "Estás viendo datos de ejemplo" else "Tus finanzas, solo en este teléfono",
            )
        }
        item {
            BalanceCard(
                monthLabel = Formatters.month(state.month).lowercase(),
                total = state.total,
                count = state.count,
                changePercent = state.changePercent,
                footer = if (state.demo) {
                    "Datos de ejemplo en memoria · nada se guarda"
                } else {
                    "Cifrado con llave en ${state.keyLevel?.shortLabel() ?: "hardware"}"
                },
                onToggleHidden = actions.onToggleHidden,
                loading = state.loading,
            )
        }
        item {
            Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                QuickAction(Icons.Filled.Add, "Gasto", actions.onAdd, dark = true)
                QuickAction(Icons.Outlined.ReceiptLong, "Movimientos", actions.onSeeAll)
                QuickAction(Icons.Outlined.Insights, "Insights", actions.onInsights)
                QuickAction(Icons.Outlined.Shield, "Seguridad", actions.onSecurity)
            }
        }
        if (state.budgets.isNotEmpty()) {
            item { SectionHeader("Presupuestos") }
            item {
                FortinCard {
                    state.budgets.forEachIndexed { i, budget ->
                        if (i > 0) Spacer(Modifier.height(14.dp))
                        BudgetRow(budget)
                    }
                }
            }
        }
        item {
            SectionHeader("Últimos movimientos") { TextButton(onClick = actions.onSeeAll) { Text("Ver todo") } }
        }
        if (state.error) {
            item {
                ErrorState(
                    "No pudimos leer tus movimientos",
                    "Bloquea y vuelve a abrir la bóveda. Tus datos siguen cifrados en el teléfono.",
                )
            }
        }
        if (state.loading) {
            items(SKELETON_ROWS) { TransactionSkeleton() }
        }
        if (state.recent.isEmpty() && !state.loading && !state.error) {
            item { EmptyState("Aún no hay gastos", "Toca «Gasto» para registrar el primero.") }
        }
        items(state.recent, key = { it.id }) { tx -> TransactionRow(tx, onClick = { actions.onOpen(tx.id) }) }
        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun BudgetRow(progress: BudgetProgress) {
    val name = SystemCategories.byId(progress.categoryId).name
    val colors = FortinTheme.colors
    val animated by animateFloatAsState(progress.ratio.coerceIn(0f, 1f), label = "budget")
    Row {
        CategoryTile(progress.categoryId)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Row {
                Text(name, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                MoneyText(progress.spent, style = MaterialTheme.typography.labelLarge)
                Text(" / ", style = MaterialTheme.typography.labelLarge, color = colors.inkSoft)
                MoneyText(progress.limit, style = MaterialTheme.typography.labelLarge, color = colors.inkSoft)
            }
            Spacer(Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { animated },
                color = if (progress.exceeded) colors.danger else colors.ink,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                drawStopIndicator = {},
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(50))
                    .semantics { contentDescription = "$name: ${(progress.ratio * 100).toInt()}% del presupuesto" },
            )
        }
    }
}

private const val SKELETON_ROWS = 3
