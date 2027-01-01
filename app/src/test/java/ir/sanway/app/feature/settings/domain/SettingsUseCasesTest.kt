package ir.sanway.app.feature.settings.domain

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class SettingsUseCasesTest {
    @Test
    fun defaultsAreEnglishAndSystem() = runTest {
        val repository = FakeSettingsRepository()
        val settings = ObserveSettingsUseCase(repository)().first()
        assertEquals(AppSettings(), settings)
    }

    @Test
    fun setLanguagePersistsTheChosenLanguage() = runTest {
        val repository = FakeSettingsRepository()
        SetLanguageUseCase(repository)(AppLanguage.Persian)
        assertEquals(AppLanguage.Persian, repository.observe().first().language)
    }

    @Test
    fun setThemePersistsTheChosenMode() = runTest {
        val repository = FakeSettingsRepository()
        SetThemeModeUseCase(repository)(ThemeMode.Dark)
        assertEquals(ThemeMode.Dark, repository.observe().first().themeMode)
    }

    @Test
    fun unknownStoredValuesFallBackToDefaults() {
        assertEquals(AppLanguage.English, AppLanguage.fromTag("de"))
        assertEquals(AppLanguage.English, AppLanguage.fromTag(null))
        assertEquals(ThemeMode.System, ThemeMode.fromName("sepia"))
        assertEquals(ThemeMode.System, ThemeMode.fromName(null))
    }

    @Test
    fun darkResolutionFollowsTheSelectedMode() {
        val systemDark = AppSettings(themeMode = ThemeMode.System)
        assertEquals(true, SettingsApplier.isDark(systemDark, systemDark = true))
        assertEquals(false, SettingsApplier.isDark(systemDark, systemDark = false))
        assertEquals(true, SettingsApplier.isDark(AppSettings(themeMode = ThemeMode.Dark), false))
        assertEquals(false, SettingsApplier.isDark(AppSettings(themeMode = ThemeMode.Light), true))
    }

    private class FakeSettingsRepository : SettingsRepository {
        private val state = MutableStateFlow(AppSettings())

        override fun observe(): Flow<AppSettings> = state

        override suspend fun setLanguage(language: AppLanguage) {
            state.value = state.value.copy(language = language)
        }

        override suspend fun setThemeMode(themeMode: ThemeMode) {
            state.value = state.value.copy(themeMode = themeMode)
        }
    }
}
