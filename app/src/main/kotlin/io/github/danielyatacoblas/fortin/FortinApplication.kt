package io.github.danielyatacoblas.fortin

import android.app.Application
import androidx.lifecycle.ProcessLifecycleOwner
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.HiltAndroidApp
import dagger.hilt.components.SingletonComponent
import io.github.danielyatacoblas.fortin.core.data.di.ApplicationScope
import io.github.danielyatacoblas.fortin.core.designsystem.privacy.AmountPrivacy
import io.github.danielyatacoblas.fortin.core.security.vault.VaultManager
import io.github.danielyatacoblas.fortin.session.AppLockController
import io.github.danielyatacoblas.fortin.session.WidgetBridge
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

@HiltAndroidApp
class FortinApplication : Application() {
    @Inject lateinit var lockController: AppLockController

    @Inject lateinit var widgetBridge: WidgetBridge

    @Inject lateinit var vault: VaultManager

    @Inject @ApplicationScope
    lateinit var scope: CoroutineScope

    override fun onCreate() {
        super.onCreate()
        ProcessLifecycleOwner.get().lifecycle.addObserver(lockController)
        lockController.start()
        widgetBridge.start()
        scope.launch { vault.refresh() }
    }
}

@Module
@InstallIn(SingletonComponent::class)
object AppModule {
    @Provides
    @Singleton
    fun amountPrivacy(): AmountPrivacy = AmountPrivacy()
}
