package io.github.danielyatacoblas.fortin.feature.settings

import app.cash.turbine.test
import com.google.common.truth.Truth.assertThat
import io.github.danielyatacoblas.fortin.core.data.backup.BackupRepository
import io.github.danielyatacoblas.fortin.core.model.AuditType
import io.github.danielyatacoblas.fortin.core.model.ThemeMode
import io.github.danielyatacoblas.fortin.core.security.auth.AuthResult
import io.github.danielyatacoblas.fortin.core.security.auth.ForegroundActivityHolder
import io.github.danielyatacoblas.fortin.core.security.crypto.PassphraseBox
import io.github.danielyatacoblas.fortin.core.security.vault.VaultState
import io.github.danielyatacoblas.fortin.core.testing.InMemorySettingsRepository
import io.github.danielyatacoblas.fortin.core.testing.MainDispatcherRule
import io.github.danielyatacoblas.fortin.core.testing.TEST_PROMPT
import io.github.danielyatacoblas.fortin.core.testing.VaultFixture
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import java.security.SecureRandom
import java.time.ZoneId

private class MemoryDocuments : DocumentIo {
    val files = mutableMapOf<String, ByteArray>()
    override suspend fun write(uri: String, bytes: ByteArray) {
        files[uri] = bytes
    }

    override suspend fun read(uri: String): ByteArray = files.getValue(uri)
}

private class FakeBackup : BackupRepository {
    var current = """{"data":1}""".toByteArray()
    var imported: ByteArray? = null
    override suspend fun exportSnapshot(): ByteArray = current.copyOf()
    override suspend fun exportCsv(zone: ZoneId): ByteArray = "fecha,comercio\r\n".toByteArray()

    override suspend fun importSnapshot(bytes: ByteArray): Int {
        imported = bytes.copyOf()
        return 3
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {
    @get:Rule val main = MainDispatcherRule(StandardTestDispatcher())
    private val f = VaultFixture()
    private val settings = InMemorySettingsRepository()
    private val docs = MemoryDocuments()
    private val backup = FakeBackup()
    private val vm by lazy {
        SettingsViewModel(
            settings,
            f.authorizer,
            f.vault,
            backup,
            PassphraseBox(SecureRandom(), 1_000),
            docs,
            ForegroundActivityHolder(),
        ).apply { cryptoDispatcher = main.dispatcher }
    }

    @Test
    fun `export is encrypted, audited and importable`() = runTest(main.dispatcher) {
        f.vault.create(TEST_PROMPT)
        vm.state.test {
            vm.onIntent(SettingsIntent.Export("content://backup", "frase muy larga".toCharArray()))
            advanceUntilIdle()
            assertThat(expectMostRecentItem().message).isEqualTo("Respaldo cifrado guardado")
            val file = docs.files.getValue("content://backup")
            assertThat(String(file)).doesNotContain("data")

            vm.onIntent(SettingsIntent.Import("content://backup", "frase muy larga".toCharArray()))
            advanceUntilIdle()
            assertThat(expectMostRecentItem().message).isEqualTo("Importados 3 movimientos")
            assertThat(String(backup.imported!!)).isEqualTo("""{"data":1}""")

            vm.onIntent(SettingsIntent.Import("content://backup", "otra frase mala".toCharArray()))
            advanceUntilIdle()
            assertThat(expectMostRecentItem().message).contains("Frase incorrecta")
        }
        assertThat(f.audit.events.value.map { it.type }).containsAtLeast(AuditType.EXPORT, AuditType.IMPORT)
    }

    @Test
    fun `cancelled prompt blocks sensitive actions`() = runTest(main.dispatcher) {
        f.vault.create(TEST_PROMPT)
        f.authenticator.next = AuthResult.Cancelled
        vm.state.test {
            vm.onIntent(SettingsIntent.Wipe)
            advanceUntilIdle()
            assertThat(expectMostRecentItem().message).isEqualTo("Acción cancelada")
        }
        assertThat(f.vault.state.value).isEqualTo(VaultState.UNLOCKED)
    }

    @Test
    fun `short passphrase is rejected before asking for biometrics`() = runTest(main.dispatcher) {
        vm.state.test {
            vm.onIntent(SettingsIntent.Export("content://x", "corta".toCharArray()))
            advanceUntilIdle()
            assertThat(expectMostRecentItem().message).contains("al menos")
        }
        assertThat(f.authenticator.prompts).isEmpty()
    }

    @Test
    fun `lock timeout change needs authorization and rotation shows a new code`() = runTest(main.dispatcher) {
        f.vault.create(TEST_PROMPT)
        vm.state.test {
            vm.onIntent(SettingsIntent.SetLockTimeout(300))
            advanceUntilIdle()
            assertThat(expectMostRecentItem().settings.lockTimeoutSeconds).isEqualTo(300)
            vm.onIntent(SettingsIntent.RotateRecoveryCode)
            advanceUntilIdle()
            assertThat(expectMostRecentItem().newRecoveryCode).hasLength(29)
        }
        assertThat(settings.settings.first().lockTimeoutSeconds).isEqualTo(300)
    }

    @Test
    fun `wipe destroys the vault and emits an event`() = runTest(main.dispatcher) {
        f.vault.create(TEST_PROMPT)
        vm.wipedEvents.test {
            vm.onIntent(SettingsIntent.Wipe)
            advanceUntilIdle()
            awaitItem()
        }
        assertThat(f.vault.state.value).isEqualTo(VaultState.NOT_CREATED)
        assertThat(f.storage.destroyed).isTrue()
    }

    @Test
    fun `theme choice is saved without a biometric prompt`() = runTest(main.dispatcher) {
        f.authenticator.next = AuthResult.Cancelled
        vm.onIntent(SettingsIntent.SetThemeMode(ThemeMode.DARK))
        vm.onIntent(SettingsIntent.SetDynamicColor(true))
        advanceUntilIdle()
        val saved = settings.settings.first()
        assertThat(saved.themeMode).isEqualTo(ThemeMode.DARK)
        assertThat(saved.dynamicColor).isTrue()
    }

    @Test
    fun `csv export needs authorization and is audited`() = runTest(main.dispatcher) {
        f.vault.create(TEST_PROMPT)
        vm.state.test {
            vm.onIntent(SettingsIntent.ExportCsv("content://movimientos.csv"))
            advanceUntilIdle()
            assertThat(expectMostRecentItem().message).contains("CSV guardado")
        }
        assertThat(String(docs.files.getValue("content://movimientos.csv"))).startsWith("fecha,comercio")
        assertThat(f.audit.events.value.map { it.type }).contains(AuditType.EXPORT_CSV)
    }
}
