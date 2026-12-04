package io.github.danielyatacoblas.fortin.feature.hardware

import app.cash.turbine.test
import com.google.common.truth.Truth.assertThat
import io.github.danielyatacoblas.fortin.core.model.AuditType
import io.github.danielyatacoblas.fortin.core.model.KeySecurityLevel
import io.github.danielyatacoblas.fortin.core.testing.MainDispatcherRule
import io.github.danielyatacoblas.fortin.core.testing.TEST_PROMPT
import io.github.danielyatacoblas.fortin.core.testing.VaultFixture
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import java.security.SecureRandom

@OptIn(ExperimentalCoroutinesApi::class)
class HardwareViewModelTest {
    @get:Rule val main = MainDispatcherRule(StandardTestDispatcher())
    private val f = VaultFixture(KeySecurityLevel.STRONGBOX)

    @Test
    fun `shows key levels, empty chain honestly and verified audit signatures`() = runTest(main.dispatcher) {
        f.vault.create(TEST_PROMPT)
        f.authorizer.authorize(AuditType.EXPORT, TEST_PROMPT)
        val vm = HardwareViewModel(
            f.keyStore,
            f.vault,
            f.authorizer,
            SecureRandom(),
            f.time,
            f.audit,
        ).apply { cryptoDispatcher = main.dispatcher }
        vm.state.test {
            advanceUntilIdle()
            val s = expectMostRecentItem()
            assertThat(s.vaultKey!!.level).isEqualTo(KeySecurityLevel.STRONGBOX)
            assertThat(s.actionKey!!.algorithm).isEqualTo("EC")
            assertThat(s.attestation!!.error).isNotNull() // fake keystore has no chain
            assertThat(s.fromProbe).isFalse()
            assertThat(
                s.audit.map { it.event.type },
            ).containsExactly(AuditType.EXPORT, AuditType.VAULT_CREATED).inOrder()
            assertThat(s.audit.first().signatureValid).isTrue()
            assertThat(s.audit.last().signatureValid).isNull()
        }
    }

    @Test
    fun `regenerating attestation mints a new action key`() = runTest(main.dispatcher) {
        f.vault.create(TEST_PROMPT)
        val vm = HardwareViewModel(
            f.keyStore,
            f.vault,
            f.authorizer,
            SecureRandom(),
            f.time,
            f.audit,
        ).apply { cryptoDispatcher = main.dispatcher }
        vm.regenerateAttestation()
        advanceUntilIdle()
        assertThat(f.keyStore.actionKeysCreated).isEqualTo(2)
    }

    @Test
    fun `without a vault it attests a throwaway probe key`() = runTest(main.dispatcher) {
        val vm = HardwareViewModel(
            f.keyStore,
            f.vault,
            f.authorizer,
            SecureRandom(),
            f.time,
            f.audit,
        ).apply { cryptoDispatcher = main.dispatcher }
        vm.state.test {
            advanceUntilIdle()
            val s = expectMostRecentItem()
            assertThat(s.fromProbe).isTrue()
            assertThat(s.attestedKey!!.level).isEqualTo(KeySecurityLevel.STRONGBOX)
            assertThat(s.vaultKey).isNull()
        }
        assertThat(f.keyStore.probeCreated).isTrue()
    }
}
