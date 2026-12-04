package io.github.danielyatacoblas.fortin.core.testing

import io.github.danielyatacoblas.fortin.core.data.repository.AiRunRepository
import io.github.danielyatacoblas.fortin.core.data.repository.AppSettings
import io.github.danielyatacoblas.fortin.core.data.repository.AuditRepository
import io.github.danielyatacoblas.fortin.core.data.repository.BudgetRepository
import io.github.danielyatacoblas.fortin.core.data.repository.MerchantRuleRepository
import io.github.danielyatacoblas.fortin.core.data.repository.SettingsRepository
import io.github.danielyatacoblas.fortin.core.data.repository.SummaryRepository
import io.github.danielyatacoblas.fortin.core.data.repository.TransactionRepository
import io.github.danielyatacoblas.fortin.core.model.AiRun
import io.github.danielyatacoblas.fortin.core.model.AuditEvent
import io.github.danielyatacoblas.fortin.core.model.Budget
import io.github.danielyatacoblas.fortin.core.model.MerchantRule
import io.github.danielyatacoblas.fortin.core.model.Money
import io.github.danielyatacoblas.fortin.core.model.MonthlySummary
import io.github.danielyatacoblas.fortin.core.model.ThemeMode
import io.github.danielyatacoblas.fortin.core.model.Transaction
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import java.time.YearMonth
import java.time.ZoneId

class InMemoryTransactionRepository(private val zone: ZoneId = ZoneId.of("America/Lima")) : TransactionRepository {
    val items = MutableStateFlow<List<Transaction>>(emptyList())
    private var nextId = 1L

    override fun observeMonth(month: YearMonth): Flow<List<Transaction>> = items.map { list ->
        list.filter { YearMonth.from(it.occurredAt.atZone(zone)) == month }.sortedByDescending { it.occurredAt }
    }

    override fun observeRecent(limit: Int): Flow<List<Transaction>> =
        items.map { list -> list.sortedByDescending { it.occurredAt }.take(limit) }

    override suspend fun get(id: Long): Transaction? = items.value.firstOrNull { it.id == id }

    override suspend fun save(transaction: Transaction): Long {
        require(transaction.amount.minor > 0)
        val id = if (transaction.id == 0L) nextId++ else transaction.id
        items.update { list -> list.filterNot { it.id == id } + transaction.copy(id = id) }
        return id
    }

    override suspend fun delete(id: Long) = items.update { list -> list.filterNot { it.id == id } }
}

class InMemoryMerchantRuleRepository : MerchantRuleRepository {
    val rules = mutableMapOf<String, MerchantRule>()

    override suspend fun find(pattern: String): MerchantRule? = rules[pattern]

    override suspend fun all(): List<MerchantRule> = rules.values.toList()

    override suspend fun learn(pattern: String, categoryId: String) {
        if (pattern.isBlank()) return
        rules[pattern] = (rules[pattern] ?: MerchantRule(pattern = pattern, categoryId = categoryId))
            .copy(categoryId = categoryId, learnedFromUser = true)
    }

    override suspend fun recordHit(pattern: String) {
        rules[pattern]?.let { rules[pattern] = it.copy(hits = it.hits + 1) }
    }
}

class InMemoryBudgetRepository : BudgetRepository {
    val budgets = MutableStateFlow<List<Budget>>(emptyList())

    override fun observeMonth(month: YearMonth): Flow<List<Budget>> = budgets.map { list ->
        list.filter {
            it.month ==
                month
        }
    }

    override suspend fun set(categoryId: String, month: YearMonth, limit: Money) = budgets.update { list ->
        list.filterNot { it.categoryId == categoryId && it.month == month } + Budget(0, categoryId, month, limit)
    }

    override suspend fun remove(categoryId: String, month: YearMonth) = budgets.update { list ->
        list.filterNot { it.categoryId == categoryId && it.month == month }
    }
}

class InMemorySummaryRepository : SummaryRepository {
    val summaries = MutableStateFlow<Map<YearMonth, MonthlySummary>>(emptyMap())

    override fun observe(month: YearMonth): Flow<MonthlySummary?> = summaries.map { it[month] }

    override suspend fun save(summary: MonthlySummary) = summaries.update { it + (summary.month to summary) }
}

class InMemoryAuditRepository : AuditRepository {
    val events = MutableStateFlow<List<AuditEvent>>(emptyList())

    override fun observeLatest(limit: Int): Flow<List<AuditEvent>> = events.map { it.reversed().take(limit) }

    override suspend fun record(event: AuditEvent): Long {
        val id = events.value.size + 1L
        events.update { it + event.copy(id = id) }
        return id
    }
}

class InMemoryAiRunRepository : AiRunRepository {
    val runs = MutableStateFlow<List<AiRun>>(emptyList())

    override fun observeLatest(limit: Int): Flow<List<AiRun>> = runs.map { it.reversed().take(limit) }

    override suspend fun record(run: AiRun) = runs.update { it + run }
}

class InMemorySettingsRepository(initial: AppSettings = AppSettings()) : SettingsRepository {
    private val state = MutableStateFlow(initial)
    override val settings: Flow<AppSettings> = state

    override suspend fun setLockTimeout(seconds: Int) = state.update { it.copy(lockTimeoutSeconds = seconds) }

    override suspend fun setShakeToHide(enabled: Boolean) = state.update { it.copy(shakeToHide = enabled) }

    override suspend fun setThemeMode(mode: ThemeMode) = state.update { it.copy(themeMode = mode) }

    override suspend fun setDynamicColor(enabled: Boolean) = state.update { it.copy(dynamicColor = enabled) }
}
