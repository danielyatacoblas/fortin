// Sample data table: amounts, frequencies and budgets are content, not configuration.
@file:Suppress("MagicNumber")

package io.github.danielyatacoblas.fortin.core.data.demo

import io.github.danielyatacoblas.fortin.core.model.Budget
import io.github.danielyatacoblas.fortin.core.model.CategorizedBy
import io.github.danielyatacoblas.fortin.core.model.Money
import io.github.danielyatacoblas.fortin.core.model.SystemCategories
import io.github.danielyatacoblas.fortin.core.model.Transaction
import java.time.Instant
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId
import kotlin.random.Random

/**
 * Realistic sample data for a freelancer in Lima: three months of rent, services, groceries,
 * delivery, rides, subscriptions and a course. Deterministic for a given "now", so screenshots
 * and tests are stable. Only ever stored in an in-memory database.
 */
object DemoData {
    private data class Template(
        val merchant: String,
        val category: String,
        val minSoles: Int,
        val maxSoles: Int,
        val perMonth: Int,
        val note: String = "",
    )

    private val templates = listOf(
        Template("Alquiler depto Barranco", SystemCategories.UTILITIES, 1800, 1800, 1, "alquiler"),
        Template("Luz del Sur", SystemCategories.UTILITIES, 95, 140, 1, "recibo de luz"),
        Template("Movistar Fibra", SystemCategories.UTILITIES, 119, 119, 1, "internet"),
        Template("Sedapal", SystemCategories.UTILITIES, 38, 55, 1),
        Template("Wong Benavides", SystemCategories.GROCERIES, 85, 260, 3),
        Template("Tambo+ Larco", SystemCategories.GROCERIES, 9, 28, 4),
        Template("Mercado de Surquillo", SystemCategories.GROCERIES, 30, 70, 2, "verduras y frutas"),
        Template("Rappi · La Lucha", SystemCategories.FOOD, 32, 48, 3),
        Template("Starbucks Miraflores", SystemCategories.FOOD, 14, 26, 4, "café con cliente"),
        Template("Chifa Wa Lok", SystemCategories.FOOD, 45, 90, 1, "cena"),
        Template("Menú El Rinconcito", SystemCategories.FOOD, 14, 18, 6, "almuerzo"),
        Template("Uber", SystemCategories.TRANSPORT, 12, 34, 6),
        Template("Metropolitano", SystemCategories.TRANSPORT, 10, 10, 2, "recarga"),
        Template("Primax Javier Prado", SystemCategories.TRANSPORT, 120, 160, 1, "gasolina"),
        Template("Netflix", SystemCategories.ENTERTAINMENT, 45, 45, 1),
        Template("Spotify", SystemCategories.ENTERTAINMENT, 21, 21, 1),
        Template("Cineplanet Alcázar", SystemCategories.ENTERTAINMENT, 28, 60, 1),
        Template("Inkafarma", SystemCategories.HEALTH, 18, 75, 1),
        Template("Platzi", SystemCategories.EDUCATION, 99, 99, 1, "suscripción anual prorrateada"),
        Template("Saga Falabella", SystemCategories.SHOPPING, 79, 249, 1),
        Template("MercadoLibre", SystemCategories.SHOPPING, 35, 140, 1, "accesorios laptop"),
    )

    private const val MONTHS = 3
    private const val SEED = 20261203
    private const val CENTS = 100
    private const val WORK_START_HOUR = 8
    private const val WORK_END_HOUR = 22
    private const val MINUTES = 60

    fun transactions(now: Instant, zone: ZoneId): List<Transaction> {
        val random = Random(SEED)
        val today = now.atZone(zone).toLocalDate()
        val currentMonth = YearMonth.from(today)
        return (0 until MONTHS).flatMap { back ->
            val month = currentMonth.minusMonths(back.toLong())
            val lastDay = if (back == 0) today.dayOfMonth else month.lengthOfMonth()
            templates.flatMap { t ->
                // The current month is partial: scale how many times each expense happened so far.
                val times = if (back == 0) maxOf(1, t.perMonth * lastDay / month.lengthOfMonth()) else t.perMonth
                List(times) {
                    val day = if (t.perMonth == 1 && t.minSoles == t.maxSoles) {
                        minOf(
                            2 + it,
                            lastDay,
                        )
                    } else {
                        random.nextInt(1, lastDay + 1)
                    }
                    val time = LocalTime.of(random.nextInt(WORK_START_HOUR, WORK_END_HOUR), random.nextInt(0, MINUTES))
                    val soles = random.nextInt(t.minSoles, t.maxSoles + 1)
                    val cents = if (t.minSoles == t.maxSoles) 0 else random.nextInt(0, CENTS / 10) * 10
                    Transaction(
                        amount = Money(soles.toLong() * CENTS + cents),
                        occurredAt = month.atDay(day).atTime(time).atZone(zone).toInstant(),
                        merchant = t.merchant,
                        note = t.note,
                        categoryId = t.category,
                        categorizedBy = when (random.nextInt(10)) {
                            in 0..5 -> CategorizedBy.RULE
                            in 6..7 -> CategorizedBy.NANO
                            else -> CategorizedBy.USER
                        },
                        confidence = 0.8f,
                    )
                }
            }
        }.filter { it.occurredAt <= now }
    }

    fun budgets(now: Instant, zone: ZoneId): List<Budget> {
        val month = YearMonth.from(now.atZone(zone))
        return listOf(
            Budget(categoryId = SystemCategories.FOOD, month = month, limit = Money(600_00)),
            Budget(categoryId = SystemCategories.GROCERIES, month = month, limit = Money(700_00)),
            Budget(categoryId = SystemCategories.TRANSPORT, month = month, limit = Money(300_00)),
            Budget(categoryId = SystemCategories.ENTERTAINMENT, month = month, limit = Money(100_00)),
        )
    }
}
