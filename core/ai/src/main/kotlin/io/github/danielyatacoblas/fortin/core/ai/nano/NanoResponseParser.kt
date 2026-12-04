package io.github.danielyatacoblas.fortin.core.ai.nano

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.floatOrNull
import kotlinx.serialization.json.jsonObject

data class ParsedCategory(val categoryId: String, val confidence: Float)

/** Nano output is untrusted text: extract one JSON object, validate it, or reject it. */
object NanoResponseParser {
    private val json = Json { isLenient = true }
    private const val DEFAULT_CONFIDENCE = 0.5f
    const val MAX_SUMMARY_CHARS = 600

    fun parseCategory(text: String, allowedIds: Set<String>): ParsedCategory? {
        val start = text.indexOf('{')
        val end = text.lastIndexOf('}')
        if (start < 0 || end <= start) return null
        val obj: JsonObject = runCatching { json.parseToJsonElement(text.substring(start, end + 1)).jsonObject }
            .getOrNull() ?: return null
        val id = (obj["category"] as? JsonPrimitive)?.contentOrNull?.trim()?.lowercase() ?: return null
        if (id !in allowedIds) return null
        val confidence = (obj["confidence"] as? JsonPrimitive)?.floatOrNull ?: DEFAULT_CONFIDENCE
        return ParsedCategory(id, confidence.coerceIn(0f, 1f))
    }

    fun parseSummary(text: String): String? {
        val cleaned = text.replace("```", "").trim()
        return cleaned.takeIf { it.isNotBlank() && it.length <= MAX_SUMMARY_CHARS && !it.startsWith("{") }
    }
}
