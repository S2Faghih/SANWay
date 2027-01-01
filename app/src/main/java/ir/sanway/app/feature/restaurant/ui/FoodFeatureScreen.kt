package ir.sanway.app.feature.restaurant.ui
import ir.sanway.app.feature.cart.ui.CartContent
import ir.sanway.app.feature.search.ui.BrowseContent
import ir.sanway.app.feature.search.ui.HistoryDialog
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ir.sanway.app.R
import ir.sanway.app.core.design.Spacing
import ir.sanway.app.feature.restaurant.domain.*
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf
import java.text.NumberFormat
import kotlinx.coroutines.flow.collect

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FoodFeatureScreen(session: FoodSession, onExit: () -> Unit) {
    val vm = koinViewModel<FoodViewModel>(
        key = "food-${session.accountId}-${session.role}",
        parameters = { parametersOf(session) }
    )
    val state by vm.uiState.collectAsStateWithLifecycle()
    val dispatch = vm::onEvent
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current
    LaunchedEffect(vm, context) {
        vm.effects.collect { effect ->
            val id = when (effect) {
                FoodEffect.Saved -> R.string.food_saved
                FoodEffect.CartUpdated -> R.string.food_cart_updated
                is FoodEffect.Error -> problemText(effect.problem)
            }
            snackbar.showSnackbar(context.getString(id))
        }
    }
    val back = {
        if (state.page == FoodPage.MENU || state.page == FoodPage.CART) dispatch(FoodEvent.Browse)
        else onExit()
    }
    BackHandler(onBack = back)
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(when (state.page) {
                    FoodPage.BROWSE -> R.string.food_browse
                    FoodPage.MENU -> R.string.food_menu
                    FoodPage.CART -> R.string.food_cart
                    FoodPage.MANAGE -> R.string.food_manage
                })) },
                navigationIcon = { TextButton(onClick = back) { Text(stringResource(R.string.food_back)) } },
                actions = {
                    if (state.role == FoodRole.CUSTOMER && state.page != FoodPage.CART)
                        FilledTonalButton(modifier = Modifier.testTag("food-cart"), onClick = { dispatch(FoodEvent.ShowCart) }) { Text(stringResource(R.string.food_cart_count, state.cart.items.sumOf { it.quantity })) }
                    else TextButton(enabled = !state.busy, onClick = { dispatch(FoodEvent.Refresh) }) { Text(stringResource(R.string.food_refresh)) }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = Spacing.lg),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            if (!state.online) Text(stringResource(R.string.food_offline), color = MaterialTheme.colorScheme.error)
            if (state.busy) LinearProgressIndicator(Modifier.fillMaxWidth())
            when (state.page) {
                FoodPage.BROWSE -> BrowseContent(state, vm, dispatch)
                FoodPage.MENU, FoodPage.MANAGE -> MenuContent(state, dispatch)
                FoodPage.CART -> CartContent(state, dispatch)
            }
        }
    }
    if (state.historyOpen) HistoryDialog(state, dispatch)
    state.editor?.let { EditorDialog(it, state, dispatch) }
    state.deleteFood?.let { food ->
        AlertDialog(onDismissRequest = { dispatch(FoodEvent.CancelDelete) },
            title = { Text(stringResource(R.string.food_delete)) },
            text = { Text(stringResource(R.string.food_delete_confirm, food.name)) },
            confirmButton = { TextButton(onClick = { dispatch(FoodEvent.ConfirmDelete) }) { Text(stringResource(R.string.food_delete)) } },
            dismissButton = { TextButton(onClick = { dispatch(FoodEvent.CancelDelete) }) { Text(stringResource(R.string.food_cancel)) } })
    }
}

