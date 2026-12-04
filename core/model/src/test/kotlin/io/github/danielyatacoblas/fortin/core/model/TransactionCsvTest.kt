package io.github.danielyatacoblas.fortin.core.model

import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.time.Instant
import java.time.ZoneId

class TransactionCsvTest {
    private val zone = ZoneId.of("America/Lima")

    private fun tx(merchant: String, note: String = "", minor: Long = 5_100) = Transaction(
        amount = Money(minor),
        occurredAt = Instant.parse("2026-12-03T20:30:00Z"),
        merchant = merchant,
        note = note,
        categoryId = SystemCategories.GROCERIES,
        categorizedBy = CategorizedBy.RULE,
    )

    @Test
    fun `writes header and one row per movement with CRLF`() {
        val csv = TransactionCsv.write(listOf(tx("Wong")), zone)
        val lines = csv.split("\r\n")
        assertThat(lines[0]).isEqualTo("fecha,comercio,categoria,monto,moneda,nota,categorizado_por")
        assertThat(lines[1]).startsWith("2026-12-03 15:30,Wong,")
        assertThat(lines[1]).endsWith(",51.00,PEN,,rule")
    }

    @Test
    fun `quotes commas, quotes and line breaks`() {
        assertThat(TransactionCsv.cell("Rappi, Lima")).isEqualTo("\"Rappi, Lima\"")
        assertThat(TransactionCsv.cell("el \"mejor\" café")).isEqualTo("\"el \"\"mejor\"\" café\"")
        assertThat(TransactionCsv.cell("línea 1\nlínea 2")).isEqualTo("\"línea 1\nlínea 2\"")
        assertThat(TransactionCsv.cell("Plaza Vea")).isEqualTo("Plaza Vea")
    }

    @Test
    fun `neutralizes spreadsheet formulas`() {
        assertThat(TransactionCsv.cell("=HYPERLINK(\"http://x\")")).startsWith("\"'=HYPERLINK")
        assertThat(TransactionCsv.cell("+51 999")).isEqualTo("'+51 999")
        assertThat(TransactionCsv.cell("@SUM(A1)")).isEqualTo("'@SUM(A1)")
        assertThat(TransactionCsv.cell("-2+3")).isEqualTo("'-2+3")
    }

    @Test
    fun `rows are sorted oldest first`() {
        val later = tx("Tottus").copy(occurredAt = Instant.parse("2026-12-04T12:00:00Z"))
        val csv = TransactionCsv.write(listOf(later, tx("Wong")), zone)
        assertThat(csv.indexOf("Wong")).isLessThan(csv.indexOf("Tottus"))
    }
}
