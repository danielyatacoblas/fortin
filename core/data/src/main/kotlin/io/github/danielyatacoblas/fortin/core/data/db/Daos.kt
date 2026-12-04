package io.github.danielyatacoblas.fortin.core.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface AccountDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(accounts: List<AccountEntity>)
}

@Dao
interface CategoryDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(categories: List<CategoryEntity>)

    @Query("SELECT * FROM categories ORDER BY name")
    fun observeAll(): Flow<List<CategoryEntity>>
}

@Dao
interface TransactionDao {
    @Query(
        "SELECT * FROM transactions WHERE occurredAt >= :fromMillis AND occurredAt < :toMillis " +
            "ORDER BY occurredAt DESC, id DESC",
    )
    fun observeBetween(fromMillis: Long, toMillis: Long): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions ORDER BY occurredAt DESC, id DESC LIMIT :limit")
    fun observeRecent(limit: Int): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions WHERE id = :id")
    suspend fun get(id: Long): TransactionEntity?

    @Query("SELECT * FROM transactions ORDER BY occurredAt")
    suspend fun getAll(): List<TransactionEntity>

    @Upsert
    suspend fun upsert(entity: TransactionEntity): Long

    @Insert
    suspend fun insertAll(entities: List<TransactionEntity>)

    @Query("DELETE FROM transactions WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("DELETE FROM transactions")
    suspend fun deleteAll()
}

@Dao
interface MerchantRuleDao {
    @Query("SELECT * FROM merchant_rules WHERE pattern = :pattern")
    suspend fun find(pattern: String): MerchantRuleEntity?

    @Query("SELECT * FROM merchant_rules ORDER BY hits DESC")
    suspend fun getAll(): List<MerchantRuleEntity>

    @Upsert
    suspend fun upsert(entity: MerchantRuleEntity)

    @Query("UPDATE merchant_rules SET hits = hits + 1 WHERE pattern = :pattern")
    suspend fun incrementHits(pattern: String)

    @Query("DELETE FROM merchant_rules")
    suspend fun deleteAll()
}

@Dao
interface BudgetDao {
    @Query("SELECT * FROM budgets WHERE month = :month")
    fun observeMonth(month: String): Flow<List<BudgetEntity>>

    @Query("SELECT * FROM budgets")
    suspend fun getAll(): List<BudgetEntity>

    @Query("SELECT * FROM budgets WHERE categoryId = :categoryId AND month = :month")
    suspend fun find(categoryId: String, month: String): BudgetEntity?

    @Upsert
    suspend fun upsert(entity: BudgetEntity)

    @Query("DELETE FROM budgets WHERE categoryId = :categoryId AND month = :month")
    suspend fun delete(categoryId: String, month: String)

    @Query("DELETE FROM budgets")
    suspend fun deleteAll()
}

@Dao
interface MonthlySummaryDao {
    @Query("SELECT * FROM monthly_summaries WHERE month = :month")
    fun observe(month: String): Flow<MonthlySummaryEntity?>

    @Upsert
    suspend fun upsert(entity: MonthlySummaryEntity)
}

@Dao
interface AuditEventDao {
    @Insert
    suspend fun insert(entity: AuditEventEntity): Long

    @Query("SELECT * FROM audit_events ORDER BY at DESC, id DESC LIMIT :limit")
    fun observeLatest(limit: Int): Flow<List<AuditEventEntity>>
}

@Dao
interface AiRunDao {
    @Insert
    suspend fun insert(entity: AiRunEntity)

    @Query("SELECT * FROM ai_runs ORDER BY at DESC LIMIT :limit")
    fun observeLatest(limit: Int): Flow<List<AiRunEntity>>
}
