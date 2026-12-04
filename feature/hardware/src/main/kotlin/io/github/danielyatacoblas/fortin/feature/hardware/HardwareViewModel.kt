package io.github.danielyatacoblas.fortin.feature.hardware

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.danielyatacoblas.fortin.core.data.repository.AuditRepository
import io.github.danielyatacoblas.fortin.core.model.AuditEvent
import io.github.danielyatacoblas.fortin.core.model.TimeSource
import io.github.danielyatacoblas.fortin.core.security.attestation.AttestationInspector
import io.github.danielyatacoblas.fortin.core.security.attestation.AttestationReport
import io.github.danielyatacoblas.fortin.core.security.keystore.KeyAlias
import io.github.danielyatacoblas.fortin.core.security.keystore.KeyDescriptor
import io.github.danielyatacoblas.fortin.core.security.keystore.KeyStoreGateway
import io.github.danielyatacoblas.fortin.core.security.keystore.NoSecureLockScreenException
import io.github.danielyatacoblas.fortin.core.security.vault.ActionAuthorizer
import io.github.danielyatacoblas.fortin.core.security.vault.VaultManager
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.security.GeneralSecurityException
import java.security.SecureRandom
import java.time.Instant
import javax.inject.Inject

data class AuditRow(val event: AuditEvent, val signatureValid: Boolean?)

data class HardwareUiState(
    val loading: Boolean = true,
    val hasStrongBox: Boolean = false,
    val strongBoxFallback: Boolean = false,
    val vaultKey: KeyDescriptor? = null,
    val actionKey: KeyDescriptor? = null,
    /** Attestation of K_action, or of the throwaway probe key when there is no vault (demo). */
    val attestation: AttestationReport? = null,
    val attestedKey: KeyDescriptor? = null,
    val fromProbe: Boolean = false,
    val checkedAt: Instant? = null,
    val audit: List<AuditRow> = emptyList(),
)

@HiltViewModel
class HardwareViewModel @Inject constructor(
    private val keyStore: KeyStoreGateway,
    private val vault: VaultManager,
    private val authorizer: ActionAuthorizer,
    private val random: SecureRandom,
    private val time: TimeSource,
    audit: AuditRepository,
) : ViewModel() {
    private val keys = MutableStateFlow(HardwareUiState())
    internal var cryptoDispatcher: CoroutineDispatcher = Dispatchers.Default

    val state: StateFlow<HardwareUiState> = combine(keys, audit.observeLatest(AUDIT_LIMIT)) { k, events ->
        k.copy(audit = events.map { AuditRow(it, if (it.signature == null) null else authorizer.verify(it)) })
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), keys.value)

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            val snapshot = withContext(cryptoDispatcher) { inspect() }
            keys.update { snapshot.copy(audit = it.audit) }
        }
    }

    private suspend fun inspect(): HardwareUiState {
        val action = keyStore.describe(KeyAlias.ACTION)
        val base = HardwareUiState(
            loading = false,
            hasStrongBox = keyStore.hasStrongBox,
            strongBoxFallback = vault.strongBoxFallback(),
            vaultKey = keyStore.describe(KeyAlias.VAULT),
            actionKey = action,
            checkedAt = time.now(),
        )
        if (action != null) {
            return base.copy(
                attestation = AttestationInspector.inspect(keyStore.actionCertificateChain(), vault.actionChallenge()),
                attestedKey = action,
            )
        }
        // No vault yet (demo mode): attest a throwaway key so the user still sees what the chip can do.
        val challenge = ByteArray(CHALLENGE_BYTES).also(random::nextBytes)
        return try {
            keyStore.createProbeKey(challenge)
            base.copy(
                attestation = AttestationInspector.inspect(keyStore.probeCertificateChain(), challenge),
                attestedKey = keyStore.describe(KeyAlias.PROBE),
                fromProbe = true,
            )
        } catch (_: GeneralSecurityException) {
            base
        } catch (_: NoSecureLockScreenException) {
            base
        }
    }

    /** Fresh K_action with a new random challenge: a new attestation chain to inspect. */
    fun regenerateAttestation() {
        viewModelScope.launch {
            withContext(cryptoDispatcher) { if (keyStore.describe(KeyAlias.ACTION) != null) vault.replaceActionKey() }
            refresh()
        }
    }

    private companion object {
        const val AUDIT_LIMIT = 50
        const val STOP_TIMEOUT = 5_000L
        const val CHALLENGE_BYTES = 32
    }
}
