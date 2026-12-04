package io.github.danielyatacoblas.fortin.core.data.db

import android.content.Context
import androidx.room.Room
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory

/** Creates the vault database for a given key. Swapped for an unencrypted in-memory DB in tests. */
interface DatabaseFactory {
    fun create(key: ByteArray): FortinDatabase

    /** Unencrypted, in-memory database for the demo mode. Nothing touches the disk. */
    fun createInMemory(): FortinDatabase
    fun delete()
}

/**
 * Plan A of the Sprint 1 spike: Room 2.8.5 on top of SQLCipher 4.21.0 through
 * `SupportOpenHelperFactory`. The DEK is already 256 random bits, so it is passed as a raw key
 * (`x'…'`) and SQLCipher skips its own PBKDF2 pass.
 */
class SqlCipherDatabaseFactory(private val context: Context) : DatabaseFactory {

    override fun create(key: ByteArray): FortinDatabase {
        loadNativeLibrary()
        val rawKey = rawKeyLiteral(key)
        val factory = SupportOpenHelperFactory(rawKey)
        return Room.databaseBuilder(context, FortinDatabase::class.java, FortinDatabase.NAME)
            .openHelperFactory(factory)
            .build()
    }

    override fun createInMemory(): FortinDatabase =
        Room.inMemoryDatabaseBuilder(context, FortinDatabase::class.java).build()

    override fun delete() {
        context.deleteDatabase(FortinDatabase.NAME)
    }

    private fun loadNativeLibrary() {
        if (!loaded) {
            System.loadLibrary("sqlcipher")
            loaded = true
        }
    }

    companion object {
        @Volatile
        private var loaded = false

        private const val HEX_RADIX = 16
        private const val BYTE_MASK = 0xFF
        private const val NIBBLE_MASK = 0x0F
        private const val NIBBLE_BITS = 4

        /** `x'<hex>'` tells SQLCipher the bytes are the final key, not a passphrase. */
        fun rawKeyLiteral(key: ByteArray): ByteArray {
            val hex = StringBuilder(key.size * 2 + 3).append("x'")
            key.forEach { byte ->
                val value = byte.toInt() and BYTE_MASK
                hex.append(Character.forDigit(value shr NIBBLE_BITS, HEX_RADIX))
                hex.append(Character.forDigit(value and NIBBLE_MASK, HEX_RADIX))
            }
            return hex.append('\'').toString().toByteArray(Charsets.US_ASCII)
        }
    }
}
