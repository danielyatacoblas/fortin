package io.github.danielyatacoblas.fortin.core.ai

import com.google.common.truth.Truth.assertThat
import io.github.danielyatacoblas.fortin.core.ai.nano.ModelUnavailableException
import io.github.danielyatacoblas.fortin.core.model.AiEngine
import io.github.danielyatacoblas.fortin.core.model.AiTask
import io.github.danielyatacoblas.fortin.core.model.Budget
import io.github.danielyatacoblas.fortin.core.model.CategorizedBy
import io.github.danielyatacoblas.fortin.core.model.Money
import io.github.danielyatacoblas.fortin.core.model.MonthStats
import io.github.danielyatacoblas.fortin.core.model.SummaryEngine
import io.github.danielyatacoblas.fortin.core.model.SystemCategories
import io.github.danielyatacoblas.fortin.core.model.Transaction
import io.github.danielyatacoblas.fortin.core.testing.FakeOnDeviceModel
import io.github.danielyatacoblas.fortin.core.testing.FixedTimeSource
import io.github.danielyatacoblas.fortin.core.testing.InMemoryAiRunRepository
import io.github.danielyatacoblas.fortin.core.testing.InMemoryMerchantRuleRepository
import kotlinx.coroutines.test.runTest
import org.junit.Test
import java.time.YearMonth

class AiServiceTest {
    private val model = FakeOnDeviceModel()
    private val rules = InMemoryMerchantRuleRepository()
    private val runs = InMemoryAiRunRepository()
    private val time = FixedTimeSource()
    private var now = 0L
    private val service = AiService(model, rules, runs, time, ticker = { now.also { now += 3_000_000 } })

    @Test
    fun `uses Nano when available`() = runTest {
        val s = service.categorize(CategorizationInput("Comercial Rosita", "algo"))
        assertThat(s.engine).isEqualTo(AiEngine.NANO)
        assertThat(s.categorizedBy).isEqualTo(CategorizedBy.NANO)
        assertThat(s.categoryId).isEqualTo(SystemCategories.FOOD)
        assertThat(s.latencyMs).isEqualTo(3)
        assertThat(s.inputTokensApprox).isGreaterThan(0)
    }

    @Test
    fun `falls back to rules when Nano is unavailable`() = runTest {
        model.status = ModelStatus.UNAVAILABLE
        val s = service.categorize(CategorizationInput("Wong Surco"))
        assertThat(s.engine).isEqualTo(AiEngine.RULES)
        assertThat(s.categoryId).isEqualTo(SystemCategories.GROCERIES)
        assertThat(model.prompts).isEmpty()
    }

    @Test
    fun `falls back to rules when Nano answers garbage or throws`() = runTest {
        model.answer = { "Sure! The category is groceries." }
        assertThat(service.categorize(CategorizationInput("Wong Surco")).engine).isEqualTo(AiEngine.RULES)
        model.answer = { throw ModelUnavailableException("quota") }
        assertThat(
            service.categorize(CategorizationInput("Wong Surco")).categoryId,
        ).isEqualTo(SystemCategories.GROCERIES)
        model.answer = { throw IllegalStateException("BACKGROUND_USE_BLOCKED") }
        assertThat(service.categorize(CategorizationInput("Wong Surco")).engine).isEqualTo(AiEngine.RULES)
    }

    @Test
    fun `user corrections beat Nano and are learned by merchant`() = runTest {
        service.learnCorrection("Tambo+ Larco", SystemCategories.FOOD)
        model.answer = { """{"category":"groceries","confidence":0.99}""" }
        val s = service.categorize(CategorizationInput("TAMBO+ LARCO 123"))
        assertThat(s.categoryId).isEqualTo(SystemCategories.FOOD)
        assertThat(s.engine).isEqualTo(AiEngine.RULES)
        assertThat(model.prompts).isEmpty()
    }

    @Test
    fun `records whether the suggestion was kept`() = runTest {
        val s = service.categorize(CategorizationInput("Comercial Rosita"))
        service.recordCategorization(s, SystemCategories.SHOPPING)
        val run = runs.runs.value.single()
        assertThat(run.task).isEqualTo(AiTask.CATEGORIZE)
        assertThat(run.accepted).isFalse()
    }

    private fun stats(vararg amounts: Pair<String, Long>, month: YearMonth = YearMonth.of(2026, 12)): MonthStats {
        val txs = amounts.mapIndexed { i, (cat, minor) ->
            Transaction(
                amount = Money(minor),
                occurredAt = month.atDay(i + 1).atStartOfDay(time.zone).toInstant(),
                merchant = "m$i",
                categoryId = cat,
            )
        }
        return MonthStats.from(month, txs, time.zone)
    }

    @Test
    fun `summary uses Nano text when valid and the template otherwise`() = runTest {
        val current = stats(SystemCategories.FOOD to 10000, SystemCategories.GROCERIES to 30000)
        model.answer = { "Este mes gastaste S/ 400.00, sobre todo en supermercado." }
        val nano = service.summarize(current, null, emptyList())
        assertThat(nano.generatedBy).isEqualTo(SummaryEngine.NANO)
        assertThat(model.prompts.last()).contains("Total gastado")

        model.answer = { "" }
        val template = service.summarize(current, null, emptyList())
        assertThat(template.generatedBy).isEqualTo(SummaryEngine.TEMPLATE)
        assertThat(template.text).contains("Supermercado")
        assertThat(runs.runs.value.map { it.engine }).containsExactly(AiEngine.NANO, AiEngine.RULES)
    }

    @Test
    fun `template summary mentions change and exceeded budgets`() = runTest {
        model.status = ModelStatus.UNAVAILABLE
        val previous = stats(SystemCategories.FOOD to 10000, month = YearMonth.of(2026, 11))
        val current = stats(SystemCategories.FOOD to 15000)
        val budget = Budget(categoryId = SystemCategories.FOOD, month = current.month, limit = Money(12000))
        val text = service.summarize(current, previous, listOf(budget)).text
        assertThat(text).contains("50% más que en noviembre 2026")
        assertThat(text).contains("Superaste el presupuesto de Comida y restaurantes")
    }

    @Test
    fun `empty month gets a template even with Nano available`() = runTest {
        val summary = service.summarize(stats(), null, emptyList())
        assertThat(summary.generatedBy).isEqualTo(SummaryEngine.TEMPLATE)
        assertThat(summary.text).startsWith("Aún no registras gastos")
        assertThat(model.prompts).isEmpty()
    }

    @Test
    fun `download refreshes the status`() = runTest {
        model.status = ModelStatus.DOWNLOADABLE
        service.downloadNano()
        assertThat(service.nanoStatus.value).isEqualTo(ModelStatus.AVAILABLE)
    }

    @Test
    fun `percentiles use nearest rank`() {
        val values = (1L..100L).toList()
        assertThat(Metrics.percentile(values, 50.0)).isEqualTo(50)
        assertThat(Metrics.percentile(values, 95.0)).isEqualTo(95)
        assertThat(Metrics.percentile(emptyList(), 95.0)).isEqualTo(0)
        assertThat(Metrics.percentile(listOf(7), 95.0)).isEqualTo(7)
    }
}
