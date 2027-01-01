package ir.sanway.app.feature.settings.ui

import ir.sanway.app.feature.settings.domain.AppLanguage
import ir.sanway.app.feature.settings.domain.AppSettings
import ir.sanway.app.feature.settings.domain.ObserveSettingsUseCase
import ir.sanway.app.feature.settings.domain.SetLanguageUseCase
import ir.sanway.app.feature.settings.domain.SetThemeModeUseCase
import ir.sanway.app.feature.settings.domain.SettingsRepository
import ir.sanway.app.feature.settings.domain.ThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {
    private val dispatcher = UnconfinedTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun selectingLanguageAndThemeUpdatesUiState() = runTest(dispatcher) {
        val repository = FakeSettingsRepository()
        val viewModel = SettingsViewModel(
            observeSettings = ObserveSettingsUseCase(repository),
            setLanguage = SetLanguageUseCase(repository),
            setThemeMode = SetThemeModeUseCase(repository)
        )

        val state = viewModel.uiState.first { it.isLoaded }
        assertEquals(AppLanguage.English, state.language)
        assertEquals(ThemeMode.System, state.themeMode)

        viewModel.onLanguageSelected(AppLanguage.Persian)
        viewModel.onThemeSelected(ThemeMode.Light)

        val updated = viewModel.uiState.first {
            it.language == AppLanguage.Persian && it.themeMode == ThemeMode.Light
        }
        assertEquals(true, updated.isLoaded)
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
