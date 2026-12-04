package io.github.danielyatacoblas.fortin.core.data.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "accounts")
data class AccountEntity(@PrimaryKey val id: Long, val name: String, val currency: String)

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey val id: String,
    val name: String,
    val icon: String,
    val color: Long,
    val isSystem: Boolean,
)

@Entity(
    tableName = "transactions",
    indices = [Index("occurredAt"), Index("categoryId")],
)
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val accountId: Long,
    val amountMinor: Long,
    val currency: String,
    val occurredAt: Long,
    val merchant: String,
    val note: String,
    val categoryId: String,
    val source: String,
    val categorizedBy: String,
    val confidence: Float,
)

@Entity(tableName = "merchant_rules", indices = [Index(value = ["pattern"], unique = true)])
data class MerchantRuleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val pattern: String,
    val categoryId: String,
    val hits: Int,
    val learnedFromUser: Boolean,
)

@Entity(tableName = "budgets", indices = [Index(value = ["categoryId", "month"], unique = true)])
data class BudgetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val categoryId: String,
    val month: String,
    val limitMinor: Long,
    val currency: String,
)

@Entity(tableName = "monthly_summaries")
data class MonthlySummaryEntity(
    @PrimaryKey val month: String,
    val text: String,
    val generatedBy: String,
    val latencyMs: Long,
    val createdAt: Long,
)

@Entity(tableName = "audit_events", indices = [Index("at")])
data class AuditEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: String,
    val at: Long,
    val authMethod: String,
    val keySecurityLevel: String,
    val signature: String?,
    val signedPayload: String?,
)

@Entity(tableName = "ai_runs", indices = [Index("at")])
data class AiRunEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val task: String,
    val engine: String,
    val latencyMs: Long,
    val inputTokensApprox: Int,
    val accepted: Boolean?,
    val at: Long,
)
