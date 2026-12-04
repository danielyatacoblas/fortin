package io.github.danielyatacoblas.fortin.core.ai.summary

import io.github.danielyatacoblas.fortin.core.model.Budget
import io.github.danielyatacoblas.fortin.core.model.Money
import io.github.danielyatacoblas.fortin.core.model.MonthStats
import io.github.danielyatacoblas.fortin.core.model.SystemCategories
import java.time.YearMonth
import java.time.format.TextStyle
import kotlin.math.roundToInt

/** Aggregated, already-computed facts. Both the template and the Nano prompt use only these. */
data class SummaryFacts(val month: YearMonth, val lines: List<String>, val isEmpty: Boolean)

object SummaryFactsBuilder {
    private const val PERCENT = 100
    private const val TOP_CATEGORIES = 3

    fun monthName(month: YearMonth): String =
        "${month.month.getDisplayName(TextStyle.FULL, Money.DEFAULT_LOCALE)} ${month.year}"

    fun build(current: MonthStats, previous: MonthStats?, budgets: List<Budget>): SummaryFacts {
        if (current.count == 0) {
            return SummaryFacts(
                current.month,
                listOf("Sin gastos en ${monthName(current.month)}"),
                true,
            )
        }
        val lines = mutableListOf<String>()
        lines += "Mes: ${monthName(current.month)}"
        lines += "Total gastado: ${current.total.format()} en ${current.count} movimientos"
        current.byCategory.entries.sortedByDescending { it.value.minor }.take(TOP_CATEGORIES).forEach { (id, amount) ->
            val share = (amount.ratioOf(current.total) * PERCENT).roundToInt()
            lines += "Categoría ${SystemCategories.byId(id).name}: ${amount.format()} ($share%)"
        }
        changeVsPrevious(current, previous)?.let { lines += it }
        budgets.forEach { budget ->
            val spent = current.byCategory[budget.categoryId] ?: Money.zero(budget.limit.currency)
            if (spent > budget.limit) {
                lines += "Presupuesto superado en ${SystemCategories.byId(budget.categoryId).name}: " +
                    "${spent.format()} de ${budget.limit.format()}"
            }
        }
        current.topMerchants.firstOrNull()?.let { (merchant, amount) ->
            lines +=
                "Comercio principal: $merchant (${amount.format()})"
        }
        return SummaryFacts(current.month, lines, false)
    }

    fun changePercent(current: MonthStats, previous: MonthStats?): Int? {
        if (previous == null || previous.total.isZero()) return null
        return ((current.total.minor - previous.total.minor) * PERCENT.toDouble() / previous.total.minor).roundToInt()
    }

    private fun changeVsPrevious(current: MonthStats, previous: MonthStats?): String? {
        val change = changePercent(current, previous) ?: return null
        val previousName = monthName(previous!!.month)
        return when {
            change > 0 -> "Gastaste $change% más que en $previousName"
            change < 0 -> "Gastaste ${-change}% menos que en $previousName"
            else -> "Gastaste lo mismo que en $previousName"
        }
    }
}

/** Deterministic Spanish summary: the fallback when Nano is not available. */
object TemplateSummarizer {
    private const val PERCENT = 100

    fun summarize(current: MonthStats, previous: MonthStats?, budgets: List<Budget>): String {
        val month = SummaryFactsBuilder.monthName(current.month)
        if (current.count == 0) return "Aún no registras gastos en $month."
        val sentences = mutableListOf<String>()
        sentences += "En $month gastaste ${current.total.format()} en ${current.count} " +
            (if (current.count == 1) "movimiento." else "movimientos.")
        current.topCategory?.let { id ->
            val amount = current.byCategory.getValue(id)
            val share = (amount.ratioOf(current.total) * PERCENT).roundToInt()
            sentences += "Tu categoría principal fue ${SystemCategories.byId(
                id,
            ).name} con ${amount.format()} ($share%)."
        }
        SummaryFactsBuilder.changePercent(current, previous)?.let { change ->
            val previousName = SummaryFactsBuilder.monthName(previous!!.month)
            sentences += when {
                change > 0 -> "Es $change% más que en $previousName."
                change < 0 -> "Es ${-change}% menos que en $previousName."
                else -> "Es lo mismo que en $previousName."
            }
        }
        val exceeded = budgets.filter {
            (
                current.byCategory[it.categoryId] ?: Money.zero(
                    it.limit.currency,
                )
                ) > it.limit
        }
        if (exceeded.isNotEmpty()) {
            sentences += "Superaste el presupuesto de " +
                exceeded.joinToString(", ") { SystemCategories.byId(it.categoryId).name } + "."
        }
        return sentences.joinToString(" ")
    }
}
