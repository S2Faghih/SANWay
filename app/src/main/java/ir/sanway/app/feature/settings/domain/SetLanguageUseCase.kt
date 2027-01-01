package ir.sanway.app.feature.settings.domain

class SetLanguageUseCase(
    private val repository: SettingsRepository
) {
    suspend operator fun invoke(language: AppLanguage) {
        repository.setLanguage(language)
    }
}
