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
                else LazyColumn(contentPadding = PaddingValues(bottom = Spacing.xl), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    items(results.itemCount, key = results.itemKey { it.id }) { index ->
                        val hit = results[index] ?: return@items
                        ElevatedCard(onClick = { dispatch(FoodEvent.OpenMenu(hit.restaurantId)) }, modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(Spacing.lg), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                                Text(hit.food?.name ?: hit.restaurantName, style = MaterialTheme.typography.titleMedium)
                                Text(hit.food?.let { hit.restaurantName } ?: hit.restaurant?.address.orEmpty(), style = MaterialTheme.typography.bodyMedium)
                                hit.food?.let { food ->
                                    Text(money(food.price), style = MaterialTheme.typography.titleSmall)
                                    Status(food.isAvailable && hit.restaurantActive)
                                    Button(enabled = food.isAvailable && hit.restaurantActive && state.online && !state.busy,
                                        onClick = { dispatch(FoodEvent.SearchSubmitted); dispatch(FoodEvent.Add(food, hit.restaurantActive)) }) {
                                        Text(stringResource(R.string.food_add_cart))
                                    }
                                } ?: Status(hit.restaurantActive)
                            }
                        }
                    }
                    when (val append = results.loadState.append) {
                        is LoadState.Loading -> item { Loading() }
                        is LoadState.Error -> item { ErrorPanel((append.error as? FoodException)?.problem ?: FoodProblem.SERVER_ERROR) { results.retry() } }
                        else -> Unit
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
