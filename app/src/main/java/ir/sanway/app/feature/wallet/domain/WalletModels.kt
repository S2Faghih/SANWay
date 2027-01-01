package ir.sanway.app.feature.wallet.domain

import androidx.paging.PagingData
import kotlinx.coroutines.flow.Flow

enum class WalletRole { CUSTOMER, DRIVER, RESTAURANT, COURIER }

data class WalletSession(
    val accountId: String,
    val role: WalletRole,
    val token: String,
    val baseUrl: String
)

enum class WalletTransactionType { TOP_UP, DEBIT }
enum class WalletTransactionStatus { SUCCEEDED, FAILED }
enum class WalletProblem {
    INVALID_INPUT,
    UNAUTHORIZED,
    FORBIDDEN,
    NOT_FOUND,
    REQUEST_MISMATCH,
    CONFLICT_RETRY,
    OFFLINE,
    SERVER_ERROR
}

class WalletException(val problem: WalletProblem, cause: Throwable? = null) : Exception(problem.name, cause)

data class WalletSnapshot(
    val accountId: String,
    val balance: Long,
    val dataVersion: Long,
    val serverTime: String
)

data class WalletTransaction(
    val id: String,
    val accountId: String,
    val requestId: String,
    val amount: Long,
    val type: WalletTransactionType,
    val status: WalletTransactionStatus,
    val createdAt: String
)

data class WalletMutation(
    val requestId: String,
    val serverTime: String,
    val dataVersion: Long,
    val balance: Long,
    val transaction: WalletTransaction
)

data class WalletPage(val items: List<WalletTransaction>, val nextCursor: String?)

data class PendingTopUp(val accountId: String, val requestId: String, val amount: Long)

interface WalletRepository {
    suspend fun wallet(session: WalletSession): WalletSnapshot
    fun history(session: WalletSession): Flow<PagingData<WalletTransaction>>
    suspend fun topUp(session: WalletSession, requestId: String, amount: Long): WalletMutation
    fun observePending(accountId: String): Flow<PendingTopUp?>
    suspend fun savePending(pending: PendingTopUp)
    suspend fun clearPending(accountId: String, requestId: String)
}

class WalletUseCases(private val repository: WalletRepository) {
    suspend fun wallet(session: WalletSession) = repository.wallet(session)
    fun history(session: WalletSession) = repository.history(session)
    suspend fun topUp(session: WalletSession, requestId: String, amount: Long) = repository.topUp(session, requestId, amount)
    fun observePending(accountId: String) = repository.observePending(accountId)
    suspend fun savePending(pending: PendingTopUp) = repository.savePending(pending)
    suspend fun clearPending(accountId: String, requestId: String) = repository.clearPending(accountId, requestId)
}

fun parseTopUpAmount(raw: String): Long {
    val normalized = raw.trim().map { char ->
        char.digitToIntOrNull()?.let { ('0'.code + it).toChar() } ?: char
    }.joinToString("")
    val amount = normalized.toLongOrNull()
    if (amount == null || amount !in 1L..1_000_000_000L) throw WalletException(WalletProblem.INVALID_INPUT)
    return amount
}
