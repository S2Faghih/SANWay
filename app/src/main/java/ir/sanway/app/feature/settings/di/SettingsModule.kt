package ir.sanway.app.feature.settings.di

import ir.sanway.app.feature.settings.data.SettingsPreferences
import ir.sanway.app.feature.settings.domain.ObserveSettingsUseCase
import ir.sanway.app.feature.settings.domain.SetLanguageUseCase
import ir.sanway.app.feature.settings.domain.SetThemeModeUseCase
import ir.sanway.app.feature.settings.domain.SettingsRepository
import ir.sanway.app.feature.settings.ui.SettingsViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.core.qualifier.named
import org.koin.dsl.module

val settingsModule = module {
    single<SettingsRepository> {
        SettingsPreferences(
            context = get(),
            ioDispatcher = get(named("io"))
        )
    }
    factory { ObserveSettingsUseCase(get()) }
    factory { SetLanguageUseCase(get()) }
    factory { SetThemeModeUseCase(get()) }
    viewModel {
        SettingsViewModel(
            observeSettings = get(),
            setLanguage = get(),
            setThemeMode = get()
        )
    }
}
