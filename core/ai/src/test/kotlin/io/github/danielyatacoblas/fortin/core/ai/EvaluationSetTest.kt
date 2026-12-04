package io.github.danielyatacoblas.fortin.core.ai

import com.google.common.truth.Truth.assertThat
import io.github.danielyatacoblas.fortin.core.ai.rules.RuleBasedCategorizer
import io.github.danielyatacoblas.fortin.core.model.Money
import io.github.danielyatacoblas.fortin.core.model.SystemCategories
import io.github.danielyatacoblas.fortin.core.testing.InMemoryMerchantRuleRepository
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.junit.Test

@Serializable
data class EvalCase(val merchant: String, val note: String, val amount: Double, val expected: String, val tier: String)

/**
 * Accuracy of the rules engine on the fixed 200-case set (no learned rules, cold start).
 * The same file runs against Gemini Nano in androidTest on a supported device.
 */
class EvaluationSetTest {
    private val cases: List<EvalCase> = Json.decodeFromString(
        javaClass.classLoader!!.getResource("categorization_200.json")!!.readText(),
    )

    @Test
    fun `set is well formed`() {
        assertThat(cases).hasSize(200)
        cases.forEach { assertThat(SystemCategories.ids).contains(it.expected) }
    }

    @Test
    fun `rules engine accuracy on the evaluation set`() = runTest {
        val rules = RuleBasedCategorizer(InMemoryMerchantRuleRepository())
        val latencies = mutableListOf<Long>()
        val hits = cases.groupBy { it.tier }.mapValues { (_, group) ->
            group.count { case ->
                val start = System.nanoTime()
                val suggestion = rules.categorize(
                    CategorizationInput(
                        case.merchant,
                        case.note,
                        Money.parse("%.2f".format(java.util.Locale.ROOT, case.amount)),
                    ),
                )
                latencies += (System.nanoTime() - start) / 1_000
                suggestion.categoryId == case.expected
            } to group.size
        }
        val total = hits.values.sumOf { it.first }.toDouble() / cases.size
        println(
            "EVAL rules accuracy=%.1f%% %s p50=%dus p95=%dus".format(
                java.util.Locale.ROOT,
                total * 100,
                hits.map { (tier, r) -> "$tier=${r.first}/${r.second}" }.joinToString(" "),
                Metrics.percentile(latencies, 50.0),
                Metrics.percentile(latencies, 95.0),
            ),
        )
        assertThat(total).isAtLeast(0.70)
        val (knownHits, knownTotal) = hits.getValue("known")
        assertThat(knownHits.toDouble() / knownTotal).isAtLeast(0.85)
    }
}
