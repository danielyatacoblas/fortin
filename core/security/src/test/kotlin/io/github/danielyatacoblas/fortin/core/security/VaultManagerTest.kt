package io.github.danielyatacoblas.fortin.core.security

import com.google.common.truth.Truth.assertThat
import io.github.danielyatacoblas.fortin.core.model.AuditType
import io.github.danielyatacoblas.fortin.core.model.AuthMethod
import io.github.danielyatacoblas.fortin.core.model.KeySecurityLevel
import io.github.danielyatacoblas.fortin.core.security.auth.AuthResult
import io.github.danielyatacoblas.fortin.core.security.crypto.RecoveryWrapper
import io.github.danielyatacoblas.fortin.core.security.vault.ActionAuthorizer
import io.github.danielyatacoblas.fortin.core.security.vault.Authorization
import io.github.danielyatacoblas.fortin.core.security.vault.VaultManager
import io.github.danielyatacoblas.fortin.core.security.vault.VaultResult
import io.github.danielyatacoblas.fortin.core.security.vault.VaultState
import io.github.danielyatacoblas.fortin.core.testing.FakeAuthenticator
import io.github.danielyatacoblas.fortin.core.testing.FakeKeyStoreGateway
import io.github.danielyatacoblas.fortin.core.testing.FakeVaultStorage
import io.github.danielyatacoblas.fortin.core.testing.FixedTimeSource
import io.github.danielyatacoblas.fortin.core.testing.InMemoryAuditRepository
import io.github.danielyatacoblas.fortin.core.testing.InMemoryVaultMetadataStore
import io.github.danielyatacoblas.fortin.core.testing.TEST_PROMPT
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Test
import java.security.SecureRandom

class VaultManagerTest {
    private val keyStore = FakeKeyStoreGateway(level = KeySecurityLevel.STRONGBOX, hasStrongBox = true)
    private val authenticator = FakeAuthenticator()
    private val metadata = InMemoryVaultMetadataStore()
    private val storage = FakeVaultStorage()
    private val audit = InMemoryAuditRepository()
    private val random = SecureRandom()
    private val time = FixedTimeSource()
    private val vault = VaultManager(
        keyStore, authenticator, metadata, storage, audit,
        RecoveryWrapper(random, iterations = 1_000), random, time, UnconfinedTestDispatcher(),
    )
    private val authorizer = ActionAuthorizer(keyStore, authenticator, audit, vault, random, time)

    private suspend fun created(): VaultResult.Created = vault.create(TEST_PROMPT) as VaultResult.Created

    @Test
    fun `fresh install reports NOT_CREATED`() = runTest {
        vault.refresh()
        assertThat(vault.state.value).isEqualTo(VaultState.NOT_CREATED)
    }

    @Test
    fun `create opens the session, reports the key level and audits it`() = runTest {
        val result = created()
        assertThat(result.keyLevel).isEqualTo(KeySecurityLevel.STRONGBOX)
        assertThat(result.recoveryCode).matches("([0-9A-Z]{4}-){5}[0-9A-Z]{4}")
        assertThat(vault.state.value).isEqualTo(VaultState.UNLOCKED)
        assertThat(storage.openedWith).hasLength(32)
        assertThat(metadata.value!!.hardwareWrappedDek).isNotEmpty()
        assertThat(audit.events.value.single().type).isEqualTo(AuditType.VAULT_CREATED)
        assertThat(keyStore.actionKeysCreated).isEqualTo(1)
    }

    @Test
    fun `cancelled biometric prompt creates nothing`() = runTest {
        authenticator.next = AuthResult.Cancelled
        assertThat(vault.create(TEST_PROMPT)).isEqualTo(VaultResult.Cancelled)
        assertThat(metadata.value).isNull()
        assertThat(storage.isOpen).isFalse()
    }

    @Test
    fun `lock clears the session and unlock restores the same DEK`() = runTest {
        created()
        val dek = storage.openedWith!!.copyOf()
        vault.lock()
        assertThat(storage.isOpen).isFalse()
        assertThat(vault.state.value).isEqualTo(VaultState.LOCKED)

        authenticator.next = AuthResult.Success(AuthMethod.DEVICE_CREDENTIAL)
        assertThat(vault.unlock(TEST_PROMPT)).isEqualTo(VaultResult.Success)
        assertThat(storage.openedWith).isEqualTo(dek)
        assertThat(audit.events.value.last().authMethod).isEqualTo(AuthMethod.DEVICE_CREDENTIAL)
    }

    @Test
    fun `failed unlock keeps the vault locked`() = runTest {
        created()
        vault.lock()
        authenticator.next = AuthResult.Error(7, "Too many attempts")
        assertThat(vault.unlock(TEST_PROMPT)).isEqualTo(VaultResult.Failed("Too many attempts"))
        assertThat(vault.state.value).isEqualTo(VaultState.LOCKED)
        assertThat(storage.isOpen).isFalse()
    }

