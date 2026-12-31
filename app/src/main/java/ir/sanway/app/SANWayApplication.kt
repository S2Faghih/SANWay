package ir.sanway.app

import android.app.Application
import ir.sanway.app.core.di.coreModule
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin

class SANWayApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        startKoin {
            androidContext(this@SANWayApplication)
            modules(coreModule)
        }
    }
}
