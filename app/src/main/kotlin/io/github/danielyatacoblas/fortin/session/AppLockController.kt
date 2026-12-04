package io.github.danielyatacoblas.fortin.session

import android.os.SystemClock
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import io.github.danielyatacoblas.fortin.core.data.di.ApplicationScope
import io.github.danielyatacoblas.fortin.core.data.repository.AppSettings
import io.github.danielyatacoblas.fortin.core.data.repository.SettingsRepository
import io.github.danielyatacoblas.fortin.core.security.auth.ForegroundActivityHolder
import io.github.danielyatacoblas.fortin.core.security.vault.VaultManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/** Observes the whole process (ProcessLifecycleOwner) and applies [LockPolicy]. */
@Singleton
class AppLockController @Inject constructor(
    private val vault: VaultManager,
    private val settings: SettingsRepository,
    private val activityHolder: ForegroundActivityHolder,
    @ApplicationScope private val scope: CoroutineScope,
) : DefaultLifecycleObserver {
    private val policy = LockPolicy()

    @Volatile
    private var timeoutSeconds = AppSettings.DEFAULT_LOCK_TIMEOUT_SECONDS

    fun start() {
        scope.launch { settings.settings.collect { timeoutSeconds = it.lockTimeoutSeconds } }
    }

    override fun onStop(owner: LifecycleOwner) {
        if (policy.onBackground(SystemClock.elapsedRealtime(), timeoutSeconds, activityHolder.externalUiInProgress)) {
            vault.lock()
        }
    }

    override fun onStart(owner: LifecycleOwner) {
        if (policy.onForeground(SystemClock.elapsedRealtime(), timeoutSeconds)) vault.lock()
    }
}
