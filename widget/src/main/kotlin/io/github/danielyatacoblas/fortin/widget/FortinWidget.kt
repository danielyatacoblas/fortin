package io.github.danielyatacoblas.fortin.widget

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.Button
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Column
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** What the widget may show. Null = vault locked: nothing about money is rendered. */
data class WidgetSnapshot(val monthLabel: String, val totalText: String)

/**
 * In-memory only. Amounts are never written to disk for the widget: after the process dies or
 * the vault locks, the widget shows "Bloqueado".
 */
object WidgetSnapshotStore {
    private val state = MutableStateFlow<WidgetSnapshot?>(null)
    val current: StateFlow<WidgetSnapshot?> = state.asStateFlow()

    fun update(snapshot: WidgetSnapshot?) {
        state.value = snapshot
    }
}

const val EXTRA_QUICK_ADD = "io.github.danielyatacoblas.fortin.QUICK_ADD"

class FortinWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val launch = context.packageManager.getLaunchIntentForPackage(context.packageName)
            ?.putExtra(EXTRA_QUICK_ADD, true)
            ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        provideContent {
            val snapshot by WidgetSnapshotStore.current.collectAsState()
            GlanceTheme { WidgetContent(snapshot, launch) }
        }
    }
}

@Composable
private fun WidgetContent(snapshot: WidgetSnapshot?, launch: Intent?) {
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(GlanceTheme.colors.widgetBackground)
            .cornerRadius(16.dp)
            .padding(12.dp),
    ) {
        Text("Fortín", style = TextStyle(fontWeight = FontWeight.Bold, color = GlanceTheme.colors.onSurface))
        if (snapshot == null) {
            Text("🔒 Bloqueado", style = TextStyle(fontSize = 18.sp, color = GlanceTheme.colors.onSurface))
        } else {
            Text(snapshot.monthLabel, style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant))
            Text(
                snapshot.totalText,
                style = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.Bold, color = GlanceTheme.colors.onSurface),
            )
        }
        Spacer(GlanceModifier.height(8.dp))
        if (launch != null) Button(text = "+ Gasto", onClick = actionStartActivity(launch))
    }
}

class FortinWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = FortinWidget()
}
