package io.github.danielyatacoblas.fortin.feature.transactions

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.danielyatacoblas.fortin.core.data.repository.TransactionRepository
import io.github.danielyatacoblas.fortin.core.model.CategorizedBy
import io.github.danielyatacoblas.fortin.core.model.Money
import io.github.danielyatacoblas.fortin.core.model.TimeSource
import io.github.danielyatacoblas.fortin.core.model.Transaction
import io.github.danielyatacoblas.fortin.core.model.sum
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.YearMonth
import javax.inject.Inject

data class TransactionsUiState(
    val month: YearMonth,
    val categoryFilter: String? = null,
    val originFilter: CategorizedBy? = null,
    val items: List<Transaction> = emptyList(),
    val total: Money = Money.zero(),
    val loading: Boolean = true,
)

sealed interface TransactionsIntent {
    data object PreviousMonth : TransactionsIntent
    data object NextMonth : TransactionsIntent
    data class FilterCategory(val categoryId: String?) : TransactionsIntent
    data class FilterOrigin(val origin: CategorizedBy?) : TransactionsIntent
    data class Delete(val id: Long) : TransactionsIntent
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class TransactionsViewModel @Inject constructor(
    private val repository: TransactionRepository,
    time: TimeSource,
) : ViewModel() {
    private val filters = MutableStateFlow(
        TransactionsUiState(month = YearMonth.from(time.now().atZone(time.zone))),
    )

    val state: StateFlow<TransactionsUiState> = combine(
        filters,
        filters.map { it.month }.flatMapLatest { repository.observeMonth(it) },
    ) { f, txs ->
        val visible = txs.filter { tx ->
            (f.categoryFilter == null || tx.categoryId == f.categoryFilter) &&
                (f.originFilter == null || tx.categorizedBy == f.originFilter)
        }
        f.copy(items = visible, total = visible.map { it.amount }.sum(), loading = false)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), filters.value)

    fun onIntent(intent: TransactionsIntent) {
        when (intent) {
            TransactionsIntent.PreviousMonth -> filters.update { it.copy(month = it.month.minusMonths(1)) }
            TransactionsIntent.NextMonth -> filters.update { it.copy(month = it.month.plusMonths(1)) }
            is TransactionsIntent.FilterCategory -> filters.update { it.copy(categoryFilter = intent.categoryId) }
            is TransactionsIntent.FilterOrigin -> filters.update { it.copy(originFilter = intent.origin) }
            is TransactionsIntent.Delete -> viewModelScope.launch { repository.delete(intent.id) }
        }
    }

    private companion object {
        const val STOP_TIMEOUT = 5_000L
    }
}
