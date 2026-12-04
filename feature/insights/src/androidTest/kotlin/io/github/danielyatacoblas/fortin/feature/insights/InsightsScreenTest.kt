package io.github.danielyatacoblas.fortin.feature.insights

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.danielyatacoblas.fortin.core.ai.ModelStatus
import io.github.danielyatacoblas.fortin.core.model.MonthlySummary
import io.github.danielyatacoblas.fortin.core.model.SummaryEngine
import java.time.Instant
import java.time.YearMonth
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class InsightsScreenTest {
    @get:Rule val compose = createComposeRule()
    private val month = YearMonth.of(2026, 12)

    private fun summary(engine: SummaryEngine) = MonthlySummary(month, "Gastaste S/ 40.00.", engine, 12, Instant.EPOCH)

    @Test
    fun withNano_labelsTheSummaryAsGeminiNano() {
        compose.setContent {
            InsightsScreen(InsightsUiState(month, summary = summary(SummaryEngine.NANO), nanoStatus = ModelStatus.AVAILABLE), {})
        }
        compose.onNodeWithText("Gemini Nano").assertIsDisplayed()
        compose.onNodeWithText("Gemini Nano disponible en este equipo.").assertIsDisplayed()
    }

    @Test
    fun withoutNano_labelsTheSummaryAsTemplate() {
        compose.setContent {
            InsightsScreen(InsightsUiState(month, summary = summary(SummaryEngine.TEMPLATE), nanoStatus = ModelStatus.UNAVAILABLE), {})
        }
        compose.onNodeWithText("Plantilla").assertIsDisplayed()
        compose.onNodeWithText("Este equipo no tiene Gemini Nano; se usa la plantilla.").assertIsDisplayed()
    }
}
