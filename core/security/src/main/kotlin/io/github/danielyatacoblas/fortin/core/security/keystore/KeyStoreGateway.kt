package io.github.danielyatacoblas.fortin.core.security.keystore

import io.github.danielyatacoblas.fortin.core.model.KeySecurityLevel
import java.security.Signature
import java.security.cert.X509Certificate
import javax.crypto.Cipher

enum class KeyAlias(val alias: String) {
    /** K_vault: AES-256-GCM, wraps the DEK, user auth on every use. */
    VAULT("fortin.k_vault"),

    /** K_action: EC P-256 signing key with attestation, signs every sensitive action. */
    ACTION("fortin.k_action"),

    /**
     * K_probe: throwaway EC key with attestation and no auth requirement. Lets anyone see what
     * their phone's secure hardware can do (demo mode, before creating a vault). Never used for data.
     */
    PROBE("fortin.k_probe"),
}

data class KeyCreation(val level: KeySecurityLevel, val strongBoxFallback: Boolean)

data class KeyDescriptor(
    val alias: KeyAlias,
    val level: KeySecurityLevel,
    val algorithm: String,
    val keySize: Int,
    val userAuthRequired: Boolean,
    val invalidatedByBiometricEnrollment: Boolean,
)

/** The key is gone for good (new biometric enrolled, lock screen removed...). */
class KeyInvalidatedException(cause: Throwable? = null) : Exception("Key permanently invalidated", cause)

class KeyMissingException(alias: KeyAlias) : Exception("Key ${alias.alias} does not exist")

/** The device has no secure lock screen, so auth-bound keys cannot be created. */
class NoSecureLockScreenException(cause: Throwable? = null) : Exception("Secure lock screen required", cause)

/**
 * Thin boundary around the Android Keystore so the vault logic can run on the JVM with
 * software keys. Every returned Cipher/Signature still needs user authentication through
 * BiometricPrompt + CryptoObject before it can be used.
 */
interface KeyStoreGateway {
    val hasStrongBox: Boolean

    fun createVaultKey(): KeyCreation

    /** Cipher ready to wrap a fresh DEK. Throws [KeyInvalidatedException] / [KeyMissingException]. */
    fun vaultEncryptCipher(): Cipher

    fun vaultDecryptCipher(iv: ByteArray): Cipher

    fun createActionKey(attestationChallenge: ByteArray): KeyCreation

    fun actionSigner(): Signature

    fun actionVerifier(): Signature

    fun actionCertificateChain(): List<X509Certificate>

    fun createProbeKey(attestationChallenge: ByteArray): KeyCreation

    fun probeCertificateChain(): List<X509Certificate>

    fun describe(alias: KeyAlias): KeyDescriptor?

    fun deleteAll()
}
