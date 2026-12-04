package io.github.danielyatacoblas.fortin.core.model

import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

/** Aggregates for one month, computed in memory from the month's transactions. */
data class MonthStats(
    val month: YearMonth,
    val total: Money,
    val count: Int,
    val byCategory: Map<String, Money>,
    val byDay: Map<LocalDate, Money>,
    val topMerchants: List<Pair<String, Money>>,
) {
    val topCategory: String? get() = byCategory.maxByOrNull { it.value.minor }?.key

    companion object {
        private const val TOP_MERCHANTS = 3

        fun from(
            month: YearMonth,
            transactions: List<Transaction>,
            zone: ZoneId,
            currency: String = Money.DEFAULT_CURRENCY,
        ): MonthStats {
            val inMonth = transactions.filter {
                it.amount.currency == currency && YearMonth.from(it.occurredAt.atZone(zone)) == month
            }
            fun List<Transaction>.total() = map { it.amount }.sum(currency)
            return MonthStats(
                month = month,
                total = inMonth.total(),
                count = inMonth.size,
                byCategory = inMonth.groupBy { it.categoryId }.mapValues { it.value.total() },
                byDay = inMonth.groupBy { it.occurredAt.atZone(zone).toLocalDate() }
                    .mapValues { it.value.total() }
                    .toSortedMap(),
                topMerchants = inMonth.groupBy { it.merchant.trim() }
                    .mapValues { it.value.total() }
                    .entries.sortedByDescending { it.value.minor }
                    .take(TOP_MERCHANTS)
                    .map { it.key to it.value },
            )
        }
    }
}

/** Month boundaries as half-open [start, end) instants in [zone]. */
fun YearMonth.instantRange(zone: ZoneId): Pair<Instant, Instant> =
    atDay(1).atStartOfDay(zone).toInstant() to plusMonths(1).atDay(1).atStartOfDay(zone).toInstant()

/** Source of "now", injectable for tests. */
interface TimeSource {
    fun now(): Instant
    val zone: ZoneId
}

object SystemTimeSource : TimeSource {
    override fun now(): Instant = Instant.now()
    override val zone: ZoneId get() = ZoneId.systemDefault()
}
