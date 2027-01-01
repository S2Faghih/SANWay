package ir.sanway.app.feature.wallet.data

import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Query

data class WalletSnapshotDto(
    val accountId: String,
    val balance: Long,
    val dataVersion: Long,
    val serverTime: String
)

data class WalletTransactionDto(
    val id: String,
    val accountId: String,
    val requestId: String,
    val amount: Long,
    val type: String,
    val status: String,
    val createdAt: String
)

data class WalletMutationDto(
    val requestId: String,
    val serverTime: String,
    val dataVersion: Long,
    val balance: Long,
    val transaction: WalletTransactionDto
)

data class WalletPageDto(val items: List<WalletTransactionDto>, val nextCursor: String?)

data class TopUpRequest(val requestId: String, val amount: Long)

interface WalletApi {
    @GET("wallet")
    suspend fun wallet(@Header("Authorization") token: String): WalletSnapshotDto

    @GET("wallet/transactions")
    suspend fun history(
        @Header("Authorization") token: String,
        @Query("cursor") cursor: String?,
        @Query("limit") limit: Int
    ): WalletPageDto

    @POST("wallet/top-ups")
    suspend fun topUp(@Header("Authorization") token: String, @Body body: TopUpRequest): WalletMutationDto
}
