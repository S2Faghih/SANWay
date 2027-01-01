package ir.sanway.app.feature.cart.ui
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import ir.sanway.app.R
import ir.sanway.app.core.design.Spacing
import ir.sanway.app.feature.cart.domain.CartLine
import ir.sanway.app.feature.restaurant.ui.*
import java.text.NumberFormat

@Composable
internal fun CartContent(state: FoodUiState, dispatch: (FoodEvent) -> Unit) {
    if (state.cartLoading) Loading()
    state.cartError?.let { ErrorPanel(it) { dispatch(FoodEvent.Refresh) } }
    if (state.cart.items.isEmpty() && !state.cartLoading && state.cartError == null) Text(stringResource(R.string.food_empty_cart))
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            items(state.cart.items, key = { it.food.id }) { line ->
                CartRow(line, state.online && state.cartError == null && !state.busy && !state.cartLoading, dispatch)
            }
        }
        Card(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.extraLarge,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
            Column(Modifier.padding(Spacing.lg), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.food_cart_items, state.cart.items.sumOf { it.quantity }),
                        style = MaterialTheme.typography.labelLarge)
                    Text(stringResource(R.string.food_total, money(state.cart.total)), style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer)
                }
                Text(stringResource(R.string.food_delivery_note), style = MaterialTheme.typography.bodySmall)
            }
        }
        Spacer(Modifier.height(Spacing.sm))
    }
}

@Composable
private fun CartRow(line: CartLine, enabled: Boolean, dispatch: (FoodEvent) -> Unit) {
    ElevatedCard(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large,
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(Modifier.padding(Spacing.md), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.md), verticalAlignment = Alignment.Top) {
                DishPhoto(line.food, Modifier.size(FoodSize.thumbnail))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                    Text(line.food.name, style = MaterialTheme.typography.titleMedium)
                    Text(line.restaurantName, style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(money(line.subtotal), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                    val available = line.food.isAvailable && line.restaurantActive
                    FoodStatusChip(available, stringResource(if (available) R.string.food_available else R.string.food_unavailable))
                }
            }
            Text(stringResource(R.string.food_line_price, money(line.food.price), money(line.subtotal)), style = MaterialTheme.typography.bodySmall)
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                FilledTonalButton(enabled = enabled, contentPadding = PaddingValues(horizontal = Spacing.lg),
                    onClick = { dispatch(FoodEvent.Quantity(line.food.id, line.quantity - 1)) }) { Text(stringResource(R.string.food_minus)) }
                Text(NumberFormat.getIntegerInstance(LocalConfiguration.current.locales[0]).format(line.quantity), style = MaterialTheme.typography.titleMedium)
                FilledTonalButton(enabled = enabled && line.canIncrease, contentPadding = PaddingValues(horizontal = Spacing.lg),
                    onClick = { dispatch(FoodEvent.Quantity(line.food.id, line.quantity + 1)) }) { Text(stringResource(R.string.food_plus)) }
                Spacer(Modifier.weight(1f))
                TextButton(enabled = enabled, colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    onClick = { dispatch(FoodEvent.Quantity(line.food.id, 0)) }) { Text(stringResource(R.string.food_remove)) }
            }
        }
    }
}
