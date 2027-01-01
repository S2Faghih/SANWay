package ir.sanway.app.feature.settings.ui

import ir.sanway.app.feature.settings.domain.AppLanguage
import ir.sanway.app.feature.settings.domain.AppSettings
import ir.sanway.app.feature.settings.domain.ThemeMode

data class SettingsUiState(
    val language: AppLanguage = AppLanguage.English,
    val themeMode: ThemeMode = ThemeMode.System,
    val isLoaded: Boolean = false
) {
    companion object {
        fun from(settings: AppSettings) = SettingsUiState(
            language = settings.language,
            themeMode = settings.themeMode,
            isLoaded = true
        )
    }
}
