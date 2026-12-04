package io.github.danielyatacoblas.fortin.core.security.vault

import io.github.danielyatacoblas.fortin.core.data.repository.AuditRepository
import io.github.danielyatacoblas.fortin.core.model.AuditEvent
import io.github.danielyatacoblas.fortin.core.model.AuditType
import io.github.danielyatacoblas.fortin.core.model.KeySecurityLevel
import io.github.danielyatacoblas.fortin.core.model.TimeSource
import io.github.danielyatacoblas.fortin.core.security.auth.AuthPrompt
import io.github.danielyatacoblas.fortin.core.security.auth.AuthResult
import io.github.danielyatacoblas.fortin.core.security.auth.Authenticator
import io.github.danielyatacoblas.fortin.core.security.auth.CryptoHandle
import io.github.danielyatacoblas.fortin.core.security.crypto.Aead
import io.github.danielyatacoblas.fortin.core.security.crypto.b64
import io.github.danielyatacoblas.fortin.core.security.crypto.unb64
import io.github.danielyatacoblas.fortin.core.security.keystore.KeyAlias
import io.github.danielyatacoblas.fortin.core.security.keystore.KeyInvalidatedException
import io.github.danielyatacoblas.fortin.core.security.keystore.KeyMissingException
import io.github.danielyatacoblas.fortin.core.security.keystore.KeyStoreGateway
import java.security.GeneralSecurityException
import java.security.SecureRandom
import java.security.Signature

sealed interface Authorization {
    data class Granted(val event: AuditEvent) : Authorization
    data object Denied : Authorization
    data class Failed(val reason: String) : Authorization
}

/**
 * Sensitive actions (export, wipe, new recovery code, lock settings) are not allowed just because
 * the app is open: each one needs a fresh K_action signature, which needs BiometricPrompt. The
 * signature over `fortin-action|v1|TYPE|millis|nonce` goes to the audit log.
 */
class ActionAuthorizer(
    private val keyStore: KeyStoreGateway,
    private val authenticator: Authenticator,
    private val audit: AuditRepository,
    private val vault: VaultManager,
    private val random: SecureRandom,
    private val time: TimeSource,
) {
    suspend fun authorize(type: AuditType, prompt: AuthPrompt): Authorization = try {
        val signer = signerOrRegenerate()
        when (val auth = authenticator.authenticate(prompt, CryptoHandle.WithSignature(signer))) {
            is AuthResult.Success -> {
                val at = time.now()
                val payload = payload(type, at.toEpochMilli(), Aead.randomBytes(NONCE_BYTES, random).b64())
                signer.update(payload.toByteArray(Charsets.UTF_8))
                val event = AuditEvent(
                    type = type,
                    at = at,
                    authMethod = auth.method,
                    keySecurityLevel = keyStore.describe(KeyAlias.ACTION)?.level ?: KeySecurityLevel.UNKNOWN,
                    signature = signer.sign().b64(),
                    signedPayload = payload,
                )
                Authorization.Granted(event.copy(id = audit.record(event)))
            }

            AuthResult.Cancelled -> Authorization.Denied

            is AuthResult.Error -> Authorization.Failed(auth.message)
        }
    } catch (e: GeneralSecurityException) {
        Authorization.Failed(e.javaClass.simpleName)
    }

    /** Checks an audit entry against K_action's public key. Local check: information, not proof. */
    fun verify(event: AuditEvent): Boolean {
        val signature = event.signature ?: return false
        val payload = event.signedPayload ?: return false
        return try {
            keyStore.actionVerifier().run {
                update(payload.toByteArray(Charsets.UTF_8))
                verify(signature.unb64())
            }
        } catch (_: GeneralSecurityException) {
            false
        } catch (_: KeyMissingException) {
            false
        } catch (_: IllegalArgumentException) {
            false
        }
    }

    private suspend fun signerOrRegenerate(): Signature = try {
        keyStore.actionSigner()
    } catch (_: KeyInvalidatedException) {
        vault.replaceActionKey()
        keyStore.actionSigner()
    } catch (_: KeyMissingException) {
        vault.replaceActionKey()
        keyStore.actionSigner()
    }

    companion object {
        private const val NONCE_BYTES = 16

        fun payload(type: AuditType, epochMillis: Long, nonce: String) =
            "fortin-action|v1|${type.name}|$epochMillis|$nonce"
    }
}
