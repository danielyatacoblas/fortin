package io.github.danielyatacoblas.fortin.feature.transactions

import app.cash.turbine.test
import com.google.common.truth.Truth.assertThat
import io.github.danielyatacoblas.fortin.core.ai.AiService
import io.github.danielyatacoblas.fortin.core.ai.ModelStatus
import io.github.danielyatacoblas.fortin.core.model.AiEngine
import io.github.danielyatacoblas.fortin.core.model.CategorizedBy
import io.github.danielyatacoblas.fortin.core.model.Money
import io.github.danielyatacoblas.fortin.core.model.SystemCategories
import io.github.danielyatacoblas.fortin.core.model.Transaction
import io.github.danielyatacoblas.fortin.core.model.TransactionSource
import io.github.danielyatacoblas.fortin.core.testing.FakeOnDeviceModel
import io.github.danielyatacoblas.fortin.core.testing.FixedTimeSource
import io.github.danielyatacoblas.fortin.core.testing.InMemoryAiRunRepository
import io.github.danielyatacoblas.fortin.core.testing.InMemoryBudgetRepository
import io.github.danielyatacoblas.fortin.core.testing.InMemoryMerchantRuleRepository
import io.github.danielyatacoblas.fortin.core.testing.InMemoryTransactionRepository
import io.github.danielyatacoblas.fortin.core.testing.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import java.time.YearMonth

@OptIn(ExperimentalCoroutinesApi::class)
class TransactionsViewModelsTest {
    @get:Rule val main = MainDispatcherRule(StandardTestDispatcher())

    private val time = FixedTimeSource()
    private val transactions = InMemoryTransactionRepository(time.zone)
    private val budgets = InMemoryBudgetRepository()
    private val rules = InMemoryMerchantRuleRepository()
    private val runs = InMemoryAiRunRepository()
    private val model = FakeOnDeviceModel(status = ModelStatus.UNAVAILABLE)
    private val ai = AiService(model, rules, runs, time)
    private val month = YearMonth.from(time.now().atZone(time.zone))

    private fun editor(id: Long? = null, widget: Boolean = false) =
        EditTransactionViewModel(id, widget, transactions, ai, time)

    @Test
    fun `keypad builds valid amounts and rejects invalid keys`() = runTest(main.dispatcher) {
        val vm = editor()
        "0012.345".forEach { vm.onIntent(EditIntent.Key(it)) }
        assertThat(vm.state.value.amountText).isEqualTo("12.34")
        vm.onIntent(EditIntent.Backspace)
        assertThat(vm.state.value.amount).isEqualTo(Money(1230))
        val vm2 = editor()
        vm2.onIntent(EditIntent.Key('.'))
        assertThat(vm2.state.value.amountText).isEqualTo("0.")
    }

    @Test
    fun `live suggestion fills the category after the debounce`() = runTest(main.dispatcher) {
        val vm = editor()
        vm.onIntent(EditIntent.MerchantChanged("Wong Larco"))
        assertThat(vm.state.value.suggestion).isNull()
        advanceUntilIdle()
        assertThat(vm.state.value.categoryId).isEqualTo(SystemCategories.GROCERIES)
        assertThat(vm.state.value.suggestion!!.engine).isEqualTo(AiEngine.RULES)
    }

    @Test
    fun `saving keeps the suggestion origin and records the AI run`() = runTest(main.dispatcher) {
        val vm = editor(widget = true)
        "25".forEach { vm.onIntent(EditIntent.Key(it)) }
        vm.onIntent(EditIntent.MerchantChanged("Wong Larco"))
        advanceUntilIdle()
        vm.effect.test {
            vm.onIntent(EditIntent.Save)
            advanceUntilIdle()
            assertThat(awaitItem()).isEqualTo(EditEffect.Saved)
        }
        val saved = transactions.items.value.single()
        assertThat(saved.amount).isEqualTo(Money(2500))
        assertThat(saved.categorizedBy).isEqualTo(CategorizedBy.RULE)
        assertThat(saved.source).isEqualTo(TransactionSource.WIDGET)
        assertThat(runs.runs.value.single().accepted).isTrue()
        assertThat(rules.rules).isEmpty()
    }

