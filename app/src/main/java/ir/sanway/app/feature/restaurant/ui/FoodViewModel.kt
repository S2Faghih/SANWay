package ir.sanway.app.feature.restaurant.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import ir.sanway.app.feature.cart.domain.CartSnapshot
import ir.sanway.app.feature.cart.domain.CartUseCases
import ir.sanway.app.feature.restaurant.domain.*
import ir.sanway.app.feature.search.domain.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

enum class FoodPage { BROWSE, MENU, CART, MANAGE }
data class SearchSpec(val query: String = "", val kind: SearchKind = SearchKind.RESTAURANT, val generation: Long = 0)
sealed interface Editor {
    data class Dish(val id: String?, val draft: FoodDraft) : Editor
    data class Profile(val draft: RestaurantDraft) : Editor
}
data class FoodUiState(
    val role: FoodRole,
    val page: FoodPage,
    val search: SearchSpec = SearchSpec(),
    val history: List<SearchHistory> = emptyList(),
    val historyOpen: Boolean = false,
    val online: Boolean = true,
    val menu: MenuSnapshot? = null,
    val selectedRestaurantId: String? = null,
    val menuLoading: Boolean = false,
    val menuStale: Boolean = false,
    val menuError: FoodProblem? = null,
    val cart: CartSnapshot = CartSnapshot(),
    val cartLoading: Boolean = false,
    val cartError: FoodProblem? = null,
    val busy: Boolean = false,
    val editor: Editor? = null,
    val editorError: FoodProblem? = null,
    val deleteFood: Food? = null
)

sealed interface FoodEvent {
    data class Query(val value: String) : FoodEvent
    data class Kind(val value: SearchKind) : FoodEvent
    data class OpenMenu(val restaurantId: String) : FoodEvent
    data object Browse : FoodEvent
    data object ShowCart : FoodEvent
    data object Refresh : FoodEvent
    data object SearchSubmitted : FoodEvent
    data object OpenHistory : FoodEvent
    data object CloseHistory : FoodEvent
    data object ClearHistory : FoodEvent
    data class SelectHistory(val value: SearchHistory) : FoodEvent
    data class EditDish(val food: Food?) : FoodEvent
    data class DishInput(val value: FoodDraft) : FoodEvent
    data object EditProfile : FoodEvent
    data class ProfileInput(val value: RestaurantDraft) : FoodEvent
    data object SaveEditor : FoodEvent
    data object CloseEditor : FoodEvent
    data class ToggleAvailability(val food: Food) : FoodEvent
    data object ToggleRestaurantActivity : FoodEvent
    data class DeleteRequest(val food: Food) : FoodEvent
    data object ConfirmDelete : FoodEvent
    data object CancelDelete : FoodEvent
    data class Add(val food: Food, val restaurantActive: Boolean) : FoodEvent
    data class Quantity(val foodId: String, val value: Int) : FoodEvent
}
sealed interface FoodEffect {
    data object Saved : FoodEffect
    data object CartUpdated : FoodEffect
    data class Error(val problem: FoodProblem) : FoodEffect
}

