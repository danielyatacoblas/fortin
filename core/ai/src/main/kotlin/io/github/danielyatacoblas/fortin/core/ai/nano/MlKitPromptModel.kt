package io.github.danielyatacoblas.fortin.core.ai.nano

import com.google.mlkit.genai.common.FeatureStatus
import com.google.mlkit.genai.common.GenAiException
import com.google.mlkit.genai.prompt.Generation
import com.google.mlkit.genai.prompt.GenerativeModel
import io.github.danielyatacoblas.fortin.core.ai.ModelStatus
import io.github.danielyatacoblas.fortin.core.ai.OnDeviceModel

class ModelUnavailableException(message: String, cause: Throwable? = null) : Exception(message, cause)

/**
 * Gemini Nano through ML Kit GenAI Prompt API (com.google.mlkit:genai-prompt 1.0.0-beta4) and
 * AICore. Only works in the foreground, with a locked bootloader, on supported devices.
 */
class MlKitPromptModel : OnDeviceModel {
    private val model: GenerativeModel by lazy { Generation.getClient() }

    @Suppress("TooGenericExceptionCaught")
    override suspend fun status(): ModelStatus = try {
        when (model.checkStatus()) {
            FeatureStatus.AVAILABLE -> ModelStatus.AVAILABLE
            FeatureStatus.DOWNLOADABLE -> ModelStatus.DOWNLOADABLE
            FeatureStatus.DOWNLOADING -> ModelStatus.DOWNLOADING
            else -> ModelStatus.UNAVAILABLE
        }
    } catch (_: GenAiException) {
        ModelStatus.UNAVAILABLE
    } catch (_: RuntimeException) {
        // No AICore / Play services on this device.
        ModelStatus.UNAVAILABLE
    }

    override suspend fun generate(prompt: String): String = try {
        model.generateContent(prompt).candidates.firstOrNull()?.text
            ?: throw ModelUnavailableException("Empty response")
    } catch (e: GenAiException) {
        throw ModelUnavailableException("GenAI error ${e.errorCode}", e)
    }

    override suspend fun download() {
        try {
            model.download().collect { }
        } catch (e: GenAiException) {
            throw ModelUnavailableException("Download failed ${e.errorCode}", e)
        }
    }
}
