package ir.sanway.app.feature.restaurant.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import com.google.gson.JsonParser
import ir.sanway.app.feature.restaurant.domain.FoodException
import ir.sanway.app.feature.restaurant.domain.FoodConnectivityObserver
import ir.sanway.app.feature.restaurant.domain.FoodProblem
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import retrofit2.HttpException
import java.io.IOException

internal suspend fun <T> request(block: suspend () -> T): T {
    try { return block() }
    catch (e: CancellationException) { throw e }
    catch (e: FoodException) { throw e }
    catch (e: HttpException) {
        val code = runCatching { JsonParser.parseString(e.response()?.errorBody()?.string()).asJsonObject.get("code").asString }.getOrNull()
        val problem = runCatching { FoodProblem.valueOf(code.orEmpty()) }.getOrNull() ?: when (e.code()) {
            400 -> FoodProblem.INVALID_INPUT
            401 -> FoodProblem.UNAUTHORIZED
            403 -> FoodProblem.FORBIDDEN
            404 -> FoodProblem.NOT_FOUND
            409 -> FoodProblem.CONFLICT_RETRY
            else -> FoodProblem.SERVER_ERROR
        }
        throw FoodException(problem, e)
    }
    catch (e: IOException) { throw FoodException(FoodProblem.OFFLINE, e) }
    catch (e: Exception) { throw FoodException(FoodProblem.SERVER_ERROR, e) }
}

class FoodConnectivity(context: Context) : FoodConnectivityObserver {
    private val manager = context.applicationContext.getSystemService(ConnectivityManager::class.java)
    private fun online(): Boolean = manager?.getNetworkCapabilities(manager.activeNetwork)
        ?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
    override val changes = callbackFlow<Boolean> {
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) { trySend(online()) }
            override fun onLost(network: Network) { trySend(online()) }
            override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) { trySend(online()) }
        }
        trySend(online())
        manager?.registerDefaultNetworkCallback(callback)
        awaitClose { manager?.unregisterNetworkCallback(callback) }
    }.distinctUntilChanged()
}
