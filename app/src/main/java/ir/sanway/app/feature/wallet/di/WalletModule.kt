package ir.sanway.app.feature.wallet.di

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.preferencesDataStoreFile
import ir.sanway.app.feature.wallet.domain.WalletSession
import ir.sanway.app.feature.wallet.data.PendingTopUpStore
import ir.sanway.app.feature.wallet.data.RemoteWalletRepository
import ir.sanway.app.feature.wallet.data.WalletApi
import ir.sanway.app.feature.wallet.domain.WalletRepository
import ir.sanway.app.feature.wallet.domain.WalletUseCases
import ir.sanway.app.feature.wallet.ui.WalletViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import okhttp3.OkHttpClient
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.viewModel
import org.koin.core.qualifier.named
import org.koin.dsl.module
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

val walletModule = module {
    single {
        PendingTopUpStore(
            PreferenceDataStoreFactory.create(
                scope = CoroutineScope(get<CoroutineDispatcher>(named("io")) + SupervisorJob()),
                produceFile = { androidContext().preferencesDataStoreFile("sanway_wallet") }
            )
        )
    }
    factory { (session: WalletSession) ->
        Retrofit.Builder()
            .baseUrl(session.baseUrl)
            .client(get<OkHttpClient>())
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(WalletApi::class.java)
    }
    factory<WalletRepository> { (session: WalletSession) ->
        RemoteWalletRepository(get { org.koin.core.parameter.parametersOf(session) }, get())
    }
    factory { (session: WalletSession) -> WalletUseCases(get { org.koin.core.parameter.parametersOf(session) }) }
    viewModel { (session: WalletSession) ->
        WalletViewModel(session, get { org.koin.core.parameter.parametersOf(session) })
    }
}