@Composable
private fun MenuContent(state: FoodUiState, dispatch: (FoodEvent) -> Unit) {
    val owner = state.role == FoodRole.RESTAURANT
    val editable = owner && state.online && !state.menuStale && !state.menuLoading && !state.busy
    if (state.menuLoading) Loading()
    state.menuError?.let { ErrorPanel(it) { dispatch(FoodEvent.Refresh) } }
    if (state.menuStale) {
        Text(stringResource(R.string.food_cached), color = MaterialTheme.colorScheme.error)
        TextButton(onClick = { dispatch(FoodEvent.Refresh) }, enabled = !state.busy) { Text(stringResource(R.string.food_retry)) }
    }
    val menu = state.menu ?: return
    LazyColumn(contentPadding = PaddingValues(bottom = Spacing.xl), verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
        item {
            Card(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.extraLarge,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                Column(Modifier.padding(Spacing.md), verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                    RestaurantCover(Modifier.fillMaxWidth().height(FoodSize.cover), menu.restaurant.name)
                    Column(Modifier.padding(horizontal = Spacing.xs), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                        Text(menu.restaurant.name, style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer)
                        Text(menu.restaurant.address, color = MaterialTheme.colorScheme.onPrimaryContainer,
                            style = MaterialTheme.typography.bodyMedium)
                        FoodStatusChip(menu.restaurant.isActive, stringResource(if (menu.restaurant.isActive)
                            R.string.food_restaurant_open else R.string.food_restaurant_closed))
                        Text(stringResource(R.string.food_menu_stats, menu.foods.size, menu.foods.count { it.isAvailable }),
                            style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                    if (owner) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                            OutlinedButton(modifier = Modifier.weight(1f), enabled = editable, onClick = { dispatch(FoodEvent.EditProfile) }) {
                                Text(stringResource(R.string.food_edit_restaurant))
                            }
                            Button(modifier = Modifier.weight(1f), enabled = editable, onClick = { dispatch(FoodEvent.EditDish(null)) }) {
                                Text(stringResource(R.string.food_add_dish))
                            }
                        }
                    } else TextButton(enabled = !state.busy, onClick = { dispatch(FoodEvent.Refresh) }) {
                        Text(stringResource(R.string.food_refresh))
                    }
                }
            }
        }
        item { Text(stringResource(R.string.food_menu), style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(top = Spacing.sm)) }
        if (menu.foods.isEmpty()) item { Text(stringResource(R.string.food_empty_menu)) }
        items(menu.foods, key = { it.id }) { dish ->
            ElevatedCard(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large,
                colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(Modifier.padding(Spacing.md), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.md), verticalAlignment = Alignment.Top) {
                        DishPhoto(dish, Modifier.size(FoodSize.thumbnail))
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                            Text(dish.name, style = MaterialTheme.typography.titleMedium)
                            if (dish.description.isNotBlank()) Text(dish.description,
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 3, overflow = TextOverflow.Ellipsis)
                            Text(money(dish.price), style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary)
                            val available = dish.isAvailable && (owner || menu.restaurant.isActive)
                            FoodStatusChip(available, stringResource(if (available) R.string.food_available else R.string.food_unavailable))
                        }
                    }
                    if (owner) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                            Text(stringResource(R.string.food_available), Modifier.weight(1f),
                                style = MaterialTheme.typography.bodyMedium)
                            Switch(checked = dish.isAvailable, enabled = editable, onCheckedChange = { dispatch(FoodEvent.ToggleAvailability(dish)) })
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                            OutlinedButton(modifier = Modifier.weight(1f), enabled = editable, onClick = { dispatch(FoodEvent.EditDish(dish)) }) {
                                Text(stringResource(R.string.food_edit))
                            }
                            TextButton(modifier = Modifier.weight(1f), enabled = editable, onClick = { dispatch(FoodEvent.DeleteRequest(dish)) },
                                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)) {
                                Text(stringResource(R.string.food_delete))
                            }
                        }
                    } else Button(modifier = Modifier.fillMaxWidth(), enabled = dish.isAvailable && menu.restaurant.isActive && !state.busy && state.online && !state.menuStale,
                        onClick = { dispatch(FoodEvent.Add(dish, menu.restaurant.isActive)) }) { Text(stringResource(R.string.food_add_cart)) }
                }
            }
        }
    }
}

