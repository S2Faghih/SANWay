package ir.sanway.app.feature.restaurant.domain

import kotlinx.coroutines.flow.Flow

interface FoodConnectivityObserver { val changes: Flow<Boolean> }

enum class FoodRole { CUSTOMER, RESTAURANT }
data class FoodSession(val accountId: String, val role: FoodRole, val token: String, val baseUrl: String)

data class Restaurant(
    val id: String, val ownerId: String, val name: String, val address: String,
    val isActive: Boolean, val menuVersion: Long
)
data class Food(
    val id: String, val restaurantId: String, val name: String, val description: String,
    val price: Long, val imageUrl: String?, val isAvailable: Boolean
)
data class MenuSnapshot(val restaurant: Restaurant, val foods: List<Food>)
data class MenuResult(val snapshot: MenuSnapshot, val isStale: Boolean)
data class RestaurantDraft(val name: String, val address: String, val isActive: Boolean)
data class FoodDraft(
    val name: String = "", val description: String = "", val price: String = "",
    val imageUrl: String = "", val isAvailable: Boolean = true
)
data class FoodInput(
    val name: String, val description: String, val price: Long, val imageUrl: String?,
    val isAvailable: Boolean
)
enum class FoodProblem { INVALID_INPUT, UNAUTHORIZED, FORBIDDEN, NOT_FOUND, FOOD_UNAVAILABLE, CONFLICT_RETRY, OFFLINE, SERVER_ERROR }
class FoodException(val problem: FoodProblem, cause: Throwable? = null) : Exception(problem.name, cause)

fun validateFood(draft: FoodDraft): FoodInput {
    // Unicode digits are accepted in both Persian and English numeric input.
    val numeric = draft.price.trim().map { c -> c.digitToIntOrNull()?.let { ('0'.code + it).toChar() } ?: c }.joinToString("")
    val amount = numeric.toLongOrNull()
    if (draft.name.isBlank() || draft.name.trim().length > 100 || draft.description.trim().length > 600 ||
        amount == null || amount !in 1L..1_000_000_000L ||
        draft.imageUrl.trim().length > 500 ||
        (draft.imageUrl.isNotBlank() && !draft.imageUrl.trim().startsWith("https://", ignoreCase = true))
    ) throw FoodException(FoodProblem.INVALID_INPUT)
    return FoodInput(draft.name.trim(), draft.description.trim(), amount, draft.imageUrl.trim().ifEmpty { null }, draft.isAvailable)
}
fun validateRestaurant(draft: RestaurantDraft): RestaurantDraft {
    if (draft.name.isBlank() || draft.address.isBlank() || draft.name.trim().length > 100 || draft.address.trim().length > 300)
        throw FoodException(FoodProblem.INVALID_INPUT)
    return draft.copy(name = draft.name.trim(), address = draft.address.trim())
}
fun Food.toDraft() = FoodDraft(name, description, price.toString(), imageUrl.orEmpty(), isAvailable)
