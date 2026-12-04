package io.github.danielyatacoblas.fortin.core.ai

import io.github.danielyatacoblas.fortin.core.model.AiEngine
import io.github.danielyatacoblas.fortin.core.model.AiRun
import io.github.danielyatacoblas.fortin.core.model.AiTask
import kotlin.math.ceil

data class EngineMetrics(
    val task: AiTask,
    val engine: AiEngine,
    val runs: Int,
    val p50Ms: Long,
    val p95Ms: Long,
    /** Share of suggestions the user kept; null when not applicable (summaries). */
    val acceptance: Double?,
)

object Metrics {
    private const val P50 = 50.0
    private const val P95 = 95.0
    private const val HUNDRED = 100.0

    /** Nearest-rank percentile. */
    fun percentile(values: List<Long>, p: Double): Long {
        if (values.isEmpty()) return 0
        val sorted = values.sorted()
        val rank = ceil(p / HUNDRED * sorted.size).toInt().coerceIn(1, sorted.size)
        return sorted[rank - 1]
    }

    fun summarize(runs: List<AiRun>): List<EngineMetrics> = runs.groupBy { it.task to it.engine }
        .map { (key, group) ->
            val judged = group.mapNotNull { it.accepted }
            EngineMetrics(
                task = key.first,
                engine = key.second,
                runs = group.size,
                p50Ms = percentile(group.map { it.latencyMs }, P50),
                p95Ms = percentile(group.map { it.latencyMs }, P95),
                acceptance = if (judged.isEmpty()) null else judged.count { it }.toDouble() / judged.size,
            )
        }
        .sortedWith(compareBy({ it.task }, { it.engine }))

    fun toCsv(runs: List<AiRun>): String = buildString {
        appendLine("task,engine,latency_ms,input_tokens_approx,accepted,at")
        runs.forEach {
            appendLine(
                "${it.task},${it.engine},${it.latencyMs},${it.inputTokensApprox},${it.accepted ?: ""},${it.at}",
            )
        }
    }
}
