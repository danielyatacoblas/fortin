package io.github.danielyatacoblas.fortin.core.ai

import android.os.Bundle
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.google.common.truth.Truth.assertThat
import io.github.danielyatacoblas.fortin.core.ai.nano.MlKitPromptModel
import io.github.danielyatacoblas.fortin.core.model.AiEngine
import io.github.danielyatacoblas.fortin.core.model.Money
import io.github.danielyatacoblas.fortin.core.testing.FixedTimeSource
import io.github.danielyatacoblas.fortin.core.testing.InMemoryAiRunRepository
import io.github.danielyatacoblas.fortin.core.testing.InMemoryMerchantRuleRepository
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Gemini Nano vs rules on the fixed 200-case set. Runs only on a device where AICore reports
 * AVAILABLE (Pixel 9+, Galaxy S25+...). Results go to the instrumentation output:
 * `adb shell am instrument -w -e class io.github.danielyatacoblas.fortin.core.ai.NanoEvaluationTest ...`
 */
@RunWith(AndroidJUnit4::class)
class NanoEvaluationTest {
    @Test
    fun nanoVsRules_onTheEvaluationSet() = runBlocking {
        val model = MlKitPromptModel()
        assumeTrue("Gemini Nano not available on this device", model.status() == ModelStatus.AVAILABLE)
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val json = instrumentation.context.assets.open("categorization_200.json").bufferedReader().readText()
        val cases = JSONArray(json)
        val service = AiService(model, InMemoryMerchantRuleRepository(), InMemoryAiRunRepository(), FixedTimeSource())
        var nanoHits = 0
        var nanoAnswered = 0
        val latencies = mutableListOf<Long>()
        for (i in 0 until cases.length()) {
            val case = cases.getJSONObject(i)
            val suggestion = service.categorize(
                CategorizationInput(case.getString("merchant"), case.getString("note"), Money.parse("%.2f".format(java.util.Locale.ROOT, case.getDouble("amount")))),
            )
            if (suggestion.engine == AiEngine.NANO) nanoAnswered++
            if (suggestion.categoryId == case.getString("expected")) nanoHits++
            latencies += suggestion.latencyMs
        }
        val report = "nano_accuracy=${nanoHits * 100 / cases.length()}% answered_by_nano=$nanoAnswered/${cases.length()} " +
            "p50=${Metrics.percentile(latencies, 50.0)}ms p95=${Metrics.percentile(latencies, 95.0)}ms"
        instrumentation.sendStatus(0, Bundle().apply { putString("stream", "EVAL $report\n") })
        assertThat(nanoAnswered).isGreaterThan(0)
    }
}
