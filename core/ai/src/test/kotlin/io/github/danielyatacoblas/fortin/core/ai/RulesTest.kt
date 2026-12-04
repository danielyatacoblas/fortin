package io.github.danielyatacoblas.fortin.core.ai

import com.google.common.truth.Truth.assertThat
import io.github.danielyatacoblas.fortin.core.ai.rules.MerchantNormalizer
import io.github.danielyatacoblas.fortin.core.ai.rules.RuleBasedCategorizer
import io.github.danielyatacoblas.fortin.core.model.SystemCategories
import io.github.danielyatacoblas.fortin.core.testing.InMemoryMerchantRuleRepository
import kotlinx.coroutines.test.runTest
import org.junit.Test

class RulesTest {
    private val repo = InMemoryMerchantRuleRepository()
    private val rules = RuleBasedCategorizer(repo)

    @Test
    fun `normalizer strips accents, numbers, legal suffixes and stopwords`() {
        assertThat(MerchantNormalizer.normalize("WONG SAN ISIDRO #123 S.A.C.")).isEqualTo("wong san isidro")
        assertThat(MerchantNormalizer.normalize("Pollería La Leña E.I.R.L.")).isEqualTo("polleria lena")
        assertThat(MerchantNormalizer.normalize("  ")).isEmpty()
    }

    @Test
    fun `keyword on merchant beats keyword on note`() = runTest {
        val s = rules.categorize(CategorizationInput("Tottus Primavera", note = "almuerzo"))
        assertThat(s.categoryId).isEqualTo(SystemCategories.GROCERIES)
        assertThat(s.reason).contains("tottus")
    }

    @Test
    fun `note keyword is used when the merchant is unknown`() = runTest {
        val s = rules.categorize(CategorizationInput("Comercial Rosita", note = "almuerzo menú"))
        assertThat(s.categoryId).isEqualTo(SystemCategories.FOOD)
        assertThat(s.confidence).isEqualTo(RuleBasedCategorizer.NOTE_KEYWORD_CONFIDENCE)
    }

    @Test
    fun `unknown expense falls back to other with low confidence`() = runTest {
        val s = rules.categorize(CategorizationInput("Yape a Carlos"))
        assertThat(s.categoryId).isEqualTo(SystemCategories.OTHER)
        assertThat(s.confidence).isLessThan(0.5f)
    }

    @Test
    fun `learned rule wins over keywords, exact and by branch prefix`() = runTest {
        repo.learn("tambo av arequipa", SystemCategories.FOOD)
        val exact = rules.categorize(CategorizationInput("TAMBO+ Av. Arequipa"))
        assertThat(exact.categoryId).isEqualTo(SystemCategories.FOOD)
        assertThat(exact.confidence).isEqualTo(RuleBasedCategorizer.EXACT_CONFIDENCE)

        val otherBranch = rules.categorize(CategorizationInput("Tambo Larco"))
        assertThat(otherBranch.categoryId).isEqualTo(SystemCategories.FOOD)
        assertThat(otherBranch.confidence).isEqualTo(RuleBasedCategorizer.PREFIX_CONFIDENCE)
    }

    @Test
    fun `short shared prefixes do not match learned rules`() = runTest {
        repo.learn("bar x", SystemCategories.FOOD)
        assertThat(rules.learned(CategorizationInput("bar y"))).isNull()
    }
}
