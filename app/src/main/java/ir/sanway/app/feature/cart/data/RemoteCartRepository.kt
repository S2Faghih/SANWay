package ir.sanway.app.feature.cart.data

import ir.sanway.app.feature.cart.domain.CartRepository
import ir.sanway.app.feature.restaurant.data.FoodApi
import ir.sanway.app.feature.restaurant.data.QuantityRequest
import ir.sanway.app.feature.restaurant.data.request
import ir.sanway.app.feature.restaurant.domain.FoodSession

class RemoteCartRepository(private val api: FoodApi, private val session: FoodSession) : CartRepository {
    private val auth get() = "Bearer ${session.token}"
    override suspend fun get() = request { api.cart(auth) }
    override suspend fun setQuantity(foodId: String, quantity: Int) = request { api.setQuantity(auth, foodId, QuantityRequest(quantity)) }
}
