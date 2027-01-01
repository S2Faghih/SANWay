package ir.sanway.app.feature.search.ui
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.paging.LoadState
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemKey
import ir.sanway.app.R
import ir.sanway.app.core.design.Spacing
import ir.sanway.app.feature.restaurant.domain.*
import ir.sanway.app.feature.restaurant.ui.*
import ir.sanway.app.feature.search.domain.SearchKind

@Composable
internal fun BrowseContent(state: FoodUiState, vm: FoodViewModel, dispatch: (FoodEvent) -> Unit) {
    val focus = LocalFocusManager.current
    OutlinedTextField(value = state.search.query, onValueChange = { dispatch(FoodEvent.Query(it)) },
        label = { Text(stringResource(R.string.food_search)) }, modifier = Modifier.fillMaxWidth().testTag("food-search"), singleLine = true,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { dispatch(FoodEvent.SearchSubmitted); focus.clearFocus() }))
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.sm), verticalAlignment = Alignment.CenterVertically) {
        FilterChip(selected = state.search.kind == SearchKind.RESTAURANT, onClick = { dispatch(FoodEvent.Kind(SearchKind.RESTAURANT)) },
            label = { Text(stringResource(R.string.food_restaurants)) })
        FilterChip(selected = state.search.kind == SearchKind.FOOD, onClick = { dispatch(FoodEvent.Kind(SearchKind.FOOD)) },
            label = { Text(stringResource(R.string.food_dishes)) })
        Spacer(Modifier.weight(1f))
        TextButton(onClick = { dispatch(FoodEvent.OpenHistory) }) { Text(stringResource(R.string.food_history)) }
    }
    key(state.search.generation) {
        val results = remember(state.search) { vm.paging(state.search) }.collectAsLazyPagingItems()
        when (val refresh = results.loadState.refresh) {
            is LoadState.Loading -> Loading()
            is LoadState.Error -> ErrorPanel((refresh.error as? FoodException)?.problem ?: FoodProblem.SERVER_ERROR) { results.retry() }
            is LoadState.NotLoading -> {
                if (results.itemCount == 0) Text(stringResource(R.string.food_no_results))
                else {
                    Row(Modifier.fillMaxWidth().padding(vertical = Spacing.xs), horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(if (state.search.kind == SearchKind.FOOD) R.string.food_dishes else R.string.food_restaurants),
                            style = MaterialTheme.typography.titleLarge)
                        Text(stringResource(R.string.food_loaded_count, results.itemCount),
                            modifier = Modifier.testTag("food-loaded-count"),
                            style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    LazyColumn(modifier = Modifier.testTag("food-search-list"), contentPadding = PaddingValues(bottom = Spacing.xl),
                        verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                        items(results.itemCount, key = results.itemKey { it.id }) { index ->
                            val hit = results[index] ?: return@items
                            ElevatedCard(onClick = { dispatch(FoodEvent.OpenMenu(hit.restaurantId)) },
                                modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large,
                                colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                                val food = hit.food
                                if (food == null) {
                                    RestaurantCover(Modifier.fillMaxWidth().height(FoodSize.restaurantCover), hit.restaurantName)
                                    Column(Modifier.padding(Spacing.lg), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                                        Text(hit.restaurantName, Modifier.testTag("food-result-name"), style = MaterialTheme.typography.titleLarge)
                                        Text(hit.restaurant?.address.orEmpty(), style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        FoodStatusChip(hit.restaurantActive, stringResource(if (hit.restaurantActive)
                                            R.string.food_restaurant_open else R.string.food_restaurant_closed))
                                    }
                                } else {
                                    Row(Modifier.padding(Spacing.md), horizontalArrangement = Arrangement.spacedBy(Spacing.md),
                                        verticalAlignment = Alignment.Top) {
                                        DishPhoto(food, Modifier.size(FoodSize.thumbnail))
                                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                                            Text(food.name, Modifier.testTag("food-result-name"), style = MaterialTheme.typography.titleMedium,
                                                maxLines = 2, overflow = TextOverflow.Ellipsis)
                                            Text(hit.restaurantName, style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                            Text(money(food.price), color = MaterialTheme.colorScheme.primary,
                                                style = MaterialTheme.typography.titleMedium)
                                            FoodStatusChip(food.isAvailable && hit.restaurantActive, stringResource(
                                                if (food.isAvailable && hit.restaurantActive) R.string.food_available else R.string.food_unavailable))
                                        }
                                    }
                                    Button(modifier = Modifier.fillMaxWidth().padding(start = Spacing.md, end = Spacing.md, bottom = Spacing.md),
                                        enabled = food.isAvailable && hit.restaurantActive && state.online && !state.busy,
                                        onClick = { dispatch(FoodEvent.SearchSubmitted); dispatch(FoodEvent.Add(food, hit.restaurantActive)) }) {
                                        Text(stringResource(R.string.food_add_cart))
                                    }
                                }
                            }
                        }
                        when (val append = results.loadState.append) {
                            is LoadState.Loading -> item { Loading() }
                            is LoadState.Error -> item { ErrorPanel((append.error as? FoodException)?.problem ?: FoodProblem.SERVER_ERROR) { results.retry() } }
                            is LoadState.NotLoading -> if (append.endOfPaginationReached) item {
                                Text(stringResource(R.string.food_end_results), Modifier.fillMaxWidth().padding(Spacing.lg),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun HistoryDialog(state: FoodUiState, dispatch: (FoodEvent) -> Unit) {
    AlertDialog(onDismissRequest = { dispatch(FoodEvent.CloseHistory) },
        title = { Text(stringResource(R.string.food_history)) },
        text = {
            Column(Modifier.heightIn(max = Spacing.xxl * 10).verticalScroll(rememberScrollState())) {
                if (state.history.isEmpty()) Text(stringResource(R.string.food_empty_history))
                state.history.forEach { history ->
                    TextButton(modifier = Modifier.fillMaxWidth(), onClick = { dispatch(FoodEvent.SelectHistory(history)) }) {
                        Text(stringResource(R.string.food_history_item, history.query, stringResource(
                            if (history.kind == SearchKind.FOOD) R.string.food_dishes else R.string.food_restaurants)))
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { dispatch(FoodEvent.CloseHistory) }) { Text(stringResource(R.string.food_done)) } },
        dismissButton = { TextButton(enabled = state.history.isNotEmpty(), onClick = { dispatch(FoodEvent.ClearHistory) }) { Text(stringResource(R.string.food_clear)) } })
}
