package io.github.danielyatacoblas.fortin.core.ai.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import io.github.danielyatacoblas.fortin.core.ai.AiService
import io.github.danielyatacoblas.fortin.core.ai.OnDeviceModel
import io.github.danielyatacoblas.fortin.core.ai.nano.MlKitPromptModel
import io.github.danielyatacoblas.fortin.core.data.repository.AiRunRepository
import io.github.danielyatacoblas.fortin.core.data.repository.MerchantRuleRepository
import io.github.danielyatacoblas.fortin.core.model.TimeSource
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AiModule {
    @Provides
    @Singleton
    fun onDeviceModel(): OnDeviceModel = MlKitPromptModel()

    @Provides
    @Singleton
    fun aiService(model: OnDeviceModel, rules: MerchantRuleRepository, runs: AiRunRepository, time: TimeSource) =
        AiService(model, rules, runs, time)
}
