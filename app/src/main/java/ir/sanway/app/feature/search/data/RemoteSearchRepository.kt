package ir.sanway.app.feature.search.data

import androidx.paging.*
import ir.sanway.app.feature.restaurant.data.FoodApi
import ir.sanway.app.feature.restaurant.data.FoodDao
import ir.sanway.app.feature.restaurant.data.HistoryEntity
import ir.sanway.app.feature.restaurant.data.request
import ir.sanway.app.feature.restaurant.domain.FoodSession
import ir.sanway.app.feature.search.domain.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.Locale

const val SEARCH_PAGE_SIZE = 12
class FoodPagingSource(
    private val api: FoodApi, private val auth: String, private val query: String, private val kind: SearchKind
) : PagingSource<Int, SearchHit>() {
    override fun getRefreshKey(state: PagingState<Int, SearchHit>): Int? = null
    override suspend fun load(params: LoadParams<Int>): LoadResult<Int, SearchHit> {
        val offset = params.key ?: 0
        return try {
            val page = request { api.search(auth, query, kind.name, offset, params.loadSize.coerceAtMost(SEARCH_PAGE_SIZE)) }
            LoadResult.Page(page.items, null, page.nextOffset)
        } catch (e: CancellationException) { throw e }
          catch (e: Exception) { LoadResult.Error(e) }
    }
}
class RemoteSearchRepository(private val api: FoodApi, private val dao: FoodDao, private val session: FoodSession) : SearchRepository {
    override fun search(query: String, kind: SearchKind): Flow<PagingData<SearchHit>> = Pager(
        config = PagingConfig(pageSize = SEARCH_PAGE_SIZE, initialLoadSize = SEARCH_PAGE_SIZE, prefetchDistance = 2, enablePlaceholders = false),
        pagingSourceFactory = { FoodPagingSource(api, "Bearer ${session.token}", query, kind) }
    ).flow
    override fun history() = dao.history(session.accountId).map { rows -> rows.map { SearchHistory(it.query, SearchKind.valueOf(it.kind)) } }
    override suspend fun remember(query: String, kind: SearchKind) {
        dao.remember(HistoryEntity(session.accountId, query.lowercase(Locale.ROOT), kind.name, query, System.currentTimeMillis()))
    }
    override suspend fun clearHistory() = dao.clearHistory(session.accountId)
}