    @Test
    fun `new fingerprint invalidates K_vault and the recovery code brings the data back`() = runTest {
        val code = created().recoveryCode
        val dek = storage.openedWith!!.copyOf()
        vault.lock()

        keyStore.vaultInvalidated = true // what a new biometric enrollment does
        assertThat(vault.unlock(TEST_PROMPT)).isEqualTo(VaultResult.KeyInvalidated)
        assertThat(vault.state.value).isEqualTo(VaultState.KEY_INVALIDATED)

        assertThat(
            vault.recover("WRONG-CODE-0000-0000-0000-0000", TEST_PROMPT),
        ).isEqualTo(VaultResult.WrongRecoveryCode)
        assertThat(vault.recover(code.lowercase(), TEST_PROMPT)).isEqualTo(VaultResult.Success)
        assertThat(storage.openedWith).isEqualTo(dek)
        assertThat(audit.events.value.last().authMethod).isEqualTo(AuthMethod.RECOVERY_CODE)

        // The new K_vault works for normal unlocks again.
        vault.lock()
        assertThat(vault.unlock(TEST_PROMPT)).isEqualTo(VaultResult.Success)
        assertThat(storage.openedWith).isEqualTo(dek)
    }

    @Test
    fun `rotating the recovery code invalidates the old one`() = runTest {
        val old = created().recoveryCode
        val new = vault.rotateRecoveryCode()
        assertThat(new).isNotEqualTo(old)
        vault.lock()
        keyStore.vaultInvalidated = true
        assertThat(vault.recover(old, TEST_PROMPT)).isEqualTo(VaultResult.WrongRecoveryCode)
        assertThat(vault.recover(new, TEST_PROMPT)).isEqualTo(VaultResult.Success)
    }

    @Test
    fun `wipe removes data, keys and metadata`() = runTest {
        created()
        vault.wipe()
        assertThat(storage.destroyed).isTrue()
        assertThat(metadata.value).isNull()
        assertThat(vault.state.value).isEqualTo(VaultState.NOT_CREATED)
    }

    @Test
    fun `sensitive action is signed by K_action and verifiable`() = runTest {
        created()
        val granted = authorizer.authorize(AuditType.EXPORT, TEST_PROMPT) as Authorization.Granted
        assertThat(granted.event.signature).isNotNull()
        assertThat(granted.event.signedPayload).startsWith("fortin-action|v1|EXPORT|")
        assertThat(authorizer.verify(granted.event)).isTrue()
        assertThat(authorizer.verify(granted.event.copy(signedPayload = granted.event.signedPayload + "x"))).isFalse()
        assertThat(audit.events.value.last().type).isEqualTo(AuditType.EXPORT)
    }

    @Test
    fun `denied prompt does not authorize nor audit`() = runTest {
        created()
        authenticator.next = AuthResult.Cancelled
        assertThat(authorizer.authorize(AuditType.WIPE, TEST_PROMPT)).isEqualTo(Authorization.Denied)
        assertThat(audit.events.value.map { it.type }).doesNotContain(AuditType.WIPE)
    }

    @Test
    fun `invalidated K_action is regenerated transparently`() = runTest {
        created()
        keyStore.actionInvalidated = true
        assertThat(authorizer.authorize(AuditType.EXPORT, TEST_PROMPT)).isInstanceOf(Authorization.Granted::class.java)
        assertThat(keyStore.actionKeysCreated).isEqualTo(2)
    }

    @Test
    fun `demo opens sample data in memory and leaving it returns to onboarding`() = runTest {
        vault.refresh()
        val seed = io.github.danielyatacoblas.fortin.core.data.db.DemoSeed(
            io.github.danielyatacoblas.fortin.core.data.demo.DemoData.transactions(time.now(), time.zone),
            io.github.danielyatacoblas.fortin.core.data.demo.DemoData.budgets(time.now(), time.zone),
        )
        vault.startDemo(seed)
        assertThat(vault.state.value).isEqualTo(VaultState.DEMO)
        assertThat(storage.demoSeed!!.transactions).isNotEmpty()
        assertThat(metadata.value).isNull()
        vault.lock()
        assertThat(vault.state.value).isEqualTo(VaultState.NOT_CREATED)
        assertThat(storage.demoSeed).isNull()
    }

    @Test
    fun `demo is refused once a real vault exists`() = runTest {
        created()
        vault.lock()
        val result = runCatching {
            vault.startDemo(
                io.github.danielyatacoblas.fortin.core.data.db.DemoSeed(emptyList(), emptyList()),
            )
        }
        assertThat(result.isFailure).isTrue()
        assertThat(vault.state.value).isEqualTo(VaultState.LOCKED)
    }
}
