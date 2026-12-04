package io.github.danielyatacoblas.fortin.core.data.db

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [
        AccountEntity::class,
        CategoryEntity::class,
        TransactionEntity::class,
        MerchantRuleEntity::class,
        BudgetEntity::class,
        MonthlySummaryEntity::class,
        AuditEventEntity::class,
        AiRunEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
abstract class FortinDatabase : RoomDatabase() {
    abstract fun accountDao(): AccountDao
    abstract fun categoryDao(): CategoryDao
    abstract fun transactionDao(): TransactionDao
    abstract fun merchantRuleDao(): MerchantRuleDao
    abstract fun budgetDao(): BudgetDao
    abstract fun monthlySummaryDao(): MonthlySummaryDao
    abstract fun auditEventDao(): AuditEventDao
    abstract fun aiRunDao(): AiRunDao

    companion object {
        const val NAME = "fortin-vault.db"
    }
}
