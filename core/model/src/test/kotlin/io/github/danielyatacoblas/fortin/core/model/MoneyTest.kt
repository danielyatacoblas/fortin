package io.github.danielyatacoblas.fortin.core.model

import com.google.common.truth.Truth.assertThat
import org.junit.Assert.assertThrows
import org.junit.Test

class MoneyTest {

    @Test
    fun `parse accepts dot and comma decimals`() {
        assertThat(Money.parse("12.5")).isEqualTo(Money(1250))
        assertThat(Money.parse("12,50")).isEqualTo(Money(1250))
        assertThat(Money.parse(" 7 ")).isEqualTo(Money(700))
    }

    @Test
    fun `parse rejects malformed, negative and over-precise input`() {
        listOf("", "abc", "-3", "1.2.3", "1.234", "1e5").forEach {
            assertThat(Money.parse(it)).isNull()
        }
    }

    @Test
    fun `parse respects currency fraction digits`() {
        assertThat(Money.parse("1500", "JPY")).isEqualTo(Money(1500, "JPY"))
        assertThat(Money.parse("1.5", "JPY")).isNull()
    }

    @Test
    fun `arithmetic keeps minor units exact`() {
        val total = listOf(Money(10), Money(20), Money(1)).sum()
        assertThat(total).isEqualTo(Money(31))
        assertThat(Money(100) - Money(1)).isEqualTo(Money(99))
    }

    @Test
    fun `mixing currencies fails fast`() {
        assertThrows(IllegalArgumentException::class.java) { Money(1, "PEN") + Money(1, "USD") }
    }

    @Test
    fun `overflow is detected`() {
        assertThrows(ArithmeticException::class.java) { Money(Long.MAX_VALUE) + Money(1) }
    }

    @Test
    fun `ratio handles zero total`() {
        assertThat(Money(50).ratioOf(Money(0))).isEqualTo(0.0)
        assertThat(Money(50).ratioOf(Money(200))).isEqualTo(0.25)
    }

    @Test
    fun `format renders soles`() {
        assertThat(Money(123456).format()).contains("1,234.56")
        assertThat(Money(123456).format()).contains("S/")
    }

    @Test
    fun `system categories have unique ids and fallback`() {
        assertThat(SystemCategories.ids).hasSize(SystemCategories.all.size)
        assertThat(SystemCategories.byId("nope").id).isEqualTo(SystemCategories.OTHER)
    }
}
