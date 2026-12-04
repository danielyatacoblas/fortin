package io.github.danielyatacoblas.fortin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.danielyatacoblas.fortin.core.data.repository.AppSettings
import io.github.danielyatacoblas.fortin.core.data.repository.SettingsRepository
import io.github.danielyatacoblas.fortin.core.designsystem.privacy.AmountPrivacy
import io.github.danielyatacoblas.fortin.core.security.vault.VaultManager
import io.github.danielyatacoblas.fortin.core.security.vault.VaultState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class Gate { LOADING, ONBOARDING, LOCKED, MAIN }

data class AppUiState(
    val gate: Gate = Gate.LOADING,
    val demo: Boolean = false,
    val amountsHidden: Boolean = false,
    val pendingQuickAdd: Boolean = false,
    val settings: AppSettings = AppSettings(),
)

/** Decides which top-level surface is visible. Nothing behind the vault renders while locked. */
@HiltViewModel
class AppViewModel @Inject constructor(
    private val vault: VaultManager,
    private val privacy: AmountPrivacy,
    settings: SettingsRepository,
) : ViewModel() {
    private val onboarding = MutableStateFlow(false)
    private val quickAdd = MutableStateFlow(false)

    val state: StateFlow<AppUiState> = combine(
        vault.state,
        onboarding,
        privacy.isHidden,
        quickAdd,
        settings.settings,
    ) { vaultState, onboardingActive, hidden, pending, s ->
        val gate = when {
            vaultState == VaultState.NOT_CREATED || onboardingActive -> Gate.ONBOARDING
            vaultState == VaultState.UNLOCKED || vaultState == VaultState.DEMO -> Gate.MAIN
            vaultState == VaultState.UNKNOWN -> Gate.LOADING
            else -> Gate.LOCKED
        }
        AppUiState(gate, vaultState == VaultState.DEMO, hidden, pending, s)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, AppUiState())

    init {
        viewModelScope.launch {
            vault.refresh()
            vault.state.collect {
                when (it) {
                    VaultState.NOT_CREATED -> onboarding.value = true
                    VaultState.DEMO -> onboarding.value = false
                    else -> Unit
                }
            }
        }
    }

    fun finishOnboarding() = onboarding.update { false }

    fun requestQuickAdd() = quickAdd.update { true }

    fun consumeQuickAdd() = quickAdd.update { false }

    fun toggleAmounts() = privacy.toggle()

    fun lockNow() = vault.lock()
}
