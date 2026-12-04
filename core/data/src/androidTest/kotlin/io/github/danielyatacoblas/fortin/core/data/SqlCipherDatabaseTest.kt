package io.github.danielyatacoblas.fortin.core.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import io.github.danielyatacoblas.fortin.core.data.db.FortinDatabase
import io.github.danielyatacoblas.fortin.core.data.db.SqlCipherDatabaseFactory
import io.github.danielyatacoblas.fortin.core.data.db.VaultDatabaseHolder
import io.github.danielyatacoblas.fortin.core.data.repository.RoomTransactionRepository
import io.github.danielyatacoblas.fortin.core.model.Money
import io.github.danielyatacoblas.fortin.core.model.SystemCategories
import io.github.danielyatacoblas.fortin.core.model.SystemTimeSource
import io.github.danielyatacoblas.fortin.core.model.Transaction
import java.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertThrows
import org.junit.Test
import org.junit.runner.RunWith

/** Sprint 1 spike, on a real device: Room 2.8.5 + SQLCipher 4.21.0 (plan A). */
@RunWith(AndroidJUnit4::class)
class SqlCipherDatabaseTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val factory = SqlCipherDatabaseFactory(context)

    @After
    fun cleanUp() {
        context.deleteDatabase(FortinDatabase.NAME)
    }

    @Test
    fun encryptedRoundTrip_and_wrongKeyIsRejected() = runBlocking<Unit> {
        val key = ByteArray(32) { (it * 3).toByte() }
        val holder = VaultDatabaseHolder(factory, Dispatchers.IO)
        holder.open(key)
        val repo = RoomTransactionRepository(holder, SystemTimeSource)
        repo.save(Transaction(amount = Money(1234), occurredAt = Instant.now(), merchant = "BembosSecreto", categoryId = SystemCategories.FOOD))
        holder.close()

        val file = context.getDatabasePath(FortinDatabase.NAME)
        val raw = file.readBytes()
        assertThat(String(raw.copyOf(15), Charsets.US_ASCII)).isNotEqualTo("SQLite format 3")
        assertThat(String(raw, Charsets.ISO_8859_1)).doesNotContain("BembosSecreto")

        holder.open(key)
        assertThat(repo.observeRecent(10).first().single().merchant).isEqualTo("BembosSecreto")
        holder.close()

        val intruder = VaultDatabaseHolder(factory, Dispatchers.IO)
        assertThrows(RuntimeException::class.java) { runBlocking { intruder.open(ByteArray(32)) } }
        assertThat(intruder.isOpen).isFalse()
    }
}
