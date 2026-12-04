package io.github.danielyatacoblas.fortin.core.designsystem

import com.google.common.truth.Truth.assertThat
import io.github.danielyatacoblas.fortin.core.designsystem.privacy.ShakeDetector
import org.junit.Test
import java.time.YearMonth

class UiLogicTest {
    @Test
    fun `two strong peaks inside the window are a shake`() {
        val d = ShakeDetector()
        assertThat(d.onSample(0f, 0f, 9.8f, 0)).isFalse() // resting
        assertThat(d.onSample(30f, 0f, 0f, 100)).isFalse()
        assertThat(d.onSample(0f, 30f, 0f, 300)).isTrue()
    }

    @Test
    fun `peaks too far apart or during cooldown are ignored`() {
        val d = ShakeDetector()
        d.onSample(30f, 0f, 0f, 0)
        assertThat(d.onSample(30f, 0f, 0f, 2_000)).isFalse()
        assertThat(d.onSample(30f, 0f, 0f, 2_100)).isTrue()
        assertThat(d.onSample(30f, 0f, 0f, 2_200)).isFalse()
        assertThat(d.onSample(30f, 0f, 0f, 2_300)).isFalse() // still cooling down
    }

    @Test
    fun `formatters`() {
        assertThat(Formatters.patchLevel(202611)).isEqualTo("2026-11")
        assertThat(Formatters.patchLevel(20261105)).isEqualTo("2026-11-05")
        assertThat(Formatters.patchLevel(null)).isEqualTo("—")
        assertThat(Formatters.osVersion(160000)).isEqualTo("16.0.0")
        assertThat(Formatters.month(YearMonth.of(2026, 12))).isEqualTo("Diciembre 2026")
    }
}
