package io.github.danielyatacoblas.fortin.core.data

import com.google.common.truth.Truth.assertThat
import io.github.danielyatacoblas.fortin.core.data.db.SqlCipherDatabaseFactory
import org.junit.Test

class RawKeyTest {
    @Test
    fun `raw key literal is x quoted lowercase hex`() {
        val key = byteArrayOf(0x00, 0x0F, 0x7F, 0x80.toByte(), 0xFF.toByte())
        val literal = SqlCipherDatabaseFactory.rawKeyLiteral(key).toString(Charsets.US_ASCII)
        assertThat(literal).isEqualTo("x'000f7f80ff'")
    }

    @Test
    fun `256-bit key yields 64 hex chars`() {
        val literal = SqlCipherDatabaseFactory.rawKeyLiteral(ByteArray(32) { it.toByte() }).toString(Charsets.US_ASCII)
        assertThat(literal).hasLength(64 + 3)
    }
}
