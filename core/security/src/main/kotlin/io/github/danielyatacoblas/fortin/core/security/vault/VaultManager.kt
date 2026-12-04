package io.github.danielyatacoblas.fortin.core.security.vault

import io.github.danielyatacoblas.fortin.core.data.db.DemoSeed
import io.github.danielyatacoblas.fortin.core.data.db.VaultStorage
import io.github.danielyatacoblas.fortin.core.data.repository.AuditRepository
import io.github.danielyatacoblas.fortin.core.model.AuditEvent
import io.github.danielyatacoblas.fortin.core.model.AuditType
import io.github.danielyatacoblas.fortin.core.model.AuthMethod
import io.github.danielyatacoblas.fortin.core.model.KeySecurityLevel
import io.github.danielyatacoblas.fortin.core.model.TimeSource
import io.github.danielyatacoblas.fortin.core.security.auth.AuthPrompt
import io.github.danielyatacoblas.fortin.core.security.auth.AuthResult
import io.github.danielyatacoblas.fortin.core.security.auth.Authenticator
import io.github.danielyatacoblas.fortin.core.security.auth.CryptoHandle
import io.github.danielyatacoblas.fortin.core.security.crypto.Aead
import io.github.danielyatacoblas.fortin.core.security.crypto.RecoveryCode
import io.github.danielyatacoblas.fortin.core.security.crypto.RecoveryWrapper
import io.github.danielyatacoblas.fortin.core.security.crypto.WrongSecretException
import io.github.danielyatacoblas.fortin.core.security.crypto.b64
import io.github.danielyatacoblas.fortin.core.security.crypto.unb64
import io.github.danielyatacoblas.fortin.core.security.keystore.KeyCreation
import io.github.danielyatacoblas.fortin.core.security.keystore.KeyInvalidatedException
import io.github.danielyatacoblas.fortin.core.security.keystore.KeyMissingException
import io.github.danielyatacoblas.fortin.core.security.keystore.KeyStoreGateway
import io.github.danielyatacoblas.fortin.core.security.keystore.NoSecureLockScreenException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.security.GeneralSecurityException
import java.security.SecureRandom

enum class VaultState {
    UNKNOWN,
    NOT_CREATED,
    LOCKED,
    UNLOCKED,
    KEY_INVALIDATED,

    /** Sample data in an in-memory database; no keys, nothing on disk. */
    DEMO,
}

sealed interface VaultResult {
    data object Success : VaultResult
    data class Created(val recoveryCode: String, val keyLevel: KeySecurityLevel, val strongBoxFallback: Boolean) :
        VaultResult
    data object Cancelled : VaultResult
    data object KeyInvalidated : VaultResult
    data object WrongRecoveryCode : VaultResult
    data object NoSecureLockScreen : VaultResult
    data class Failed(val reason: String) : VaultResult
}

/**
 * The vault session. Key hierarchy:
 * - K_vault (Keystore, StrongBox → TEE, auth per operation) wraps the DEK.
 * - DEK (256 random bits) opens SQLCipher; it lives in memory only while unlocked.
 * - K_recovery (PBKDF2 of the recovery code) wraps a second copy of the DEK.
 */
