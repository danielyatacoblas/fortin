package io.github.danielyatacoblas.fortin.feature.hardware

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.danielyatacoblas.fortin.core.designsystem.Formatters
import io.github.danielyatacoblas.fortin.core.designsystem.component.AnimatedShield
import io.github.danielyatacoblas.fortin.core.designsystem.component.CertificateCard
import io.github.danielyatacoblas.fortin.core.designsystem.component.FortinCard
import io.github.danielyatacoblas.fortin.core.designsystem.component.KeyChip
import io.github.danielyatacoblas.fortin.core.designsystem.component.SectionHeader
import io.github.danielyatacoblas.fortin.core.designsystem.component.shortLabel
import io.github.danielyatacoblas.fortin.core.designsystem.theme.FortinTheme
import io.github.danielyatacoblas.fortin.core.model.AuditType
import io.github.danielyatacoblas.fortin.core.model.AuthMethod
import io.github.danielyatacoblas.fortin.core.model.KeySecurityLevel
import io.github.danielyatacoblas.fortin.core.security.attestation.VerifiedBootState
import io.github.danielyatacoblas.fortin.core.security.keystore.KeyDescriptor

@Composable
fun HardwareRoute(viewModel: HardwareViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    HardwareScreen(state, onRegenerate = viewModel::regenerateAttestation)
}

