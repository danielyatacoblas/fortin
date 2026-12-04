package io.github.danielyatacoblas.fortin.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import io.github.danielyatacoblas.fortin.core.designsystem.theme.FortinRadius
import io.github.danielyatacoblas.fortin.core.designsystem.theme.FortinTheme

/** The one black call to action per screen. */
@Composable
fun FortinPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    icon: ImageVector? = null,
) {
    val colors = FortinTheme.colors
    Button(
        onClick = onClick,
        enabled = enabled && !loading,
        shape = RoundedCornerShape(FortinRadius.button),
        colors = ButtonDefaults.buttonColors(
            containerColor = colors.primaryButton,
            contentColor = colors.onPrimaryButton,
            disabledContainerColor = colors.primaryButton.copy(alpha = 0.25f),
            disabledContentColor = colors.onPrimaryButton.copy(alpha = 0.7f),
        ),
        modifier = modifier.fillMaxWidth().height(58.dp),
    ) {
        if (loading) {
            CircularProgressIndicator(Modifier.size(20.dp), color = colors.onPrimaryButton, strokeWidth = 2.dp)
        } else {
            if (icon != null) {
                Icon(icon, contentDescription = null)
                Spacer(Modifier.width(10.dp))
            }
            Text(text, style = MaterialTheme.typography.titleMedium)
        }
    }
}

@Composable
fun FortinSecondaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(FortinRadius.button),
        modifier = modifier.fillMaxWidth().height(54.dp),
    ) {
        Text(text, style = MaterialTheme.typography.titleSmall, color = FortinTheme.colors.ink)
    }
}

/** Round-cornered icon tile with a label under it (home quick actions). */
@Composable
fun QuickAction(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    dark: Boolean = false,
) {
    val colors = FortinTheme.colors
    Column(
        modifier.clickable(role = Role.Button, onClickLabel = label, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            Modifier.size(
                58.dp,
            ).background(if (dark) colors.primaryButton else colors.card, RoundedCornerShape(FortinRadius.button)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = if (dark) colors.onPrimaryButton else colors.ink)
        }
        Text(label, style = MaterialTheme.typography.labelMedium, color = colors.ink)
    }
}

/** Segmented toggle used for filters (pill row). */
@Composable
fun FilterPillRow(options: List<String>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val colors = FortinTheme.colors
    Row(
        modifier.fillMaxWidth().background(colors.card, RoundedCornerShape(50)).padding(4.dp).selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        options.forEachIndexed { index, label ->
            val active = index == selected
            Box(
                Modifier
                    .weight(1f)
                    .background(if (active) colors.primaryButton else Color.Transparent, RoundedCornerShape(50))
                    .selectable(selected = active, role = Role.Tab) { onSelect(index) }
                    .heightIn(min = MIN_TOUCH)
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (active) colors.onPrimaryButton else colors.inkSoft,
                    maxLines = 1,
                )
            }
        }
    }
}

/** Material minimum touch target. */
private val MIN_TOUCH = 48.dp
