package io.github.danielyatacoblas.fortin.core.ai.nano

import io.github.danielyatacoblas.fortin.core.ai.CategorizationInput
import io.github.danielyatacoblas.fortin.core.ai.TokenEstimator
import io.github.danielyatacoblas.fortin.core.ai.summary.SummaryFacts
import io.github.danielyatacoblas.fortin.core.model.Category

/**
 * Prompts for Gemini Nano. User text is sanitized and truncated: it is data inside the prompt,
 * and the answer is validated against a closed list of category ids anyway.
 */
object PromptBuilder {
    private const val MAX_FIELD_CHARS = 80
    private val control = Regex("[\\p{Cntrl}\"`{}<>]")

    fun sanitize(text: String): String = text.replace(
        control,
        " ",
    ).replace(Regex("\\s+"), " ").trim().take(MAX_FIELD_CHARS)

    fun categorize(input: CategorizationInput, categories: List<Category>): String {
        val list = categories.joinToString("\n") { "- ${it.id}: ${it.name}" }
        val amount = input.amount?.format().orEmpty()
        val prompt = """
            |You classify personal expenses from Peru into exactly one category.
            |Allowed categories (id: description):
            |$list
            |Expense:
            |merchant: "${sanitize(input.merchant)}"
            |note: "${sanitize(input.note)}"
            |amount: "$amount"
            |Answer with only one JSON object and nothing else:
            |{"category": "<id from the list>", "confidence": <number between 0 and 1>}
        """.trimMargin()
        check(TokenEstimator.estimate(prompt) <= TokenEstimator.BUDGET) { "Prompt over budget" }
        return prompt
    }

    fun summarize(facts: SummaryFacts): String {
        val lines = facts.lines.toMutableList()
        var prompt = render(lines)
        // Drop the least important facts until the prompt fits the Nano input budget.
        while (TokenEstimator.estimate(prompt) > TokenEstimator.BUDGET && lines.size > 1) {
            lines.removeAt(lines.lastIndex)
            prompt = render(lines)
        }
        return prompt
    }

    private fun render(facts: List<String>) = """
        |Escribe un resumen de 2 o 3 frases cortas, en español neutro y en segunda persona, sobre los gastos
        |del mes. Usa solo los datos de la lista, sin inventar cifras. No des consejos de inversión ni de
        |crédito. Responde solo con el texto del resumen.
        |Datos:
        |${facts.joinToString("\n") { "- $it" }}
    """.trimMargin()
}
