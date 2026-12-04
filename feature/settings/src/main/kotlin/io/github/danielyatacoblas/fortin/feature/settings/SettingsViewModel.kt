package io.github.danielyatacoblas.fortin.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.danielyatacoblas.fortin.core.data.backup.BackupRepository
import io.github.danielyatacoblas.fortin.core.data.backup.InvalidBackupException
import io.github.danielyatacoblas.fortin.core.data.repository.AppSettings
import io.github.danielyatacoblas.fortin.core.data.repository.SettingsRepository
import io.github.danielyatacoblas.fortin.core.model.AuditType
import io.github.danielyatacoblas.fortin.core.model.ThemeMode
import io.github.danielyatacoblas.fortin.core.security.auth.AuthPrompt
import io.github.danielyatacoblas.fortin.core.security.auth.ForegroundActivityHolder
import io.github.danielyatacoblas.fortin.core.security.crypto.CorruptBackupFileException
import io.github.danielyatacoblas.fortin.core.security.crypto.PassphraseBox
import io.github.danielyatacoblas.fortin.core.security.crypto.WrongSecretException
import io.github.danielyatacoblas.fortin.core.security.vault.ActionAuthorizer
import io.github.danielyatacoblas.fortin.core.security.vault.Authorization
import io.github.danielyatacoblas.fortin.core.security.vault.VaultManager
import io.github.danielyatacoblas.fortin.core.security.vault.VaultState
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException
import java.time.ZoneId
import javax.inject.Inject

/** Where the encrypted file bytes go / come from. Implemented with the Storage Access Framework. */
interface DocumentIo {
    suspend fun write(uri: String, bytes: ByteArray)
    suspend fun read(uri: String): ByteArray
}

data class SettingsUiState(
    val settings: AppSettings = AppSettings(),
    val busy: Boolean = false,
    val message: String? = null,
    val newRecoveryCode: String? = null,
    val demo: Boolean = false,
)

sealed interface SettingsIntent {
    data class SetLockTimeout(val seconds: Int) : SettingsIntent
    data class SetShake(val enabled: Boolean) : SettingsIntent
    data class SetThemeMode(val mode: ThemeMode) : SettingsIntent
    data class SetDynamicColor(val enabled: Boolean) : SettingsIntent
    data class Export(val uri: String, val passphrase: CharArray) : SettingsIntent
    data class Import(val uri: String, val passphrase: CharArray) : SettingsIntent
    data class ExportCsv(val uri: String) : SettingsIntent
    data object RotateRecoveryCode : SettingsIntent
    data object DismissRecoveryCode : SettingsIntent
    data object Wipe : SettingsIntent
    data object DismissMessage : SettingsIntent
    data object ExitDemo : SettingsIntent
}

