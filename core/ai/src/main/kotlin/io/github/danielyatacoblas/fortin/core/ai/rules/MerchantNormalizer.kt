package io.github.danielyatacoblas.fortin.core.ai.rules

import java.text.Normalizer

/** "WONG SAN ISIDRO #123 S.A.C." -> "wong san isidro". Used as the key of learned rules. */
object MerchantNormalizer {
    private val diacritics = Regex("\\p{Mn}+")
    private val nonAlphanumeric = Regex("[^a-z0-9 ]")
    private val spaces = Regex("\\s+")
    private val noiseTokens = setOf(
        "sac", "saa", "sa", "srl", "eirl", "s", "a", "c", "e", "i", "r", "l",
        "pos", "compra", "pago", "visa", "mastercard", "www", "com", "pe",
        "la", "el", "los", "las", "de", "del", "the",
    )

    fun normalize(raw: String): String = tokens(raw).joinToString(" ")

    fun tokens(raw: String): List<String> {
        val ascii = Normalizer.normalize(raw.lowercase(), Normalizer.Form.NFD).replace(diacritics, "")
        return ascii.replace(nonAlphanumeric, " ")
            .split(spaces)
            .filter { it.isNotBlank() && it !in noiseTokens && it.any(Char::isLetter) }
    }
}
