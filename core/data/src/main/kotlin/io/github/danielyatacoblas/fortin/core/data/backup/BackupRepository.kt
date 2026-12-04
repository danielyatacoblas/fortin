package io.github.danielyatacoblas.fortin.core.data.backup

import androidx.room.withTransaction
import io.github.danielyatacoblas.fortin.core.data.db.BudgetEntity
import io.github.danielyatacoblas.fortin.core.data.db.MerchantRuleEntity
import io.github.danielyatacoblas.fortin.core.data.db.TransactionEntity
import io.github.danielyatacoblas.fortin.core.data.db.VaultDatabaseHolder
import io.github.danielyatacoblas.fortin.core.data.db.toModel
import io.github.danielyatacoblas.fortin.core.model.SystemCategories
import io.github.danielyatacoblas.fortin.core.model.TimeSource
import io.github.danielyatacoblas.fortin.core.model.Transaction
import io.github.danielyatacoblas.fortin.core.model.TransactionCsv
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import java.time.YearMonth
import java.time.ZoneId

class InvalidBackupException(message: String, cause: Throwable? = null) : Exception(message, cause)

interface BackupRepository {
    /** Serialized snapshot of the vault (plain JSON bytes; the caller encrypts them). */
    suspend fun exportSnapshot(): ByteArray

    /** Replaces the vault content with the snapshot. Validates everything before touching data. */
    suspend fun importSnapshot(bytes: ByteArray): Int

    /** Every movement as UTF-8 CSV (with BOM, so Excel reads accents) for spreadsheets. Not encrypted. */
    suspend fun exportCsv(zone: ZoneId): ByteArray
}

class RoomBackupRepository(
    private val holder: VaultDatabaseHolder,
    private val time: TimeSource,
) : BackupRepository {

    override suspend fun exportSnapshot(): ByteArray {
        val db = holder.require()
        val snapshot = BackupSnapshot(
            exportedAtMillis = time.now().toEpochMilli(),
            transactions = db.transactionDao().getAll().map {
                TransactionDto(
                    it.amountMinor, it.currency, it.occurredAt, it.merchant, it.note,
                    it.categoryId, it.source, it.categorizedBy, it.confidence,
                )
            },
            rules = db.merchantRuleDao().getAll().map {
                RuleDto(
                    it.pattern,
                    it.categoryId,
                    it.hits,
                    it.learnedFromUser,
                )
            },
            budgets = db.budgetDao().getAll().map { BudgetDto(it.categoryId, it.month, it.limitMinor, it.currency) },
        )
        return json.encodeToString(BackupSnapshot.serializer(), snapshot).toByteArray(Charsets.UTF_8)
    }

    override suspend fun exportCsv(zone: ZoneId): ByteArray {
        val transactions = holder.require().transactionDao().getAll().map { it.toModel() }
        return UTF8_BOM + TransactionCsv.write(transactions, zone).toByteArray(Charsets.UTF_8)
    }

    override suspend fun importSnapshot(bytes: ByteArray): Int {
        val snapshot = decode(bytes)
        val db = holder.require()
        db.withTransaction {
            db.transactionDao().deleteAll()
            db.merchantRuleDao().deleteAll()
            db.budgetDao().deleteAll()
            db.transactionDao().insertAll(
                snapshot.transactions.map {
                    TransactionEntity(
                        accountId = Transaction.DEFAULT_ACCOUNT_ID,
                        amountMinor = it.amountMinor,
                        currency = it.currency,
                        occurredAt = it.occurredAt,
                        merchant = it.merchant,
                        note = it.note,
                        categoryId = it.categoryId,
                        source = it.source,
                        categorizedBy = it.categorizedBy,
                        confidence = it.confidence,
                    )
                },
            )
            snapshot.rules.forEach {
                db.merchantRuleDao().upsert(
                    MerchantRuleEntity(
                        pattern = it.pattern,
                        categoryId = it.categoryId,
                        hits = it.hits,
                        learnedFromUser = it.learnedFromUser,
                    ),
                )
            }
            snapshot.budgets.forEach {
                db.budgetDao().upsert(
                    BudgetEntity(
                        categoryId = it.categoryId,
                        month = it.month,
                        limitMinor = it.limitMinor,
                        currency = it.currency,
                    ),
                )
            }
        }
        return snapshot.transactions.size
    }

    companion object {
        private val json = Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
        }

        fun decode(bytes: ByteArray): BackupSnapshot {
            val snapshot = try {
                json.decodeFromString(BackupSnapshot.serializer(), bytes.toString(Charsets.UTF_8))
            } catch (e: SerializationException) {
                throw InvalidBackupException("Malformed backup", e)
            } catch (e: IllegalArgumentException) {
                throw InvalidBackupException("Malformed backup", e)
            }
            validate(snapshot)
            return snapshot
        }

        private fun validate(snapshot: BackupSnapshot) {
            if (snapshot.format != BackupSnapshot.FORMAT) throw InvalidBackupException("Unknown format")
            if (snapshot.version > BackupSnapshot.VERSION) throw InvalidBackupException("Backup from a newer version")
            snapshot.transactions.forEach {
                if (it.amountMinor <= 0) throw InvalidBackupException("Non-positive amount")
                if (it.categoryId !in SystemCategories.ids) {
                    throw InvalidBackupException(
                        "Unknown category ${it.categoryId}",
                    )
                }
            }
            snapshot.budgets.forEach { budget ->
                runCatching { YearMonth.parse(budget.month) }
                    .getOrElse { throw InvalidBackupException("Bad month ${budget.month}", it) }
            }
        }
    }
}

private val UTF8_BOM = byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte())