@Suppress("TooManyFunctions")
class VaultManager(
    private val keyStore: KeyStoreGateway,
    private val authenticator: Authenticator,
    private val metadataStore: VaultMetadataStore,
    private val storage: VaultStorage,
    private val audit: AuditRepository,
    private val recoveryWrapper: RecoveryWrapper,
    private val random: SecureRandom,
    private val time: TimeSource,
    private val cryptoDispatcher: CoroutineDispatcher,
) {
    private val mutableState = MutableStateFlow(VaultState.UNKNOWN)
    val state: StateFlow<VaultState> = mutableState.asStateFlow()

    private val mutex = Mutex()
    private var dek: ByteArray? = null

    suspend fun refresh() = mutex.withLock {
        if (mutableState.value == VaultState.UNLOCKED || mutableState.value == VaultState.DEMO) return@withLock
        mutableState.value = if (metadataStore.read() == null) VaultState.NOT_CREATED else VaultState.LOCKED
    }

    suspend fun create(prompt: AuthPrompt): VaultResult = mutex.withLock {
        guarded {
            val creation = keyStore.createVaultKey()
            val cipher = keyStore.vaultEncryptCipher()
            val auth = authenticator.authenticate(prompt, CryptoHandle.WithCipher(cipher))
            if (auth !is AuthResult.Success) return@guarded auth.toFailure()

            val newDek = Aead.randomBytes(Aead.KEY_BYTES, random)
            val wrapped = cipher.doFinal(newDek)
            val code = RecoveryCode.generate(random)
            val recoveryCopy = withContext(cryptoDispatcher) { recoveryWrapper.wrap(newDek, code) }
            val challenge = Aead.randomBytes(CHALLENGE_BYTES, random)
            keyStore.createActionKey(challenge)
            metadataStore.write(
                VaultMetadata(
                    hardwareIv = cipher.iv.b64(),
                    hardwareWrappedDek = wrapped.b64(),
                    recoveryWrappedDek = recoveryCopy,
                    vaultKeyLevel = creation.level.name,
                    strongBoxFallback = creation.strongBoxFallback,
                    actionChallenge = challenge.b64(),
                    createdAtMillis = time.now().toEpochMilli(),
                ),
            )
            openSession(newDek)
            record(AuditType.VAULT_CREATED, auth.method, creation.level)
            VaultResult.Created(RecoveryCode.format(code), creation.level, creation.strongBoxFallback)
        }
    }

    suspend fun unlock(prompt: AuthPrompt): VaultResult = mutex.withLock {
        guarded {
            val metadata = metadataStore.read() ?: return@guarded notCreated()
            val cipher = keyStore.vaultDecryptCipher(metadata.hardwareIv.unb64())
            val auth = authenticator.authenticate(prompt, CryptoHandle.WithCipher(cipher))
            if (auth !is AuthResult.Success) return@guarded auth.toFailure()
            openSession(cipher.doFinal(metadata.hardwareWrappedDek.unb64()))
            record(AuditType.VAULT_UNLOCKED, auth.method, KeySecurityLevel.valueOf(metadata.vaultKeyLevel))
            VaultResult.Success
        }
    }

    /**
     * Biometrics changed (or K_vault vanished): unwrap the DEK with the recovery code, mint a new
     * K_vault and re-wrap. The user authenticates once more so the new key is usable.
     */
    suspend fun recover(code: String, prompt: AuthPrompt): VaultResult = mutex.withLock {
        val normalized = RecoveryCode.normalize(code) ?: return@withLock VaultResult.WrongRecoveryCode
        guarded {
            val metadata = metadataStore.read() ?: return@guarded notCreated()
            val recovered = try {
                withContext(cryptoDispatcher) { recoveryWrapper.unwrap(metadata.recoveryWrappedDek, normalized) }
            } catch (_: WrongSecretException) {
                return@guarded VaultResult.WrongRecoveryCode
            }
            val creation = keyStore.createVaultKey()
            val cipher = keyStore.vaultEncryptCipher()
            val auth = authenticator.authenticate(prompt, CryptoHandle.WithCipher(cipher))
            if (auth !is AuthResult.Success) {
                recovered.fill(0)
                return@guarded auth.toFailure()
            }
            metadataStore.write(
                metadata.copy(
                    hardwareIv = cipher.iv.b64(),
                    hardwareWrappedDek = cipher.doFinal(recovered).b64(),
                    vaultKeyLevel = creation.level.name,
                    strongBoxFallback = creation.strongBoxFallback,
                ),
            )
            openSession(recovered)
            record(AuditType.VAULT_RECOVERED, AuthMethod.RECOVERY_CODE, creation.level)
            VaultResult.Success
        }
    }

    /** New recovery code for the open vault. The caller must have authorized it with K_action. */
    suspend fun rotateRecoveryCode(): String = mutex.withLock {
        val current = checkNotNull(dek) { "Vault is locked" }
        val metadata = checkNotNull(metadataStore.read())
        val code = RecoveryCode.generate(random)
        val sealed = withContext(cryptoDispatcher) { recoveryWrapper.wrap(current, code) }
        metadataStore.write(metadata.copy(recoveryWrappedDek = sealed))
        RecoveryCode.format(code)
    }

    fun lock() {
        storage.close()
        dek?.fill(0)
        dek = null
        when (mutableState.value) {
            VaultState.UNLOCKED -> mutableState.value = VaultState.LOCKED
            VaultState.DEMO -> mutableState.value = VaultState.NOT_CREATED
            else -> Unit
        }
    }

    /** Try the app with sample data before creating a vault. Only allowed when no vault exists. */
    suspend fun startDemo(seed: DemoSeed) = mutex.withLock {
        check(metadataStore.read() == null) { "A real vault exists" }
        storage.openDemo(seed)
        mutableState.value = VaultState.DEMO
    }

    /** Irreversible: drops the database, the keys and the wrapped DEKs. */
    suspend fun wipe() = mutex.withLock {
        storage.destroy()
        dek?.fill(0)
        dek = null
        keyStore.deleteAll()
        metadataStore.clear()
        mutableState.value = VaultState.NOT_CREATED
    }

    suspend fun keyLevel(): KeySecurityLevel? = metadataStore.read()?.vaultKeyLevel?.let(KeySecurityLevel::valueOf)

    suspend fun strongBoxFallback(): Boolean = metadataStore.read()?.strongBoxFallback ?: false

    suspend fun actionChallenge(): ByteArray? = metadataStore.read()?.actionChallenge?.unb64()

    /** Called when K_action had to be regenerated (e.g. invalidated by a new fingerprint). */
    suspend fun replaceActionKey(): KeyCreation = mutex.withLock {
        val challenge = Aead.randomBytes(CHALLENGE_BYTES, random)
        val creation = keyStore.createActionKey(challenge)
        metadataStore.read()?.let { metadataStore.write(it.copy(actionChallenge = challenge.b64())) }
        creation
    }

    private suspend fun openSession(key: ByteArray) {
        storage.open(key)
        dek = key
        mutableState.value = VaultState.UNLOCKED
    }

    private suspend fun record(type: AuditType, method: AuthMethod, level: KeySecurityLevel) {
        audit.record(AuditEvent(type = type, at = time.now(), authMethod = method, keySecurityLevel = level))
    }

    private fun notCreated(): VaultResult {
        mutableState.value = VaultState.NOT_CREATED
        return VaultResult.Failed("Vault not created")
    }

    private fun AuthResult.toFailure(): VaultResult = when (this) {
        AuthResult.Cancelled -> VaultResult.Cancelled
        is AuthResult.Error -> VaultResult.Failed(message)
        is AuthResult.Success -> error("not a failure")
    }

    @Suppress("TooGenericExceptionCaught")
    private suspend fun guarded(block: suspend () -> VaultResult): VaultResult = try {
        block()
    } catch (_: KeyInvalidatedException) {
        mutableState.value = VaultState.KEY_INVALIDATED
        VaultResult.KeyInvalidated
    } catch (_: KeyMissingException) {
        mutableState.value = VaultState.KEY_INVALIDATED
        VaultResult.KeyInvalidated
    } catch (_: NoSecureLockScreenException) {
        VaultResult.NoSecureLockScreen
    } catch (e: GeneralSecurityException) {
        VaultResult.Failed(e.javaClass.simpleName)
    } catch (e: RuntimeException) {
        VaultResult.Failed(e.message ?: e.javaClass.simpleName)
    }

    private companion object {
        const val CHALLENGE_BYTES = 32
    }
}
