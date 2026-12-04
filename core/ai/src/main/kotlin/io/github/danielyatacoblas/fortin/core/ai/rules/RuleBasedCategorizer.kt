package io.github.danielyatacoblas.fortin.core.ai.rules

import io.github.danielyatacoblas.fortin.core.ai.CategorizationInput
import io.github.danielyatacoblas.fortin.core.ai.CategorySuggestion
import io.github.danielyatacoblas.fortin.core.data.repository.MerchantRuleRepository
import io.github.danielyatacoblas.fortin.core.model.AiEngine
import io.github.danielyatacoblas.fortin.core.model.CategorizedBy
import io.github.danielyatacoblas.fortin.core.model.MerchantRule
import io.github.danielyatacoblas.fortin.core.model.SystemCategories

/**
 * First-class fallback when Gemini Nano is missing:
 * 1. merchant -> category learned from the user's own corrections;
 * 2. keyword table on merchant, then on the note;
 * 3. "other" with low confidence.
 */
class RuleBasedCategorizer(private val rules: MerchantRuleRepository) {

    suspend fun categorize(input: CategorizationInput): CategorySuggestion =
        learned(input) ?: keywords(input) ?: fallback()

    /** Learned rules beat every engine, Nano included: the user already told us. */
    suspend fun learned(input: CategorizationInput): CategorySuggestion? {
        val tokens = MerchantNormalizer.tokens(input.merchant)
        if (tokens.isEmpty()) return null
        val pattern = tokens.joinToString(" ")
        rules.find(pattern)?.let { return suggestion(it, EXACT_CONFIDENCE) }
        val best = rules.all()
            .map { it to commonPrefix(tokens, it.pattern.split(' ')) }
            .filter { (_, shared) -> shared.sumOf { it.length } >= MIN_SHARED_CHARS }
            .maxByOrNull { (_, shared) -> shared.size }
            ?: return null
        return suggestion(best.first, PREFIX_CONFIDENCE)
    }

    fun keywords(input: CategorizationInput): CategorySuggestion? {
        KeywordDictionary.match(MerchantNormalizer.tokens(input.merchant))?.let { (category, word) ->
            return CategorySuggestion(
                category,
                MERCHANT_KEYWORD_CONFIDENCE,
                AiEngine.RULES,
                CategorizedBy.RULE,
                reason = "palabra clave: $word",
            )
        }
        KeywordDictionary.match(MerchantNormalizer.tokens(input.note))?.let { (category, word) ->
            return CategorySuggestion(
                category,
                NOTE_KEYWORD_CONFIDENCE,
                AiEngine.RULES,
                CategorizedBy.RULE,
                reason = "nota: $word",
            )
        }
        return null
    }

    fun fallback() = CategorySuggestion(
        SystemCategories.OTHER,
        FALLBACK_CONFIDENCE,
        AiEngine.RULES,
        CategorizedBy.RULE,
        reason = "sin coincidencias",
    )

    private fun suggestion(rule: MerchantRule, confidence: Float) = CategorySuggestion(
        categoryId = rule.categoryId,
        confidence = confidence,
        engine = AiEngine.RULES,
        categorizedBy = CategorizedBy.RULE,
        reason = "aprendido de tus correcciones",
    )

    private fun commonPrefix(a: List<String>, b: List<String>): List<String> =
        a.zip(b).takeWhile { (x, y) -> x == y }.map { it.first }

    companion object {
        const val EXACT_CONFIDENCE = 0.95f
        const val PREFIX_CONFIDENCE = 0.85f
        const val MERCHANT_KEYWORD_CONFIDENCE = 0.75f
        const val NOTE_KEYWORD_CONFIDENCE = 0.6f
        const val FALLBACK_CONFIDENCE = 0.2f
        private const val MIN_SHARED_CHARS = 4
    }
}
