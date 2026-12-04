package io.github.danielyatacoblas.fortin.core.model

import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.ZonedDateTime

class MonthStatsTest {
    private val zone = ZoneId.of("America/Lima")
    private val month = YearMonth.of(2026, 12)

    private fun tx(day: Int, minor: Long, cat: String, merchant: String, hour: Int = 12) = Transaction(
        amount = Money(minor),
        occurredAt = ZonedDateTime.of(2026, 12, day, hour, 0, 0, 0, zone).toInstant(),
        merchant = merchant,
        categoryId = cat,
    )

    @Test
    fun `aggregates totals by category, day and merchant`() {
        val txs = listOf(
            tx(1, 1000, SystemCategories.FOOD, "Bembos"),
            tx(1, 500, SystemCategories.FOOD, "Bembos"),
            tx(2, 3000, SystemCategories.GROCERIES, "Wong"),
            tx(3, 200, SystemCategories.TRANSPORT, "Metropolitano"),
        )
        val stats = MonthStats.from(month, txs, zone)
        assertThat(stats.total).isEqualTo(Money(4700))
        assertThat(stats.count).isEqualTo(4)
        assertThat(stats.byCategory[SystemCategories.FOOD]).isEqualTo(Money(1500))
        assertThat(stats.byDay[LocalDate.of(2026, 12, 1)]).isEqualTo(Money(1500))
        assertThat(stats.topMerchants.first()).isEqualTo("Wong" to Money(3000))
        assertThat(stats.topCategory).isEqualTo(SystemCategories.GROCERIES)
    }

    @Test
    fun `excludes other months using the local zone`() {
        // 2026-11-30 23:30 in Lima is already December in UTC; it must stay in November.
        val lateNovember = ZonedDateTime.of(2026, 11, 30, 23, 30, 0, 0, zone).toInstant()
        val txs = listOf(
            tx(5, 100, SystemCategories.OTHER, "x"),
            tx(5, 1, SystemCategories.OTHER, "y").copy(occurredAt = lateNovember),
        )
        assertThat(MonthStats.from(month, txs, zone).count).isEqualTo(1)
    }

    @Test
    fun `instant range is half open month`() {
        val (start, end) = month.instantRange(zone)
        assertThat(start).isEqualTo(ZonedDateTime.of(2026, 12, 1, 0, 0, 0, 0, zone).toInstant())
        assertThat(end).isEqualTo(ZonedDateTime.of(2027, 1, 1, 0, 0, 0, 0, zone).toInstant())
    }

    @Test
    fun `empty month has zero total and no top category`() {
        val stats = MonthStats.from(month, emptyList(), zone)
        assertThat(stats.total.isZero()).isTrue()
        assertThat(stats.topCategory).isNull()
    }
}