@Composable
fun HardwareScreen(state: HardwareUiState, onRegenerate: () -> Unit) {
    val level = state.attestedKey?.level
    val colors = FortinTheme.colors
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Column(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                AnimatedShield(level)
                Spacer(Modifier.height(8.dp))
                Text(headline(level), style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
                Spacer(Modifier.height(6.dp))
                Text(
                    body(level),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.inkSoft,
                    textAlign = TextAlign.Center,
                )
            }
        }
        item {
            val kd = state.attestation?.keyDescription
            val rows = buildList {
                add("Equipo" to "${Build.MANUFACTURER} ${Build.MODEL}")
                add("StrongBox en el equipo" to if (state.hasStrongBox) "Sí" else "No")
                if (kd != null) {
                    add("Nivel KeyMint" to kd.keyMintSecurityLevel.shortLabel())
                    add("Desafío coincide" to if (state.attestation.challengeMatches) "Sí ✓" else "No")
                    add("Android (según el chip)" to Formatters.osVersion(kd.osVersion))
                    add("Parche de seguridad" to Formatters.patchLevel(kd.osPatchLevel))
                    kd.rootOfTrust?.let {
                        add("Bootloader bloqueado" to if (it.deviceLocked) "Sí" else "No")
                        add("Arranque verificado" to it.verifiedBootState.label())
                    }
                }
                state.attestation?.let {
                    val link = if (it.chainLinksValid) "enlazada ✓" else "rota"
                    add("Cadena de certificados" to "${it.certificates.size} · $link")
                }
            }
            CertificateCard(
                level = level,
                rows = rows,
                issuedAt = state.checkedAt?.let { Formatters.dateTime(it) } ?: "—",
                footnote = if (state.fromProbe) {
                    "Prueba con una llave temporal (aún no creas tu bóveda). " +
                        "La verificación con valor probatorio se hace en un servidor (v2)."
                } else {
                    "Cadena de la llave que firma tus acciones sensibles, revisada en este teléfono. " +
                        "La verificación con valor probatorio se hace en un servidor (v2)."
                },
            )
        }
        item {
            TextButton(onClick = onRegenerate, modifier = Modifier.fillMaxWidth()) {
                Text("Emitir un certificado nuevo (nuevo desafío)")
            }
        }
        item { SectionHeader("Tus llaves") }
        item { KeyChip("K_vault · abre tu base de datos", keySubtitle(state.vaultKey), state.vaultKey?.level) }
        item { KeyChip("K_action · firma acciones sensibles", keySubtitle(state.actionKey), state.actionKey?.level) }
        if (state.strongBoxFallback) {
            item {
                FortinCard {
                    Text(
                        "Tu teléfono anuncia StrongBox pero rechazó la llave; se creó en el TEE.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }
        item { SectionHeader("Registro de auditoría") }
        if (state.audit.isEmpty()) item { Text("Sin eventos aún.", color = colors.inkSoft) }
        items(state.audit, key = { it.event.id }) { row -> AuditItem(row) }
        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun AuditItem(row: AuditRow) {
    val colors = FortinTheme.colors
    Row(verticalAlignment = Alignment.Top) {
        Box(
            Modifier.padding(top = 6.dp).size(10.dp).background(
                when (row.signatureValid) {
                    true -> colors.success
                    false -> colors.danger
                    null -> colors.inkSoft
                },
                CircleShape,
            ),
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(row.event.type.label(), style = MaterialTheme.typography.titleSmall)
            Text(
                "${Formatters.dateTime(row.event.at)} · ${row.event.authMethod.label()} · " +
                    "llave ${row.event.keySecurityLevel.shortLabel()}",
                style = MaterialTheme.typography.bodySmall,
                color = colors.inkSoft,
            )
            if (row.signatureValid != null) {
                Text(
                    if (row.signatureValid) "Firma ECDSA válida" else "Firma NO válida",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (row.signatureValid) colors.success else colors.danger,
                )
            }
        }
    }
}

private fun headline(level: KeySecurityLevel?): String = when (level) {
    KeySecurityLevel.STRONGBOX -> "Tu llave vive en el chip seguro"
    KeySecurityLevel.TEE -> "Tu llave vive en el entorno seguro"
    KeySecurityLevel.SOFTWARE -> "En este equipo la llave NO vive en hardware"
    KeySecurityLevel.UNKNOWN, null -> "Comprobando tu hardware…"
}

private fun body(level: KeySecurityLevel?): String = when (level) {
    KeySecurityLevel.STRONGBOX, KeySecurityLevel.TEE ->
        "La llave se generó dentro del Keystore de Android, no se puede exportar y cada uso exige tu huella o PIN."

    KeySecurityLevel.SOFTWARE ->
        "El Keystore de este equipo (por ejemplo, un emulador) es de software. La app funciona igual y cada uso " +
            "sigue exigiendo huella o PIN, pero sin la protección de un chip seguro."

    KeySecurityLevel.UNKNOWN, null -> "Fortín pide al chip una prueba firmada de dónde vive la llave."
}

private fun keySubtitle(key: KeyDescriptor?): String = key?.let {
    val auth = if (it.userAuthRequired) "huella o PIN en cada uso" else "sin autenticación"
    "${it.algorithm} ${it.keySize} bits · $auth"
} ?: "Aún no existe (se crea con tu bóveda)"

fun AuditType.label(): String = when (this) {
    AuditType.VAULT_CREATED -> "Bóveda creada"
    AuditType.VAULT_UNLOCKED -> "Bóveda abierta"
    AuditType.VAULT_RECOVERED -> "Bóveda recuperada con código"
    AuditType.EXPORT -> "Exportación cifrada"
    AuditType.IMPORT -> "Importación"
    AuditType.WIPE -> "Borrado total"
    AuditType.ROTATE_RECOVERY_CODE -> "Nuevo código de recuperación"
    AuditType.CHANGE_LOCK_TIMEOUT -> "Cambio de bloqueo automático"
    AuditType.EXPORT_CSV -> "Exportación a CSV"
}

fun AuthMethod.label(): String = when (this) {
    AuthMethod.BIOMETRIC -> "biometría"
    AuthMethod.DEVICE_CREDENTIAL -> "PIN/patrón"
    AuthMethod.RECOVERY_CODE -> "código de recuperación"
    AuthMethod.UNKNOWN -> "método desconocido"
}

fun VerifiedBootState.label(): String = when (this) {
    VerifiedBootState.VERIFIED -> "Verificado (verde)"
    VerifiedBootState.SELF_SIGNED -> "Autofirmado (amarillo)"
    VerifiedBootState.UNVERIFIED -> "No verificado (naranja)"
    VerifiedBootState.FAILED -> "Falló (rojo)"
    VerifiedBootState.UNKNOWN -> "Desconocido"
}
