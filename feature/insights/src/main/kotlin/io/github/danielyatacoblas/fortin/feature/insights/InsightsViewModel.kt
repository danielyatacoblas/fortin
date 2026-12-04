package io.github.danielyatacoblas.fortin.feature.insights

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.danielyatacoblas.fortin.core.ai.AiService
import io.github.danielyatacoblas.fortin.core.ai.ModelStatus
import io.github.danielyatacoblas.fortin.core.data.repository.BudgetRepository
import io.github.danielyatacoblas.fortin.core.data.repository.SummaryRepository
import io.github.danielyatacoblas.fortin.core.data.repository.TransactionRepository
import io.github.danielyatacoblas.fortin.core.model.Budget
import io.github.danielyatacoblas.fortin.core.model.Money
import io.github.danielyatacoblas.fortin.core.model.MonthStats
import io.github.danielyatacoblas.fortin.core.model.MonthlySummary
import io.github.danielyatacoblas.fortin.core.model.SystemCategories
import io.github.danielyatacoblas.fortin.core.model.TimeSource
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.YearMonth
import javax.inject.Inject

data class InsightsUiState(
    val month: YearMonth,
    val stats: MonthStats? = null,
    val previous: MonthStats? = null,
    val budgets: List<Budget> = emptyList(),
    val summary: MonthlySummary? = null,
    val generating: Boolean = false,
    val nanoStatus: ModelStatus = ModelStatus.UNAVAILABLE,
    val budgetError: String? = null,
) {
    /** Category bars, biggest first. */
    val categoryBars: List<Pair<String, Money>>
        get() = stats?.byCategory?.entries?.sortedByDescending { it.value.minor }?.map { it.key to it.value }.orEmpty()

    /** Cumulative spend per day of month, in major units, for the line chart. */
    val cumulativeByDay: List<Double>
        get() {
            val s = stats ?: return emptyList()
            var running = 0L
            return (1..month.lengthOfMonth()).map { day ->
                running += s.byDay[month.atDay(day)]?.minor ?: 0L
                running / MINOR_PER_MAJOR
            }
        }

    /** Short, deterministic observations shown as extra chat bubbles (computed on the device). */
    val quickInsights: List<String>
        get() {
            val s = stats ?: return emptyList()
            if (s.count == 0) return emptyList()
            val out = mutableListOf<String>()
            s.topMerchants.firstOrNull()?.let { (merchant, amount) ->
                out += "Donde más gastaste fue $merchant: ${amount.format()}."
            }
            val biggestDay = s.byDay.maxByOrNull { it.value.minor }
            if (biggestDay != null) {
                out += "Tu día más caro fue el ${biggestDay.key.dayOfMonth}, con ${biggestDay.value.format()}."
            }
            val subscriptions = s.byCategory[SystemCategories.ENTERTAINMENT]
            if (subscriptions != null) out += "En ocio y suscripciones llevas ${subscriptions.format()} este mes."
            return out
        }

    private companion object {
        const val MINOR_PER_MAJOR = 100.0
    }
}

sealed interface InsightsIntent {
    data object PreviousMonth : InsightsIntent
    data object NextMonth : InsightsIntent
    data object GenerateSummary : InsightsIntent
    data class SetBudget(val categoryId: String, val amountText: String) : InsightsIntent
    data class RemoveBudget(val categoryId: String) : InsightsIntent
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class InsightsViewModel @Inject constructor(
    private val transactions: TransactionRepository,
    private val budgets: BudgetRepository,
    private val summaries: SummaryRepository,
    private val ai: AiService,
    private val time: TimeSource,
) : ViewModel() {
    private val month = MutableStateFlow(YearMonth.from(time.now().atZone(time.zone)))
    private val local = MutableStateFlow(InsightsUiState(month.value))

    val state: StateFlow<InsightsUiState> = month.flatMapLatest { m ->
        combine(
            transactions.observeMonth(m),
            transactions.observeMonth(m.minusMonths(1)),
            budgets.observeMonth(m),
            summaries.observe(m),
            local,
        ) { current, previous, monthBudgets, summary, ui ->
            ui.copy(
                month = m,
                stats = MonthStats.from(m, current, time.zone),
                previous = MonthStats.from(m.minusMonths(1), previous, time.zone),
                budgets = monthBudgets,
                summary = summary,
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), local.value)

    init {
        viewModelScope.launch { local.update { it.copy(nanoStatus = ai.refreshStatus()) } }
    }

    fun onIntent(intent: InsightsIntent) {
        when (intent) {
            InsightsIntent.PreviousMonth -> month.update { it.minusMonths(1) }
            InsightsIntent.NextMonth -> month.update { it.plusMonths(1) }
            InsightsIntent.GenerateSummary -> generate()
            is InsightsIntent.SetBudget -> setBudget(intent)
            is InsightsIntent.RemoveBudget -> viewModelScope.launch { budgets.remove(intent.categoryId, month.value) }
        }
    }

    private fun generate() {
        if (local.value.generating) return
        local.update { it.copy(generating = true) }
        viewModelScope.launch {
            val m = month.value
            val current = MonthStats.from(m, transactions.observeMonth(m).first(), time.zone)
            val previous = MonthStats.from(
                m.minusMonths(1),
                transactions.observeMonth(m.minusMonths(1)).first(),
                time.zone,
            )
            val summary = ai.summarize(current, previous.takeIf { it.count > 0 }, budgets.observeMonth(m).first())
            summaries.save(summary)
            local.update { it.copy(generating = false, nanoStatus = ai.nanoStatus.value) }
        }
    }

    private fun setBudget(intent: InsightsIntent.SetBudget) {
        val amount = Money.parse(intent.amountText)
        if (amount == null || amount.minor <= 0) {
            local.update { it.copy(budgetError = "Monto inválido") }
            return
        }
        local.update { it.copy(budgetError = null) }
        viewModelScope.launch { budgets.set(intent.categoryId, month.value, amount) }
    }

    private companion object {
        const val STOP_TIMEOUT = 5_000L
    }
}
