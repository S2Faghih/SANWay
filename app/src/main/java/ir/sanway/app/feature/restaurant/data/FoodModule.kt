package ir.sanway.app.feature.restaurant.data

import androidx.room.Room
import com.google.gson.Gson
import ir.sanway.app.feature.cart.data.RemoteCartRepository
import ir.sanway.app.feature.cart.domain.CartUseCases
import ir.sanway.app.feature.restaurant.domain.*
import ir.sanway.app.feature.restaurant.ui.FoodViewModel
import ir.sanway.app.feature.search.data.RemoteSearchRepository
import ir.sanway.app.feature.search.domain.SearchUseCases
import okhttp3.OkHttpClient
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

val foodModule = module {
    single { Gson() }
    single { Room.databaseBuilder(androidContext(), FoodDatabase::class.java, "sanway-food-v1.db").build() }
    single { get<FoodDatabase>().foodDao() }
    single<FoodConnectivityObserver> { FoodConnectivity(androidContext()) }
    factory { (session: FoodSession) ->
        Retrofit.Builder().baseUrl(session.baseUrl).client(get<OkHttpClient>())
            .addConverterFactory(GsonConverterFactory.create(get<Gson>())).build().create(FoodApi::class.java)
    }
    viewModel { (session: FoodSession) ->
        val api = get<FoodApi> { org.koin.core.parameter.parametersOf(session) }
        val dao = get<FoodDao>()
        FoodViewModel(
            session,
            RestaurantUseCases(RemoteRestaurantRepository(api, dao, session, get())),
            SearchUseCases(RemoteSearchRepository(api, dao, session)),
            CartUseCases(RemoteCartRepository(api, session)),
            get()
        )
    }
}
