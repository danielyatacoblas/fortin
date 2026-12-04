package io.github.danielyatacoblas.fortin.core.security.crypto

import java.nio.ByteBuffer
import java.security.SecureRandom
import javax.crypto.AEADBadTagException

class CorruptBackupFileException(message: String) : Exception(message)

/**
 * Encrypted export file:
 * `"FRTN" | version:u8 | iterations:i32 | salt[16] | iv[12] | AES-256-GCM(ciphertext+tag)`.
 * The header is authenticated as AAD, so changing the iteration count or version breaks the tag.
 */
class PassphraseBox(
    private val random: SecureRandom,
    private val iterations: Int = RecoveryWrapper.DEFAULT_ITERATIONS,
) {
    fun seal(plaintext: ByteArray, passphrase: CharArray): ByteArray {
        require(passphrase.size >= MIN_PASSPHRASE) { "Passphrase too short" }
        val salt = Aead.randomBytes(Aead.SALT_BYTES, random)
        val header = header(iterations, salt)
        val key = Aead.deriveKey(passphrase, salt, iterations)
        val (iv, ciphertext) = Aead.seal(key, plaintext, header, random)
        return header + iv + ciphertext
    }

    fun open(file: ByteArray, passphrase: CharArray): ByteArray {
        if (file.size < HEADER_BYTES + Aead.IV_BYTES + Aead.TAG_BITS / Byte.SIZE_BITS) {
            throw CorruptBackupFileException("File too short")
        }
        val buffer = ByteBuffer.wrap(file)
        val magic = ByteArray(MAGIC.size).also { buffer.get(it) }
        if (!magic.contentEquals(MAGIC)) throw CorruptBackupFileException("Not a Fortín backup")
        val version = buffer.get().toInt()
        if (version != VERSION.toInt()) throw CorruptBackupFileException("Unsupported version $version")
        val fileIterations = buffer.int
        if (fileIterations !in MIN_ITERATIONS..MAX_ITERATIONS) throw CorruptBackupFileException("Bad KDF cost")
        val salt = ByteArray(Aead.SALT_BYTES).also { buffer.get(it) }
        val iv = ByteArray(Aead.IV_BYTES).also { buffer.get(it) }
        val ciphertext = ByteArray(buffer.remaining()).also { buffer.get(it) }
        val key = Aead.deriveKey(passphrase, salt, fileIterations)
        return try {
            Aead.open(key, iv, ciphertext, header(fileIterations, salt))
        } catch (_: AEADBadTagException) {
            throw WrongSecretException()
        }
    }

    private fun header(iterations: Int, salt: ByteArray): ByteArray =
        ByteBuffer.allocate(HEADER_BYTES).put(MAGIC).put(VERSION).putInt(iterations).put(salt).array()

    companion object {
        const val MIN_PASSPHRASE = 10
        private val MAGIC = "FRTN".toByteArray(Charsets.US_ASCII)
        private const val VERSION: Byte = 1
        private const val MIN_ITERATIONS = 1_000
        private const val MAX_ITERATIONS = 10_000_000
        private val HEADER_BYTES = MAGIC.size + 1 + Int.SIZE_BYTES + Aead.SALT_BYTES
    }
}
