package ir.sanway.app.feature.settings.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ir.sanway.app.feature.settings.domain.AppLanguage
import ir.sanway.app.feature.settings.domain.ObserveSettingsUseCase
import ir.sanway.app.feature.settings.domain.SetLanguageUseCase
import ir.sanway.app.feature.settings.domain.SetThemeModeUseCase
import ir.sanway.app.feature.settings.domain.ThemeMode
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(
    observeSettings: ObserveSettingsUseCase,
    private val setLanguage: SetLanguageUseCase,
    private val setThemeMode: SetThemeModeUseCase
) : ViewModel() {
    val uiState: StateFlow<SettingsUiState> = observeSettings()
        .map(SettingsUiState::from)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = SettingsUiState()
        )

    fun onLanguageSelected(language: AppLanguage) {
        viewModelScope.launch { setLanguage(language) }
    }

    fun onThemeSelected(themeMode: ThemeMode) {
        viewModelScope.launch { setThemeMode(themeMode) }
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
