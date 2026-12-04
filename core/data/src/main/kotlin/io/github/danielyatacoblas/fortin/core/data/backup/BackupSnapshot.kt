package io.github.danielyatacoblas.fortin.core.data.backup

import kotlinx.serialization.Serializable

/** Plain-text payload of an export. It is only ever written to disk encrypted (see PassphraseBox). */
@Serializable
data class BackupSnapshot(
    val format: String = FORMAT,
    val version: Int = VERSION,
    val exportedAtMillis: Long,
    val transactions: List<TransactionDto>,
    val rules: List<RuleDto>,
    val budgets: List<BudgetDto>,
) {
    companion object {
        const val FORMAT = "fortin-backup"
        const val VERSION = 1
    }
}

@Serializable
data class TransactionDto(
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

@Serializable
data class RuleDto(val pattern: String, val categoryId: String, val hits: Int, val learnedFromUser: Boolean)

@Serializable
data class BudgetDto(val categoryId: String, val month: String, val limitMinor: Long, val currency: String)
