package io.github.danielyatacoblas.fortin.core.security.crypto

import kotlinx.serialization.Serializable
import java.security.SecureRandom
import javax.crypto.AEADBadTagException

class WrongSecretException : Exception("Wrong recovery code or passphrase")

/** A secret encrypted with a key derived from a human secret (recovery code). Stored as Base64 fields. */
@Serializable
data class SealedSecret(val salt: String, val iv: String, val ciphertext: String, val iterations: Int)

class RecoveryWrapper(
    private val random: SecureRandom,
    private val iterations: Int = DEFAULT_ITERATIONS,
) {
    fun wrap(secret: ByteArray, recoveryCode: String): SealedSecret {
        val salt = Aead.randomBytes(Aead.SALT_BYTES, random)
        val key = Aead.deriveKey(recoveryCode.toCharArray(), salt, iterations)
        val (iv, ciphertext) = Aead.seal(key, secret, AAD, random)
        return SealedSecret(salt.b64(), iv.b64(), ciphertext.b64(), iterations)
    }

    fun unwrap(sealed: SealedSecret, recoveryCode: String): ByteArray {
        val key = Aead.deriveKey(recoveryCode.toCharArray(), sealed.salt.unb64(), sealed.iterations)
        return try {
            Aead.open(key, sealed.iv.unb64(), sealed.ciphertext.unb64(), AAD)
        } catch (_: AEADBadTagException) {
            throw WrongSecretException()
        }
    }

    companion object {
        /** OWASP 2023 guidance for PBKDF2-HMAC-SHA256 is 600k; recovery is rare, so pay it. */
        const val DEFAULT_ITERATIONS = 600_000
        private val AAD = "fortin-recovery-v1".toByteArray()
    }
}

internal fun ByteArray.b64(): String = java.util.Base64.getEncoder().encodeToString(this)

internal fun String.unb64(): ByteArray = java.util.Base64.getDecoder().decode(this)
