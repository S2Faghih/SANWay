package ir.sanway.app.feature.search.ui
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.graphics.luminance
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import ir.sanway.app.core.design.FoodDesign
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
    TextField(
        value = state.search.query, onValueChange = { dispatch(FoodEvent.Query(it)) },
        placeholder = { Text(stringResource(R.string.food_search), style = MaterialTheme.typography.bodyMedium) },
        modifier = Modifier.fillMaxWidth().heightIn(min = FoodDesign.searchMinHeight).testTag("food-search"), singleLine = true,
        leadingIcon = { FoodIcon(R.drawable.food_ic_search, tint = MaterialTheme.colorScheme.onSurfaceVariant) },
        trailingIcon = {
            if (state.search.query.isNotEmpty())
                FoodIconAction(R.drawable.food_ic_close, R.string.food_clear_search) { dispatch(FoodEvent.Query("")) }
        },
        shape = CircleShape,
        colors = TextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.primaryContainer,
            unfocusedContainerColor = MaterialTheme.colorScheme.primaryContainer,
            focusedIndicatorColor = androidx.compose.ui.graphics.Color.Transparent,
            unfocusedIndicatorColor = androidx.compose.ui.graphics.Color.Transparent
        ),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { dispatch(FoodEvent.SearchSubmitted); focus.clearFocus() })
    )
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.sm), verticalAlignment = Alignment.CenterVertically) {
        Surface(modifier = Modifier.weight(1f), shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceVariant) {
            Row(Modifier.selectableGroup().padding(Spacing.xs), horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                SearchSegment(Modifier.weight(1f), state.search.kind == SearchKind.RESTAURANT,
                    R.string.food_restaurants) { dispatch(FoodEvent.Kind(SearchKind.RESTAURANT)) }
                SearchSegment(Modifier.weight(1f), state.search.kind == SearchKind.FOOD,
                    R.string.food_dishes) { dispatch(FoodEvent.Kind(SearchKind.FOOD)) }
            }
        }
        FilledTonalIconButton(onClick = { focus.clearFocus(); dispatch(FoodEvent.OpenHistory) },
            modifier = Modifier.size(FoodDesign.touch)) {
            FoodIcon(R.drawable.food_ic_history, stringResource(R.string.food_history))
        }
    }
    key(state.search.generation) {
        val results = remember(state.search) { vm.paging(state.search) }.collectAsLazyPagingItems()
        when (val refresh = results.loadState.refresh) {
            is LoadState.Loading -> FoodLoadingRows()
            is LoadState.Error -> ErrorPanel((refresh.error as? FoodException)?.problem ?: FoodProblem.SERVER_ERROR) { results.retry() }
            is LoadState.NotLoading -> {
                if (results.itemCount == 0) {
                    Column(Modifier.fillMaxWidth().padding(Spacing.xl), horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                        FoodIcon(R.drawable.food_ic_search, tint = MaterialTheme.colorScheme.primary)
                        Text(stringResource(R.string.food_no_results), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                } else {
                    Text(stringResource(if (state.search.kind == SearchKind.FOOD) R.string.food_dishes else R.string.food_restaurants),
                        modifier = Modifier.fillMaxWidth().padding(vertical = Spacing.xs).testTag("food-loaded-count")
                            .semantics { this[FoodLoadedCountKey] = results.itemCount },
                        style = MaterialTheme.typography.titleLarge)
                    LazyColumn(modifier = Modifier.fillMaxWidth().testTag("food-search-list"),
                        contentPadding = PaddingValues(bottom = Spacing.lg)) {
                        items(results.itemCount, key = results.itemKey { it.id }) { index ->
                            val hit = results[index] ?: return@items
                            val food = hit.food
                            Row(Modifier.fillMaxWidth().clickable(enabled = !state.busy) { focus.clearFocus(); dispatch(FoodEvent.OpenMenu(hit.restaurantId)) }
                                .padding(vertical = Spacing.md),
                                horizontalArrangement = Arrangement.spacedBy(Spacing.md), verticalAlignment = Alignment.CenterVertically) {
                                if (food == null) {
                                    RestaurantCover(Modifier.size(FoodDesign.venuePhoto), hit.restaurantName)
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                                        Text(demoLocalized(hit.restaurantName, hit.restaurantId), Modifier.testTag("food-result-name"),
                                            style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                        FoodAddress(demoLocalized(hit.restaurant?.address.orEmpty(), hit.restaurantId))
                                        FoodStatus(hit.restaurantActive, if (hit.restaurantActive) R.string.food_open else R.string.food_closed)
                                    }
                                    FoodIcon(R.drawable.food_ic_next, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                } else {
                                    val available = food.isAvailable && hit.restaurantActive
                                    DishPhoto(food, Modifier.size(FoodDesign.dishPhoto))
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                                        Text(displayFoodName(food), Modifier.testTag("food-result-name"), style = MaterialTheme.typography.titleMedium,
                                            maxLines = 2, overflow = TextOverflow.Ellipsis)
                                        Text(demoLocalized(hit.restaurantName, hit.restaurantId), style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                        Text(money(food.price), color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.labelLarge)
                                        if (!available) FoodStatus(false, R.string.food_unavailable)
                                    }
                                    FoodAddAction(enabled = available && state.online && !state.busy) {
                                        focus.clearFocus(); dispatch(FoodEvent.SearchSubmitted); dispatch(FoodEvent.Add(food, hit.restaurantActive))
                                    }
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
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
private fun SearchSegment(modifier: Modifier, selected: Boolean, label: Int, onClick: () -> Unit) {
    val dark = MaterialTheme.colorScheme.background.luminance() < .5f
    val selectedColor = if (dark) FoodDesign.darkSegment else MaterialTheme.colorScheme.primary
    val fill by androidx.compose.animation.animateColorAsState(
        targetValue = if (selected) selectedColor else MaterialTheme.colorScheme.surfaceVariant,
        label = "segment"
    )
    Surface(modifier = modifier, shape = CircleShape, color = fill,
        contentColor = if (selected) ir.sanway.app.core.design.BrandWhite else MaterialTheme.colorScheme.onSurfaceVariant) {
        Box(Modifier.selectable(selected = selected, onClick = onClick, role = Role.Tab).heightIn(min = FoodDesign.touch).padding(horizontal = Spacing.xs),
            contentAlignment = Alignment.Center) {
            Text(stringResource(label), style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
