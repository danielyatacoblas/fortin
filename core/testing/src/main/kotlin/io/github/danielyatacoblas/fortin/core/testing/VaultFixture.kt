package io.github.danielyatacoblas.fortin.core.testing

import io.github.danielyatacoblas.fortin.core.model.KeySecurityLevel
import io.github.danielyatacoblas.fortin.core.security.crypto.RecoveryWrapper
import io.github.danielyatacoblas.fortin.core.security.vault.ActionAuthorizer
import io.github.danielyatacoblas.fortin.core.security.vault.VaultManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.rules.TestWatcher
import org.junit.runner.Description
import java.security.SecureRandom

/** A real VaultManager + ActionAuthorizer wired to fakes, for ViewModel tests. */
class VaultFixture(level: KeySecurityLevel = KeySecurityLevel.TEE) {
    val keyStore = FakeKeyStoreGateway(level)
    val authenticator = FakeAuthenticator()
    val metadata = InMemoryVaultMetadataStore()
    val storage = FakeVaultStorage()
    val audit = InMemoryAuditRepository()
    val time = FixedTimeSource()
    private val random = SecureRandom()
    val vault = VaultManager(
        keyStore, authenticator, metadata, storage, audit,
        RecoveryWrapper(random, iterations = 1_000), random, time, Dispatchers.Unconfined,
    )
    val authorizer = ActionAuthorizer(keyStore, authenticator, audit, vault, random, time)
}

@OptIn(ExperimentalCoroutinesApi::class)
class MainDispatcherRule(val dispatcher: TestDispatcher = UnconfinedTestDispatcher()) : TestWatcher() {
    override fun starting(description: Description) = Dispatchers.setMain(dispatcher)

    override fun finished(description: Description) = Dispatchers.resetMain()
}
