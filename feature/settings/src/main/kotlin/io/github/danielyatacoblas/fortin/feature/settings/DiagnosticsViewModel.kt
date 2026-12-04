package io.github.danielyatacoblas.fortin.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.danielyatacoblas.fortin.core.ai.AiService
import io.github.danielyatacoblas.fortin.core.ai.EngineMetrics
import io.github.danielyatacoblas.fortin.core.ai.Metrics
import io.github.danielyatacoblas.fortin.core.ai.ModelStatus
import io.github.danielyatacoblas.fortin.core.data.repository.AiRunRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class DiagnosticsUiState(
    val nanoStatus: ModelStatus = ModelStatus.UNAVAILABLE,
    val metrics: List<EngineMetrics> = emptyList(),
    val downloading: Boolean = false,
    val message: String? = null,
)

/** Hidden screen: Nano status, latency percentiles per engine, anonymous CSV export. */
@HiltViewModel
class DiagnosticsViewModel @Inject constructor(
    private val ai: AiService,
    private val runs: AiRunRepository,
    private val documents: DocumentIo,
) : ViewModel() {
    private val local = MutableStateFlow(DiagnosticsUiState())

    val state: StateFlow<DiagnosticsUiState> = combine(
        local,
        ai.nanoStatus,
        runs.observeLatest(MAX_RUNS),
    ) { ui, status, all ->
        ui.copy(nanoStatus = status, metrics = Metrics.summarize(all))
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), local.value)

    init {
        viewModelScope.launch { ai.refreshStatus() }
    }

    fun download() {
        local.update { it.copy(downloading = true) }
        viewModelScope.launch {
            ai.downloadNano()
            local.update { it.copy(downloading = false) }
        }
    }

    /** CSV holds engine, latency, token estimate and acceptance only: no merchants, no amounts. */
    fun exportCsv(uri: String) {
        viewModelScope.launch {
            documents.write(uri, Metrics.toCsv(runs.observeLatest(MAX_RUNS).first()).toByteArray())
            local.update { it.copy(message = "Métricas exportadas") }
        }
    }

    private companion object {
        const val MAX_RUNS = 5_000
        const val STOP_TIMEOUT = 5_000L
    }
}
