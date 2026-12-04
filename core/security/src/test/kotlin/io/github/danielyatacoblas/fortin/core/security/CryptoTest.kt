package io.github.danielyatacoblas.fortin.core.security

import com.google.common.truth.Truth.assertThat
import io.github.danielyatacoblas.fortin.core.security.crypto.CorruptBackupFileException
import io.github.danielyatacoblas.fortin.core.security.crypto.PassphraseBox
import io.github.danielyatacoblas.fortin.core.security.crypto.RecoveryCode
import io.github.danielyatacoblas.fortin.core.security.crypto.RecoveryWrapper
import io.github.danielyatacoblas.fortin.core.security.crypto.WrongSecretException
import org.junit.Assert.assertThrows
import org.junit.Test
import java.security.SecureRandom

class CryptoTest {
    private val random = SecureRandom()
    private val fastIterations = 1_000

    @Test
    fun `recovery codes are 24 crockford symbols and unique`() {
        val codes = List(50) { RecoveryCode.generate(random) }
        codes.forEach { assertThat(RecoveryCode.normalize(it)).isEqualTo(it) }
        assertThat(codes.toSet()).hasSize(50)
    }

    @Test
    fun `recovery code input is forgiving`() {
        val code = "ABCD0123EFGH4567JKMN89PQ"
        assertThat(RecoveryCode.format(code)).isEqualTo("ABCD-0123-EFGH-4567-JKMN-89PQ")
        assertThat(RecoveryCode.normalize("abcd-o123 efgh-4567-jkmn-89pq")).isEqualTo(code)
        assertThat(RecoveryCode.normalize("too-short")).isNull()
        assertThat(RecoveryCode.normalize("ABCD0123EFGH4567JKMN89PU")).isNull() // U is not in the alphabet
    }

    @Test
    fun `recovery wrapper round trips and rejects a wrong code`() {
        val wrapper = RecoveryWrapper(random, fastIterations)
        val dek = ByteArray(32) { it.toByte() }
        val sealed = wrapper.wrap(dek, "ABCD0123EFGH4567JKMN89PQ")
        assertThat(wrapper.unwrap(sealed, "ABCD0123EFGH4567JKMN89PQ")).isEqualTo(dek)
        assertThrows(WrongSecretException::class.java) { wrapper.unwrap(sealed, "ABCD0123EFGH4567JKMN89PR") }
    }

    @Test
    fun `recovery wrapper detects tampering`() {
        val wrapper = RecoveryWrapper(random, fastIterations)
        val sealed = wrapper.wrap(ByteArray(32), "ABCD0123EFGH4567JKMN89PQ")
        val tampered = sealed.copy(iterations = sealed.iterations + 1)
        assertThrows(WrongSecretException::class.java) { wrapper.unwrap(tampered, "ABCD0123EFGH4567JKMN89PQ") }
    }

    @Test
    fun `passphrase box round trips`() {
        val box = PassphraseBox(random, fastIterations)
        val plain = "{\"hello\":\"fortín\"}".toByteArray()
        val file = box.seal(plain, "correct horse".toCharArray())
        assertThat(box.open(file, "correct horse".toCharArray())).isEqualTo(plain)
    }

    @Test
    fun `passphrase box rejects wrong passphrase, foreign files and header tampering`() {
        val box = PassphraseBox(random, fastIterations)
        val file = box.seal("data".toByteArray(), "correct horse".toCharArray())
        assertThrows(WrongSecretException::class.java) { box.open(file, "wrong horse!".toCharArray()) }
        assertThrows(
            CorruptBackupFileException::class.java,
        ) { box.open("PK\u0003\u0004 zip".toByteArray(), "x".toCharArray()) }
        val tampered = file.copyOf().also { it[8] = (it[8] + 1).toByte() } // iteration count byte
        assertThrows(WrongSecretException::class.java) { box.open(tampered, "correct horse".toCharArray()) }
    }

    @Test
    fun `passphrase must be long enough`() {
        assertThrows(
            IllegalArgumentException::class.java,
        ) { PassphraseBox(random).seal(ByteArray(1), "short".toCharArray()) }
    }
}
