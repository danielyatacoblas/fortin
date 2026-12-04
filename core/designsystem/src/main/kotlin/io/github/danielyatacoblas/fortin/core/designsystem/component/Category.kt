package io.github.danielyatacoblas.fortin.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.DirectionsBus
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LocalHospital
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.danielyatacoblas.fortin.core.designsystem.theme.FortinRadius
import io.github.danielyatacoblas.fortin.core.designsystem.theme.FortinTheme
import io.github.danielyatacoblas.fortin.core.model.SystemCategories

fun categoryIcon(categoryId: String): ImageVector = when (categoryId) {
    SystemCategories.FOOD -> Icons.Outlined.Restaurant
    SystemCategories.GROCERIES -> Icons.Outlined.ShoppingCart
    SystemCategories.TRANSPORT -> Icons.Outlined.DirectionsBus
    SystemCategories.UTILITIES -> Icons.Outlined.Home
    SystemCategories.HEALTH -> Icons.Outlined.LocalHospital
    SystemCategories.ENTERTAINMENT -> Icons.Outlined.Movie
    SystemCategories.SHOPPING -> Icons.Outlined.ShoppingBag
    SystemCategories.EDUCATION -> Icons.Outlined.School
    else -> Icons.Outlined.Category
}

/** Pastel tile background + saturated icon color per category. */
data class CategoryTint(val tile: Color, val icon: Color)

private val lightTints = mapOf(
    SystemCategories.FOOD to CategoryTint(Color(0xFFFFE8DC), Color(0xFFE2612B)),
    SystemCategories.GROCERIES to CategoryTint(Color(0xFFDDF7EC), Color(0xFF16955F)),
    SystemCategories.TRANSPORT to CategoryTint(Color(0xFFE1ECFF), Color(0xFF2F6FE4)),
    SystemCategories.UTILITIES to CategoryTint(Color(0xFFFFF1D6), Color(0xFFB7791F)),
    SystemCategories.HEALTH to CategoryTint(Color(0xFFFFE3EE), Color(0xFFD63B79)),
    SystemCategories.ENTERTAINMENT to CategoryTint(Color(0xFFEDE6FF), Color(0xFF6C47F5)),
    SystemCategories.SHOPPING to CategoryTint(Color(0xFFDDF5F7), Color(0xFF168A99)),
    SystemCategories.EDUCATION to CategoryTint(Color(0xFFE6E9FF), Color(0xFF4453D6)),
)
private val fallbackTint = CategoryTint(Color(0xFFECEEF5), Color(0xFF5B5F73))

@Composable
fun categoryTint(categoryId: String): CategoryTint {
    val tint = lightTints[categoryId] ?: fallbackTint
    return if (FortinTheme.colors.isDark) CategoryTint(tint.icon.copy(alpha = 0.22f), tint.icon) else tint
}

/** Rounded pastel tile with the category icon. */
@Composable
fun CategoryTile(categoryId: String, modifier: Modifier = Modifier, size: Dp = 44.dp) {
    val tint = categoryTint(categoryId)
    Box(
        modifier.size(size).background(tint.tile, RoundedCornerShape(FortinRadius.tile)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(categoryIcon(categoryId), contentDescription = SystemCategories.byId(categoryId).name, tint = tint.icon)
    }
}

/** Kept for older call sites. */
@Composable
fun CategoryAvatar(categoryId: String, modifier: Modifier = Modifier) = CategoryTile(categoryId, modifier)
