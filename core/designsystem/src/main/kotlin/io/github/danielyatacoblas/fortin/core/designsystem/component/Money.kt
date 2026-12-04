package io.github.danielyatacoblas.fortin.core.designsystem.component

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import io.github.danielyatacoblas.fortin.core.designsystem.privacy.LocalAmountsHidden
import io.github.danielyatacoblas.fortin.core.model.Money

const val HIDDEN_AMOUNT = "S/ •••••"

/** Money that respects "shake to hide". TalkBack hears "monto oculto" instead of the dots. */
@Composable
fun MoneyText(
    money: Money,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.bodyLarge,
    color: Color = Color.Unspecified,
    prefix: String = "",
) {
    val hidden = LocalAmountsHidden.current
    Text(
        text = if (hidden) HIDDEN_AMOUNT else prefix + money.format(),
        modifier = if (hidden) modifier.semantics { contentDescription = "monto oculto" } else modifier,
        style = style,
        color = color,
        maxLines = 1,
    )
}
