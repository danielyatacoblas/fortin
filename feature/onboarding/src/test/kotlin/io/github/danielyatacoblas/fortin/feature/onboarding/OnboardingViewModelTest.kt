package io.github.danielyatacoblas.fortin.feature.onboarding

import com.google.common.truth.Truth.assertThat
import io.github.danielyatacoblas.fortin.core.model.KeySecurityLevel
import io.github.danielyatacoblas.fortin.core.security.auth.AuthResult
import io.github.danielyatacoblas.fortin.core.security.vault.VaultResult
import io.github.danielyatacoblas.fortin.core.security.vault.VaultState
import io.github.danielyatacoblas.fortin.core.testing.MainDispatcherRule
import io.github.danielyatacoblas.fortin.core.testing.TEST_PROMPT
import io.github.danielyatacoblas.fortin.core.testing.VaultFixture
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test

class OnboardingViewModelTest {
    @get:Rule val main = MainDispatcherRule()
    private val fixture = VaultFixture(KeySecurityLevel.STRONGBOX)

    @Test
    fun `creating the vault shows the recovery code and the real key level`() = runTest {
        val vm = OnboardingViewModel(fixture.vault, fixture.time)
        vm.onIntent(OnboardingIntent.CreateVault)
        val step = vm.state.value.step as OnboardingStep.RecoveryCode
        assertThat(step.level).isEqualTo(KeySecurityLevel.STRONGBOX)
        assertThat(step.code).hasLength(29)
        assertThat(step.confirmed).isFalse()
        vm.onIntent(OnboardingIntent.ConfirmSaved(true))
        assertThat((vm.state.value.step as OnboardingStep.RecoveryCode).confirmed).isTrue()
    }

    @Test
    fun `cancelling keeps the intro with a message`() = runTest {
        fixture.authenticator.next = AuthResult.Cancelled
        val vm = OnboardingViewModel(fixture.vault, fixture.time)
        vm.onIntent(OnboardingIntent.CreateVault)
        assertThat(vm.state.value.step).isEqualTo(OnboardingStep.Intro)
        assertThat(vm.state.value.error).contains("Cancelaste")
    }

    @Test
    fun `lock screen unlocks, and switches to recovery when the key was invalidated`() = runTest {
        val code = (
            fixture.vault.create(
                TEST_PROMPT,
            ) as io.github.danielyatacoblas.fortin.core.security.vault.VaultResult.Created
            ).recoveryCode
        fixture.vault.lock()
        val vm = LockViewModel(fixture.vault)
        vm.onIntent(LockIntent.Unlock)
        assertThat(fixture.vault.state.value).isEqualTo(VaultState.UNLOCKED)

        fixture.vault.lock()
        fixture.keyStore.vaultInvalidated = true
        val vm2 = LockViewModel(fixture.vault)
        vm2.onIntent(LockIntent.Unlock)
        assertThat(vm2.state.value.keyInvalidated).isTrue()
        assertThat(vm2.state.value.recoveryMode).isTrue()

        vm2.onIntent(LockIntent.CodeChanged("nope"))
        vm2.onIntent(LockIntent.SubmitRecovery)
        assertThat(vm2.state.value.message).contains("incorrecto")

        vm2.onIntent(LockIntent.CodeChanged(code))
        vm2.onIntent(LockIntent.SubmitRecovery)
        assertThat(fixture.vault.state.value).isEqualTo(VaultState.UNLOCKED)
    }

    @Test
    fun `lock screen forgets a past invalidation once the vault is open again`() = runTest {
        val code = (fixture.vault.create(TEST_PROMPT) as VaultResult.Created).recoveryCode
        fixture.vault.lock()
        fixture.keyStore.vaultInvalidated = true
        val vm = LockViewModel(fixture.vault)
        vm.onIntent(LockIntent.Unlock)
        vm.onIntent(LockIntent.CodeChanged(code))
        vm.onIntent(LockIntent.SubmitRecovery)
        assertThat(vm.state.value).isEqualTo(LockUiState())
        fixture.vault.lock()
        vm.onIntent(LockIntent.Unlock)
        assertThat(fixture.vault.state.value).isEqualTo(VaultState.UNLOCKED)
    }

    @Test
    fun `onboarding restarts from the intro after a wipe`() = runTest {
        val vm = OnboardingViewModel(fixture.vault, fixture.time)
        vm.onIntent(OnboardingIntent.CreateVault)
        assertThat(vm.state.value.step).isInstanceOf(OnboardingStep.RecoveryCode::class.java)
        fixture.vault.wipe()
        assertThat(vm.state.value.step).isEqualTo(OnboardingStep.Intro)
    }
}
