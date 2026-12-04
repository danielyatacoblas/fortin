package io.github.danielyatacoblas.fortin.feature.insights

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.patrykandpatrick.vico.compose.cartesian.CartesianChartHost
import com.patrykandpatrick.vico.compose.cartesian.axis.HorizontalAxis
import com.patrykandpatrick.vico.compose.cartesian.axis.VerticalAxis
import com.patrykandpatrick.vico.compose.cartesian.data.CartesianChartModelProducer
import com.patrykandpatrick.vico.compose.cartesian.data.CartesianValueFormatter
import com.patrykandpatrick.vico.compose.cartesian.data.columnSeries
import com.patrykandpatrick.vico.compose.cartesian.data.lineSeries
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberColumnCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberLineCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.rememberCartesianChart
import io.github.danielyatacoblas.fortin.core.ai.ModelStatus
import io.github.danielyatacoblas.fortin.core.designsystem.Formatters
import io.github.danielyatacoblas.fortin.core.designsystem.component.CategoryTile
import io.github.danielyatacoblas.fortin.core.designsystem.component.EmptyState
import io.github.danielyatacoblas.fortin.core.designsystem.component.FortinCard
import io.github.danielyatacoblas.fortin.core.designsystem.component.FortinPrimaryButton
import io.github.danielyatacoblas.fortin.core.designsystem.component.InsightBubble
import io.github.danielyatacoblas.fortin.core.designsystem.component.MoneyText
import io.github.danielyatacoblas.fortin.core.designsystem.component.ScreenTitle
import io.github.danielyatacoblas.fortin.core.designsystem.component.SectionHeader
import io.github.danielyatacoblas.fortin.core.designsystem.privacy.LocalAmountsHidden
import io.github.danielyatacoblas.fortin.core.designsystem.theme.FortinTheme
import io.github.danielyatacoblas.fortin.core.model.SummaryEngine
import io.github.danielyatacoblas.fortin.core.model.SystemCategories

@Composable
fun InsightsRoute(viewModel: InsightsViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    InsightsScreen(state, viewModel::onIntent)
}

@Composable
fun InsightsScreen(state: InsightsUiState, onIntent: (InsightsIntent) -> Unit) {
    var editing by remember { mutableStateOf<String?>(null) }
    val hidden = LocalAmountsHidden.current
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            ScreenTitle("Insights", subtitle = Formatters.month(state.month)) {
                IconButton(onClick = { onIntent(InsightsIntent.PreviousMonth) }) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Mes anterior")
                }
                IconButton(onClick = { onIntent(InsightsIntent.NextMonth) }) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Mes siguiente")
                }
            }
        }
        item { NanoStatusLine(state.nanoStatus) }
        item {
            AnimatedContent(
                targetState = state.summary,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "summary",
            ) { summary ->
                when {
                    summary == null -> InsightBubble(
                        text = "Pídeme un resumen del mes. Lo escribo aquí mismo, sin conexión.",
                        engine = "Fortín AI",
                    )

                    hidden -> InsightBubble(
                        text = "Resumen oculto mientras los montos están ocultos.",
                        engine = "Fortín AI",
                    )

                    else -> InsightBubble(
                        text = summary.text,
                        engine = if (summary.generatedBy == SummaryEngine.NANO) "Gemini Nano" else "Plantilla",
                        caption = "Generado en ${summary.latencyMs} ms en este teléfono",
                    )
                }
            }
        }
        if (!hidden) {
            state.quickInsights.forEach { text -> item { InsightBubble(text = text, engine = "Plantilla") } }
        }
        item {
            FortinPrimaryButton(
                text = if (state.summary == null) "Generar resumen" else "Regenerar resumen",
                icon = Icons.Outlined.AutoAwesome,
                loading = state.generating,
                onClick = { onIntent(InsightsIntent.GenerateSummary) },
            )
        }
        item { SectionHeader("Gráficos") }
        item {
            when {
                state.categoryBars.isEmpty() -> EmptyState("Sin datos", "Registra gastos para ver gráficos.")

                hidden -> EmptyState("Montos ocultos", "Agita el teléfono o toca el ojo en Inicio para mostrarlos.")

                else -> Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    FortinCard {
                        Text("Por categoría", style = MaterialTheme.typography.titleSmall)
                        CategoryChart(state)
                    }
                    FortinCard {
                        Text("Acumulado del mes", style = MaterialTheme.typography.titleSmall)
                        CumulativeChart(state)
                    }
                }
            }
        }
        item { SectionHeader("Presupuestos") }
        item { BudgetsCard(state, onEdit = { editing = it }, onRemove = { onIntent(InsightsIntent.RemoveBudget(it)) }) }
        state.budgetError?.let { item { Text(it, color = MaterialTheme.colorScheme.error) } }
        item { Spacer(Modifier.height(16.dp)) }
    }
    editing?.let { categoryId ->
        BudgetDialog(
            categoryName = SystemCategories.byId(categoryId).name,
            onConfirm = {
                onIntent(InsightsIntent.SetBudget(categoryId, it))
                editing = null
            },
            onDismiss = { editing = null },
        )
    }
}

