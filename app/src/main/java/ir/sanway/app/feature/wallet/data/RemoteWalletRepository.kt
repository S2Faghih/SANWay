package ir.sanway.app.feature.wallet.data

import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingSource
import androidx.paging.PagingState
import ir.sanway.app.feature.wallet.domain.WalletSession
import ir.sanway.app.feature.wallet.domain.PendingTopUp
import ir.sanway.app.feature.wallet.domain.WalletMutation
import ir.sanway.app.feature.wallet.domain.WalletRepository
import ir.sanway.app.feature.wallet.domain.WalletSnapshot
import ir.sanway.app.feature.wallet.domain.WalletTransaction
import ir.sanway.app.feature.wallet.domain.WalletTransactionStatus
import ir.sanway.app.feature.wallet.domain.WalletTransactionType
import kotlinx.coroutines.CancellationException

const val WALLET_PAGE_SIZE = 20

class WalletPagingSource(
    private val api: WalletApi,
    private val token: String
) : PagingSource<String, WalletTransaction>() {
    override fun getRefreshKey(state: PagingState<String, WalletTransaction>): String? = null

    override suspend fun load(params: LoadParams<String>): LoadResult<String, WalletTransaction> {
        return try {
            val page = walletRequest {
                api.history(token, params.key, params.loadSize.coerceAtMost(WALLET_PAGE_SIZE))
            }
            LoadResult.Page(page.items.map { it.toDomain() }, prevKey = null, nextKey = page.nextCursor)
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            LoadResult.Error(error)
        }
    }
}

class RemoteWalletRepository(
    private val api: WalletApi,
    private val pending: PendingTopUpStore
) : WalletRepository {
    override suspend fun wallet(session: WalletSession): WalletSnapshot = walletRequest {
        api.wallet(session.auth()).toDomain()
    }

    override fun history(session: WalletSession) = Pager(
        config = PagingConfig(
            pageSize = WALLET_PAGE_SIZE,
            initialLoadSize = WALLET_PAGE_SIZE,
            prefetchDistance = 2,
            enablePlaceholders = false
        ),
        pagingSourceFactory = { WalletPagingSource(api, session.auth()) }
    ).flow

    override suspend fun topUp(session: WalletSession, requestId: String, amount: Long): WalletMutation = walletRequest {
        api.topUp(session.auth(), TopUpRequest(requestId, amount)).toDomain()
    }

    override fun observePending(accountId: String) = pending.observe(accountId)

    override suspend fun savePending(pendingTopUp: PendingTopUp) = pending.save(pendingTopUp)

    override suspend fun clearPending(accountId: String, requestId: String) = pending.clear(accountId, requestId)
}

private fun WalletSession.auth() = "Bearer $token"

private fun WalletSnapshotDto.toDomain() = WalletSnapshot(accountId, balance, dataVersion, serverTime)

private fun WalletTransactionDto.toDomain() = WalletTransaction(
    id = id,
    accountId = accountId,
    requestId = requestId,
    amount = amount,
    type = WalletTransactionType.valueOf(type),
    status = WalletTransactionStatus.valueOf(status),
    createdAt = createdAt
)

private fun WalletMutationDto.toDomain() = WalletMutation(
    requestId = requestId,
    serverTime = serverTime,
    dataVersion = dataVersion,
    balance = balance,
    transaction = transaction.toDomain()
)
