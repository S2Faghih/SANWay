package ir.sanway.app.feature.settings.domain

data class AppSettings(
    val language: AppLanguage = AppLanguage.English,
    val themeMode: ThemeMode = ThemeMode.System
)
