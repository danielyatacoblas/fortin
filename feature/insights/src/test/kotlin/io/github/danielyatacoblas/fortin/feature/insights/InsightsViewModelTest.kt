package io.github.danielyatacoblas.fortin.feature.insights

import app.cash.turbine.test
import com.google.common.truth.Truth.assertThat
import io.github.danielyatacoblas.fortin.core.ai.AiService
import io.github.danielyatacoblas.fortin.core.ai.ModelStatus
import io.github.danielyatacoblas.fortin.core.model.Money
import io.github.danielyatacoblas.fortin.core.model.SummaryEngine
import io.github.danielyatacoblas.fortin.core.model.SystemCategories
import io.github.danielyatacoblas.fortin.core.model.Transaction
import io.github.danielyatacoblas.fortin.core.testing.FakeOnDeviceModel
import io.github.danielyatacoblas.fortin.core.testing.FixedTimeSource
import io.github.danielyatacoblas.fortin.core.testing.InMemoryAiRunRepository
import io.github.danielyatacoblas.fortin.core.testing.InMemoryBudgetRepository
import io.github.danielyatacoblas.fortin.core.testing.InMemoryMerchantRuleRepository
import io.github.danielyatacoblas.fortin.core.testing.InMemorySummaryRepository
import io.github.danielyatacoblas.fortin.core.testing.InMemoryTransactionRepository
import io.github.danielyatacoblas.fortin.core.testing.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class InsightsViewModelTest {
    @get:Rule val main = MainDispatcherRule(StandardTestDispatcher())
    private val time = FixedTimeSource()
    private val transactions = InMemoryTransactionRepository(time.zone)
    private val budgets = InMemoryBudgetRepository()
    private val summaries = InMemorySummaryRepository()
    private val model = FakeOnDeviceModel(status = ModelStatus.UNAVAILABLE)
    private val ai = AiService(model, InMemoryMerchantRuleRepository(), InMemoryAiRunRepository(), time)

    private fun vm() = InsightsViewModel(transactions, budgets, summaries, ai, time)

    private suspend fun seed() {
        transactions.save(
            Transaction(
                amount = Money(3000),
                occurredAt = time.now(),
                merchant = "Wong",
                categoryId = SystemCategories.GROCERIES,
            ),
        )
        transactions.save(
            Transaction(
                amount = Money(1000),
                occurredAt = time.now().minusSeconds(86_400 * 3),
                merchant = "KFC",
                categoryId = SystemCategories.FOOD,
            ),
        )
    }

    @Test
    fun `charts data is derived from the month`() = runTest(main.dispatcher) {
        seed()
        val vm = vm()
        vm.state.test {
            advanceUntilIdle()
            val s = expectMostRecentItem()
            assertThat(
                s.categoryBars.map { it.first },
            ).containsExactly(SystemCategories.GROCERIES, SystemCategories.FOOD).inOrder()
            assertThat(s.cumulativeByDay).hasSize(31)
            assertThat(s.cumulativeByDay.last()).isEqualTo(40.0)
            assertThat(s.cumulativeByDay[11]).isEqualTo(10.0) // day 12 has the KFC expense only
        }
    }

    @Test
    fun `summary falls back to the template without Nano and is persisted`() = runTest(main.dispatcher) {
        seed()
        val vm = vm()
        vm.state.test {
            vm.onIntent(InsightsIntent.GenerateSummary)
            advanceUntilIdle()
            val s = expectMostRecentItem()
            assertThat(s.summary!!.generatedBy).isEqualTo(SummaryEngine.TEMPLATE)
            assertThat(s.summary!!.text).contains("Supermercado")
            assertThat(s.nanoStatus).isEqualTo(ModelStatus.UNAVAILABLE)
        }
        assertThat(summaries.summaries.value).hasSize(1)
    }

    @Test
    fun `summary uses Nano when available`() = runTest(main.dispatcher) {
        model.status = ModelStatus.AVAILABLE
        model.answer = { "Gastaste S/ 40.00, sobre todo en supermercado." }
        seed()
        val vm = vm()
        vm.state.test {
            vm.onIntent(InsightsIntent.GenerateSummary)
            advanceUntilIdle()
            assertThat(expectMostRecentItem().summary!!.generatedBy).isEqualTo(SummaryEngine.NANO)
        }
    }

    @Test
    fun `budgets validate input`() = runTest(main.dispatcher) {
        val vm = vm()
        vm.state.test {
            vm.onIntent(InsightsIntent.SetBudget(SystemCategories.FOOD, "abc"))
            advanceUntilIdle()
            assertThat(expectMostRecentItem().budgetError).isNotNull()
            vm.onIntent(InsightsIntent.SetBudget(SystemCategories.FOOD, "500"))
            advanceUntilIdle()
            val s = expectMostRecentItem()
            assertThat(s.budgetError).isNull()
            assertThat(s.budgets.single().limit).isEqualTo(Money(50000))
        }
    }
}
