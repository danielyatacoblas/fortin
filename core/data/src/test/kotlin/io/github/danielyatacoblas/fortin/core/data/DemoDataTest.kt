package io.github.danielyatacoblas.fortin.core.data

import com.google.common.truth.Truth.assertThat
import io.github.danielyatacoblas.fortin.core.data.demo.DemoData
import io.github.danielyatacoblas.fortin.core.model.MonthStats
import io.github.danielyatacoblas.fortin.core.model.SystemCategories
import org.junit.Test
import java.time.YearMonth
import java.time.ZoneId
import java.time.ZonedDateTime

class DemoDataTest {
    private val zone = ZoneId.of("America/Lima")
    private val now = ZonedDateTime.of(2026, 12, 15, 10, 0, 0, 0, zone).toInstant()

    @Test
    fun `three months of plausible, past-only expenses`() {
        val txs = DemoData.transactions(now, zone)
        assertThat(txs.size).isGreaterThan(80)
        assertThat(txs.all { it.occurredAt <= now }).isTrue()
        assertThat(txs.map { YearMonth.from(it.occurredAt.atZone(zone)) }.toSet()).hasSize(3)
        assertThat(
            txs.map { it.categoryId }.toSet(),
        ).containsAtLeast(SystemCategories.FOOD, SystemCategories.UTILITIES, SystemCategories.TRANSPORT)
        val december = MonthStats.from(YearMonth.of(2026, 12), txs, zone)
        assertThat(december.total.minor).isGreaterThan(1_800_00) // rent alone
    }

    @Test
    fun `is deterministic for screenshots`() {
        assertThat(DemoData.transactions(now, zone)).isEqualTo(DemoData.transactions(now, zone))
        assertThat(DemoData.budgets(now, zone)).hasSize(4)
    }
}
