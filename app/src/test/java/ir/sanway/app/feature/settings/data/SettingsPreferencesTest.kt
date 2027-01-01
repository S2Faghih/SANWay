package ir.sanway.app.feature.settings.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import ir.sanway.app.feature.settings.domain.AppLanguage
import ir.sanway.app.feature.settings.domain.AppSettings
import ir.sanway.app.feature.settings.domain.ThemeMode
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsPreferencesTest {
    @get:Rule
    val folder = TemporaryFolder()

    @Test
    fun emptyStoreUsesEnglishAndSystem() = runTest {
        val repository = store()
        assertEquals(AppSettings(), repository.observe().first())
    }

    @Test
    fun writesLanguageAndThemeAndReadsThemBack() = runTest {
        val repository = store()
        repository.setLanguage(AppLanguage.Persian)
        repository.setThemeMode(ThemeMode.Dark)
        assertEquals(
            AppSettings(language = AppLanguage.Persian, themeMode = ThemeMode.Dark),
            repository.observe().first()
        )
    }

    @Test
    fun unknownStoredValuesFallBackToDefaults() = runTest {
        val file = File(folder.root, "corrupt.preferences_pb")
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        val dataStore = PreferenceDataStoreFactory.create(scope = backgroundScope) { file }
        dataStore.edit { preferences ->
            preferences[SettingsPreferencesStore.Keys.LANGUAGE] = "de"
            preferences[SettingsPreferencesStore.Keys.THEME] = "sepia"
        }
        val repository = SettingsPreferencesStore(dataStore, dispatcher)
        assertEquals(AppSettings(), repository.observe().first())
    }

    private fun TestScope.store(): SettingsPreferencesStore {
        val file = File(folder.root, "settings.preferences_pb")
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        val dataStore = PreferenceDataStoreFactory.create(scope = backgroundScope) { file }
        return SettingsPreferencesStore(dataStore, dispatcher)
    }
}
