package io.github.danielyatacoblas.fortin.session

import android.content.Context
import androidx.glance.appwidget.updateAll
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.danielyatacoblas.fortin.core.data.di.ApplicationScope
import io.github.danielyatacoblas.fortin.core.data.repository.TransactionRepository
import io.github.danielyatacoblas.fortin.core.designsystem.Formatters
import io.github.danielyatacoblas.fortin.core.designsystem.component.HIDDEN_AMOUNT
import io.github.danielyatacoblas.fortin.core.designsystem.privacy.AmountPrivacy
import io.github.danielyatacoblas.fortin.core.model.TimeSource
import io.github.danielyatacoblas.fortin.core.model.sum
import io.github.danielyatacoblas.fortin.core.security.vault.VaultManager
import io.github.danielyatacoblas.fortin.core.security.vault.VaultState
import io.github.danielyatacoblas.fortin.widget.FortinWidget
import io.github.danielyatacoblas.fortin.widget.WidgetSnapshot
import io.github.danielyatacoblas.fortin.widget.WidgetSnapshotStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import java.time.YearMonth
import javax.inject.Inject
import javax.inject.Singleton

/** Pushes the month total to the widget only while the vault is open; clears it on lock. */
@Singleton
class WidgetBridge @Inject constructor(
    @ApplicationContext private val context: Context,
    private val vault: VaultManager,
    private val transactions: TransactionRepository,
    private val privacy: AmountPrivacy,
    private val time: TimeSource,
    @ApplicationScope private val scope: CoroutineScope,
) {
    @OptIn(ExperimentalCoroutinesApi::class)
    fun start() {
        scope.launch {
            vault.state.flatMapLatest { state ->
                if (state != VaultState.UNLOCKED) {
                    flowOf(null)
                } else {
                    val month = YearMonth.from(time.now().atZone(time.zone))
                    combine(transactions.observeMonth(month), privacy.isHidden) { txs, hidden ->
                        WidgetSnapshot(
                            monthLabel = Formatters.month(month),
                            totalText = if (hidden) HIDDEN_AMOUNT else txs.map { it.amount }.sum().format(),
                        )
                    }
                }
            }.distinctUntilChanged().collect { snapshot ->
                WidgetSnapshotStore.update(snapshot)
                runCatching { FortinWidget().updateAll(context) }
            }
        }
    }
}
