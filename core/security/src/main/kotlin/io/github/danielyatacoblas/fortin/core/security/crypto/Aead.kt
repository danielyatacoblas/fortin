package io.github.danielyatacoblas.fortin.core.security.crypto

import java.security.SecureRandom
import javax.crypto.AEADBadTagException
import javax.crypto.Cipher
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/** Small AES-256-GCM + PBKDF2 toolkit used for the recovery copy of the DEK and for exports. */
object Aead {
    const val KEY_BYTES = 32
    const val IV_BYTES = 12
    const val SALT_BYTES = 16
    const val TAG_BITS = 128
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val KDF = "PBKDF2WithHmacSHA256"

    fun randomBytes(size: Int, random: SecureRandom): ByteArray = ByteArray(size).also(random::nextBytes)

    fun deriveKey(secret: CharArray, salt: ByteArray, iterations: Int): SecretKey {
        val spec = PBEKeySpec(secret, salt, iterations, KEY_BYTES * Byte.SIZE_BITS)
        try {
            val bytes = SecretKeyFactory.getInstance(KDF).generateSecret(spec).encoded
            return SecretKeySpec(bytes, "AES").also { bytes.fill(0) }
        } finally {
            spec.clearPassword()
        }
    }

    fun seal(key: SecretKey, plaintext: ByteArray, aad: ByteArray, random: SecureRandom): Pair<ByteArray, ByteArray> {
        val iv = randomBytes(IV_BYTES, random)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(TAG_BITS, iv))
        cipher.updateAAD(aad)
        return iv to cipher.doFinal(plaintext)
    }

    /** Throws [AEADBadTagException] when the key is wrong or the data was tampered with. */
    fun open(key: SecretKey, iv: ByteArray, ciphertext: ByteArray, aad: ByteArray): ByteArray {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(TAG_BITS, iv))
        cipher.updateAAD(aad)
        return cipher.doFinal(ciphertext)
    }
}
