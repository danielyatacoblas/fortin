package io.github.danielyatacoblas.fortin

import com.google.common.truth.Truth.assertThat
import io.github.danielyatacoblas.fortin.session.LockPolicy
import org.junit.Test

class LockPolicyTest {
    @Test
    fun `timeout zero locks immediately on background`() {
        assertThat(LockPolicy().onBackground(0, 0, externalUiInProgress = false)).isTrue()
    }

    @Test
    fun `own system UI does not lock`() {
        val p = LockPolicy()
        assertThat(p.onBackground(0, 0, externalUiInProgress = true)).isFalse()
        assertThat(p.onForeground(60_000, 0)).isFalse()
    }

    @Test
    fun `locks on return only after the timeout`() {
        val p = LockPolicy()
        assertThat(p.onBackground(1_000, 30, false)).isFalse()
        assertThat(p.onForeground(20_000, 30)).isFalse()
        p.onBackground(100_000, 30, false)
        assertThat(p.onForeground(131_000, 30)).isTrue()
    }

    @Test
    fun `foreground without background is a no-op`() {
        assertThat(LockPolicy().onForeground(10_000_000, 30)).isFalse()
    }
}
