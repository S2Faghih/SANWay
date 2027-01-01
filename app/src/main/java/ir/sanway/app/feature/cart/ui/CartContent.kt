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
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(Spacing.lg), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                Text(stringResource(R.string.food_total, money(state.cart.total)), style = MaterialTheme.typography.titleLarge)
                Text(stringResource(R.string.food_delivery_note), style = MaterialTheme.typography.bodySmall)
            }
        }
        Spacer(Modifier.height(Spacing.sm))
    }
}

@Composable
private fun CartRow(line: CartLine, enabled: Boolean, dispatch: (FoodEvent) -> Unit) {
    ElevatedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(Spacing.lg), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            Text(line.food.name, style = MaterialTheme.typography.titleMedium)
            Text(line.restaurantName)
            Text(stringResource(R.string.food_line_price, money(line.food.price), money(line.subtotal)))
            Status(line.food.isAvailable && line.restaurantActive)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                OutlinedButton(enabled = enabled, onClick = { dispatch(FoodEvent.Quantity(line.food.id, line.quantity - 1)) }) { Text(stringResource(R.string.food_minus)) }
                Text(NumberFormat.getIntegerInstance(LocalConfiguration.current.locales[0]).format(line.quantity), style = MaterialTheme.typography.titleMedium)
                OutlinedButton(enabled = enabled && line.canIncrease, onClick = { dispatch(FoodEvent.Quantity(line.food.id, line.quantity + 1)) }) { Text(stringResource(R.string.food_plus)) }
                TextButton(enabled = enabled, onClick = { dispatch(FoodEvent.Quantity(line.food.id, 0)) }) { Text(stringResource(R.string.food_remove)) }
            }
        }
    }
}
