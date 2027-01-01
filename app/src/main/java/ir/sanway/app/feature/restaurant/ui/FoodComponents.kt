package ir.sanway.app.feature.restaurant.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.text.style.TextOverflow
import ir.sanway.app.R
import ir.sanway.app.core.design.FoodDesign
import ir.sanway.app.core.design.Spacing
import ir.sanway.app.feature.restaurant.domain.Food

/** Non-visual count for pagination tests; it is not shown as a production label. */
val FoodLoadedCountKey = SemanticsPropertyKey<Int>("FoodLoadedCount")

@Composable
internal fun FoodIcon(icon: Int, description: String? = null, modifier: Modifier = Modifier, tint: Color = LocalContentColor.current) {
    Icon(painterResource(icon), description, modifier.size(FoodDesign.icon), tint = tint)
}

@Composable
internal fun FoodIconAction(icon: Int, label: Int, modifier: Modifier = Modifier, enabled: Boolean = true, onClick: () -> Unit) {
    IconButton(onClick = onClick, enabled = enabled, modifier = modifier.size(FoodDesign.touch)) {
        FoodIcon(icon, stringResource(label))
    }
}

@Composable
internal fun FoodStatus(active: Boolean, label: Int, modifier: Modifier = Modifier) {
    val dark = MaterialTheme.colorScheme.background.luminance() < .5f
    val color = if (active) {
        if (dark) FoodDesign.darkGreen else FoodDesign.lightGreen
    } else MaterialTheme.colorScheme.onSurfaceVariant
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(Spacing.xs), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(FoodDesign.statusDot).clip(CircleShape).background(color))
        Text(stringResource(label), color = color, style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
internal fun FoodAddress(address: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.xs), verticalAlignment = Alignment.CenterVertically) {
        Icon(painterResource(R.drawable.food_ic_pin), null, Modifier.size(FoodDesign.smallIcon),
            tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(address, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
internal fun FoodAddAction(enabled: Boolean, onClick: () -> Unit) {
    FilledIconButton(onClick = onClick, enabled = enabled, modifier = Modifier.size(FoodDesign.touch),
        colors = IconButtonDefaults.filledIconButtonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary
        )) { FoodIcon(R.drawable.food_ic_plus, stringResource(R.string.food_add_cart)) }
}

@Composable
internal fun FoodLoadingRows() {
    Column(Modifier.fillMaxWidth().padding(vertical = Spacing.md), verticalArrangement = Arrangement.spacedBy(Spacing.lg)) {
        LinearProgressIndicator(Modifier.fillMaxWidth())
        Text(stringResource(R.string.food_loading), style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        repeat(FoodDesign.skeletonCount) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
                Box(Modifier.size(FoodDesign.venuePhoto).clip(MaterialTheme.shapes.medium)
                    .background(MaterialTheme.colorScheme.surfaceVariant))
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    Box(Modifier.width(FoodDesign.skeletonLong).height(FoodDesign.skeletonLine)
                        .clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant))
                    Box(Modifier.width(FoodDesign.skeletonShort).height(FoodDesign.skeletonLine)
                        .clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant))
                }
            }
        }
    }
}

/** Only seeded bilingual records use the separator. Keep user-owned data verbatim. */
@Composable
internal fun demoLocalized(value: String, id: String): String {
    if (!id.startsWith("30000000-0000-4000-8000-") && !id.startsWith("40000000-0000-4000-8000-")) return value
    val parts = value.split(" | ", limit = 2)
    if (parts.size != 2) return value
    val fa = LocalConfiguration.current.locales[0].language == "fa"
    // Preserve the branch suffix in both languages for older demo databases.
    val suffix = Regex(" (\\d+)$").find(parts[1])?.value.orEmpty()
    return if (fa) parts[1] else parts[0] + suffix
}
@Composable internal fun displayFoodName(food: Food): String = demoLocalized(food.name, food.id)
@Composable internal fun displayFoodDescription(food: Food) = demoLocalized(food.description, food.id)
