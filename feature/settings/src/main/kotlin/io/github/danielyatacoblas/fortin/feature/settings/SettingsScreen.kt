package io.github.danielyatacoblas.fortin.feature.settings

import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.danielyatacoblas.fortin.core.data.repository.AppSettings
import io.github.danielyatacoblas.fortin.core.designsystem.component.FilterPillRow
import io.github.danielyatacoblas.fortin.core.designsystem.component.FortinCard
import io.github.danielyatacoblas.fortin.core.designsystem.component.FortinPrimaryButton
import io.github.danielyatacoblas.fortin.core.designsystem.component.MeshGradientCard
import io.github.danielyatacoblas.fortin.core.designsystem.component.ScreenTitle
import io.github.danielyatacoblas.fortin.core.designsystem.component.SectionHeader
import io.github.danielyatacoblas.fortin.core.designsystem.theme.FortinTheme
import io.github.danielyatacoblas.fortin.core.model.ThemeMode
import io.github.danielyatacoblas.fortin.core.security.crypto.PassphraseBox

private enum class PendingFile { EXPORT, IMPORT }

private const val CSV_MIME = "text/csv"

@Composable
fun SettingsRoute(onOpenDiagnostics: () -> Unit, onWiped: () -> Unit, viewModel: SettingsViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var pendingUri by remember { mutableStateOf<Pair<PendingFile, String>?>(null) }
    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/octet-stream"),
    ) { uri ->
        viewModel.markExternalUi(false)
        uri?.let { pendingUri = PendingFile.EXPORT to it.toString() }
    }
    val csvLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(CSV_MIME)) { uri ->
        viewModel.markExternalUi(false)
        uri?.let { viewModel.onIntent(SettingsIntent.ExportCsv(it.toString())) }
    }
    var confirmCsv by remember { mutableStateOf(false) }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        viewModel.markExternalUi(false)
        uri?.let { pendingUri = PendingFile.IMPORT to it.toString() }
    }
    LaunchedEffect(viewModel) { viewModel.wipedEvents.collect { onWiped() } }
    SettingsScreen(
        state = state,
        onIntent = viewModel::onIntent,
        onExport = {
            viewModel.markExternalUi(true)
            exportLauncher.launch("fortin-respaldo.fortin")
        },
        onImport = {
            viewModel.markExternalUi(true)
            importLauncher.launch(arrayOf("*/*"))
        },
        onOpenDiagnostics = onOpenDiagnostics,
        onExportCsv = { confirmCsv = true },
    )
    if (confirmCsv) {
        CsvWarningDialog(
            onConfirm = {
                confirmCsv = false
                viewModel.markExternalUi(true)
                csvLauncher.launch("fortin-movimientos.csv")
            },
            onDismiss = { confirmCsv = false },
        )
    }
    pendingUri?.let { (kind, uri) ->
        PassphraseDialog(
            title = if (kind == PendingFile.EXPORT) "Frase para cifrar el respaldo" else "Frase del respaldo",
            requireConfirmation = kind == PendingFile.EXPORT,
            onConfirm = { pass ->
                viewModel.onIntent(
                    if (kind == PendingFile.EXPORT) {
                        SettingsIntent.Export(
                            uri,
                            pass,
                        )
                    } else {
                        SettingsIntent.Import(uri, pass)
                    },
                )
                pendingUri = null
            },
            onDismiss = { pendingUri = null },
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SettingsScreen(
    state: SettingsUiState,
    onIntent: (SettingsIntent) -> Unit,
    onExport: () -> Unit,
    onImport: () -> Unit,
    onOpenDiagnostics: () -> Unit,
    onExportCsv: () -> Unit = {},
) {
    var confirmWipe by remember { mutableStateOf(false) }
    val colors = FortinTheme.colors
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ScreenTitle("Ajustes", subtitle = "Cada acción sensible pide tu huella o PIN")
        if (state.demo) {
            MeshGradientCard(Modifier.fillMaxWidth(), animate = false) {
                Column(Modifier.padding(20.dp)) {
                    Text("Modo demo", style = MaterialTheme.typography.titleMedium, color = Color.White)
                    Text(
                        "Datos de ejemplo en memoria. Nada se guarda. Sal del demo para crear tu bóveda real.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.9f),
                    )
                    Spacer(Modifier.height(12.dp))
                    FortinPrimaryButton("Salir del demo", onClick = { onIntent(SettingsIntent.ExitDemo) })
                }
            }
        }
        AppearanceCard(state, onIntent)
        SectionHeader("Bloqueo")
        FortinCard {
            Text("Bloquear tras salir de la app", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(10.dp))
            val options = AppSettings.LOCK_TIMEOUT_OPTIONS
            FilterPillRow(
                options = options.map {
                    if (it == 0) {
                        "Al instante"
                    } else if (it < 60) {
                        "${it}s"
                    } else {
                        "${it / 60} min"
                    }
                },
                selected = options.indexOf(state.settings.lockTimeoutSeconds).coerceAtLeast(0),
                onSelect = { onIntent(SettingsIntent.SetLockTimeout(options[it])) },
            )
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Agitar para ocultar montos", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "Usa el acelerómetro; nada sale del teléfono",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.inkSoft,
                    )
                }
                Switch(state.settings.shakeToHide, { onIntent(SettingsIntent.SetShake(it)) })
            }
        }
        SectionHeader("Respaldo y recuperación")
        FortinCard(padding = 4.dp) {
            ActionRow(
                "Exportar respaldo cifrado",
                "AES-256-GCM con una frase tuya; lo guardas donde quieras",
                onExport,
                state.busy,
            )
            ActionRow("Importar respaldo", "Reemplaza los datos actuales", onImport, state.busy)
            ActionRow("Exportar a CSV", "Para tu hoja de cálculo · este archivo no va cifrado", onExportCsv, state.busy)
            ActionRow(
                "Nuevo código de recuperación",
                "El código anterior deja de servir",
                { onIntent(SettingsIntent.RotateRecoveryCode) },
                state.busy,
            )
        }
        SectionHeader("Zona de peligro")
        FortinCard(padding = 4.dp) {
            ActionRow(
                "Borrar todo",
                "Elimina datos, llaves y códigos. No se puede deshacer.",
                { confirmWipe = true },
                state.busy,
                danger = true,
            )
        }
        state.message?.let {
            Text(
                it,
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        Text(
            "Fortín 1.0 · sin permiso de internet · mantén presionado para diagnóstico",
            style = MaterialTheme.typography.bodySmall,
            color = colors.inkSoft,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 20.dp)
                .combinedClickable(onClick = {}, onLongClick = onOpenDiagnostics),
        )
    }
    state.newRecoveryCode?.let { code ->
        AlertDialog(
            onDismissRequest = {},
            shape = RoundedCornerShape(28.dp),
            title = { Text("Nuevo código de recuperación") },
            text = {
                Column {
                    Text(code, fontFamily = FontFamily.Monospace, fontSize = 20.sp)
                    Text("Anótalo fuera del teléfono. No se volverá a mostrar.")
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { onIntent(SettingsIntent.DismissRecoveryCode) },
                ) { Text("Lo guardé") }
            },
        )
    }
    if (confirmWipe) {
        WipeDialog(
            onConfirm = {
                confirmWipe = false
                onIntent(SettingsIntent.Wipe)
            },
            onDismiss = { confirmWipe = false },
        )
    }
}

