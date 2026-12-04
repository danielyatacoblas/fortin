package io.github.danielyatacoblas.fortin.core.designsystem.privacy

import androidx.compose.runtime.staticCompositionLocalOf
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.sqrt

/** Whether amounts are masked on screen ("shake to hide" or the manual toggle). */
class AmountPrivacy {
    private val hidden = MutableStateFlow(false)
    val isHidden: StateFlow<Boolean> = hidden.asStateFlow()

    fun toggle() {
        hidden.value = !hidden.value
    }

    fun set(value: Boolean) {
        hidden.value = value
    }
}

val LocalAmountsHidden = staticCompositionLocalOf { false }

/**
 * Pure shake detection: a shake is [requiredPeaks] acceleration peaks above [thresholdG]
 * within [windowMs]; then [cooldownMs] of silence. Fed by the accelerometer in the app.
 */
class ShakeDetector(
    private val thresholdG: Float = 2.6f,
    private val requiredPeaks: Int = 2,
    private val windowMs: Long = 700,
    private val cooldownMs: Long = 1_200,
) {
    private val peaks = ArrayDeque<Long>()
    private var lastShakeAt = Long.MIN_VALUE / 2

    /** @return true when this sample completes a shake. Values in m/s². */
    fun onSample(x: Float, y: Float, z: Float, timestampMs: Long): Boolean {
        val gForce = sqrt(x * x + y * y + z * z) / GRAVITY
        if (gForce < thresholdG || timestampMs - lastShakeAt < cooldownMs) return false
        peaks.addLast(timestampMs)
        while (peaks.isNotEmpty() && timestampMs - peaks.first() > windowMs) peaks.removeFirst()
        if (peaks.size >= requiredPeaks) {
            peaks.clear()
            lastShakeAt = timestampMs
            return true
        }
        return false
    }

    private companion object {
        const val GRAVITY = 9.80665f
    }
}
