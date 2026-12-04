package io.github.danielyatacoblas.fortin.core.data.repository

import io.github.danielyatacoblas.fortin.core.data.db.MerchantRuleEntity
import io.github.danielyatacoblas.fortin.core.data.db.VaultDatabaseHolder
import io.github.danielyatacoblas.fortin.core.data.db.toEntity
import io.github.danielyatacoblas.fortin.core.data.db.toModel
import io.github.danielyatacoblas.fortin.core.model.AiRun
import io.github.danielyatacoblas.fortin.core.model.AuditEvent
import io.github.danielyatacoblas.fortin.core.model.Budget
import io.github.danielyatacoblas.fortin.core.model.MerchantRule
import io.github.danielyatacoblas.fortin.core.model.Money
import io.github.danielyatacoblas.fortin.core.model.MonthlySummary
import io.github.danielyatacoblas.fortin.core.model.TimeSource
import io.github.danielyatacoblas.fortin.core.model.Transaction
import io.github.danielyatacoblas.fortin.core.model.instantRange
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.YearMonth

class RoomTransactionRepository(
    private val holder: VaultDatabaseHolder,
    private val time: TimeSource,
) : TransactionRepository {

    override fun observeMonth(month: YearMonth): Flow<List<Transaction>> {
        val (start, end) = month.instantRange(time.zone)
        return holder.observe(emptyList()) { db ->
            db.transactionDao().observeBetween(start.toEpochMilli(), end.toEpochMilli())
                .map { list -> list.map { it.toModel() } }
        }
    }

    override fun observeRecent(limit: Int): Flow<List<Transaction>> = holder.observe(emptyList()) { db ->
        db.transactionDao().observeRecent(limit).map { list -> list.map { it.toModel() } }
    }

    override suspend fun get(id: Long): Transaction? = holder.require().transactionDao().get(id)?.toModel()

    override suspend fun save(transaction: Transaction): Long {
        require(transaction.amount.minor > 0) { "Amount must be positive" }
        val id = holder.require().transactionDao().upsert(transaction.toEntity())
        // Upsert returns -1 when it updated an existing row.
        return if (id == -1L) transaction.id else id
    }

    override suspend fun delete(id: Long) = holder.require().transactionDao().delete(id)
}

class RoomMerchantRuleRepository(private val holder: VaultDatabaseHolder) : MerchantRuleRepository {
    override suspend fun find(pattern: String): MerchantRule? =
        holder.require().merchantRuleDao().find(pattern)?.toModel()

    override suspend fun all(): List<MerchantRule> = holder.require().merchantRuleDao().getAll().map { it.toModel() }

    override suspend fun learn(pattern: String, categoryId: String) {
        if (pattern.isBlank()) return
        val dao = holder.require().merchantRuleDao()
        val existing = dao.find(pattern)
        dao.upsert(
            existing?.copy(categoryId = categoryId, learnedFromUser = true)
                ?: MerchantRuleEntity(pattern = pattern, categoryId = categoryId, hits = 0, learnedFromUser = true),
        )
    }

    override suspend fun recordHit(pattern: String) = holder.require().merchantRuleDao().incrementHits(pattern)
}

class RoomBudgetRepository(private val holder: VaultDatabaseHolder) : BudgetRepository {
    override fun observeMonth(month: YearMonth): Flow<List<Budget>> = holder.observe(emptyList()) { db ->
        db.budgetDao().observeMonth(month.toString()).map { list -> list.map { it.toModel() } }
    }

    override suspend fun set(categoryId: String, month: YearMonth, limit: Money) {
        require(limit.minor > 0) { "Budget must be positive" }
        val dao = holder.require().budgetDao()
        val existingId = dao.find(categoryId, month.toString())?.id ?: 0
        dao.upsert(Budget(existingId, categoryId, month, limit).toEntity())
    }

    override suspend fun remove(categoryId: String, month: YearMonth) =
        holder.require().budgetDao().delete(categoryId, month.toString())
}

class RoomSummaryRepository(private val holder: VaultDatabaseHolder) : SummaryRepository {
    override fun observe(month: YearMonth): Flow<MonthlySummary?> = holder.observe(null) { db ->
        db.monthlySummaryDao().observe(month.toString()).map { it?.toModel() }
    }

    override suspend fun save(summary: MonthlySummary) = holder.require().monthlySummaryDao().upsert(summary.toEntity())
}

class RoomAuditRepository(private val holder: VaultDatabaseHolder) : AuditRepository {
    override fun observeLatest(limit: Int): Flow<List<AuditEvent>> = holder.observe(emptyList()) { db ->
        db.auditEventDao().observeLatest(limit).map { list -> list.map { it.toModel() } }
    }

    override suspend fun record(event: AuditEvent): Long = holder.require().auditEventDao().insert(event.toEntity())
}

class RoomAiRunRepository(private val holder: VaultDatabaseHolder) : AiRunRepository {
    override fun observeLatest(limit: Int): Flow<List<AiRun>> = holder.observe(emptyList()) { db ->
        db.aiRunDao().observeLatest(limit).map { list -> list.map { it.toModel() } }
    }

    override suspend fun record(run: AiRun) {
        // Metrics are best effort: never fail a user action because the vault locked meanwhile.
        holder.database.value?.aiRunDao()?.insert(run.toEntity())
    }
}
