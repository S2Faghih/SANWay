package ir.sanway.app.feature.restaurant.domain

interface RestaurantRepository {
    suspend fun syncCached(exceptRestaurantId: String?)
    suspend fun menu(restaurantId: String): MenuResult
    suspend fun mine(): MenuResult
    suspend fun updateRestaurant(restaurantId: String, draft: RestaurantDraft): MenuSnapshot
    suspend fun saveFood(restaurantId: String, foodId: String?, input: FoodInput): MenuSnapshot
    suspend fun deleteFood(restaurantId: String, foodId: String): MenuSnapshot
}
class RestaurantUseCases(private val repository: RestaurantRepository) {
    suspend fun menu(id: String) = repository.menu(id)
    suspend fun mine() = repository.mine()
    suspend fun syncCached(exceptRestaurantId: String?) = repository.syncCached(exceptRestaurantId)
    suspend fun updateRestaurant(id: String, draft: RestaurantDraft) = repository.updateRestaurant(id, validateRestaurant(draft))
    suspend fun saveFood(id: String, foodId: String?, draft: FoodDraft) = repository.saveFood(id, foodId, validateFood(draft))
    suspend fun deleteFood(id: String, foodId: String) = repository.deleteFood(id, foodId)
}