@Composable
private fun EditorDialog(editor: Editor, state: FoodUiState, dispatch: (FoodEvent) -> Unit) {
    AlertDialog(onDismissRequest = { dispatch(FoodEvent.CloseEditor) },
        title = { Text(stringResource(when (editor) {
            is Editor.Profile -> R.string.food_edit_restaurant
            is Editor.Dish -> if (editor.id == null) R.string.food_add_dish else R.string.food_edit
        })) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                val enabled = !state.busy
                when (editor) {
                    is Editor.Dish -> {
                        val d = editor.draft
                        fun send(new: FoodDraft) = dispatch(FoodEvent.DishInput(new))
                        Field(d.name, { send(d.copy(name = it)) }, R.string.food_name, enabled)
                        Field(d.description, { send(d.copy(description = it)) }, R.string.food_description, enabled)
                        Field(d.price, { send(d.copy(price = it)) }, R.string.food_price, enabled, number = true)
                        Field(d.imageUrl, { send(d.copy(imageUrl = it)) }, R.string.food_image_url, enabled)
                        SwitchField(R.string.food_available, d.isAvailable, enabled) { send(d.copy(isAvailable = it)) }
                    }
                    is Editor.Profile -> {
                        val d = editor.draft
                        Field(d.name, { dispatch(FoodEvent.ProfileInput(d.copy(name = it))) }, R.string.food_name, enabled)
                        Field(d.address, { dispatch(FoodEvent.ProfileInput(d.copy(address = it))) }, R.string.food_address, enabled)
                        SwitchField(R.string.food_restaurant_open, d.isActive, enabled) { dispatch(FoodEvent.ProfileInput(d.copy(isActive = it))) }
                    }
                }
                state.editorError?.let { Text(stringResource(problemText(it)), color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = { Button(enabled = !state.busy && state.online && !state.menuStale && !state.menuLoading, onClick = { dispatch(FoodEvent.SaveEditor) }) { Text(stringResource(R.string.food_save)) } },
        dismissButton = { TextButton(enabled = !state.busy, onClick = { dispatch(FoodEvent.CloseEditor) }) { Text(stringResource(R.string.food_cancel)) } })
}

@Composable
private fun Field(value: String, change: (String) -> Unit, label: Int, enabled: Boolean, number: Boolean = false) {
    OutlinedTextField(value = value, onValueChange = change, label = { Text(stringResource(label)) },
        enabled = enabled, modifier = Modifier.fillMaxWidth().testTag("food-field-$label"), singleLine = label != R.string.food_description,
        keyboardOptions = KeyboardOptions(keyboardType = if (number) KeyboardType.Number else KeyboardType.Text))
}
@Composable
private fun SwitchField(label: Int, checked: Boolean, enabled: Boolean, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        Text(stringResource(label), Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange, enabled = enabled)
    }
}
@Composable
internal fun Status(available: Boolean) {
    Text(stringResource(if (available) R.string.food_available else R.string.food_unavailable),
        color = if (available) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
        style = MaterialTheme.typography.labelLarge)
}
@Composable
internal fun Loading() {
    Row(Modifier.fillMaxWidth().padding(Spacing.lg), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
        CircularProgressIndicator()
        Spacer(Modifier.width(Spacing.md))
        Text(stringResource(R.string.food_loading))
    }
}
@Composable
internal fun ErrorPanel(problem: FoodProblem, retry: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(Spacing.sm), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        Text(stringResource(problemText(problem)), color = MaterialTheme.colorScheme.error)
        OutlinedButton(onClick = retry) { Text(stringResource(R.string.food_retry)) }
    }
}
@Composable
internal fun money(amount: Long) = stringResource(R.string.food_money, NumberFormat.getIntegerInstance(LocalConfiguration.current.locales[0]).format(amount))

internal fun problemText(problem: FoodProblem) = when (problem) {
    FoodProblem.INVALID_INPUT -> R.string.food_invalid
    FoodProblem.UNAUTHORIZED -> R.string.food_unauthorized
    FoodProblem.FORBIDDEN -> R.string.food_forbidden
    FoodProblem.NOT_FOUND -> R.string.food_not_found
    FoodProblem.FOOD_UNAVAILABLE -> R.string.food_unavailable_error
    FoodProblem.CONFLICT_RETRY -> R.string.food_conflict
    FoodProblem.OFFLINE -> R.string.food_connection_error
    FoodProblem.SERVER_ERROR -> R.string.food_server_error
}
