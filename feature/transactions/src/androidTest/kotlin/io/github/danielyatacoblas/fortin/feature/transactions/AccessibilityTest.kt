package io.github.danielyatacoblas.fortin.feature.transactions

import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.danielyatacoblas.fortin.core.designsystem.component.FilterPillRow
import io.github.danielyatacoblas.fortin.core.designsystem.theme.FortinTheme
import io.github.danielyatacoblas.fortin.core.model.Money
import io.github.danielyatacoblas.fortin.core.model.SystemCategories
import io.github.danielyatacoblas.fortin.core.model.Transaction
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Instant
import java.time.YearMonth

@RunWith(AndroidJUnit4::class)
class AccessibilityTest {
    @get:Rule val compose = createComposeRule()
    private val month = YearMonth.of(2026, 12)
    private val actions = HomeActions(onAdd = {}, onOpen = {}, onToggleHidden = {})

    @Test
    fun movementRow_isOneClickableTalkBackStop() {
        val tx = Transaction(
            id = 7,
            amount = Money(5_100),
            occurredAt = Instant.parse("2026-12-03T20:30:00Z"),
            merchant = "Wong",
            categoryId = SystemCategories.GROCERIES,
        )
        compose.setContent { FortinTheme { HomeScreen(HomeUiState(month, recent = listOf(tx), loading = false), actions) } }
        // Merged node: the merchant text and the click action live on the same semantics node.
        compose.onNodeWithText("Wong").assertIsDisplayed().assertHasClickAction()
    }

    @Test
    fun filterPills_exposeSelectedState() {
        compose.setContent { FortinTheme { FilterPillRow(listOf("Todo", "Nano"), selected = 0, onSelect = {}) } }
        compose.onNodeWithText("Todo").assertIsSelected()
        compose.onNodeWithText("Nano").assertIsNotSelected()
    }
}
