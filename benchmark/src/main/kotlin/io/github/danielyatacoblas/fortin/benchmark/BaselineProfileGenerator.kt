package io.github.danielyatacoblas.fortin.benchmark

import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Collects the startup path. Copy the generated `*-baseline-prof.txt` from the device output to
 * `app/src/main/baseline-prof.txt` (profileinstaller ships it with the APK).
 */
@RunWith(AndroidJUnit4::class)
class BaselineProfileGenerator {
    @get:Rule val rule = BaselineProfileRule()

    @Test
    fun startup() = rule.collect(packageName = "io.github.danielyatacoblas.fortin") {
        pressHome()
        startActivityAndWait()
    }
}
