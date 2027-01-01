package ir.sanway.app

import android.app.Application
import ir.sanway.app.core.di.coreModule
import ir.sanway.app.feature.restaurant.data.foodModule
import ir.sanway.app.feature.ride.di.rideModule
import ir.sanway.app.feature.settings.di.settingsModule
import ir.sanway.app.feature.wallet.di.walletModule
import ir.sanway.app.feature.settings.domain.AppSettings
import ir.sanway.app.feature.settings.domain.SettingsApplier
import ir.sanway.app.feature.settings.domain.SettingsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin

class SANWayApplication : Application() {
    val currentSettings = MutableStateFlow(AppSettings())

    val settingsRepository: SettingsRepository
        get() = GlobalContext.get().get()

    override fun onCreate() {
        super.onCreate()
        if (GlobalContext.getOrNull() == null) {
            startKoin {
                androidContext(this@SANWayApplication)
                modules(coreModule, settingsModule, foodModule, rideModule, walletModule)
            }
        }
        val stored = runBlocking { settingsRepository.observe().first() }
        currentSettings.value = stored
        SettingsApplier.apply(stored)
    }
}
