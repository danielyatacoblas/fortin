package io.github.danielyatacoblas.fortin.feature.transactions

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.danielyatacoblas.fortin.core.data.repository.BudgetRepository
import io.github.danielyatacoblas.fortin.core.data.repository.TransactionRepository
import io.github.danielyatacoblas.fortin.core.model.KeySecurityLevel
import io.github.danielyatacoblas.fortin.core.model.Money
import io.github.danielyatacoblas.fortin.core.model.MonthStats
import io.github.danielyatacoblas.fortin.core.model.TimeSource
import io.github.danielyatacoblas.fortin.core.model.Transaction
import io.github.danielyatacoblas.fortin.core.security.vault.VaultManager
import io.github.danielyatacoblas.fortin.core.security.vault.VaultState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.YearMonth
import javax.inject.Inject
import kotlin.math.roundToInt

data class BudgetProgress(val categoryId: String, val spent: Money, val limit: Money) {
    val ratio: Float get() = spent.ratioOf(limit).toFloat()
    val exceeded: Boolean get() = spent > limit
}

data class HomeUiState(
    val month: YearMonth,
    val total: Money = Money.zero(),
    val count: Int = 0,
    val changePercent: Int? = null,
    val recent: List<Transaction> = emptyList(),
    val budgets: List<BudgetProgress> = emptyList(),
    val keyLevel: KeySecurityLevel? = null,
    val demo: Boolean = false,
    val loading: Boolean = true,
    val error: Boolean = false,
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    transactions: TransactionRepository,
    budgets: BudgetRepository,
    vault: VaultManager,
    private val time: TimeSource,
) : ViewModel() {
    private val month = YearMonth.from(time.now().atZone(time.zone))
    private val keyLevel = MutableStateFlow<KeySecurityLevel?>(null)

    val state: StateFlow<HomeUiState> = combine(
        transactions.observeMonth(month),
        transactions.observeMonth(month.minusMonths(1)),
        budgets.observeMonth(month),
        keyLevel,
        vault.state,
    ) { txs, previousTxs, monthBudgets, level, vaultState ->
        val stats = MonthStats.from(month, txs, time.zone)
        val previous = MonthStats.from(month.minusMonths(1), previousTxs, time.zone)
        HomeUiState(
            month = month,
            total = stats.total,
            count = stats.count,
            changePercent = previous.total.takeIf { !it.isZero() }?.let {
                ((stats.total.minor - it.minor) * PERCENT.toDouble() / it.minor).roundToInt()
            },
            recent = txs.take(RECENT),
            budgets = monthBudgets.map {
                BudgetProgress(
                    it.categoryId,
                    stats.byCategory[it.categoryId] ?: Money.zero(it.limit.currency),
                    it.limit,
                )
            }.sortedByDescending { it.ratio },
            keyLevel = level,
            demo = vaultState == VaultState.DEMO,
            loading = false,
        )
    }.catch { emit(HomeUiState(month, loading = false, error = true)) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), HomeUiState(month))

    init {
        viewModelScope.launch { keyLevel.value = vault.keyLevel() }
    }

    private companion object {
        const val RECENT = 6
        const val STOP_TIMEOUT = 5_000L
        const val PERCENT = 100
    }
}
