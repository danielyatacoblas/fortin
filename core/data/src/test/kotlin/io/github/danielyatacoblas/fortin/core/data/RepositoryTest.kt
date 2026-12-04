package io.github.danielyatacoblas.fortin.core.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import app.cash.turbine.test
import com.google.common.truth.Truth.assertThat
import io.github.danielyatacoblas.fortin.core.data.backup.InvalidBackupException
import io.github.danielyatacoblas.fortin.core.data.backup.RoomBackupRepository
import io.github.danielyatacoblas.fortin.core.data.db.DatabaseFactory
import io.github.danielyatacoblas.fortin.core.data.db.FortinDatabase
import io.github.danielyatacoblas.fortin.core.data.db.VaultDatabaseHolder
import io.github.danielyatacoblas.fortin.core.data.db.VaultLockedException
import io.github.danielyatacoblas.fortin.core.data.repository.RoomBudgetRepository
import io.github.danielyatacoblas.fortin.core.data.repository.RoomMerchantRuleRepository
import io.github.danielyatacoblas.fortin.core.data.repository.RoomTransactionRepository
import io.github.danielyatacoblas.fortin.core.model.Money
import io.github.danielyatacoblas.fortin.core.model.SystemCategories
import io.github.danielyatacoblas.fortin.core.model.TimeSource
import io.github.danielyatacoblas.fortin.core.model.Transaction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertThrows
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId
import java.time.ZonedDateTime

@RunWith(RobolectricTestRunner::class)
class RepositoryTest {
    private val zone = ZoneId.of("America/Lima")
    private val time = object : TimeSource {
        override fun now(): Instant = ZonedDateTime.of(2026, 12, 15, 10, 0, 0, 0, zone).toInstant()
        override val zone: ZoneId = this@RepositoryTest.zone
    }

    /** Same schema, no SQLCipher: native SQLCipher does not run on the JVM. */
    private val factory = object : DatabaseFactory {
        override fun create(key: ByteArray): FortinDatabase =
            Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), FortinDatabase::class.java)
                .allowMainThreadQueries()
                .build()

        override fun createInMemory(): FortinDatabase = create(ByteArray(0))

        override fun delete() = Unit
    }

    private lateinit var holder: VaultDatabaseHolder
    private lateinit var transactions: RoomTransactionRepository

    @Before
    fun setUp() {
        holder = VaultDatabaseHolder(factory, Dispatchers.Unconfined)
        transactions = RoomTransactionRepository(holder, time)
    }

    @After
    fun tearDown() = holder.close()

    private fun tx(day: Int, minor: Long, merchant: String = "Wong", month: Int = 12) = Transaction(
        amount = Money(minor),
        occurredAt = ZonedDateTime.of(2026, month, day, 12, 0, 0, 0, zone).toInstant(),
        merchant = merchant,
        categoryId = SystemCategories.GROCERIES,
    )

    @Test
    fun `locked vault emits empty lists and rejects writes`() = runBlocking<Unit> {
        assertThat(transactions.observeRecent(10).first()).isEmpty()
        assertThrows(VaultLockedException::class.java) { runBlocking { transactions.save(tx(1, 100)) } }
    }

    @Test
    fun `saves, updates and lists transactions of a month`() = runBlocking<Unit> {
        holder.open(ByteArray(32))
        val id = transactions.save(tx(3, 1500))
        transactions.save(tx(4, 900))
        transactions.save(tx(28, 100, month = 11))

        val month = transactions.observeMonth(YearMonth.of(2026, 12)).first()
        assertThat(month.map { it.amount.minor }).containsExactly(900L, 1500L).inOrder()

        val updatedId = transactions.save(transactions.get(id)!!.copy(merchant = "Plaza Vea"))
        assertThat(updatedId).isEqualTo(id)
        assertThat(transactions.get(id)!!.merchant).isEqualTo("Plaza Vea")

        transactions.delete(id)
        assertThat(transactions.get(id)).isNull()
    }

    @Test
    fun `closing the vault clears observed data`() = runBlocking<Unit> {
        holder.open(ByteArray(32))
        transactions.save(tx(3, 1500))
        transactions.observeRecent(10).test {
            assertThat(awaitItem()).hasSize(1)
            holder.close()
            assertThat(awaitItem()).isEmpty()
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `rejects non-positive amounts`() = runBlocking<Unit> {
        holder.open(ByteArray(32))
        assertThrows(IllegalArgumentException::class.java) { runBlocking { transactions.save(tx(1, 0)) } }
    }

    @Test
    fun `merchant rules learn and overwrite`() = runBlocking<Unit> {
        holder.open(ByteArray(32))
        val rules = RoomMerchantRuleRepository(holder)
        rules.learn("tambo", SystemCategories.FOOD)
        rules.learn("tambo", SystemCategories.GROCERIES)
        rules.recordHit("tambo")
        val rule = rules.find("tambo")!!
        assertThat(rule.categoryId).isEqualTo(SystemCategories.GROCERIES)
        assertThat(rule.hits).isEqualTo(1)
        assertThat(rules.all()).hasSize(1)
    }

    @Test
    fun `budgets are unique per category and month`() = runBlocking<Unit> {
        holder.open(ByteArray(32))
        val budgets = RoomBudgetRepository(holder)
        val month = YearMonth.of(2026, 12)
        budgets.set(SystemCategories.FOOD, month, Money(50000))
        budgets.set(SystemCategories.FOOD, month, Money(60000))
        assertThat(budgets.observeMonth(month).first().single().limit).isEqualTo(Money(60000))
        budgets.remove(SystemCategories.FOOD, month)
        assertThat(budgets.observeMonth(month).first()).isEmpty()
    }

    @Test
    fun `backup round trip restores the same data`() = runBlocking<Unit> {
        holder.open(ByteArray(32))
        val backup = RoomBackupRepository(holder, time)
        transactions.save(tx(3, 1500, "Wong"))
        transactions.save(tx(4, 2500, "Tottus"))
        RoomBudgetRepository(holder).set(SystemCategories.FOOD, YearMonth.of(2026, 12), Money(1000))
        val bytes = backup.exportSnapshot()

        transactions.save(tx(5, 999, "Extra"))
        val restored = backup.importSnapshot(bytes)

        assertThat(restored).isEqualTo(2)
        assertThat(transactions.observeRecent(10).first().map { it.merchant }).containsExactly("Tottus", "Wong")
    }

    @Test
    fun `backup decoding rejects tampered content`() {
        assertThrows(InvalidBackupException::class.java) { RoomBackupRepository.decode("not json".toByteArray()) }
        val badCategory =
            """{"exportedAtMillis":1,"transactions":[{"amountMinor":5,"currency":"PEN","occurredAt":1,""" +
                """"merchant":"x","note":"","categoryId":"casino","source":"MANUAL",""" +
                """"categorizedBy":"USER","confidence":1}],""" +
                """"rules":[],"budgets":[]}"""
        assertThrows(InvalidBackupException::class.java) { RoomBackupRepository.decode(badCategory.toByteArray()) }
        val newer = """{"version":99,"exportedAtMillis":1,"transactions":[],"rules":[],"budgets":[]}"""
        assertThrows(InvalidBackupException::class.java) { RoomBackupRepository.decode(newer.toByteArray()) }
    }
}
