package io.github.danielyatacoblas.fortin.feature.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.danielyatacoblas.fortin.core.data.db.DemoSeed
import io.github.danielyatacoblas.fortin.core.data.demo.DemoData
import io.github.danielyatacoblas.fortin.core.model.KeySecurityLevel
import io.github.danielyatacoblas.fortin.core.model.TimeSource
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

sealed interface OnboardingStep {
    data object Intro : OnboardingStep
    data object Creating : OnboardingStep
    data class RecoveryCode(
        val code: String,
        val level: KeySecurityLevel,
        val strongBoxFallback: Boolean,
        val confirmed: Boolean = false,
    ) : OnboardingStep
}

data class OnboardingUiState(val step: OnboardingStep = OnboardingStep.Intro, val error: String? = null)

sealed interface OnboardingIntent {
    data object CreateVault : OnboardingIntent
    data class ConfirmSaved(val checked: Boolean) : OnboardingIntent
    data object TryDemo : OnboardingIntent
}

@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val vault: VaultManager,
    private val time: TimeSource,
) : ViewModel() {
    private val mutableState = MutableStateFlow(OnboardingUiState())
    val state: StateFlow<OnboardingUiState> = mutableState.asStateFlow()

    init {
        // After "delete everything" the vault is NOT_CREATED again: start from the intro, never
        // from a previous recovery code.
        viewModelScope.launch {
            vault.state.collect { if (it == VaultState.NOT_CREATED) mutableState.value = OnboardingUiState() }
        }
    }

    fun onIntent(intent: OnboardingIntent) {
        when (intent) {
            OnboardingIntent.CreateVault -> create()

            OnboardingIntent.TryDemo -> viewModelScope.launch {
                vault.startDemo(
                    DemoSeed(DemoData.transactions(time.now(), time.zone), DemoData.budgets(time.now(), time.zone)),
                )
            }

            is OnboardingIntent.ConfirmSaved -> mutableState.update { s ->
                val step = s.step as? OnboardingStep.RecoveryCode ?: return@update s
                s.copy(step = step.copy(confirmed = intent.checked))
            }
        }
    }

    private fun create() {
        if (mutableState.value.step != OnboardingStep.Intro) return
        mutableState.value = OnboardingUiState(OnboardingStep.Creating)
        viewModelScope.launch {
            val result = vault.create(AuthPrompt("Crear tu bóveda", "Confirma para generar la llave en el hardware"))
            mutableState.value = when (result) {
                is VaultResult.Created -> OnboardingUiState(
                    OnboardingStep.RecoveryCode(result.recoveryCode, result.keyLevel, result.strongBoxFallback),
                )

                VaultResult.Cancelled -> OnboardingUiState(error = "Cancelaste la verificación. Inténtalo de nuevo.")

                VaultResult.NoSecureLockScreen -> OnboardingUiState(
                    error = "Configura un bloqueo de pantalla (PIN, patrón o huella) en Ajustes del sistema y vuelve.",
                )

                is VaultResult.Failed -> OnboardingUiState(error = "No se pudo crear la bóveda: ${result.reason}")

                else -> OnboardingUiState(error = "No se pudo crear la bóveda.")
            }
        }
    }
}