@Suppress("TooManyFunctions")
@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val authorizer: ActionAuthorizer,
    private val vault: VaultManager,
    private val backup: BackupRepository,
    private val box: PassphraseBox,
    private val documents: DocumentIo,
    private val activityHolder: ForegroundActivityHolder,
) : ViewModel() {
    private val local = MutableStateFlow(SettingsUiState())
    internal var cryptoDispatcher: CoroutineDispatcher = Dispatchers.Default
    internal var zone: ZoneId = ZoneId.systemDefault()

    val state: StateFlow<SettingsUiState> = combine(
        settingsRepository.settings,
        local,
        vault.state,
    ) { s, ui, vaultState -> ui.copy(settings = s, demo = vaultState == VaultState.DEMO) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), local.value)

    private val wiped = Channel<Unit>(Channel.BUFFERED)
    val wipedEvents = wiped.receiveAsFlow()

    /** The system file picker sends us to the background: that must not auto-lock the vault. */
    fun markExternalUi(active: Boolean) {
        activityHolder.externalUiInProgress = active
    }

    fun onIntent(intent: SettingsIntent) {
        when (intent) {
            is SettingsIntent.SetLockTimeout -> sensitive(AuditType.CHANGE_LOCK_TIMEOUT, "Cambiar bloqueo automático") {
                settingsRepository.setLockTimeout(intent.seconds)
                "Bloqueo automático actualizado"
            }

            is SettingsIntent.SetShake -> viewModelScope.launch { settingsRepository.setShakeToHide(intent.enabled) }

            // Appearance is not sensitive: no biometric prompt, applied instantly.
            is SettingsIntent.SetThemeMode -> viewModelScope.launch { settingsRepository.setThemeMode(intent.mode) }

            is SettingsIntent.SetDynamicColor -> viewModelScope.launch {
                settingsRepository.setDynamicColor(intent.enabled)
            }

            is SettingsIntent.Export -> export(intent)

            is SettingsIntent.ExportCsv -> sensitive(AuditType.EXPORT_CSV, "Exportar a CSV") {
                documents.write(intent.uri, backup.exportCsv(zone))
                "CSV guardado. Ojo: este archivo no va cifrado"
            }

            is SettingsIntent.Import -> import(intent)

            SettingsIntent.RotateRecoveryCode -> sensitive(
                AuditType.ROTATE_RECOVERY_CODE,
                "Nuevo código de recuperación",
            ) {
                val code = vault.rotateRecoveryCode()
                local.update { it.copy(newRecoveryCode = code) }
                null
            }

            SettingsIntent.DismissRecoveryCode -> local.update { it.copy(newRecoveryCode = null) }

            SettingsIntent.Wipe -> sensitive(AuditType.WIPE, "Borrar todo") {
                vault.wipe()
                wiped.send(Unit)
                null
            }

            SettingsIntent.DismissMessage -> local.update { it.copy(message = null) }

            SettingsIntent.ExitDemo -> vault.lock()
        }
    }

    private fun export(intent: SettingsIntent.Export) {
        if (intent.passphrase.size < PassphraseBox.MIN_PASSPHRASE) {
            local.update {
                it.copy(
                    message = "La frase debe tener al menos ${PassphraseBox.MIN_PASSPHRASE} caracteres",
                )
            }
            return
        }
        sensitive(AuditType.EXPORT, "Exportar respaldo cifrado") {
            val plain = backup.exportSnapshot()
            val sealed = withContext(cryptoDispatcher) { box.seal(plain, intent.passphrase) }
            plain.fill(0)
            intent.passphrase.fill(' ')
            documents.write(intent.uri, sealed)
            "Respaldo cifrado guardado"
        }
    }

    private fun import(intent: SettingsIntent.Import) {
        sensitive(AuditType.IMPORT, "Importar respaldo") {
            try {
                val plain = withContext(cryptoDispatcher) { box.open(documents.read(intent.uri), intent.passphrase) }
                val count = backup.importSnapshot(plain)
                plain.fill(0)
                "Importados $count movimientos"
            } catch (_: WrongSecretException) {
                "Frase incorrecta o archivo alterado"
            } catch (_: CorruptBackupFileException) {
                "El archivo no es un respaldo de Fortín"
            } catch (_: InvalidBackupException) {
                "El respaldo tiene datos inválidos; no se importó nada"
            } finally {
                intent.passphrase.fill(' ')
            }
        }
    }

    /** Runs [action] only after a fresh K_action signature (BiometricPrompt). Returns a message. */
    private fun sensitive(type: AuditType, title: String, action: suspend () -> String?) {
        if (local.value.busy) return
        if (vault.state.value == VaultState.DEMO) {
            local.update { it.copy(message = "No disponible en el modo demo: crea tu bóveda para usarlo.") }
            return
        }
        local.update { it.copy(busy = true, message = null) }
        viewModelScope.launch {
            val message = when (
                val auth = authorizer.authorize(
                    type,
                    AuthPrompt(title, "Acción sensible: requiere tu huella o PIN"),
                )
            ) {
                is Authorization.Granted -> try {
                    action()
                } catch (e: IOException) {
                    "Error de archivo: ${e.message}"
                }

                Authorization.Denied -> "Acción cancelada"

                is Authorization.Failed -> "No autorizado: ${auth.reason}"
            }
            local.update { it.copy(busy = false, message = message) }
        }
    }

    private companion object {
        const val STOP_TIMEOUT = 5_000L
    }
}
