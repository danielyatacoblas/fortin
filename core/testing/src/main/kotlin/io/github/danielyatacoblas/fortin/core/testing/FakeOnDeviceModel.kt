package io.github.danielyatacoblas.fortin.core.testing

import io.github.danielyatacoblas.fortin.core.ai.ModelStatus
import io.github.danielyatacoblas.fortin.core.ai.OnDeviceModel

class FakeOnDeviceModel(
    var status: ModelStatus = ModelStatus.AVAILABLE,
    var answer: (String) -> String = { """{"category":"food","confidence":0.9}""" },
) : OnDeviceModel {
    val prompts = mutableListOf<String>()
    var downloads = 0

    override suspend fun status() = status

    override suspend fun generate(prompt: String): String {
        prompts += prompt
        return answer(prompt)
    }

    override suspend fun download() {
        downloads++
        status = ModelStatus.AVAILABLE
    }
}
