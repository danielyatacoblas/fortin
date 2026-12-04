package io.github.danielyatacoblas.fortin.core.ai

import io.github.danielyatacoblas.fortin.core.model.AiEngine
import io.github.danielyatacoblas.fortin.core.model.CategorizedBy
import io.github.danielyatacoblas.fortin.core.model.Money

data class CategorizationInput(val merchant: String, val note: String = "", val amount: Money? = null)

data class CategorySuggestion(
    val categoryId: String,
    val confidence: Float,
    val engine: AiEngine,
    val categorizedBy: CategorizedBy,
    val latencyMs: Long = 0,
    val inputTokensApprox: Int = 0,
    /** Short human explanation, e.g. "aprendido de tus correcciones" or "palabra clave: wong". */
    val reason: String = "",
)

enum class ModelStatus { AVAILABLE, DOWNLOADABLE, DOWNLOADING, UNAVAILABLE }

/** Gemini Nano (or any on-device LLM) behind an interface so tests and devices without AICore work. */
interface OnDeviceModel {
    suspend fun status(): ModelStatus
    suspend fun generate(prompt: String): String
    suspend fun download()
}

/** Monotonic clock for latency measurements; swapped in tests. */
fun interface Ticker {
    fun nanos(): Long

    companion object {
        val System = Ticker { java.lang.System.nanoTime() }
    }
}

/** Gemini Nano constraint: input under 4000 tokens. We stay well below with a rough estimate. */
object TokenEstimator {
    const val MAX_INPUT_TOKENS = 4000
    const val BUDGET = 3000
    private const val CHARS_PER_TOKEN = 4

    fun estimate(text: String): Int = (text.length + CHARS_PER_TOKEN - 1) / CHARS_PER_TOKEN
}