@Composable
private fun BudgetsCard(state: InsightsUiState, onEdit: (String) -> Unit, onRemove: (String) -> Unit) {
    FortinCard {
        SystemCategories.all.forEachIndexed { index, category ->
            if (index > 0) Spacer(Modifier.height(10.dp))
            val budget = state.budgets.firstOrNull { it.categoryId == category.id }
            val spent = state.stats?.byCategory?.get(category.id)
            Row(verticalAlignment = Alignment.CenterVertically) {
                CategoryTile(category.id, size = 38.dp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(category.name, style = MaterialTheme.typography.titleSmall)
                    Row {
                        if (spent != null) {
                            MoneyText(spent, style = MaterialTheme.typography.bodySmall)
                        } else {
                            Text("—", style = MaterialTheme.typography.bodySmall)
                        }
                        Text(" de ", style = MaterialTheme.typography.bodySmall, color = FortinTheme.colors.inkSoft)
                        if (budget != null) {
                            MoneyText(budget.limit, style = MaterialTheme.typography.bodySmall)
                        } else {
                            Text(
                                "sin límite",
                                style = MaterialTheme.typography.bodySmall,
                                color = FortinTheme.colors.inkSoft,
                            )
                        }
                    }
                }
                TextButton(onClick = { onEdit(category.id) }) { Text(if (budget == null) "Fijar" else "Cambiar") }
                if (budget != null) TextButton(onClick = { onRemove(category.id) }) { Text("Quitar") }
            }
        }
    }
}

@Composable
private fun NanoStatusLine(status: ModelStatus) {
    Text(
        when (status) {
            ModelStatus.AVAILABLE -> "Gemini Nano disponible en este equipo."

            ModelStatus.DOWNLOADABLE, ModelStatus.DOWNLOADING ->
                "Gemini Nano aún no está descargado; se usará la plantilla."

            ModelStatus.UNAVAILABLE -> "Este equipo no tiene Gemini Nano; se usa la plantilla."
        },
        style = MaterialTheme.typography.bodySmall,
        color = FortinTheme.colors.inkSoft,
    )
}

@Composable
private fun CategoryChart(state: InsightsUiState) {
    val producer = remember { CartesianChartModelProducer() }
    val bars = state.categoryBars
    LaunchedEffect(bars) {
        producer.runTransaction { columnSeries { series(bars.map { it.second.toDecimal().toDouble() }) } }
    }
    val labels = bars.map { SystemCategories.byId(it.first).name.substringBefore(' ') }
    val description = bars.joinToString { "${SystemCategories.byId(it.first).name}: ${it.second.format()}" }
    CartesianChartHost(
        chart = rememberCartesianChart(
            rememberColumnCartesianLayer(),
            startAxis = VerticalAxis.rememberStart(),
            bottomAxis = HorizontalAxis.rememberBottom(
                valueFormatter = CartesianValueFormatter { _, x, _ -> labels.getOrElse(x.toInt()) { "" } },
            ),
        ),
        modelProducer = producer,
        modifier = Modifier
            .fillMaxWidth()
            .height(220.dp)
            .semantics { contentDescription = "Gráfico de gasto por categoría. $description" },
    )
}

@Composable
private fun CumulativeChart(state: InsightsUiState) {
    val producer = remember { CartesianChartModelProducer() }
    val points = state.cumulativeByDay
    LaunchedEffect(points) {
        if (points.isNotEmpty()) producer.runTransaction { lineSeries { series(points) } }
    }
    CartesianChartHost(
        chart = rememberCartesianChart(
            rememberLineCartesianLayer(),
            startAxis = VerticalAxis.rememberStart(),
            bottomAxis = HorizontalAxis.rememberBottom(
                valueFormatter = CartesianValueFormatter { _, x, _ -> "${x.toInt() + 1}" },
            ),
        ),
        modelProducer = producer,
        modifier = Modifier
            .fillMaxWidth()
            .height(200.dp)
            .semantics {
                contentDescription = "Gasto acumulado por día. Total ${state.stats?.total?.format().orEmpty()}"
            },
    )
}

@Composable
private fun BudgetDialog(categoryName: String, onConfirm: (String) -> Unit, onDismiss: () -> Unit) {
    var text by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        title = { Text("Presupuesto: $categoryName") },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it.take(12) },
                label = { Text("Monto mensual (S/)") },
                singleLine = true,
            )
        },
        confirmButton = { TextButton(onClick = { onConfirm(text) }) { Text("Guardar") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}