class FoodViewModel(
    private val session: FoodSession,
    private val restaurants: RestaurantUseCases,
    private val search: SearchUseCases,
    private val cart: CartUseCases,
    private val connectivity: FoodConnectivityObserver
) : ViewModel() {
    private val _uiState = MutableStateFlow(FoodUiState(session.role, if (session.role == FoodRole.CUSTOMER) FoodPage.BROWSE else FoodPage.MANAGE))
    val uiState = _uiState.asStateFlow()
    private val _effects = MutableSharedFlow<FoodEffect>(extraBufferCapacity = 8)
    val effects = _effects.asSharedFlow()
    private var menuJob: Job? = null
    private var cartJob: Job? = null
    private var historyJob: Job? = null
    private fun problem(e: Exception) = (e as? FoodException)?.problem ?: FoodProblem.SERVER_ERROR

    init {
        if (session.role == FoodRole.CUSTOMER) {
            viewModelScope.launch { search.history().collect { history -> _uiState.update { it.copy(history = history) } } }
            loadCart()
        } else loadMenu()
        viewModelScope.launch {
            connectivity.changes.collect { connected ->
                val wasOnline = _uiState.value.online
                _uiState.update { it.copy(online = connected) }
                if (connected && !wasOnline) {
                    refresh()
                    val current = _uiState.value
                    safely { restaurants.syncCached(current.selectedRestaurantId.takeIf { current.page == FoodPage.MENU }) }
                }
            }
        }
    }

    // Each search specification has an independent PagingSource/flow. The screen
    // keys its collection by generation, so a cancelled query cannot append to a new query.
    fun paging(spec: SearchSpec): Flow<PagingData<SearchHit>> = flow {
        delay(250)
        emitAll(search.results(spec.query, spec.kind))
    }

    fun onEvent(event: FoodEvent) {
        val state = _uiState.value
        when (event) {
            is FoodEvent.Query -> changeSearch(event.value.take(100), state.search.kind)
            is FoodEvent.Kind -> changeSearch(state.search.query, event.value)
            is FoodEvent.OpenMenu -> if (session.role == FoodRole.CUSTOMER && !state.busy) {
                rememberSearch()
                _uiState.update { it.copy(page = FoodPage.MENU, selectedRestaurantId = event.restaurantId, menu = null, menuError = null, menuStale = false) }
                loadMenu()
            }
            FoodEvent.Browse -> if (session.role == FoodRole.CUSTOMER) {
                menuJob?.cancel()
                _uiState.update { it.copy(page = FoodPage.BROWSE, menuLoading = false) }
            }
            FoodEvent.ShowCart -> if (session.role == FoodRole.CUSTOMER) {
                _uiState.update { it.copy(page = FoodPage.CART) }
                loadCart()
            }
            FoodEvent.Refresh -> refresh()
            FoodEvent.SearchSubmitted -> rememberSearch()
            FoodEvent.OpenHistory -> _uiState.update { it.copy(historyOpen = true) }
            FoodEvent.CloseHistory -> _uiState.update { it.copy(historyOpen = false) }
            FoodEvent.ClearHistory -> {
                historyJob?.cancel()
                viewModelScope.launch { safely { search.clearHistory() } }
            }
            is FoodEvent.SelectHistory -> {
                _uiState.update { it.copy(historyOpen = false, page = FoodPage.BROWSE) }
                changeSearch(event.value.query, event.value.kind)
                rememberSearch()
            }
            is FoodEvent.EditDish -> if (ownerCanEdit(state)) _uiState.update {
                it.copy(editor = Editor.Dish(event.food?.id, event.food?.toDraft() ?: FoodDraft()), editorError = null)
            }
            is FoodEvent.DishInput -> if (!state.busy) (state.editor as? Editor.Dish)?.let { edit ->
                _uiState.update { it.copy(editor = edit.copy(draft = event.value), editorError = null) }
            }
            FoodEvent.EditProfile -> if (ownerCanEdit(state)) state.menu?.restaurant?.let { r ->
                _uiState.update { it.copy(editor = Editor.Profile(RestaurantDraft(r.name, r.address, r.isActive)), editorError = null) }
            }
            is FoodEvent.ProfileInput -> if (!state.busy) _uiState.update { it.copy(editor = Editor.Profile(event.value), editorError = null) }
            FoodEvent.SaveEditor -> saveEditor()
            FoodEvent.CloseEditor -> if (!state.busy) _uiState.update { it.copy(editor = null, editorError = null) }
            FoodEvent.ToggleRestaurantActivity -> if (ownerCanEdit(state)) state.menu?.restaurant?.let { r ->
                mutateMenu { restaurants.updateRestaurant(r.id, RestaurantDraft(r.name, r.address, !r.isActive)) }
            }
            is FoodEvent.ToggleAvailability -> if (ownerCanEdit(state)) state.menu?.restaurant?.id?.let { id ->
                mutateMenu { restaurants.saveFood(id, event.food.id, event.food.toDraft().copy(isAvailable = !event.food.isAvailable)) }
            }
            is FoodEvent.DeleteRequest -> if (ownerCanEdit(state)) _uiState.update { it.copy(deleteFood = event.food) }
            FoodEvent.ConfirmDelete -> if (ownerCanEdit(state)) {
                val food = state.deleteFood ?: return
                val id = state.menu?.restaurant?.id ?: return
                _uiState.update { it.copy(deleteFood = null) }
                mutateMenu { restaurants.deleteFood(id, food.id) }
            }
            FoodEvent.CancelDelete -> _uiState.update { it.copy(deleteFood = null) }
            is FoodEvent.Add -> if (session.role == FoodRole.CUSTOMER) {
                if (!event.food.isAvailable || !event.restaurantActive) {
                    _effects.tryEmit(FoodEffect.Error(FoodProblem.FOOD_UNAVAILABLE))
                } else mutateCart { cart.add(event.food.id) }
            }
            is FoodEvent.Quantity -> if (session.role == FoodRole.CUSTOMER) mutateCart {
                cart.setQuantity(event.foodId, event.value)
            }
        }
    }

    private fun changeSearch(query: String, kind: SearchKind) {
        if (session.role != FoodRole.CUSTOMER) return
        val current = _uiState.value.search
        if (current.query == query && current.kind == kind) return
        _uiState.update { it.copy(search = SearchSpec(query, kind, current.generation + 1)) }
        historyJob?.cancel()
        historyJob = viewModelScope.launch {
            delay(650)
            safely { search.remember(query, kind) }
        }
    }
    private fun rememberSearch() {
        if (session.role != FoodRole.CUSTOMER) return
        val spec = _uiState.value.search
        historyJob?.cancel()
        historyJob = viewModelScope.launch { safely { search.remember(spec.query, spec.kind) } }
    }
    private suspend fun safely(block: suspend () -> Unit) {
        try { block() } catch (e: CancellationException) { throw e }
        catch (e: Exception) { _effects.emit(FoodEffect.Error(problem(e))) }
    }

    private fun refresh() {
        if (_uiState.value.busy) return
        val page = _uiState.value.page
        when (page) {
            FoodPage.BROWSE -> _uiState.update { it.copy(search = it.search.copy(generation = it.search.generation + 1)) }
            FoodPage.MENU, FoodPage.MANAGE -> loadMenu()
            FoodPage.CART -> loadCart()
        }
        if (session.role == FoodRole.CUSTOMER && page != FoodPage.CART) loadCart()
    }

    private fun loadMenu() {
        if (_uiState.value.busy) return
        menuJob?.cancel()
        val id = _uiState.value.selectedRestaurantId
        if (session.role == FoodRole.CUSTOMER && id == null) return
        _uiState.update { it.copy(menuLoading = true, menuError = null) }
        menuJob = viewModelScope.launch {
            try {
                val result = if (session.role == FoodRole.RESTAURANT) restaurants.mine() else restaurants.menu(checkNotNull(id))
                _uiState.update { state ->
                    if (session.role == FoodRole.CUSTOMER && (state.selectedRestaurantId != id || state.page != FoodPage.MENU)) state
                    else state.copy(menu = result.snapshot, menuStale = result.isStale, menuLoading = false, menuError = null)
                }
            } catch (e: CancellationException) { throw e }
            catch (e: Exception) {
                _uiState.update { it.copy(menuLoading = false, menuError = problem(e), menuStale = it.menu != null) }
            }
        }
    }
    private fun loadCart() {
        if (session.role != FoodRole.CUSTOMER || _uiState.value.busy) return
        cartJob?.cancel()
        _uiState.update { it.copy(cartLoading = true, cartError = null) }
        cartJob = viewModelScope.launch {
            try {
                val snapshot = cart.get()
                _uiState.update { it.copy(cart = snapshot, cartLoading = false, cartError = null) }
            } catch (e: CancellationException) { throw e }
            catch (e: Exception) { _uiState.update { it.copy(cartLoading = false, cartError = problem(e)) } }
        }
    }
    private fun ownerCanEdit(state: FoodUiState) =
        session.role == FoodRole.RESTAURANT && state.online && state.menu != null && !state.menuStale && !state.menuLoading && !state.busy

    private fun saveEditor() {
        val state = _uiState.value
        if (!ownerCanEdit(state)) return
        val id = state.menu?.restaurant?.id ?: return
        when (val editor = state.editor) {
            is Editor.Profile -> mutateMenu { restaurants.updateRestaurant(id, editor.draft) }
            is Editor.Dish -> mutateMenu { restaurants.saveFood(id, editor.id, editor.draft) }
            null -> Unit
        }
    }
    private fun mutateMenu(block: suspend () -> MenuSnapshot) {
        if (!ownerCanEdit(_uiState.value)) return
        menuJob?.cancel()
        _uiState.update { it.copy(busy = true, editorError = null) }
        viewModelScope.launch {
            try {
                val snapshot = block()
                _uiState.update { it.copy(menu = snapshot, menuStale = false, menuError = null, editor = null, editorError = null) }
                _effects.emit(FoodEffect.Saved)
            } catch (e: CancellationException) { throw e }
            catch (e: Exception) {
                val failure = problem(e)
                if (_uiState.value.editor != null) _uiState.update { it.copy(editorError = failure) }
                else _effects.emit(FoodEffect.Error(failure))
            } finally { _uiState.update { it.copy(busy = false) } }
        }
    }
    private fun mutateCart(block: suspend () -> CartSnapshot) {
        if (_uiState.value.busy) return
        cartJob?.cancel()
        _uiState.update { it.copy(busy = true, cartLoading = false) }
        viewModelScope.launch {
            var failed = false
            try {
                val snapshot = block()
                _uiState.update { it.copy(cart = snapshot, cartError = null) }
                _effects.emit(FoodEffect.CartUpdated)
            } catch (e: CancellationException) { throw e }
            catch (e: Exception) {
                failed = true
                _effects.emit(FoodEffect.Error(problem(e)))
            } finally { _uiState.update { it.copy(busy = false) } }
            if (failed) refresh()
        }
    }
}
