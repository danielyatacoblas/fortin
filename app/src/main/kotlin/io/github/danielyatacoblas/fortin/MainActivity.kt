package io.github.danielyatacoblas.fortin

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import io.github.danielyatacoblas.fortin.core.designsystem.privacy.LocalAmountsHidden
import io.github.danielyatacoblas.fortin.core.designsystem.theme.FortinTheme
import io.github.danielyatacoblas.fortin.core.model.ThemeMode
import io.github.danielyatacoblas.fortin.core.security.auth.ForegroundActivityHolder
import io.github.danielyatacoblas.fortin.navigation.FortinRoot
import io.github.danielyatacoblas.fortin.session.ShakeSensor
import io.github.danielyatacoblas.fortin.widget.EXTRA_QUICK_ADD
import javax.inject.Inject

/** FragmentActivity because BiometricPrompt attaches a fragment. */
@AndroidEntryPoint
class MainActivity : FragmentActivity() {
    @Inject lateinit var activityHolder: ForegroundActivityHolder

    private val appViewModel: AppViewModel by viewModels()
    private val shakeSensor by lazy { ShakeSensor(this) { appViewModel.toggleAmounts() } }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Amounts never appear in screenshots, screen recordings or the recents thumbnail. Debug builds
        // may opt out with `-e fortin.showcase true` to capture store/README screenshots; release never can.
        val showcase = BuildConfig.DEBUG && intent?.getStringExtra(EXTRA_SHOWCASE) == "true"
        if (!showcase) {
            window.setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) setRecentsScreenshotEnabled(false)
        }
        enableEdgeToEdge()
        handleIntent(intent)
        setContent {
            val state by appViewModel.state.collectAsStateWithLifecycle()
            val dark = when (state.settings.themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            DisposableEffect(dark) {
                val bars = if (dark) {
                    SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
                }
                enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
                onDispose {}
            }
            FortinTheme(darkTheme = dark, dynamicColor = state.settings.dynamicColor) {
                CompositionLocalProvider(LocalAmountsHidden provides state.amountsHidden) {
                    FortinRoot(state, appViewModel)
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    override fun onResume() {
        super.onResume()
        activityHolder.current = this
        if (appViewModel.state.value.settings.shakeToHide) shakeSensor.start()
    }

    override fun onPause() {
        shakeSensor.stop()
        if (activityHolder.current === this) activityHolder.current = null
        super.onPause()
    }

    private fun handleIntent(intent: Intent?) {
        if (intent?.getBooleanExtra(EXTRA_QUICK_ADD, false) == true) {
            intent.removeExtra(EXTRA_QUICK_ADD)
            appViewModel.requestQuickAdd()
        }
    }
}

private const val EXTRA_SHOWCASE = "fortin.showcase"
