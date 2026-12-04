package io.github.danielyatacoblas.fortin.core.ai

import io.github.danielyatacoblas.fortin.core.ai.nano.ModelUnavailableException
import io.github.danielyatacoblas.fortin.core.ai.nano.NanoResponseParser
import io.github.danielyatacoblas.fortin.core.ai.nano.PromptBuilder
import io.github.danielyatacoblas.fortin.core.ai.rules.MerchantNormalizer
import io.github.danielyatacoblas.fortin.core.ai.rules.RuleBasedCategorizer
import io.github.danielyatacoblas.fortin.core.ai.summary.SummaryFactsBuilder
import io.github.danielyatacoblas.fortin.core.ai.summary.TemplateSummarizer
import io.github.danielyatacoblas.fortin.core.data.repository.AiRunRepository
import io.github.danielyatacoblas.fortin.core.data.repository.MerchantRuleRepository
import io.github.danielyatacoblas.fortin.core.model.AiEngine
import io.github.danielyatacoblas.fortin.core.model.AiRun
import io.github.danielyatacoblas.fortin.core.model.AiTask
import io.github.danielyatacoblas.fortin.core.model.Budget
import io.github.danielyatacoblas.fortin.core.model.CategorizedBy
import io.github.danielyatacoblas.fortin.core.model.MonthStats
import io.github.danielyatacoblas.fortin.core.model.MonthlySummary
import io.github.danielyatacoblas.fortin.core.model.SummaryEngine
import io.github.danielyatacoblas.fortin.core.model.SystemCategories
import io.github.danielyatacoblas.fortin.core.model.TimeSource
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Picks the engine per call: learned rules first, Gemini Nano when AICore says AVAILABLE,
 * keyword rules / templates otherwise. Every Nano answer is validated; any failure degrades
 * silently to the rules path. Latencies go to [AiRunRepository] for the Diagnostics screen.
 */
class AiService(
    private val model: OnDeviceModel,
    private val rulesRepository: MerchantRuleRepository,
    private val aiRuns: AiRunRepository,
    private val time: TimeSource,
    private val ticker: Ticker = Ticker.System,
) {
    private val rules = RuleBasedCategorizer(rulesRepository)
    private val status = MutableStateFlow(ModelStatus.UNAVAILABLE)
    val nanoStatus: StateFlow<ModelStatus> = status.asStateFlow()

    suspend fun refreshStatus(): ModelStatus = model.status().also { status.value = it }

    suspend fun downloadNano() {
        try {
            model.download()
        } catch (_: ModelUnavailableException) {
            // Status refresh below tells the UI what happened.
        }
        refreshStatus()
    }

    suspend fun categorize(input: CategorizationInput): CategorySuggestion {
        val start = ticker.nanos()
        rules.learned(input)?.let { return it.timed(start) }
        if (input.merchant.isBlank() && input.note.isBlank()) return rules.fallback().timed(start)
        if (refreshStatus() == ModelStatus.AVAILABLE) {
            nano(input)?.let { return it.copy(latencyMs = elapsedMs(start)) }
        }
        return rules.categorize(input).timed(start)
    }

    /** Called when the transaction is saved: did the user keep the suggestion? */
    suspend fun recordCategorization(suggestion: CategorySuggestion, finalCategoryId: String) {
        aiRuns.record(
            AiRun(
                task = AiTask.CATEGORIZE,
                engine = suggestion.engine,
                latencyMs = suggestion.latencyMs,
                inputTokensApprox = suggestion.inputTokensApprox,
                accepted = suggestion.categoryId == finalCategoryId,
                at = time.now(),
            ),
        )
    }

    /** The user picked a different category: remember it for this merchant. */
    suspend fun learnCorrection(merchant: String, categoryId: String) {
        rulesRepository.learn(MerchantNormalizer.normalize(merchant), categoryId)
    }

    suspend fun summarize(current: MonthStats, previous: MonthStats?, budgets: List<Budget>): MonthlySummary {
        val start = ticker.nanos()
        val facts = SummaryFactsBuilder.build(current, previous, budgets)
        var engine = SummaryEngine.TEMPLATE
        var tokens = 0
        var text: String? = null
        if (!facts.isEmpty && refreshStatus() == ModelStatus.AVAILABLE) {
            val prompt = PromptBuilder.summarize(facts)
            tokens = TokenEstimator.estimate(prompt)
            text = generateOrNull(prompt)?.let(NanoResponseParser::parseSummary)
            if (text != null) engine = SummaryEngine.NANO
        }
        val finalText = text ?: TemplateSummarizer.summarize(current, previous, budgets)
        val latency = elapsedMs(start)
        aiRuns.record(
            AiRun(
                task = AiTask.SUMMARIZE,
                engine = if (engine == SummaryEngine.NANO) AiEngine.NANO else AiEngine.RULES,
                latencyMs = latency,
                inputTokensApprox = tokens,
                accepted = null,
                at = time.now(),
            ),
        )
        return MonthlySummary(current.month, finalText, engine, latency, time.now())
    }

    private suspend fun nano(input: CategorizationInput): CategorySuggestion? {
        val prompt = PromptBuilder.categorize(input, SystemCategories.all)
        val parsed = generateOrNull(prompt)?.let { NanoResponseParser.parseCategory(it, SystemCategories.ids) }
            ?: return null
        return CategorySuggestion(
            categoryId = parsed.categoryId,
            confidence = parsed.confidence,
            engine = AiEngine.NANO,
            categorizedBy = CategorizedBy.NANO,
            inputTokensApprox = TokenEstimator.estimate(prompt),
            reason = "Gemini Nano en el equipo",
        )
    }

    @Suppress("TooGenericExceptionCaught")
    private suspend fun generateOrNull(prompt: String): String? = try {
        model.generate(prompt)
    } catch (e: CancellationException) {
        throw e
    } catch (_: ModelUnavailableException) {
        null
    } catch (_: RuntimeException) {
        // Quota, background use, AICore restarts: never break the user flow for the model.
        null
    }

    private fun CategorySuggestion.timed(start: Long) = copy(latencyMs = elapsedMs(start))

    private fun elapsedMs(start: Long) = (ticker.nanos() - start) / NANOS_PER_MS

    private companion object {
        const val NANOS_PER_MS = 1_000_000L
    }
}
