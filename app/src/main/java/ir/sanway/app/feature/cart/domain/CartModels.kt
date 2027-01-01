package ir.sanway.app.feature.cart.domain

import ir.sanway.app.feature.restaurant.domain.Food
import ir.sanway.app.feature.restaurant.domain.FoodException
import ir.sanway.app.feature.restaurant.domain.FoodProblem

data class CartLine(val food: Food, val restaurantName: String, val restaurantActive: Boolean, val quantity: Int) {
    val canIncrease: Boolean get() = food.isAvailable && restaurantActive && quantity < 99
    val subtotal: Long get() = food.price * quantity
}
data class CartSnapshot(val items: List<CartLine> = emptyList(), val total: Long = 0L)
interface CartRepository {
    suspend fun get(): CartSnapshot
    suspend fun setQuantity(foodId: String, quantity: Int): CartSnapshot
}
class CartUseCases(private val repository: CartRepository) {
    suspend fun get() = repository.get()
    suspend fun setQuantity(foodId: String, quantity: Int): CartSnapshot {
        if (quantity !in 0..99) throw FoodException(FoodProblem.INVALID_INPUT)
        return repository.setQuantity(foodId, quantity)
    }
    suspend fun add(foodId: String): CartSnapshot {
        // Retrieve current quantity; a new screen/old local copy cannot overwrite an existing cart.
        val current = repository.get().items.firstOrNull { it.food.id == foodId }?.quantity ?: 0
        return setQuantity(foodId, current + 1)
    }
}
