package ir.sanway.app.feature.settings.domain

import kotlinx.coroutines.flow.Flow

interface SettingsRepository {
    fun observe(): Flow<AppSettings>

    suspend fun setLanguage(language: AppLanguage)

    suspend fun setThemeMode(themeMode: ThemeMode)
}
