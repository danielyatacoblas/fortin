package io.github.danielyatacoblas.fortin.navigation

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import io.github.danielyatacoblas.fortin.AppUiState
import io.github.danielyatacoblas.fortin.AppViewModel
import io.github.danielyatacoblas.fortin.Gate
import io.github.danielyatacoblas.fortin.core.designsystem.component.MeshGradientCard
import io.github.danielyatacoblas.fortin.core.designsystem.theme.FortinTheme
import io.github.danielyatacoblas.fortin.feature.hardware.HardwareRoute
import io.github.danielyatacoblas.fortin.feature.insights.InsightsRoute
import io.github.danielyatacoblas.fortin.feature.onboarding.LockRoute
import io.github.danielyatacoblas.fortin.feature.onboarding.OnboardingRoute
import io.github.danielyatacoblas.fortin.feature.settings.DiagnosticsRoute
import io.github.danielyatacoblas.fortin.feature.settings.SettingsRoute
import io.github.danielyatacoblas.fortin.feature.transactions.EditTransactionRoute
import io.github.danielyatacoblas.fortin.feature.transactions.HomeActions
import io.github.danielyatacoblas.fortin.feature.transactions.HomeRoute
import io.github.danielyatacoblas.fortin.feature.transactions.TransactionsRoute
import kotlinx.serialization.Serializable

@Serializable data object HomeKey : NavKey

@Serializable data object TransactionsKey : NavKey

@Serializable data object InsightsKey : NavKey

@Serializable data object HardwareKey : NavKey

@Serializable data object SettingsKey : NavKey

@Serializable data object DiagnosticsKey : NavKey

@Serializable data class EditKey(val transactionId: Long? = null, val fromWidget: Boolean = false) : NavKey

private data class Tab(val key: NavKey, val label: String, val icon: ImageVector)

private val tabs = listOf(
    Tab(HomeKey, "Inicio", Icons.Outlined.Home),
    Tab(TransactionsKey, "Movimientos", Icons.Outlined.ReceiptLong),
    Tab(InsightsKey, "Insights", Icons.Outlined.Insights),
    Tab(HardwareKey, "Seguridad", Icons.Outlined.Shield),
    Tab(SettingsKey, "Ajustes", Icons.Outlined.Settings),
)

@Composable
fun FortinRoot(state: AppUiState, appViewModel: AppViewModel) {
    when (state.gate) {
        Gate.LOADING -> Box(
            Modifier.fillMaxSize().background(FortinTheme.colors.canvas),
            contentAlignment = Alignment.Center,
        ) {
            CircularProgressIndicator()
        }

        Gate.ONBOARDING -> OnboardingRoute(onFinished = appViewModel::finishOnboarding)

        Gate.LOCKED -> LockRoute()

        Gate.MAIN -> MainShell(state, appViewModel)
    }
}

@Composable
private fun MainShell(state: AppUiState, appViewModel: AppViewModel) {
    val backStack = rememberNavBackStack(HomeKey)
    LaunchedEffect(state.pendingQuickAdd) {
        if (state.pendingQuickAdd) {
            backStack.add(EditKey(fromWidget = true))
            appViewModel.consumeQuickAdd()
        }
    }
    val current = backStack.lastOrNull { key -> tabs.any { it.key == key } } ?: HomeKey
    val colors = FortinTheme.colors
    Column(Modifier.fillMaxSize().background(colors.canvas).statusBarsPadding()) {
        TopBar(state.demo, onLock = appViewModel::lockNow)
        Box(Modifier.weight(1f)) {
            NavDisplay(
                backStack = backStack,
                onBack = { if (backStack.size > 1) backStack.removeAt(backStack.lastIndex) },
                entryDecorators = listOf(
                    rememberSaveableStateHolderNavEntryDecorator(),
                    rememberViewModelStoreNavEntryDecorator(),
                ),
                entryProvider = entryProvider {
                    entry<HomeKey> {
                        HomeRoute(
                            HomeActions(
                                onAdd = { backStack.add(EditKey()) },
                                onOpen = { backStack.add(EditKey(transactionId = it)) },
                                onToggleHidden = appViewModel::toggleAmounts,
                                onSeeAll = { backStack.selectTab(TransactionsKey) },
                                onInsights = { backStack.selectTab(InsightsKey) },
                                onSecurity = { backStack.selectTab(HardwareKey) },
                            ),
                        )
                    }
                    entry<TransactionsKey> {
                        TransactionsRoute(onOpen = { backStack.add(EditKey(transactionId = it)) })
                    }
                    entry<InsightsKey> { InsightsRoute() }
                    entry<HardwareKey> { HardwareRoute() }
                    entry<SettingsKey> {
                        SettingsRoute(onOpenDiagnostics = { backStack.add(DiagnosticsKey) }, onWiped = {})
                    }
                    entry<DiagnosticsKey> { DiagnosticsRoute() }
                    entry<EditKey> { key ->
                        EditTransactionRoute(
                            key.transactionId,
                            key.fromWidget,
                            onDone = { backStack.removeAt(backStack.lastIndex) },
                        )
                    }
                },
            )
        }
        BottomBar(current, onSelect = { backStack.selectTab(it) })
    }
}

private fun NavBackStack<NavKey>.selectTab(key: NavKey) {
    clear()
    add(key)
}

@Composable
private fun TopBar(demo: Boolean, onLock: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        MeshGradientCard(Modifier.size(30.dp), radius = 10.dp, animate = false) {}
        Text("  Fortín", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
        if (demo) {
            Text(
                "DEMO",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onTertiaryContainer,
                modifier = Modifier
                    .background(MaterialTheme.colorScheme.tertiaryContainer, RoundedCornerShape(50))
                    .padding(horizontal = 10.dp, vertical = 4.dp),
            )
            TextButton(onClick = onLock) { Text("Salir") }
        } else {
            IconButton(onClick = onLock) { Icon(Icons.Outlined.Lock, contentDescription = "Bloquear ahora") }
        }
    }
}

/** Floating white bar; the selected tab becomes a black pill with its label. */
@Composable
private fun BottomBar(current: NavKey, onSelect: (NavKey) -> Unit) {
    val colors = FortinTheme.colors
    Row(
        Modifier
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .fillMaxWidth()
            .background(colors.card, RoundedCornerShape(28.dp))
            .padding(6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        tabs.forEach { tab ->
            val selected = current == tab.key
            val background by animateColorAsState(
                if (selected) colors.primaryButton else Color.Transparent,
                label = "tab",
            )
            val content by animateColorAsState(
                if (selected) colors.onPrimaryButton else colors.inkSoft,
                label = "tabContent",
            )
            Row(
                Modifier
                    .background(background, RoundedCornerShape(22.dp))
                    .clickable(role = Role.Tab) { onSelect(tab.key) }
                    .semantics {
                        this.selected = selected
                        contentDescription = tab.label
                    }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(tab.icon, contentDescription = null, tint = content)
                if (selected) {
                    Spacer(Modifier.size(6.dp))
                    Text(tab.label, style = MaterialTheme.typography.labelLarge, color = content)
                }
            }
        }
    }
}
