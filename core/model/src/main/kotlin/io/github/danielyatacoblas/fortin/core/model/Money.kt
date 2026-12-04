package io.github.danielyatacoblas.fortin.core.model

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.NumberFormat
import java.util.Currency
import java.util.Locale

/**
 * An amount of money stored as an integer number of minor units (e.g. céntimos).
 * Floating point is never used for money.
 */
data class Money(val minor: Long, val currency: String = DEFAULT_CURRENCY) : Comparable<Money> {

    val fractionDigits: Int get() = fractionDigitsOf(currency)

    operator fun plus(other: Money): Money {
        requireSameCurrency(other)
        return Money(Math.addExact(minor, other.minor), currency)
    }

    operator fun minus(other: Money): Money {
        requireSameCurrency(other)
        return Money(Math.subtractExact(minor, other.minor), currency)
    }

    override fun compareTo(other: Money): Int {
        requireSameCurrency(other)
        return minor.compareTo(other.minor)
    }

    fun isZero(): Boolean = minor == 0L

    fun toDecimal(): BigDecimal = BigDecimal.valueOf(minor, fractionDigits)

    /** Ratio of this amount over [total], in 0..n (not clamped). Returns 0 when total is zero. */
    fun ratioOf(total: Money): Double {
        requireSameCurrency(total)
        return if (total.minor == 0L) 0.0 else minor.toDouble() / total.minor.toDouble()
    }

    fun format(locale: Locale = DEFAULT_LOCALE): String {
        val format = NumberFormat.getCurrencyInstance(locale)
        format.currency = Currency.getInstance(currency)
        format.minimumFractionDigits = fractionDigits
        format.maximumFractionDigits = fractionDigits
        return format.format(toDecimal())
    }

    private fun requireSameCurrency(other: Money) {
        require(currency == other.currency) { "Currency mismatch: $currency vs ${other.currency}" }
    }

    companion object {
        const val DEFAULT_CURRENCY = "PEN"
        val DEFAULT_LOCALE: Locale = Locale.forLanguageTag("es-PE")

        fun zero(currency: String = DEFAULT_CURRENCY) = Money(0, currency)

        fun fractionDigitsOf(currency: String): Int =
            Currency.getInstance(currency).defaultFractionDigits.coerceAtLeast(0)

        /**
         * Parses user input such as "12", "12.5" or "12,50". Returns null for blank,
         * negative, malformed or over-precise input.
         */
        fun parse(input: String, currency: String = DEFAULT_CURRENCY): Money? {
            val normalized = input.trim().replace(',', '.')
            if (normalized.isEmpty() || normalized.count { it == '.' } > 1) return null
            if (!normalized.all { it.isDigit() || it == '.' }) return null
            val decimal = normalized.toBigDecimalOrNull() ?: return null
            val digits = fractionDigitsOf(currency)
            if (decimal.scale() > digits) return null
            val minor = decimal.setScale(digits, RoundingMode.UNNECESSARY).unscaledValue()
            return if (minor.bitLength() < Long.SIZE_BITS) Money(minor.toLong(), currency) else null
        }
    }
}

fun Iterable<Money>.sum(currency: String = Money.DEFAULT_CURRENCY): Money =
    fold(Money.zero(currency)) { acc, money -> acc + money }
