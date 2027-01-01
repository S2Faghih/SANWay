package ir.sanway.app.feature.restaurant.data

import com.google.gson.Gson
import ir.sanway.app.feature.restaurant.domain.*

class RemoteRestaurantRepository(
    private val api: FoodApi, private val dao: FoodDao, private val session: FoodSession, private val gson: Gson
) : RestaurantRepository {
    private val auth get() = "Bearer ${session.token}"
    private suspend fun remember(snapshot: MenuSnapshot): MenuSnapshot {
        val row = MenuCacheEntity(session.accountId, snapshot.restaurant.id, snapshot.restaurant.ownerId, snapshot.restaurant.menuVersion, gson.toJson(snapshot))
        return gson.fromJson(dao.saveIfNewer(row).json, MenuSnapshot::class.java)
    }
    private suspend fun load(cached: suspend () -> MenuCacheEntity?, remote: suspend () -> MenuSnapshot): MenuResult {
        return try { MenuResult(remember(request(remote)), false) }
        catch (e: FoodException) {
            if (e.problem != FoodProblem.OFFLINE) throw e
            val row = cached() ?: throw e
            MenuResult(gson.fromJson(row.json, MenuSnapshot::class.java), true)
        }
    }
    override suspend fun menu(restaurantId: String) = load({ dao.menu(session.accountId, restaurantId) }) { api.menu(auth, restaurantId) }
    override suspend fun syncCached(exceptRestaurantId: String?) {
        if (session.role != FoodRole.CUSTOMER) return
        for (id in dao.cachedRestaurantIds(session.accountId)) {
            if (id == exceptRestaurantId) continue
            try { remember(request { api.menu(auth, id) }) }
            catch (e: FoodException) {
                if (e.problem == FoodProblem.OFFLINE || e.problem == FoodProblem.UNAUTHORIZED) break
            }
        }
    }
    override suspend fun mine() = load({ dao.ownMenu(session.accountId) }) { api.mine(auth) }
    override suspend fun updateRestaurant(restaurantId: String, draft: RestaurantDraft) =
        remember(request { api.updateRestaurant(auth, restaurantId, draft) })
    override suspend fun saveFood(restaurantId: String, foodId: String?, input: FoodInput) =
        remember(request { if (foodId == null) api.addFood(auth, restaurantId, input) else api.updateFood(auth, restaurantId, foodId, input) })
    override suspend fun deleteFood(restaurantId: String, foodId: String) =
        remember(request { api.deleteFood(auth, restaurantId, foodId) })
}
