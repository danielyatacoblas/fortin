package io.github.danielyatacoblas.fortin.core.data.repository

import io.github.danielyatacoblas.fortin.core.model.AiRun
import io.github.danielyatacoblas.fortin.core.model.AuditEvent
import io.github.danielyatacoblas.fortin.core.model.Budget
import io.github.danielyatacoblas.fortin.core.model.MerchantRule
import io.github.danielyatacoblas.fortin.core.model.Money
import io.github.danielyatacoblas.fortin.core.model.MonthlySummary
import io.github.danielyatacoblas.fortin.core.model.Transaction
import kotlinx.coroutines.flow.Flow
import java.time.YearMonth

interface TransactionRepository {
    fun observeMonth(month: YearMonth): Flow<List<Transaction>>
    fun observeRecent(limit: Int): Flow<List<Transaction>>
    suspend fun get(id: Long): Transaction?
    suspend fun save(transaction: Transaction): Long
    suspend fun delete(id: Long)
}

interface MerchantRuleRepository {
    suspend fun find(pattern: String): MerchantRule?
    suspend fun all(): List<MerchantRule>

    /** Remembers (or overwrites) the category the user chose for a normalized merchant. */
    suspend fun learn(pattern: String, categoryId: String)
    suspend fun recordHit(pattern: String)
}

interface BudgetRepository {
    fun observeMonth(month: YearMonth): Flow<List<Budget>>
    suspend fun set(categoryId: String, month: YearMonth, limit: Money)
    suspend fun remove(categoryId: String, month: YearMonth)
}

interface SummaryRepository {
    fun observe(month: YearMonth): Flow<MonthlySummary?>
    suspend fun save(summary: MonthlySummary)
}

interface AuditRepository {
    fun observeLatest(limit: Int = 100): Flow<List<AuditEvent>>
    suspend fun record(event: AuditEvent): Long
}

interface AiRunRepository {
    fun observeLatest(limit: Int = 500): Flow<List<AiRun>>
    suspend fun record(run: AiRun)
}
