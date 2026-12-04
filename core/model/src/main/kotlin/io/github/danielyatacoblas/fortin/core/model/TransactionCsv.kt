package io.github.danielyatacoblas.fortin.core.model

import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * Movements as CSV (RFC 4180) for spreadsheets. Two defenses beyond plain escaping:
 * - quotes, commas and line breaks are quoted and doubled, so a merchant name can't break a row;
 * - cells that start with `=`, `+`, `-`, `@`, tab or CR get a leading apostrophe, so a merchant name
 *   such as `=HYPERLINK(...)` is shown as text instead of running as a formula (CSV injection).
 */
object TransactionCsv {
    val HEADER = listOf("fecha", "comercio", "categoria", "monto", "moneda", "nota", "categorizado_por")

    fun write(transactions: List<Transaction>, zone: ZoneId): String = buildString {
        appendRow(HEADER)
        transactions.sortedBy { it.occurredAt }.forEach { tx ->
            appendRow(
                listOf(
                    DATE.format(tx.occurredAt.atZone(zone)),
                    cell(tx.merchant),
                    cell(SystemCategories.byId(tx.categoryId).name),
                    // Numbers stay numbers (a refund may be negative): no formula guard on this column.
                    tx.amount.toDecimal().toPlainString(),
                    tx.amount.currency,
                    cell(tx.note),
                    tx.categorizedBy.name.lowercase(),
                ),
            )
        }
    }

    internal fun cell(value: String): String {
        val safe = if (value.isNotEmpty() && value[0] in FORMULA_START) "'$value" else value
        val needsQuotes = safe.any { it == ',' || it == '"' || it == '\n' || it == '\r' }
        return if (needsQuotes) "\"" + safe.replace("\"", "\"\"") + "\"" else safe
    }

    /** Cells are already escaped by [cell] (text) or safe by construction (dates, numbers, ids). */
    private fun StringBuilder.appendRow(cells: List<String>) {
        cells.joinTo(this, separator = ",")
        append("\r\n")
    }

    private val FORMULA_START = setOf('=', '+', '-', '@', '\t', '\r')
    private val DATE: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")
}
