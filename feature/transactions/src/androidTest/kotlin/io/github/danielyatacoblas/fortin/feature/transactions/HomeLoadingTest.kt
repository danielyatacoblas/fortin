package io.github.danielyatacoblas.fortin.feature.transactions

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import io.github.danielyatacoblas.fortin.core.designsystem.component.LOADING_DESCRIPTION
import io.github.danielyatacoblas.fortin.core.designsystem.theme.FortinTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.YearMonth

@RunWith(AndroidJUnit4::class)
class HomeLoadingTest {
    @get:Rule val compose = createComposeRule()
    private val month = YearMonth.of(2026, 12)
    private val actions = HomeActions(onAdd = {}, onOpen = {}, onToggleHidden = {})

    @Test
    fun loading_showsSkeletonsInsteadOfZeroTotals() {
        compose.setContent { FortinTheme { HomeScreen(HomeUiState(month, loading = true), actions) } }
        assertThat(compose.onAllNodesWithContentDescription(LOADING_DESCRIPTION).fetchSemanticsNodes()).isNotEmpty()
        assertThat(compose.onAllNodesWithContentDescription("S/ 0.00").fetchSemanticsNodes()).isEmpty()
    }
}
