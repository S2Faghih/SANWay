package ir.sanway.app.feature.settings.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStoreFile
import ir.sanway.app.feature.settings.domain.AppLanguage
import ir.sanway.app.feature.settings.domain.AppSettings
import ir.sanway.app.feature.settings.domain.SettingsRepository
import ir.sanway.app.feature.settings.domain.ThemeMode
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class SettingsPreferences(
    context: Context,
    ioDispatcher: CoroutineDispatcher
) : SettingsRepository by SettingsPreferencesStore(
    dataStore = PreferenceDataStoreFactory.create(
        scope = CoroutineScope(ioDispatcher + SupervisorJob()),
        produceFile = { context.preferencesDataStoreFile(STORE_NAME) }
    ),
    ioDispatcher = ioDispatcher
) {
    private companion object {
        const val STORE_NAME = "sanway_settings"
    }
}

class SettingsPreferencesStore(
    private val dataStore: DataStore<Preferences>,
    private val ioDispatcher: CoroutineDispatcher
) : SettingsRepository {
    override fun observe(): Flow<AppSettings> = dataStore.data.map { preferences ->
        AppSettings(
            language = AppLanguage.fromTag(preferences[Keys.LANGUAGE]),
            themeMode = ThemeMode.fromName(preferences[Keys.THEME])
        )
    }

    override suspend fun setLanguage(language: AppLanguage) {
        withContext(ioDispatcher) {
            dataStore.edit { preferences -> preferences[Keys.LANGUAGE] = language.tag }
        }
    }

    override suspend fun setThemeMode(themeMode: ThemeMode) {
        withContext(ioDispatcher) {
            dataStore.edit { preferences -> preferences[Keys.THEME] = themeMode.name }
        }
    }

    internal object Keys {
        val LANGUAGE = stringPreferencesKey("language")
        val THEME = stringPreferencesKey("theme_mode")
    }
}
