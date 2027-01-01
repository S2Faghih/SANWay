package ir.sanway.app.feature.search.domain

import androidx.paging.PagingData
import ir.sanway.app.feature.restaurant.domain.Food
import ir.sanway.app.feature.restaurant.domain.Restaurant
import kotlinx.coroutines.flow.Flow

enum class SearchKind { RESTAURANT, FOOD }
data class SearchHit(val restaurant: Restaurant?, val food: Food?, val restaurantName: String, val restaurantActive: Boolean) {
    val id: String get() = restaurant?.id ?: food?.id.orEmpty()
    val restaurantId: String get() = restaurant?.id ?: food?.restaurantId.orEmpty()
}
data class SearchPage(val items: List<SearchHit>, val nextOffset: Int?)
data class SearchHistory(val query: String, val kind: SearchKind)
interface SearchRepository {
    fun search(query: String, kind: SearchKind): Flow<PagingData<SearchHit>>
    fun history(): Flow<List<SearchHistory>>
    suspend fun remember(query: String, kind: SearchKind)
    suspend fun clearHistory()
}
class SearchUseCases(private val repository: SearchRepository) {
    fun results(query: String, kind: SearchKind) = repository.search(query.trim(), kind)
    fun history() = repository.history()
    suspend fun remember(query: String, kind: SearchKind) {
        if (query.isNotBlank()) repository.remember(query.trim(), kind)
    }
    suspend fun clearHistory() = repository.clearHistory()
}
