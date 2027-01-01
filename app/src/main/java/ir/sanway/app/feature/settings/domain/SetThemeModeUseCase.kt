package ir.sanway.app.feature.settings.domain

class SetThemeModeUseCase(
    private val repository: SettingsRepository
) {
    suspend operator fun invoke(themeMode: ThemeMode) {
        repository.setThemeMode(themeMode)
    }
}