    @Test
    fun `overriding the suggestion learns the merchant`() = runTest(main.dispatcher) {
        val vm = editor()
        "9".forEach { vm.onIntent(EditIntent.Key(it)) }
        vm.onIntent(EditIntent.MerchantChanged("Tambo Larco"))
        advanceUntilIdle()
        assertThat(vm.state.value.categoryId).isEqualTo(SystemCategories.GROCERIES)
        vm.onIntent(EditIntent.PickCategory(SystemCategories.FOOD))
        vm.onIntent(EditIntent.Save)
        advanceUntilIdle()
        assertThat(transactions.items.value.single().categorizedBy).isEqualTo(CategorizedBy.USER)
        assertThat(rules.rules["tambo larco"]!!.categoryId).isEqualTo(SystemCategories.FOOD)
        assertThat(runs.runs.value.single().accepted).isFalse()

        // Next time the learned rule wins.
        val next = editor()
        next.onIntent(EditIntent.MerchantChanged("TAMBO LARCO"))
        advanceUntilIdle()
        assertThat(next.state.value.categoryId).isEqualTo(SystemCategories.FOOD)
    }

    @Test
    fun `zero amount cannot be saved`() = runTest(main.dispatcher) {
        val vm = editor()
        vm.onIntent(EditIntent.Save)
        assertThat(vm.state.value.error).isNotNull()
        assertThat(transactions.items.value).isEmpty()
    }

    @Test
    fun `editing loads the existing transaction`() = runTest(main.dispatcher) {
        val id = transactions.save(
            Transaction(
                amount = Money(1999),
                occurredAt = time.now(),
                merchant = "Bembos",
                categoryId = SystemCategories.FOOD,
            ),
        )
        val vm = editor(id)
        advanceUntilIdle()
        assertThat(vm.state.value.amountText).isEqualTo("19.99")
        assertThat(vm.state.value.isNew).isFalse()
    }

    @Test
    fun `home aggregates the month and budget progress`() = runTest(main.dispatcher) {
        transactions.save(
            Transaction(
                amount = Money(5000),
                occurredAt = time.now(),
                merchant = "a",
                categoryId = SystemCategories.FOOD,
            ),
        )
        transactions.save(
            Transaction(
                amount = Money(2000),
                occurredAt = time.now(),
                merchant = "b",
                categoryId = SystemCategories.TRANSPORT,
            ),
        )
        budgets.set(SystemCategories.FOOD, month, Money(4000))
        val vm = HomeViewModel(
            transactions,
            budgets,
            io.github.danielyatacoblas.fortin.core.testing.VaultFixture().vault,
            time,
        )
        vm.state.test {
            advanceUntilIdle()
            val state = expectMostRecentItem()
            assertThat(state.total).isEqualTo(Money(7000))
            assertThat(state.recent).hasSize(2)
            assertThat(state.budgets.single().exceeded).isTrue()
        }
    }

    @Test
    fun `list filters by category and origin and moves between months`() = runTest(main.dispatcher) {
        transactions.save(
            Transaction(
                amount = Money(100),
                occurredAt = time.now(),
                merchant = "a",
                categoryId = SystemCategories.FOOD,
                categorizedBy = CategorizedBy.NANO,
            ),
        )
        transactions.save(
            Transaction(
                amount = Money(200),
                occurredAt = time.now(),
                merchant = "b",
                categoryId = SystemCategories.HEALTH,
            ),
        )
        val vm = TransactionsViewModel(transactions, time)
        vm.state.test {
            advanceUntilIdle()
            assertThat(expectMostRecentItem().items).hasSize(2)
            vm.onIntent(TransactionsIntent.FilterCategory(SystemCategories.HEALTH))
            advanceUntilIdle()
            assertThat(expectMostRecentItem().total).isEqualTo(Money(200))
            vm.onIntent(TransactionsIntent.FilterCategory(null))
            vm.onIntent(TransactionsIntent.FilterOrigin(CategorizedBy.NANO))
            advanceUntilIdle()
            assertThat(expectMostRecentItem().items.single().merchant).isEqualTo("a")
            vm.onIntent(TransactionsIntent.PreviousMonth)
            advanceUntilIdle()
            assertThat(expectMostRecentItem().items).isEmpty()
        }
    }
}
