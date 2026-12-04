package io.github.danielyatacoblas.fortin.core.testing

import io.github.danielyatacoblas.fortin.core.data.db.DemoSeed
import io.github.danielyatacoblas.fortin.core.data.db.VaultStorage
import io.github.danielyatacoblas.fortin.core.model.AuthMethod
import io.github.danielyatacoblas.fortin.core.model.KeySecurityLevel
import io.github.danielyatacoblas.fortin.core.model.TimeSource
import io.github.danielyatacoblas.fortin.core.security.auth.AuthPrompt
import io.github.danielyatacoblas.fortin.core.security.auth.AuthResult
import io.github.danielyatacoblas.fortin.core.security.auth.Authenticator
import io.github.danielyatacoblas.fortin.core.security.auth.CryptoHandle
import io.github.danielyatacoblas.fortin.core.security.keystore.KeyAlias
import io.github.danielyatacoblas.fortin.core.security.keystore.KeyCreation
import io.github.danielyatacoblas.fortin.core.security.keystore.KeyDescriptor
import io.github.danielyatacoblas.fortin.core.security.keystore.KeyInvalidatedException
import io.github.danielyatacoblas.fortin.core.security.keystore.KeyMissingException
import io.github.danielyatacoblas.fortin.core.security.keystore.KeyStoreGateway
import io.github.danielyatacoblas.fortin.core.security.vault.VaultMetadata
import io.github.danielyatacoblas.fortin.core.security.vault.VaultMetadataStore
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.Signature
import java.security.cert.X509Certificate
import java.security.spec.ECGenParameterSpec
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/** Software stand-in for the Android Keystore. Same contract, no hardware, no auth enforcement. */
class FakeKeyStoreGateway(
    var level: KeySecurityLevel = KeySecurityLevel.TEE,
    override val hasStrongBox: Boolean = false,
) : KeyStoreGateway {
    private var vaultKey: SecretKey? = null
    private var actionKey: KeyPair? = null
    var vaultInvalidated = false
    var actionInvalidated = false
    var actionKeysCreated = 0
        private set

    override fun createVaultKey(): KeyCreation {
        vaultKey = KeyGenerator.getInstance("AES").apply { init(256) }.generateKey()
        vaultInvalidated = false
        return KeyCreation(level, strongBoxFallback = false)
    }

    override fun vaultEncryptCipher(): Cipher = Cipher.getInstance("AES/GCM/NoPadding").apply {
        init(Cipher.ENCRYPT_MODE, usableVaultKey())
    }

    override fun vaultDecryptCipher(iv: ByteArray): Cipher = Cipher.getInstance("AES/GCM/NoPadding").apply {
        init(Cipher.DECRYPT_MODE, usableVaultKey(), GCMParameterSpec(128, iv))
    }

    override fun createActionKey(attestationChallenge: ByteArray): KeyCreation {
        actionKey = KeyPairGenerator.getInstance(
            "EC",
        ).apply { initialize(ECGenParameterSpec("secp256r1")) }.generateKeyPair()
        actionInvalidated = false
        actionKeysCreated++
        return KeyCreation(level, strongBoxFallback = false)
    }

    override fun actionSigner(): Signature {
        if (actionInvalidated) throw KeyInvalidatedException()
        val key = actionKey ?: throw KeyMissingException(KeyAlias.ACTION)
        return Signature.getInstance("SHA256withECDSA").apply { initSign(key.private) }
    }

    override fun actionVerifier(): Signature {
        val key = actionKey ?: throw KeyMissingException(KeyAlias.ACTION)
        return Signature.getInstance("SHA256withECDSA").apply { initVerify(key.public) }
    }

    override fun actionCertificateChain(): List<X509Certificate> = emptyList()

    var probeCreated = false
        private set

    override fun createProbeKey(attestationChallenge: ByteArray): KeyCreation {
        probeCreated = true
        return KeyCreation(level, strongBoxFallback = false)
    }

    override fun probeCertificateChain(): List<X509Certificate> = emptyList()

    override fun describe(alias: KeyAlias): KeyDescriptor? {
        val exists = when (alias) {
            KeyAlias.VAULT -> vaultKey != null
            KeyAlias.ACTION -> actionKey != null
            KeyAlias.PROBE -> probeCreated
        }
        if (!exists) return null
        val (algorithm, size) = if (alias == KeyAlias.VAULT) "AES" to 256 else "EC" to 256
        return KeyDescriptor(
            alias,
            level,
            algorithm,
            size,
            userAuthRequired = true,
            invalidatedByBiometricEnrollment = true,
        )
    }

    override fun deleteAll() {
        vaultKey = null
        actionKey = null
    }

    private fun usableVaultKey(): SecretKey {
        if (vaultInvalidated) throw KeyInvalidatedException()
        return vaultKey ?: throw KeyMissingException(KeyAlias.VAULT)
    }
}

class FakeAuthenticator(var next: AuthResult = AuthResult.Success(AuthMethod.BIOMETRIC)) : Authenticator {
    val prompts = mutableListOf<AuthPrompt>()

    override suspend fun authenticate(prompt: AuthPrompt, crypto: CryptoHandle): AuthResult {
        prompts += prompt
        return next
    }
}

class InMemoryVaultMetadataStore : VaultMetadataStore {
    var value: VaultMetadata? = null

    override suspend fun read(): VaultMetadata? = value

    override suspend fun write(metadata: VaultMetadata) {
        value = metadata
    }

    override suspend fun clear() {
        value = null
    }
}

class FakeVaultStorage : VaultStorage {
    var openedWith: ByteArray? = null
        private set
    var demoSeed: DemoSeed? = null
        private set
    var destroyed = false
        private set

    val isOpen: Boolean get() = openedWith != null

    override suspend fun open(key: ByteArray) {
        openedWith = key.copyOf()
    }

    override suspend fun openDemo(seed: DemoSeed) {
        demoSeed = seed
    }

    override fun close() {
        openedWith = null
        demoSeed = null
    }

    override fun destroy() {
        openedWith = null
        destroyed = true
    }
}

class FixedTimeSource(
    var instant: Instant = ZonedDateTime.of(2026, 12, 15, 10, 0, 0, 0, ZoneId.of("America/Lima")).toInstant(),
    override val zone: ZoneId = ZoneId.of("America/Lima"),
) : TimeSource {
    override fun now(): Instant = instant
}

val TEST_PROMPT = AuthPrompt("Test", "Test")
