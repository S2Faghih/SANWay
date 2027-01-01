package ir.sanway.app.feature.wallet.data

import androidx.paging.PagingSource
import ir.sanway.app.feature.wallet.domain.WalletTransactionStatus
import ir.sanway.app.feature.wallet.domain.WalletTransactionType
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WalletPagingSourceTest {
    @Test
    fun cursorPagesStayInServerOrder() = runTest {
        val calls = mutableListOf<String?>()
        val api = object : WalletApi {
            override suspend fun wallet(token: String) = error("unused")
            override suspend fun topUp(token: String, body: TopUpRequest) = error("unused")
            override suspend fun history(token: String, cursor: String?, limit: Int): WalletPageDto {
                assertEquals("Bearer token-a", token)
                assertEquals(20, limit)
                calls += cursor
                return if (cursor == null) {
                    WalletPageDto(listOf(transaction("new"), transaction("older")), "cursor-1")
                } else {
                    assertEquals("cursor-1", cursor)
                    WalletPageDto(listOf(transaction("oldest")), null)
                }
            }
        }
        val source = WalletPagingSource(api, "Bearer token-a")
        val first = source.load(PagingSource.LoadParams.Refresh(null, 20, false)) as PagingSource.LoadResult.Page
        val second = source.load(PagingSource.LoadParams.Append("cursor-1", 40, false)) as PagingSource.LoadResult.Page

        assertEquals(listOf("new", "older"), first.data.map { it.requestId })
        assertEquals("cursor-1", first.nextKey)
        assertEquals(listOf("oldest"), second.data.map { it.requestId })
        assertEquals(null, second.nextKey)
        assertEquals(listOf(null, "cursor-1"), calls)
    }

    @Test
    fun anotherAccountsTokenCannotReadTheFirstPage() = runTest {
        val api = object : WalletApi {
            override suspend fun wallet(token: String) = error("unused")
            override suspend fun topUp(token: String, body: TopUpRequest) = error("unused")
            override suspend fun history(token: String, cursor: String?, limit: Int): WalletPageDto {
                if (token != "Bearer token-a") error("forbidden")
                return WalletPageDto(listOf(transaction("account-a")), null)
            }
        }
        val denied = WalletPagingSource(api, "Bearer token-b").load(PagingSource.LoadParams.Refresh(null, 20, false))
        assertTrue(denied is PagingSource.LoadResult.Error)
        val allowed = WalletPagingSource(api, "Bearer token-a").load(PagingSource.LoadParams.Refresh(null, 20, false)) as PagingSource.LoadResult.Page
        assertEquals("account-a", allowed.data.single().accountId)
    }

    private fun transaction(requestId: String) = WalletTransactionDto(
        id = "id-$requestId",
        accountId = "account-a",
        requestId = requestId,
        amount = 1_000L,
        type = WalletTransactionType.TOP_UP.name,
        status = WalletTransactionStatus.SUCCEEDED.name,
        createdAt = "2026-01-01T00:00:00Z"
    )
}
