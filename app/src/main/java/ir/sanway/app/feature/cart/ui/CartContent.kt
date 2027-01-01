package ir.sanway.app.feature.cart.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import ir.sanway.app.R
import ir.sanway.app.core.design.FoodDesign
import ir.sanway.app.core.design.Spacing
import ir.sanway.app.feature.cart.domain.CartLine
import ir.sanway.app.feature.restaurant.ui.*
import java.text.NumberFormat

@Composable
internal fun CartContent(state: FoodUiState, dispatch: (FoodEvent) -> Unit) {
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        if (state.cartLoading && state.cart.items.isEmpty()) {
            FoodLoadingRows()
        } else {
            if (state.cartLoading) Loading()
            state.cartError?.let { ErrorPanel(it) { dispatch(FoodEvent.Refresh) } }
            if (state.cart.items.isEmpty() && state.cartError == null) {
                Column(Modifier.weight(1f).fillMaxWidth().padding(Spacing.xl),
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    FoodIcon(R.drawable.food_ic_cart, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.height(Spacing.md))
                    Text(stringResource(R.string.food_empty_cart), style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(Spacing.sm))
                    Text(stringResource(R.string.food_empty_description), color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                }
            } else {
                LazyColumn(Modifier.weight(1f).fillMaxWidth()) {
                    items(state.cart.items, key = { it.food.id }) { line ->
                        CartRow(line, state.online && state.cartError == null && !state.busy && !state.cartLoading, dispatch)
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                    item {
                        TextButton(onClick = { dispatch(FoodEvent.Browse) }, modifier = Modifier.fillMaxWidth()) {
                            FoodIcon(R.drawable.food_ic_back)
                            Spacer(Modifier.width(Spacing.sm))
                            Text(stringResource(R.string.food_continue))
                        }
                    }
                }
            }
            if (state.cart.items.isEmpty() && state.cartError == null) {
                Button(onClick = { dispatch(FoodEvent.Browse) }, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.food_continue))
                }
            }
            Surface(Modifier.fillMaxWidth().padding(bottom = Spacing.sm), shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.primaryContainer) {
                Column(Modifier.padding(Spacing.lg), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(R.string.food_subtotal), style = MaterialTheme.typography.titleMedium)
                        Text(money(state.cart.total), style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface)
                    }
                    Text(stringResource(R.string.food_delivery_note), style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun CartRow(line: CartLine, enabled: Boolean, dispatch: (FoodEvent) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = Spacing.md), horizontalArrangement = Arrangement.spacedBy(Spacing.md),
        verticalAlignment = Alignment.Top) {
        DishPhoto(line.food, Modifier.size(FoodDesign.venuePhoto))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            Text(demoLocalized(line.restaurantName, line.food.restaurantId), style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(displayFoodName(line.food), style = MaterialTheme.typography.titleMedium,
                maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(if (line.quantity == 1) money(line.food.price) else stringResource(R.string.food_unit_price, money(line.food.price)),
                style = MaterialTheme.typography.bodyMedium)
            if (!line.food.isAvailable || !line.restaurantActive) FoodStatus(false, R.string.food_unavailable)
            if (line.quantity > 1) Text(stringResource(R.string.food_total, money(line.subtotal)),
                style = MaterialTheme.typography.labelLarge)
            Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = CircleShape) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { dispatch(FoodEvent.Quantity(line.food.id, line.quantity - 1)) },
                        enabled = enabled, modifier = Modifier.size(FoodDesign.touch),
                        colors = IconButtonDefaults.iconButtonColors(contentColor = MaterialTheme.colorScheme.primary)) {
                        FoodIcon(R.drawable.food_ic_minus, stringResource(R.string.food_decrease))
                    }
                    Text(NumberFormat.getIntegerInstance(LocalConfiguration.current.locales[0]).format(line.quantity),
                        style = MaterialTheme.typography.titleMedium)
                    IconButton(onClick = { dispatch(FoodEvent.Quantity(line.food.id, line.quantity + 1)) },
                        enabled = enabled && line.canIncrease, modifier = Modifier.size(FoodDesign.touch),
                        colors = IconButtonDefaults.iconButtonColors(contentColor = MaterialTheme.colorScheme.primary)) {
                        FoodIcon(R.drawable.food_ic_plus, stringResource(R.string.food_increase))
                    }
                }
            }
        }
        FoodIconAction(R.drawable.food_ic_trash, R.string.food_remove, enabled = enabled) {
            dispatch(FoodEvent.Quantity(line.food.id, 0))
        }
    }
}
