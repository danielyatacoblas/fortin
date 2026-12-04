package io.github.danielyatacoblas.fortin.core.designsystem

import io.github.danielyatacoblas.fortin.core.model.Money
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle

object Formatters {
    private val dayTime = DateTimeFormatter.ofPattern("d MMM, HH:mm", Money.DEFAULT_LOCALE)
    private val dateTime = DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm:ss", Money.DEFAULT_LOCALE)

    fun dayTime(instant: Instant, zone: ZoneId = ZoneId.systemDefault()): String = dayTime.format(instant.atZone(zone))

    fun dateTime(instant: Instant, zone: ZoneId = ZoneId.systemDefault()): String = dateTime.format(
        instant.atZone(zone),
    )

    fun month(month: YearMonth): String =
        month.month.getDisplayName(
            TextStyle.FULL,
            Money.DEFAULT_LOCALE,
        ).replaceFirstChar { it.uppercase() } + " ${month.year}"

    /** Android security patch level as YYYYMM or YYYYMMDD -> "2026-11" / "2026-11-05". */
    fun patchLevel(value: Int?): String {
        val digits = value?.toString() ?: return "—"
        if (digits.length != YEAR_MONTH_DIGITS && digits.length != FULL_DATE_DIGITS) return digits
        return digits.chunkedDate().joinToString("-")
    }

    /** OS version encoded as MMmmpp (e.g. 160000 -> "16.0.0"). */
    fun osVersion(value: Int?): String {
        val v = value?.takeIf { it > 0 } ?: return "—"
        return "${v / MAJOR}.${v / MINOR % PART}.${v % PART}"
    }

    private fun String.chunkedDate(): List<String> = listOf(take(YEAR_DIGITS)) + drop(YEAR_DIGITS).chunked(2)

    private const val YEAR_DIGITS = 4
    private const val YEAR_MONTH_DIGITS = 6
    private const val FULL_DATE_DIGITS = 8
    private const val MAJOR = 10_000
    private const val MINOR = 100
    private const val PART = 100
}
