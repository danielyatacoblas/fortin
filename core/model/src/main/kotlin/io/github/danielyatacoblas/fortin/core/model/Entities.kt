package io.github.danielyatacoblas.fortin.core.model

import java.time.Instant
import java.time.YearMonth

data class Account(val id: Long, val name: String, val currency: String = Money.DEFAULT_CURRENCY)

data class Category(
    val id: String,
    val name: String,
    val icon: String,
    val color: Long,
    val isSystem: Boolean,
)

enum class TransactionSource { MANUAL, WIDGET, OCR, IMPORT }

enum class CategorizedBy { RULE, NANO, USER }

data class Transaction(
    val id: Long = 0,
    val accountId: Long = DEFAULT_ACCOUNT_ID,
    val amount: Money,
    val occurredAt: Instant,
    val merchant: String,
    val note: String = "",
    val categoryId: String,
    val source: TransactionSource = TransactionSource.MANUAL,
    val categorizedBy: CategorizedBy = CategorizedBy.USER,
    val confidence: Float = 1f,
) {
    companion object {
        const val DEFAULT_ACCOUNT_ID = 1L
    }
}

data class MerchantRule(
    val id: Long = 0,
    val pattern: String,
    val categoryId: String,
    val hits: Int = 0,
    val learnedFromUser: Boolean = true,
)

data class Budget(val id: Long = 0, val categoryId: String, val month: YearMonth, val limit: Money)

enum class SummaryEngine { NANO, TEMPLATE }

data class MonthlySummary(
    val month: YearMonth,
    val text: String,
    val generatedBy: SummaryEngine,
    val latencyMs: Long,
    val createdAt: Instant,
)

enum class AuthMethod { BIOMETRIC, DEVICE_CREDENTIAL, RECOVERY_CODE, UNKNOWN }

/** Where a key actually lives, as reported by KeyInfo#getSecurityLevel. */
enum class KeySecurityLevel { STRONGBOX, TEE, SOFTWARE, UNKNOWN }

enum class AuditType {
    VAULT_CREATED,
    VAULT_UNLOCKED,
    VAULT_RECOVERED,
    EXPORT,
    IMPORT,
    WIPE,
    ROTATE_RECOVERY_CODE,
    CHANGE_LOCK_TIMEOUT,
    EXPORT_CSV,
}

data class AuditEvent(
    val id: Long = 0,
    val type: AuditType,
    val at: Instant,
    val authMethod: AuthMethod,
    val keySecurityLevel: KeySecurityLevel,
    /** Base64 ECDSA signature by K_action over [signedPayload]; null when the event is not signed. */
    val signature: String? = null,
    val signedPayload: String? = null,
)

enum class AiTask { CATEGORIZE, SUMMARIZE }

enum class AiEngine { NANO, RULES }

data class AiRun(
    val id: Long = 0,
    val task: AiTask,
    val engine: AiEngine,
    val latencyMs: Long,
    val inputTokensApprox: Int,
    val accepted: Boolean?,
    val at: Instant,
)
