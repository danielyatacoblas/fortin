package io.github.danielyatacoblas.fortin.core.designsystem

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import com.google.common.truth.Truth.assertWithMessage
import io.github.danielyatacoblas.fortin.core.designsystem.component.MESH_SCRIM_ALPHA
import io.github.danielyatacoblas.fortin.core.designsystem.theme.DarkFortin
import io.github.danielyatacoblas.fortin.core.designsystem.theme.DarkScheme
import io.github.danielyatacoblas.fortin.core.designsystem.theme.FortinColors
import io.github.danielyatacoblas.fortin.core.designsystem.theme.LightFortin
import io.github.danielyatacoblas.fortin.core.designsystem.theme.LightScheme
import org.junit.Test

/** WCAG 2.x contrast for every text/background pair the screens use, in both themes. */
class ContrastTest {
    private fun ratio(a: Color, b: Color): Double {
        val (hi, lo) = listOf(a.luminance(), b.luminance()).sortedDescending()
        return (hi + 0.05) / (lo + 0.05)
    }

    private fun assertAa(name: String, fg: Color, bg: Color, min: Double = AA_TEXT) {
        assertWithMessage("$name contrast").that(ratio(fg, bg)).isAtLeast(min)
    }

    private fun checkBrand(theme: String, c: FortinColors) {
        assertAa("$theme ink/canvas", c.ink, c.canvas)
        assertAa("$theme ink/card", c.ink, c.card)
        assertAa("$theme inkSoft/canvas", c.inkSoft, c.canvas)
        assertAa("$theme inkSoft/card", c.inkSoft, c.card)
        assertAa("$theme button", c.onPrimaryButton, c.primaryButton)
        assertAa("$theme success/canvas", c.success, c.canvas)
        assertAa("$theme warning/canvas", c.warning, c.canvas)
        assertAa("$theme danger/card", c.danger, c.card, AA_LARGE)
        val scrim = Color.Black.copy(alpha = MESH_SCRIM_ALPHA)
        assertAa("$theme white/mesh base", Color.White, scrim.compositeOver(c.meshBase))
        listOf(c.meshViolet, c.meshBlue, c.meshPink).forEach { blob ->
            assertAa("$theme white/mesh blob", Color.White, scrim.compositeOver(blob), AA_LARGE)
        }
    }

    @Test
    fun `light theme meets AA`() = checkBrand("light", LightFortin)

    @Test
    fun `dark theme meets AA`() = checkBrand("dark", DarkFortin)

    @Test
    fun `material schemes meet AA`() {
        listOf("light" to LightScheme, "dark" to DarkScheme).forEach { (theme, s) ->
            assertAa("$theme onPrimary", s.onPrimary, s.primary)
            assertAa("$theme onSurface", s.onSurface, s.surface)
            assertAa("$theme onSurfaceVariant", s.onSurfaceVariant, s.surfaceVariant)
            assertAa("$theme onPrimaryContainer", s.onPrimaryContainer, s.primaryContainer)
            assertAa("$theme onErrorContainer", s.onErrorContainer, s.errorContainer)
        }
    }

    private companion object {
        const val AA_TEXT = 4.5
        const val AA_LARGE = 3.0
    }
}
