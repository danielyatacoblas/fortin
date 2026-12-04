package io.github.danielyatacoblas.fortin.core.data.db

import io.github.danielyatacoblas.fortin.core.model.Budget
import io.github.danielyatacoblas.fortin.core.model.Money
import io.github.danielyatacoblas.fortin.core.model.SystemCategories
import io.github.danielyatacoblas.fortin.core.model.Transaction
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.getAndUpdate
import kotlinx.coroutines.withContext

/** Sample content for [VaultStorage.openDemo]. */
data class DemoSeed(val transactions: List<Transaction>, val budgets: List<Budget>)

class VaultLockedException : IllegalStateException("The vault is locked")

/** What the vault session opens with the DEK. Lets the security layer be tested without Room. */
interface VaultStorage {
    suspend fun open(key: ByteArray)

    /** Opens an in-memory database filled with sample data (demo mode). */
    suspend fun openDemo(seed: DemoSeed)
    fun close()
    fun destroy()
}

/**
 * Owns the single open instance of the encrypted database. It only exists while the vault
 * session is unlocked; closing it drops every reference so repositories go quiet.
 */
class VaultDatabaseHolder(
    private val factory: DatabaseFactory,
    private val ioDispatcher: CoroutineDispatcher,
) : VaultStorage {
    private val state = MutableStateFlow<FortinDatabase?>(null)
    val database: StateFlow<FortinDatabase?> = state.asStateFlow()

    val isOpen: Boolean get() = state.value != null

    override suspend fun open(key: ByteArray) = withContext(ioDispatcher) {
        if (state.value != null) return@withContext
        val db = factory.create(key)
        try {
            // First access validates the key (SQLCipher fails here on a wrong key) and seeds defaults.
            db.categoryDao().insertAll(SystemCategories.all.map { it.toEntity() })
            db.accountDao().insertAll(
                listOf(AccountEntity(Transaction.DEFAULT_ACCOUNT_ID, "Principal", Money.DEFAULT_CURRENCY)),
            )
        } catch (@Suppress("TooGenericExceptionCaught") e: RuntimeException) {
            db.close()
            throw e
        }
        state.value = db
    }

    override suspend fun openDemo(seed: DemoSeed) = withContext(ioDispatcher) {
        close()
        val db = factory.createInMemory()
        db.categoryDao().insertAll(SystemCategories.all.map { it.toEntity() })
        db.accountDao().insertAll(
            listOf(AccountEntity(Transaction.DEFAULT_ACCOUNT_ID, "Principal", Money.DEFAULT_CURRENCY)),
        )
        db.transactionDao().insertAll(seed.transactions.map { it.toEntity() })
        seed.budgets.forEach { db.budgetDao().upsert(it.toEntity()) }
        state.value = db
    }

    override fun close() {
        state.getAndUpdate { null }?.close()
    }

    /** Closes and removes the database file. Used by "delete everything". */
    override fun destroy() {
        close()
        factory.delete()
    }

    fun require(): FortinDatabase = state.value ?: throw VaultLockedException()

    @OptIn(ExperimentalCoroutinesApi::class)
    fun <T> observe(whenLocked: T, block: (FortinDatabase) -> Flow<T>): Flow<T> =
        state.flatMapLatest { db -> if (db == null) flowOf(whenLocked) else block(db) }
}
