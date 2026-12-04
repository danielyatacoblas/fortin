package io.github.danielyatacoblas.fortin.feature.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.danielyatacoblas.fortin.core.security.auth.AuthPrompt
import io.github.danielyatacoblas.fortin.core.security.vault.VaultManager
import io.github.danielyatacoblas.fortin.core.security.vault.VaultResult
import io.github.danielyatacoblas.fortin.core.security.vault.VaultState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class LockUiState(
    val recoveryMode: Boolean = false,
    val keyInvalidated: Boolean = false,
    val code: String = "",
    val busy: Boolean = false,
    val message: String? = null,
)

sealed interface LockIntent {
    data object Unlock : LockIntent
    data object ShowRecovery : LockIntent
    data object HideRecovery : LockIntent
    data class CodeChanged(val value: String) : LockIntent
    data object SubmitRecovery : LockIntent
}

@HiltViewModel
class LockViewModel @Inject constructor(private val vault: VaultManager) : ViewModel() {
    private val mutableState = MutableStateFlow(
        LockUiState(keyInvalidated = vault.state.value == VaultState.KEY_INVALIDATED),
    )
    val state: StateFlow<LockUiState> = mutableState.asStateFlow()

    init {
        // This ViewModel outlives a single lock: follow the vault so a past invalidation or an
        // open recovery form does not leak into the next lock.
        viewModelScope.launch {
            vault.state.collect { vaultState ->
                mutableState.update {
                    when (vaultState) {
                        VaultState.KEY_INVALIDATED -> it.copy(keyInvalidated = true, recoveryMode = true)
                        VaultState.UNLOCKED -> LockUiState()
                        else -> it
                    }
                }
            }
        }
    }

    fun onIntent(intent: LockIntent) {
        when (intent) {
            LockIntent.Unlock -> unlock()
            LockIntent.ShowRecovery -> mutableState.update { it.copy(recoveryMode = true, message = null) }
            LockIntent.HideRecovery -> mutableState.update { it.copy(recoveryMode = false, message = null) }
            is LockIntent.CodeChanged -> mutableState.update { it.copy(code = intent.value.take(MAX_CODE_INPUT)) }
            LockIntent.SubmitRecovery -> recover()
        }
    }

    private fun unlock() {
        if (mutableState.value.busy || mutableState.value.keyInvalidated) return
        mutableState.update { it.copy(busy = true, message = null) }
        viewModelScope.launch {
            val result = vault.unlock(AuthPrompt("Abrir Fortín", "Confirma con tu huella o PIN para abrir la bóveda"))
            mutableState.update {
                when (result) {
                    VaultResult.Success -> it.copy(busy = false)
                    VaultResult.KeyInvalidated -> it.copy(busy = false, keyInvalidated = true, recoveryMode = true)
                    VaultResult.Cancelled -> it.copy(busy = false)
                    is VaultResult.Failed -> it.copy(busy = false, message = result.reason)
                    else -> it.copy(busy = false, message = "No se pudo abrir la bóveda")
                }
            }
        }
    }

    private fun recover() {
        if (mutableState.value.busy) return
        mutableState.update { it.copy(busy = true, message = null) }
        viewModelScope.launch {
            val result = vault.recover(
                mutableState.value.code,
                AuthPrompt("Nueva llave de bóveda", "Confirma para proteger tus datos con tu biometría actual"),
            )
            mutableState.update {
                when (result) {
                    VaultResult.Success -> it.copy(busy = false, code = "")

                    VaultResult.WrongRecoveryCode -> it.copy(
                        busy = false,
                        message = "Código incorrecto. Revisa cada bloque de 4.",
                    )

                    VaultResult.Cancelled -> it.copy(busy = false)

                    is VaultResult.Failed -> it.copy(busy = false, message = result.reason)

                    else -> it.copy(busy = false, message = "No se pudo recuperar")
                }
            }
        }
    }

    private companion object {
        const val MAX_CODE_INPUT = 40
    }
}
