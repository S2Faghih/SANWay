package ir.sanway.app.feature.restaurant.ui
import ir.sanway.app.feature.cart.ui.CartContent
import ir.sanway.app.feature.search.ui.BrowseContent
import ir.sanway.app.feature.search.ui.HistoryDialog
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import ir.sanway.app.core.design.FoodDesign
import ir.sanway.app.core.design.FoodTheme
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

@Composable
fun FoodFeatureScreen(session: FoodSession, onExit: () -> Unit) {
    FoodTheme { FoodFeatureContent(session, onExit) }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FoodFeatureContent(session: FoodSession, onExit: () -> Unit) {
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
    val count = state.cart.items.sumOf { it.quantity }
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    when (state.page) {
                        FoodPage.BROWSE -> Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(Spacing.sm, Alignment.CenterHorizontally)) {
                            Image(painterResource(R.drawable.sanway_brand_mark), null, Modifier.size(FoodDesign.mark).clip(MaterialTheme.shapes.small))
                            Column {
                                Text(stringResource(R.string.app_name), style = MaterialTheme.typography.titleLarge)
                                Text(stringResource(R.string.food_section), style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        FoodPage.MENU -> Text(state.menu?.restaurant?.let { demoLocalized(it.name, it.id) }
                            ?: stringResource(R.string.food_menu), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        FoodPage.CART -> Column {
                            Text(stringResource(R.string.food_cart))
                            Text(stringResource(R.string.food_cart_items, count), style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        FoodPage.MANAGE -> Text(stringResource(R.string.food_manage), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                },
                navigationIcon = { FoodIconAction(R.drawable.food_ic_back, R.string.food_back, Modifier.testTag("food-back"), onClick = back) },
                actions = {
                    if (state.page != FoodPage.BROWSE)
                        FoodIconAction(R.drawable.food_ic_refresh, R.string.food_refresh, enabled = !state.busy) { dispatch(FoodEvent.Refresh) }
                    if (state.role == FoodRole.CUSTOMER && state.page != FoodPage.CART)
                        IconButton(onClick = { dispatch(FoodEvent.ShowCart) }, modifier = Modifier.testTag("food-cart")) {
                            BadgedBox(badge = { if (count > 0) Badge { Text(NumberFormat.getIntegerInstance(LocalConfiguration.current.locales[0]).format(count)) } }) {
                                FoodIcon(R.drawable.food_ic_cart, stringResource(R.string.food_cart_count, count))
                            }
                        }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        },
        bottomBar = {
            if (state.role == FoodRole.CUSTOMER) {
                when (state.page) {
                    FoodPage.BROWSE, FoodPage.CART -> FoodCustomerNavigation(state, dispatch)
                    FoodPage.MENU -> if (count > 0) FoodQuickCart(state, dispatch)
                    FoodPage.MANAGE -> Unit
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbar) },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = Spacing.lg),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            if (!state.online) Text(stringResource(R.string.food_offline), color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall)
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
            text = { Text(stringResource(R.string.food_delete_confirm, displayFoodName(food))) },
            confirmButton = { TextButton(onClick = { dispatch(FoodEvent.ConfirmDelete) }) { Text(stringResource(R.string.food_delete)) } },
            dismissButton = { TextButton(onClick = { dispatch(FoodEvent.CancelDelete) }) { Text(stringResource(R.string.food_cancel)) } })
    }
}

@Composable
private fun FoodCustomerNavigation(state: FoodUiState, dispatch: (FoodEvent) -> Unit) {
    val count = state.cart.items.sumOf { it.quantity }
    val navigationColors = NavigationBarItemDefaults.colors(
        selectedIconColor = MaterialTheme.colorScheme.primary,
        selectedTextColor = MaterialTheme.colorScheme.primary,
        indicatorColor = androidx.compose.ui.graphics.Color.Transparent,
        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Surface(color = MaterialTheme.colorScheme.background, shadowElevation = Spacing.xs) {
        NavigationBar(containerColor = MaterialTheme.colorScheme.background) {
            NavigationBarItem(colors = navigationColors, selected = state.page == FoodPage.BROWSE && !state.historyOpen,
                onClick = { dispatch(FoodEvent.Browse) }, icon = { FoodIcon(R.drawable.food_ic_search) },
                label = { Text(stringResource(R.string.food_explore)) })
            NavigationBarItem(colors = navigationColors, selected = state.historyOpen, onClick = { dispatch(FoodEvent.OpenHistory) },
                icon = { FoodIcon(R.drawable.food_ic_history) }, label = { Text(stringResource(R.string.food_history)) })
            NavigationBarItem(colors = navigationColors, selected = state.page == FoodPage.CART, onClick = { dispatch(FoodEvent.ShowCart) },
                icon = { BadgedBox(badge = { if (count > 0) Badge { Text(NumberFormat.getIntegerInstance(LocalConfiguration.current.locales[0]).format(count)) } }) { FoodIcon(R.drawable.food_ic_cart) } },
                label = { Text(stringResource(R.string.food_cart)) })
        }
    }
}

@Composable
private fun FoodQuickCart(state: FoodUiState, dispatch: (FoodEvent) -> Unit) {
    Surface(shadowElevation = Spacing.xs, color = MaterialTheme.colorScheme.background) {
        Button(onClick = { dispatch(FoodEvent.ShowCart) },
            modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(Spacing.lg),
            shape = MaterialTheme.shapes.large,
            contentPadding = PaddingValues(horizontal = Spacing.lg, vertical = Spacing.md)) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.food_cart_items, state.cart.items.sumOf { it.quantity }),
                    style = MaterialTheme.typography.labelSmall)
                Text(money(state.cart.total), style = MaterialTheme.typography.titleMedium)
            }
            Text(stringResource(R.string.food_view_cart))
            Spacer(Modifier.width(Spacing.sm))
            FoodIcon(R.drawable.food_ic_next)
        }
    }
}

@Composable
private fun MenuContent(state: FoodUiState, dispatch: (FoodEvent) -> Unit) {
    val owner = state.role == FoodRole.RESTAURANT
    val editable = owner && state.online && !state.menuStale && !state.menuLoading && !state.busy
    val menu = state.menu
    if (menu == null) {
        if (state.menuLoading) FoodLoadingRows()
        state.menuError?.let { ErrorPanel(it) { dispatch(FoodEvent.Refresh) } }
        return
    }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = Spacing.xl)) {
        if (state.menuLoading) item { Loading() }
        state.menuError?.let { problem -> item { ErrorPanel(problem) { dispatch(FoodEvent.Refresh) } } }
        if (state.menuStale) item {
            Text(stringResource(R.string.food_cached), color = MaterialTheme.colorScheme.error)
            TextButton(onClick = { dispatch(FoodEvent.Refresh) }, enabled = !state.busy) { Text(stringResource(R.string.food_retry)) }
        }
        item {
            Column(Modifier.padding(vertical = Spacing.sm), verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
                    RestaurantCover(Modifier.size(FoodDesign.headerPhoto), menu.restaurant.name)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                        Text(demoLocalized(menu.restaurant.name, menu.restaurant.id), style = MaterialTheme.typography.titleLarge,
                            maxLines = 2, overflow = TextOverflow.Ellipsis)
                        FoodAddress(demoLocalized(menu.restaurant.address, menu.restaurant.id))
                        if (owner) FoodStatus(menu.restaurant.isActive,
                            if (menu.restaurant.isActive) R.string.food_restaurant_open else R.string.food_restaurant_closed)
                        else Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm), verticalAlignment = Alignment.CenterVertically) {
                            FoodStatus(menu.restaurant.isActive, if (menu.restaurant.isActive) R.string.food_open else R.string.food_closed)
                            Text(stringResource(R.string.food_dish_count, menu.foods.size),
                                color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    if (owner) Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        val description = stringResource(R.string.food_toggle_restaurant)
                        Switch(checked = menu.restaurant.isActive, enabled = editable,
                            modifier = Modifier.testTag("food-restaurant-activity").semantics { contentDescription = description },
                            onCheckedChange = { dispatch(FoodEvent.ToggleRestaurantActivity) })
                        FoodIconAction(R.drawable.food_ic_edit, R.string.food_edit_restaurant,
                            enabled = editable) { dispatch(FoodEvent.EditProfile) }
                    }
                }
                if (owner) {
                    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                        MenuStat(Modifier.weight(1f), R.drawable.food_ic_menu,
                            menu.foods.size, R.string.food_dishes, false)
                        MenuStat(Modifier.weight(1f), R.drawable.food_ic_check,
                            menu.foods.count { it.isAvailable }, R.string.food_available, true)
                    }
                }
            }
        }
        item {
            Row(Modifier.fillMaxWidth().padding(vertical = Spacing.sm), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.food_menu_heading), Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                if (owner) Button(onClick = { dispatch(FoodEvent.EditDish(null)) }, enabled = editable,
                    contentPadding = PaddingValues(horizontal = Spacing.md, vertical = Spacing.sm)) {
                    FoodIcon(R.drawable.food_ic_plus)
                    Spacer(Modifier.width(Spacing.xs))
                    Text(stringResource(R.string.food_add_dish))
                }
            }
        }
        if (menu.foods.isEmpty()) item { Text(stringResource(R.string.food_empty_menu), color = MaterialTheme.colorScheme.onSurfaceVariant) }
        items(menu.foods, key = { it.id }) { dish ->
            val available = dish.isAvailable && (owner || menu.restaurant.isActive)
            Row(Modifier.fillMaxWidth().padding(vertical = Spacing.md), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                DishPhoto(dish, Modifier.size(if (owner) FoodDesign.ownerDishPhoto else FoodDesign.dishPhoto))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                    Text(displayFoodName(dish), style = MaterialTheme.typography.titleMedium,
                        maxLines = 2, overflow = TextOverflow.Ellipsis)
                    if (!owner && dish.description.isNotBlank()) Text(displayFoodDescription(dish),
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 3, overflow = TextOverflow.Ellipsis)
                    Text(money(dish.price), style = MaterialTheme.typography.labelLarge,
                        color = if (available) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant)
                    if (!available) FoodStatus(false, R.string.food_unavailable)
                }
                if (owner) {
                    val description = stringResource(R.string.food_toggle_dish, displayFoodName(dish))
                    Switch(checked = dish.isAvailable, enabled = editable,
                        modifier = Modifier.semantics { contentDescription = description },
                        onCheckedChange = { dispatch(FoodEvent.ToggleAvailability(dish)) })
                    var actions by remember(dish.id) { mutableStateOf(false) }
                    Box {
                        FoodIconAction(R.drawable.food_ic_more, R.string.food_more_actions, enabled = editable) { actions = true }
                        DropdownMenu(expanded = actions, onDismissRequest = { actions = false }) {
                            DropdownMenuItem(text = { Text(stringResource(R.string.food_edit)) },
                                leadingIcon = { FoodIcon(R.drawable.food_ic_edit) }, enabled = editable,
                                onClick = { actions = false; dispatch(FoodEvent.EditDish(dish)) })
                            DropdownMenuItem(text = { Text(stringResource(R.string.food_delete), color = MaterialTheme.colorScheme.error) },
                                leadingIcon = { FoodIcon(R.drawable.food_ic_trash, tint = MaterialTheme.colorScheme.error) }, enabled = editable,
                                onClick = { actions = false; dispatch(FoodEvent.DeleteRequest(dish)) })
                        }
                    }
                } else FoodAddAction(enabled = available && !state.busy && state.online && !state.menuStale && !state.menuLoading) {
                    dispatch(FoodEvent.Add(dish, menu.restaurant.isActive))
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }
    }
}

@Composable
private fun MenuStat(modifier: Modifier, icon: Int, count: Int, label: Int, accent: Boolean) {
    Surface(modifier, shape = MaterialTheme.shapes.large,
        color = if (accent) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant) {
        Row(Modifier.heightIn(min = FoodDesign.statMinHeight).padding(Spacing.md),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            FoodIcon(icon, tint = MaterialTheme.colorScheme.primary)
            Column {
                Text(NumberFormat.getIntegerInstance(LocalConfiguration.current.locales[0]).format(count),
                    style = MaterialTheme.typography.titleLarge)
                Text(stringResource(label), style = MaterialTheme.typography.bodySmall)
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
internal fun Loading() {
    Row(Modifier.fillMaxWidth().padding(Spacing.lg), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
        CircularProgressIndicator(Modifier.size(FoodDesign.icon))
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
