package io.github.danielyatacoblas.fortin.feature.transactions

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.danielyatacoblas.fortin.core.designsystem.component.CategoryTile
import io.github.danielyatacoblas.fortin.core.designsystem.component.FortinPrimaryButton
import io.github.danielyatacoblas.fortin.core.designsystem.component.OnDeviceBadge
import io.github.danielyatacoblas.fortin.core.designsystem.theme.FortinRadius
import io.github.danielyatacoblas.fortin.core.designsystem.theme.FortinTheme
import io.github.danielyatacoblas.fortin.core.model.AiEngine
import io.github.danielyatacoblas.fortin.core.model.SystemCategories

@Composable
fun EditTransactionRoute(transactionId: Long?, fromWidget: Boolean, onDone: () -> Unit) {
    val viewModel = hiltViewModel<EditTransactionViewModel, EditTransactionViewModel.Factory>(
        key = "edit-$transactionId-$fromWidget",
        creationCallback = { it.create(transactionId, fromWidget) },
    )
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel) { viewModel.effect.collect { if (it == EditEffect.Saved) onDone() } }
    EditTransactionScreen(state, viewModel::onIntent)
}

@Composable
fun EditTransactionScreen(state: EditUiState, onIntent: (EditIntent) -> Unit) {
    val colors = FortinTheme.colors
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = colors.card,
        unfocusedContainerColor = colors.card,
        unfocusedBorderColor = colors.card,
        focusedBorderColor = colors.ink,
    )
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(if (state.isNew) "Nuevo gasto" else "Editar gasto", style = MaterialTheme.typography.headlineMedium)
        AnimatedContent(
            targetState = state.amountText.ifEmpty { "0" },
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "amount",
        ) { text ->
            Text(
                "S/ $text",
                style = MaterialTheme.typography.displayLarge,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
            )
        }
        OutlinedTextField(
            value = state.merchant,
            onValueChange = { onIntent(EditIntent.MerchantChanged(it)) },
            label = { Text("Comercio") },
            singleLine = true,
            shape = RoundedCornerShape(FortinRadius.button),
            colors = fieldColors,
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = state.note,
            onValueChange = { onIntent(EditIntent.NoteChanged(it)) },
            label = { Text("Nota (opcional)") },
            singleLine = true,
            shape = RoundedCornerShape(FortinRadius.button),
            colors = fieldColors,
            modifier = Modifier.fillMaxWidth(),
        )
        SuggestionLine(state)
        CategoryChips(
            selected = state.categoryId,
            onSelect = { it?.let { id -> onIntent(EditIntent.PickCategory(id)) } },
            allowNone = false,
        )
        NumericKeypad(onKey = { onIntent(EditIntent.Key(it)) }, onBackspace = { onIntent(EditIntent.Backspace) })
        state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        FortinPrimaryButton(text = "Guardar gasto", onClick = { onIntent(EditIntent.Save) }, enabled = state.canSave)
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun SuggestionLine(state: EditUiState) {
    val suggestion = state.suggestion
    val colors = FortinTheme.colors
    AnimatedVisibility(visible = state.suggesting || suggestion != null, enter = fadeIn() + slideInVertically()) {
        Row(
            Modifier.fillMaxWidth().background(colors.card, RoundedCornerShape(FortinRadius.card)).padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (state.suggesting || suggestion == null) {
                CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                Text("  Categorizando en el teléfono…", style = MaterialTheme.typography.bodyMedium)
            } else {
                CategoryTile(suggestion.categoryId, size = 36.dp)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    val engine = if (suggestion.engine == AiEngine.NANO) "Gemini Nano" else "Reglas"
                    Text(
                        "$engine sugiere ${SystemCategories.byId(suggestion.categoryId).name}",
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Text(
                        "${(suggestion.confidence * 100).toInt()}% · ${suggestion.reason}",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.inkSoft,
                    )
                }
                OnDeviceBadge()
            }
        }
    }
}

@Composable
fun NumericKeypad(onKey: (Char) -> Unit, onBackspace: () -> Unit, modifier: Modifier = Modifier) {
    val rows = listOf("123", "456", "789", ".0<")
    val colors = FortinTheme.colors
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        rows.forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { key ->
                    val label = if (key == '<') "Borrar dígito" else key.toString()
                    Box(
                        Modifier
                            .weight(1f)
                            .height(58.dp)
                            .background(colors.card, RoundedCornerShape(FortinRadius.button))
                            .clickable(role = Role.Button) { if (key == '<') onBackspace() else onKey(key) }
                            .semantics { contentDescription = label },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (key == '<') {
                            Icon(Icons.AutoMirrored.Outlined.Backspace, contentDescription = null)
                        } else {
                            Text(key.toString(), style = MaterialTheme.typography.headlineSmall)
                        }
                    }
                }
            }
        }
    }
}
