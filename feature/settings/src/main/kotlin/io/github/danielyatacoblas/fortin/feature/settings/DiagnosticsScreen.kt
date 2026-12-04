package io.github.danielyatacoblas.fortin.feature.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.danielyatacoblas.fortin.core.ai.ModelStatus
import io.github.danielyatacoblas.fortin.core.designsystem.component.KeyValueRow
import io.github.danielyatacoblas.fortin.core.designsystem.component.SectionTitle

@Composable
fun DiagnosticsRoute(viewModel: DiagnosticsViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        uri?.let { viewModel.exportCsv(it.toString()) }
    }
    DiagnosticsScreen(state, onDownload = viewModel::download, onExport = { launcher.launch("fortin-metricas.csv") })
}

@Composable
fun DiagnosticsScreen(state: DiagnosticsUiState, onDownload: () -> Unit, onExport: () -> Unit) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text("Diagnóstico", style = MaterialTheme.typography.headlineSmall)
        KeyValueRow("Gemini Nano (AICore)", state.nanoStatus.name)
        if (state.nanoStatus == ModelStatus.DOWNLOADABLE) {
            Button(onClick = onDownload, enabled = !state.downloading) {
                Text(if (state.downloading) "Descargando…" else "Descargar modelo (lo hace AICore)")
            }
        }
        SectionTitle("Latencias por motor")
        if (state.metrics.isEmpty()) Text("Aún no hay ejecuciones registradas.")
        state.metrics.forEach { m ->
            Card {
                Column(Modifier.padding(12.dp)) {
                    Text("${m.task} · ${m.engine}", style = MaterialTheme.typography.titleSmall)
                    KeyValueRow("Ejecuciones", m.runs.toString())
                    KeyValueRow("p50 / p95", "${m.p50Ms} ms / ${m.p95Ms} ms")
                    m.acceptance?.let { KeyValueRow("Sugerencias aceptadas", "${(it * 100).toInt()}%") }
                }
            }
        }
        OutlinedButton(onClick = onExport) { Text("Exportar métricas anónimas (CSV)") }
        Text(
            "El CSV solo tiene motor, latencia, tokens estimados y si aceptaste la sugerencia. " +
                "Sin comercios ni montos.",
            style = MaterialTheme.typography.bodySmall,
        )
        state.message?.let { Text(it) }
    }
}
