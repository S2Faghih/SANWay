package ir.sanway.app.feature.wallet.data

import com.google.gson.JsonParser
import ir.sanway.app.feature.wallet.domain.WalletException
import ir.sanway.app.feature.wallet.domain.WalletProblem
import kotlinx.coroutines.CancellationException
import retrofit2.HttpException
import java.io.IOException

internal suspend fun <T> walletRequest(block: suspend () -> T): T {
    try {
        return block()
    } catch (error: CancellationException) {
        throw error
    } catch (error: WalletException) {
        throw error
    } catch (error: HttpException) {
        val code = runCatching {
            JsonParser.parseString(error.response()?.errorBody()?.string()).asJsonObject.get("code").asString
        }.getOrNull()
        val problem = runCatching { WalletProblem.valueOf(code.orEmpty()) }.getOrNull() ?: when (error.code()) {
            400 -> WalletProblem.INVALID_INPUT
            401 -> WalletProblem.UNAUTHORIZED
            403 -> WalletProblem.FORBIDDEN
            404 -> WalletProblem.NOT_FOUND
            409 -> WalletProblem.CONFLICT_RETRY
            else -> WalletProblem.SERVER_ERROR
        }
        throw WalletException(problem, error)
    } catch (error: IOException) {
        throw WalletException(WalletProblem.OFFLINE, error)
    } catch (error: Exception) {
        throw WalletException(WalletProblem.SERVER_ERROR, error)
    }
}