@Composable
private fun AppearanceCard(state: SettingsUiState, onIntent: (SettingsIntent) -> Unit) {
    SectionHeader("Apariencia")
    FortinCard {
        Text("Tema", style = MaterialTheme.typography.titleSmall)
        Spacer(Modifier.height(10.dp))
        val modes = ThemeMode.entries
        FilterPillRow(
            options = modes.map { it.label() },
            selected = modes.indexOf(state.settings.themeMode),
            onSelect = { onIntent(SettingsIntent.SetThemeMode(modes[it])) },
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Colores de tu fondo", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "Material You: la app toma los colores de tu fondo de pantalla",
                        style = MaterialTheme.typography.bodySmall,
                        color = FortinTheme.colors.inkSoft,
                    )
                }
                Switch(state.settings.dynamicColor, { onIntent(SettingsIntent.SetDynamicColor(it)) })
            }
        }
    }
}

private fun ThemeMode.label() = when (this) {
    ThemeMode.SYSTEM -> "Sistema"
    ThemeMode.LIGHT -> "Claro"
    ThemeMode.DARK -> "Oscuro"
}

@Composable
private fun ActionRow(title: String, subtitle: String, onClick: () -> Unit, busy: Boolean, danger: Boolean = false) {
    val colors = FortinTheme.colors
    Row(
        Modifier.fillMaxWidth().clickable(
            enabled = !busy,
            onClick = onClick,
        ).padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = if (danger) colors.danger else colors.ink)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = colors.inkSoft)
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = colors.inkSoft)
    }
}

@Composable
private fun PassphraseDialog(
    title: String,
    requireConfirmation: Boolean,
    onConfirm: (CharArray) -> Unit,
    onDismiss: () -> Unit,
) {
    var first by remember { mutableStateOf("") }
    var second by remember { mutableStateOf("") }
    val valid = first.length >= PassphraseBox.MIN_PASSPHRASE && (!requireConfirmation || first == second)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    first,
                    { first = it },
                    label = { Text("Frase (mín. ${PassphraseBox.MIN_PASSPHRASE})") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    singleLine = true,
                )
                if (requireConfirmation) {
                    OutlinedTextField(
                        second,
                        { second = it },
                        label = { Text("Repite la frase") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        singleLine = true,
                    )
                    Text(
                        "Si olvidas la frase, el respaldo no se puede abrir.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(first.toCharArray()) },
                enabled = valid,
            ) { Text("Continuar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}

@Composable
private fun WipeDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) {
    var text by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("¿Borrar todo?") },
        text = {
            Column {
                Text("Se eliminarán tus gastos, las llaves de hardware y los códigos. Escribe BORRAR para confirmar.")
                OutlinedTextField(text, { text = it }, singleLine = true)
            }
        },
        confirmButton = { TextButton(onClick = onConfirm, enabled = text.trim() == "BORRAR") { Text("Borrar") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}

@Composable
private fun CsvWarningDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Exportar a CSV") },
        text = {
            Text(
                "El CSV se abre en cualquier hoja de cálculo, por eso NO va cifrado. " +
                    "Guárdalo en un lugar seguro y bórralo cuando termines. " +
                    "Para un respaldo protegido usa «Exportar respaldo cifrado».",
            )
        },
        confirmButton = { TextButton(onClick = onConfirm) { Text("Entiendo, exportar") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}
